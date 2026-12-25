#!/usr/bin/env python3
"""Tests for the four publish gates in run_gate.py.

Stdlib only. Run with:
  python3 test_run_gate.py
  python3 -m unittest discover -s scripts/pipeline -p 'test_*.py'
"""
import hashlib
import json
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import run_gate


def make_data(n_runs=1350, n_lines=3, trips_per_line=2, rev=71):
    lines = []
    for i in range(n_lines):
        lines.append({
            'from': 'A%d' % i,
            'to': 'B%d' % i,
            'runs': [{'id': '%d' % (1000 + i), 'dep': '05:00', 'arr': '07:00'}
                     for _ in range(trips_per_line)],
        })
    return {
        'rev': rev,
        'changelog': 'test',
        'runs': [{'from': 'A', 'to': 'B', 'id': '1'} for _ in range(n_runs)],
        'lines': lines,
    }


class GateTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.mkdtemp()

    def write(self, data, manifest_overrides=None, drop=()):
        data_path = os.path.join(self.tmp, 'data.json')
        raw = json.dumps(data, ensure_ascii=False).encode('utf-8')
        with open(data_path, 'wb') as f:
            f.write(raw)
        manifest = {
            'dataVersion': 71,
            'url': 'https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/data.json',
            'sha256': hashlib.sha256(raw).hexdigest(),
            'bytes': len(raw),
            'generatedAt': '2026-12-25T13:31:23Z',
            'runs': len(data.get('runs') or []),
            'lines': len(data.get('lines') or []),
        }
        if manifest_overrides:
            manifest.update(manifest_overrides)
        for k in drop:
            manifest.pop(k, None)
        manifest_path = os.path.join(self.tmp, 'data-version.json')
        with open(manifest_path, 'w', encoding='utf-8') as f:
            json.dump(manifest, f)
        return data_path, manifest_path

    def gate(self, data_path, manifest_path, name):
        ok, results, warnings, stats = run_gate.check(data_path, manifest_path)
        got = {n: p for n, p, _ in results}
        return ok, got[name]

    def test_all_four_pass(self):
        d, m = self.write(make_data())
        ok, results, warnings, stats = run_gate.check(d, m)
        self.assertTrue(ok, [r for r in results if not r[1]])
        self.assertEqual(len(results), 4)
        self.assertEqual(stats['lines'], 3)
        self.assertEqual(stats['trips'], 6)

    def test_g1_data_version_zero_fails(self):
        d, m = self.write(make_data(), {'dataVersion': 0})
        ok, passed = self.gate(d, m, 'G1 dataVersion > 0')
        self.assertFalse(ok)
        self.assertFalse(passed)

    def test_g1_missing_data_version_fails(self):
        d, m = self.write(make_data(), drop=('dataVersion',))
        ok, passed = self.gate(d, m, 'G1 dataVersion > 0')
        self.assertFalse(ok)
        self.assertFalse(passed)

    def test_g2_http_url_fails(self):
        d, m = self.write(make_data(), {'url': 'http://example.com/data.json'})
        ok, passed = self.gate(d, m, 'G2 url starts with https://')
        self.assertFalse(ok)
        self.assertFalse(passed)

    def test_g3_short_sha_fails(self):
        d, m = self.write(make_data(), {'sha256': 'abc123'})
        ok, passed = self.gate(d, m, 'G3 sha256 64 hex chars, matches data.json')
        self.assertFalse(ok)
        self.assertFalse(passed)

    def test_g3_non_hex_sha_fails(self):
        d, m = self.write(make_data(), {'sha256': 'z' * 64})
        ok, passed = self.gate(d, m, 'G3 sha256 64 hex chars, matches data.json')
        self.assertFalse(ok)
        self.assertFalse(passed)

    def test_g3_mismatched_sha_fails(self):
        d, m = self.write(make_data(), {'sha256': 'a' * 64})
        ok, passed = self.gate(d, m, 'G3 sha256 64 hex chars, matches data.json')
        self.assertFalse(ok)
        self.assertFalse(passed)

    def test_g4_trip_total_rejected(self):
        # the exact regression that got a manifest rejected: runs = 6125 (the trip
        # total) instead of 1350 (the length of runs[])
        d, m = self.write(make_data(n_runs=1350), {'runs': 6125})
        ok, passed = self.gate(d, m, 'G4 800 <= runs <= 3000')
        # data itself is fine, so G4 passes; the disagreement is a warning
        self.assertTrue(passed)
        _, _, warnings, _ = run_gate.check(d, m)
        self.assertTrue(any('manifest runs=6125' in w for w in warnings), warnings)

    def test_g4_data_array_too_long_fails(self):
        d, m = self.write(make_data(n_runs=6125))
        ok, passed = self.gate(d, m, 'G4 800 <= runs <= 3000')
        self.assertFalse(ok)
        self.assertFalse(passed)

    def test_g4_bounds(self):
        for n, expected in ((799, False), (800, True), (3000, True), (3001, False)):
            d, m = self.write(make_data(n_runs=n))
            ok, passed = self.gate(d, m, 'G4 800 <= runs <= 3000')
            self.assertEqual(passed, expected, 'runs=%d' % n)

    def test_g4_missing_runs_fails(self):
        data = make_data()
        del data['runs']
        d, m = self.write(data, drop=('runs',))
        ok, passed = self.gate(d, m, 'G4 800 <= runs <= 3000')
        self.assertFalse(ok)
        self.assertFalse(passed)

    def test_missing_file_exits_2(self):
        code = run_gate.main(['--data', os.path.join(self.tmp, 'nope.json'),
                              '--manifest', os.path.join(self.tmp, 'nope2.json')])
        self.assertEqual(code, 2)

    def test_cli_exit_codes(self):
        d, m = self.write(make_data())
        self.assertEqual(run_gate.main(['--data', d, '--manifest', m]), 0)
        d2, m2 = self.write(make_data(n_runs=5000))
        self.assertEqual(run_gate.main(['--data', d2, '--manifest', m2]), 1)


if __name__ == '__main__':
    unittest.main(verbosity=2)
