#!/usr/bin/env python3
"""Publish gate for the EG.Train data update.

The app reads two files:
  data.json          the timetable itself
  data-version.json  the manifest the app checks before it accepts an update

Four gates, measured from the app's own checks. All four must pass before
anything is published:

  G1  dataVersion  is greater than 0
  G2  url          starts with https://
  G3  sha256       is exactly 64 hex characters, and equals the sha256 of data.json
  G4  800 <= runs <= 3000, where runs is len(data.json["runs"])
      (never the trip total - the app counts the runs[] array)

Exit codes: 0 all four pass, 1 a gate failed, 2 the inputs could not be read.

Usage:
  python3 run_gate.py --data data.json --manifest data-version.json
"""
import argparse
import hashlib
import json
import os
import sys

RUNS_MIN = 800
RUNS_MAX = 3000
HEX = set('0123456789abcdefABCDEF')


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, 'rb') as f:
        for chunk in iter(lambda: f.read(1 << 20), b''):
            h.update(chunk)
    return h.hexdigest()


def load_json(path):
    with open(path, 'rb') as f:
        return json.loads(f.read().decode('utf-8'))


def check(data_path, manifest_path):
    """Return (ok, results, warnings, stats).

    results is a list of (gate name, passed, detail); warnings never block.
    """
    data = load_json(data_path)
    manifest = load_json(manifest_path)
    results = []
    warnings = []

    # G1 - dataVersion > 0
    dv = manifest.get('dataVersion')
    results.append(('G1 dataVersion > 0',
                    isinstance(dv, int) and not isinstance(dv, bool) and dv > 0,
                    'dataVersion=%r' % (dv,)))

    # G2 - url starts with https://
    url = manifest.get('url')
    results.append(('G2 url starts with https://',
                    isinstance(url, str) and url.startswith('https://'),
                    'url=%r' % (url,)))

    # G3 - sha256 is 64 hex chars and matches the file we are publishing
    sh = manifest.get('sha256')
    actual = sha256_file(data_path)
    shape_ok = isinstance(sh, str) and len(sh) == 64 and set(sh) <= HEX
    match_ok = bool(shape_ok) and sh.lower() == actual
    results.append(('G3 sha256 64 hex chars, matches data.json',
                    shape_ok and match_ok,
                    'manifest=%r (len %s) actual=%s' % (
                        sh, len(sh) if isinstance(sh, str) else 'n/a', actual)))

    # G4 - runs between 800 and 3000, counted from data.json itself
    runs = data.get('runs')
    n_runs = len(runs) if isinstance(runs, list) else None
    results.append(('G4 %d <= runs <= %d' % (RUNS_MIN, RUNS_MAX),
                    n_runs is not None and RUNS_MIN <= n_runs <= RUNS_MAX,
                    'len(data.json["runs"])=%r' % (n_runs,)))

    # manifest and data must agree with each other
    m_runs = manifest.get('runs')
    if isinstance(m_runs, int) and n_runs is not None and m_runs != n_runs:
        warnings.append('manifest runs=%d but len(data["runs"])=%d' % (m_runs, n_runs))
    m_bytes = manifest.get('bytes')
    if isinstance(m_bytes, int):
        real = os.path.getsize(data_path)
        if m_bytes != real:
            warnings.append('manifest bytes=%d but data.json is %d bytes' % (m_bytes, real))

    # data sanity: reported, never blocking
    stats = {'lines': None, 'trips': None}
    lines = data.get('lines')
    if not isinstance(lines, list) or not lines:
        warnings.append('data.json has no lines[]')
    else:
        stats['lines'] = len(lines)
        stats['trips'] = sum(len(e.get('runs') or []) for e in lines)
        if stats['trips'] == 0:
            warnings.append('lines[] carry 0 trips')
        seen = set()
        dupes = []
        for e in lines:
            key = ((e.get('from') or '').strip(), (e.get('to') or '').strip())
            if key in seen:
                dupes.append(key)
            seen.add(key)
        if dupes:
            warnings.append('%d duplicated route pairs, first: %s > %s'
                            % (len(dupes), dupes[0][0], dupes[0][1]))
    if data.get('rev') is not None and manifest.get('dataVersion') is not None:
        if data.get('rev') != manifest.get('dataVersion'):
            warnings.append('data.json rev=%r but manifest dataVersion=%r'
                            % (data.get('rev'), manifest.get('dataVersion')))

    ok = all(passed for _, passed, _ in results)
    return ok, results, warnings, stats


def main(argv=None):
    ap = argparse.ArgumentParser(description='EG.Train publish gate')
    ap.add_argument('--data', default='data.json', help='path to data.json')
    ap.add_argument('--manifest', default='data-version.json', help='path to data-version.json')
    args = ap.parse_args(argv)

    try:
        ok, results, warnings, stats = check(args.data, args.manifest)
    except (OSError, ValueError) as exc:
        print('GATE FAILED: cannot read input: %s' % exc)
        return 2

    for name, passed, detail in results:
        print('%s  %-42s %s' % ('PASS' if passed else 'FAIL', name, detail))
    if stats['lines'] is not None:
        print('info  lines=%d trips=%d' % (stats['lines'], stats['trips']))
    for w in warnings:
        print('warn  %s' % w)
    print('GATE %s' % ('PASSED' if ok else 'FAILED'))
    return 0 if ok else 1


if __name__ == '__main__':
    sys.exit(main())
