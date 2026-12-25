#!/usr/bin/env python3
"""Count the people who used EG.Train in one month.

The app sends one value per device per month, at ``/u/<twelve hex>``. The value is
``SHA-256(device random id + ":" + YYYY-MM)`` cut to twelve characters, so it is a new
value every month and two months cannot be joined back into one person.

What "people in a month" means: the number of *distinct* ``/u/`` values in that month.
Every device contributes at most one value per month, so the distinct count is the
device count for the month. Total hits should equal it; a larger hit count means a
device sent twice (a reinstalled app that reopened in the same month, for example),
which does not change the distinct count.

Two ways to read it:

1. Dashboard (no token). Open, signed in as the owner:

       https://egtrain.goatcounter.com/?period-start=YYYY-MM-01&period-end=YYYY-MM-DD&filter=%2Fu%2F

   The "Pages" heading reads "N out of M visits shown": N is the number of people that
   month, M is the number of hits.

2. API (this script). Needs a GoatCounter API token: Settings -> API, create a token
   with read access, then:

       GOATCOUNTER_TOKEN=... python3 scripts/pipeline/monthly_users.py --month 2026-12

The token is never stored in the repo and never printed.
"""

import argparse
import calendar
import datetime
import json
import os
import sys
import urllib.request

SITE = "egtrain.goatcounter.com"


def month_bounds(month):
    """'2026-12' -> ('2026-12-01', '2026-12-31')."""
    year, mon = (int(x) for x in month.split("-"))
    last = calendar.monthrange(year, mon)[1]
    return "%04d-%02d-01" % (year, mon), "%04d-%02d-%02d" % (year, mon, last)


def fetch_hits(site, token, start, end):
    url = ("https://%s/api/v0/stats/hits?start=%s&end=%s&filter=/u/&limit=100000"
           % (site, start, end))
    request = urllib.request.Request(url, headers={
        "Authorization": "Bearer " + token,
        "Content-Type": "application/json",
    })
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.loads(response.read().decode("utf-8"))


def count_people(payload):
    """Distinct /u/ paths and their total hits, from an api/v0/stats/hits payload."""
    hits = payload.get("hits") or []
    people = set()
    total = 0
    for hit in hits:
        path = hit.get("path") or ""
        if not path.startswith("/u/"):
            continue
        count = int(hit.get("count") or 0)
        people.add(path)
        total += count
    return len(people), total


def main(argv=None):
    parser = argparse.ArgumentParser(description="People who used EG.Train in one month.")
    parser.add_argument("--month", default=datetime.date.today().strftime("%Y-%m"),
                        help="month as YYYY-MM (default: this month)")
    parser.add_argument("--site", default=SITE, help="GoatCounter site (default: %s)" % SITE)
    parser.add_argument("--token", default=os.environ.get("GOATCOUNTER_TOKEN", ""),
                        help="API token (default: $GOATCOUNTER_TOKEN)")
    args = parser.parse_args(argv)

    if not args.token:
        print("No API token. Create one in GoatCounter: Settings -> API, then set "
              "GOATCOUNTER_TOKEN, or read the dashboard route printed in this file's "
              "docstring.", file=sys.stderr)
        return 2

    start, end = month_bounds(args.month)
    payload = fetch_hits(args.site, args.token, start, end)
    people, total = count_people(payload)
    print(json.dumps({"month": args.month, "start": start, "end": end,
                      "people": people, "hits": total}, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    sys.exit(main())
