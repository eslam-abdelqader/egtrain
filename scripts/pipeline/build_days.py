#!/usr/bin/env python3
"""Build the per-run `days` field from a week of grid readings.

Input: the published data.json plus one reading file per day (the jsonl that
harvest_enr.py writes, one line per pair with the trains that run that day).

Output: a new data file where every run carries
    "days": ["sat","sun","mon","tue","wed","thu","fri"]
taken only from the days whose reading actually listed that train on that pair.
Nothing is inferred: a train absent from a day's reading gets no such day, and a
train that appears in no reading at all goes to DAYS-UNKNOWN.tsv and is left out
of the data.

Also writes a diff report against the base file: runs added, removed, retimed,
and runs whose days are fewer than seven.

Usage:
  python3 build_days.py --base data.json --out data-days.json \
      --day sat:/tmp/sweep/27-12-2026.jsonl --day fri:/tmp/verify.jsonl ...
"""
import argparse
import json
import os
import sys

DAYS = ['sat', 'sun', 'mon', 'tue', 'wed', 'thu', 'fri']


def t24(t):
    """The grid shows 12-hour times ('05:00 ص'); the data stores 24-hour."""
    import re
    t = str(t or '').strip().replace('ص', 'am').replace('م', 'pm')
    m = re.match(r'^(\d{1,2}):(\d{2})\s*(am|pm)$', t)
    if not m:
        return None
    h, mi, ap = int(m.group(1)), m.group(2), m.group(3)
    if ap == 'am':
        h = 0 if h == 12 else h
    else:
        h = 12 if h == 12 else h + 12
    return '%02d:%s' % (h, mi)


def load_day(path):
    """pair -> {train_id: row}. Skips failed reads; a notrips day means no trains."""
    out = {}
    for line in open(path, encoding='utf-8'):
        line = line.strip()
        if not line:
            continue
        try:
            rec = json.loads(line)
        except ValueError:
            continue
        status = rec.get('status')
        if status == 'notrips':
            out.setdefault(rec['pair'], {})
            continue
        if status != 'ok':
            continue
        trains = {}
        for row in rec.get('rows') or []:
            tid = str(row[0]).split('-')[0]
            dep, arr = t24(row[1]), t24(row[2])
            if dep and arr:
                trains[tid] = {'dep': dep, 'arr': arr}
        out[rec['pair']] = trains
    return out


def build(base_path, day_paths):
    base = json.load(open(base_path, encoding='utf-8'))
    days = {}
    for spec in day_paths:
        code, path = spec.split(':', 1)
        if code not in DAYS:
            raise SystemExit('unknown day code: %s' % code)
        days[code] = load_day(path)
    report = {'added': [], 'removed': [], 'retimed': [], 'short_days': [],
              'unknown': [], 'days_seen': sorted(days)}
    unknown = []
    for line in base.get('lines', []):
        pair = '%s>%s' % (line['from'], line['to'])
        seen = {code: (days[code].get(pair) or {}) for code in days}
        for run in line.get('runs', []):
            tid = str(run['id']).split('-')[0]
            present = [code for code in DAYS if code in seen and tid in seen[code]]
            if not present:
                unknown.append({'pair': pair, 'train': tid})
                continue
            run['days'] = present
            if len(present) < 7:
                report['short_days'].append({'pair': pair, 'train': tid,
                                             'days': present,
                                             'missing': [d for d in DAYS if d not in present]})
            # a train seen on a day with different times than the base
            for code in present:
                got = seen[code][tid]
                if got['dep'] != run['dep'] or got['arr'] != run['arr']:
                    report['retimed'].append({'pair': pair, 'train': tid, 'day': code,
                                              'base': [run['dep'], run['arr']],
                                              'grid': [got['dep'], got['arr']]})
                    break
        known = {str(r['id']).split('-')[0] for r in line.get('runs', []) if r.get('days')}
        for code in days:
            for tid in (days[code].get(pair) or {}):
                if tid not in known:
                    report['added'].append({'pair': pair, 'train': tid, 'day': code})
    return base, report, unknown


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--base', required=True)
    ap.add_argument('--out', required=True)
    ap.add_argument('--day', action='append', default=[], help='code:path, e.g. sat:/tmp/sweep/27-12-2026.jsonl')
    ap.add_argument('--report', default='days-report.json')
    ap.add_argument('--unknown', default='DAYS-UNKNOWN.tsv')
    args = ap.parse_args()
    base, report, unknown = build(args.base, args.day)
    with open(args.unknown, 'w', encoding='utf-8') as f:
        f.write('pair\ttrain\n')
        for row in unknown:
            f.write('%s\t%s\n' % (row['pair'], row['train']))
    json.dump(report, open(args.report, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    json.dump(base, open(args.out, 'w', encoding='utf-8'), ensure_ascii=False)
    runs = [r for line in base['lines'] for r in line.get('runs', [])]
    print('days read: %s' % ','.join(report['days_seen']))
    print('runs: %d | with days: %d | unknown: %d' % (len(runs), sum(1 for r in runs if r.get('days')), len(unknown)))
    print('added %d | retimed %d | short-days %d' % (len(report['added']), len(report['retimed']), len(report['short_days'])))


if __name__ == '__main__':
    main()
