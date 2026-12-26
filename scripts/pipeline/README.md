# EG.Train data pipeline

Everything needed to rebuild `data.json` from the official ENR timetable and to
refuse to publish an update that is incomplete.

**القاعدتان اللتان لا تُكسران**
1. البيانات من الموقع الرسمي فقط. لا يُكتب رقم من عندنا: أي قيمة غير مقروءة من الشبكة تُترك كما هي أو تُبلَّغ كفرق، ولا تُخمَّن.
2. أي سحب للشبكة يوم جمعة بينتج بيانات ناقصة. الرحلات التي لا تعمل الجمعة تختفي من الشبكة، فتُقرأ البيانات على يوم آخر أو تُدمج مع rev 68.

## Files

| File | What it does |
| --- | --- |
| `harvest_enr.py` | Reads one origin>destination pair off the official ENR grid for a given date and prints one JSON line: the trips, the page count, the selected stations. Handles pagination (20 rows a page), clears the train filter box before every query, and forces the next page when a count is a multiple of 20. |
| `run_harvest.sh` | Runs two browser leases side by side over two pair lists, one JSON line per pair, skipping pairs already read. Refuses to start on a Friday date. |
| `stations_map.json` | Station name to ENR station id, 906 entries. Required by the harvester. |
| `build_rev.py` | Builds a new `data.json` from a harvest: keeps the best (largest) reading per pair, drops the three routes with no service, converts 12-hour grid times to 24-hour, and keeps every rev-68 route the harvest did not cover. |
| `merge_restore.py` | Restores trains that exist in an older rev and are missing from a new build, matched on train id within the same route pair. Use it after a Friday read, or whenever a build comes out short. |
| `run_gate.py` | The publish gate. Four checks on `data.json` + `data-version.json`. Nothing goes out unless all four pass. |
| `test_run_gate.py` | 13 stdlib tests for the gate, including the regression that matters: `runs` must be the length of `runs[]`, never the trip total. |

## Order of work

```bash
# 1. read the grid (DATE must be a day the trains run - never a Friday)
DATE=2026-12-25 ENR_LEASE=L-... SW_TAB=1 python3 harvest_enr.py 2026-12-25 "المنصوره>القاهره"

# 2. build the data file from the harvest
python3 build_rev.py old/data.json out/data.json

# 3. restore anything the harvest could not see (Friday-suspended trains)
python3 merge_restore.py out/data.json out/data-fixed.json

# 4. write data-version.json (dataVersion, url, sha256, bytes, runs, lines)

# 5. gate it
python3 run_gate.py --data out/data.json --manifest out/data-version.json
```

`data.json` fields: `rev`, `changelog`, `runs[]`, `lines[]`. `lines[]` is the
route list, each with its `runs[]` of `{id, dep, arr}`. The app counts the
top-level `runs[]` array.

## The four gates

Measured from the app itself, in `run_gate.py`:

| Gate | Check |
| --- | --- |
| G1 | `dataVersion` > 0 |
| G2 | `url` starts with `https://` |
| G3 | `sha256` is exactly 64 hex characters and matches the sha256 of `data.json` |
| G4 | 800 <= `runs` <= 3000, where `runs` = `len(data.json["runs"])` |

A manifest once shipped with `runs: 6125` (the trip total) and the app rejected
it. The correct value was 1350, the length of `runs[]`. `test_run_gate.py`
pins that case.

`run_gate.py` also warns, without blocking, when the manifest disagrees with
the data on `runs`, `bytes` or `rev`, when `lines[]` is empty or carries no
trips, or when a route pair appears twice.

## Where the app reads from

`raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/data.json`,
gated by `data-version.json` in the same place. The release asset
`releases/download/data/data.json` is a backup copy, not the source. After a
commit the raw URL can serve the previous file for a few minutes; wait and
re-read rather than uploading again.

## Requirements

Python 3 standard library only, plus the `tools` CLI for the cloud browser
(`tools cloud_browser execute-js`, `navigate`) and `jq`. The harvester talks to
the grid page through a signed-in browser lease; it takes the lease id from
`ENR_LEASE` (or `/tmp/leaseU.txt`) and the tab from `SW_TAB` (or
`/tmp/tab1.txt`), and appends its readings to `ENR_OUT` (default
`/tmp/verify.jsonl`).

## Station names

`stations_map.json` keeps the ENR site's own names, untouched. Two of them look
alike but are different stations there: `المطريه` (id 606534779596177499) and
`المطريه دقهليه` (id 606535390282645562); `العصافره` (id 606535385199149118)
and `العصافره دقهليه` (id 606535390282645561).

What the app shows is decided by `station-display-aliases.tsv`: display name,
tab, then the site's name for the same station. On 2026-12-26 the app owner
asked for the `دقهليه` suffix to be dropped, so the published data says
`المطريه` and `العصافره` while the harvester still queries the دقهليه station
ids through the alias. `harvest_enr.py` resolves a pair name through the alias
file whenever the name is not a key in `stations_map.json`.

Consequences to keep in mind:

- rev 68 still carries the old names. Any merge against rev 68 has to apply
  this rename first, or the old name comes back as a second line.
- If the Cairo `المطريه` or the Alexandria `العصافره` ever enters the data, the
  two will share a display name and one of them will need another name.

## Daily change check (approved 2026-12-26)

The ENR grid refuses past dates: asking for a date before today returns
"لا توجد رحلات" even when that day had trains. So the check reads a future date
and compares the same weekday against itself:

```bash
DATE=$(date -d '+7 days' +%d-%m-%Y)
python3 harvest_enr.py "$DATE" "القاهره>الاسكندريه"
```

Compare with `daily_baseline.json`, keyed by weekday. The first measurement for
a weekday sets its baseline (Saturday: 36 trips on 02-01-2027). Same count:
nothing to do. Different: find out why before touching the data.

A fixed date cannot be used for this: it stops being future after one day.

## Why a rebuild needs a week, not a day

The grid is day-specific. A single-day sweep silently drops every train that
does not run that day - a Friday sweep lost 125 trains in rev 70 - and it cannot
tell a train that runs daily from one that runs on Saturdays only. The fix is
seven sweeps, one per weekday, plus a `days` field per run built from those
seven readings, so a train that skips Friday is recorded as skipping Friday
instead of disappearing.

`days` is additive: the current app ignores fields it does not read, so
publishing data with `days` is safe before any app change.

## When a day can be read

Two rules, both measured on the grid (2026-12-26):

1. **Read tomorrow, never today.** The grid drops trains that have already left.
   A read of 26-12 at 06:13 gave 47 rows for القاهره>طنطا against 52 in the data,
   and the first row was the 06:20 train: everything before it was gone.
2. **Do not read further than tomorrow.** A read of 02-01 (seven days out) gave
   40 rows for the same pair against 47 for the same weekday read near-term, and
   local services came back empty on that horizon entirely.

So a week of `days` is collected one day at a time: each day, read the date that
is tomorrow, and the window rolls forward. The Friday column came from the
23-24 December sweep for 25-12, which was read before that day began.
