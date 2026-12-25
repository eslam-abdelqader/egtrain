#!/bin/bash
# Parallel driver for the ENR grid harvest.
#
# Two browser leases work side by side, each claiming the next unread pair from
# its own list and appending one JSON line per pair to its output file.
#
# Required:
#   DATE=YYYY-MM-DD   the departure date to query.
#                     MUST be a day the trains actually run. A Friday query
#                     silently drops every train that does not run on Fridays
#                     (that is exactly how rev 70 lost 125 trains).
#   ENR_LEASE, SW_TAB   lease id and tab id of worker A
#   ENR_LEASE_B, SW_TAB_B   lease id and tab id of worker B
#
# Optional:
#   LIST_A, LIST_B   pair lists, one "From>To" per line
#                    (default: pairsA.txt / pairsB.txt next to this script)
#   OUT_A, OUT_B     jsonl output (default: verifyA.jsonl / verifyB.jsonl here)
#   BUDGET           how many seconds to keep going (default 100)
#
# Obtain the leases with:
#   tools cloud_browser_scheduler acquire --config config-h --task-description "ENR harvest" --json
set -u
HERE=$(cd "$(dirname "$0")" && pwd)

if [ -z "${DATE:-}" ]; then
  echo "DATE is required (yyyy-mm-dd) and must not be a Friday." >&2
  exit 2
fi
case "$(date -d "$DATE" +%u 2>/dev/null)" in
  5) echo "REFUSING: $DATE is a Friday. A Friday read drops every train that does not run on Fridays." >&2
     echo "Pick another date, or merge against rev 68 afterwards." >&2
     exit 3;;
esac

END=$(( $(date +%s) + ${BUDGET:-100} ))
LIST_A=${LIST_A:-$HERE/pairsA.txt}
LIST_B=${LIST_B:-$HERE/pairsB.txt}
OUT_A=${OUT_A:-$HERE/verifyA.jsonl}
OUT_B=${OUT_B:-$HERE/verifyB.jsonl}
HARVEST=${HARVEST:-$HERE/harvest_enr.py}

nextp() { # $1=list file -> prints the first pair not yet in any output file
  python3 - "$1" "$OUT_A" "$OUT_B" <<'PY'
import json,os,sys
lst=sys.argv[1]; outs=sys.argv[2:]
done=set()
for f in outs:
    if os.path.exists(f):
        for line in open(f,encoding='utf-8'):
            try: done.add(json.loads(line)['pair'])
            except Exception: pass
for p in open(lst,encoding='utf-8'):
    p=p.strip()
    if p and p not in done:
        print(p); break
PY
}

runA() {
  while [ "$(date +%s)" -lt "$END" ]; do
    P=$(nextp "$LIST_A"); [ -z "$P" ] && break
    ENR_LEASE="$ENR_LEASE" SW_TAB="$SW_TAB" ENR_OUT="$OUT_A" SW_BUDGET=60 \
      timeout 70 python3 "$HARVEST" "$DATE" "$P" >> "${OUT_A%.jsonl}.log" 2>&1
  done
}
runB() {
  while [ "$(date +%s)" -lt "$END" ]; do
    P=$(nextp "$LIST_B"); [ -z "$P" ] && break
    ENR_LEASE="$ENR_LEASE_B" SW_TAB="$SW_TAB_B" ENR_OUT="$OUT_B" SW_BUDGET=60 \
      timeout 70 python3 "$HARVEST" "$DATE" "$P" >> "${OUT_B%.jsonl}.log" 2>&1
  done
}

runA & runB & wait
echo "A=$(wc -l < "$OUT_A" 2>/dev/null || echo 0) B=$(wc -l < "$OUT_B" 2>/dev/null || echo 0)"
