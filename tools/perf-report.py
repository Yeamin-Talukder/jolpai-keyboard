#!/usr/bin/env python3
"""Puts Jolpai Dev performance reports side by side, one row per phone.

    tools/perf-report.py reports/*.txt          # a table
    tools/perf-report.py --csv reports/*.txt    # for a spreadsheet

The report format and the bucket sizes match PerfLog.kt in keyboard-core.
"""
import csv
import math
import sys

HEADER = "jolpai-perf-1"
SIZE, FIRST, STEP = 56, 0.1, 1.25
COLUMNS = ["phone", "android", "days", "keys", "key p95 ms", "suggest p95 ms",
           "touch p95 ms", "slow frames %", "RAM MB", "CPU %", "phone mA typing",
           "own mAh", "phone mAh", "crashes/kills"]


def read(path):
    info, timings, counters, days, events = {}, {}, {}, set(), 0
    with open(path, encoding="utf-8") as f:
        lines = f.read().splitlines()
    if not lines or lines[0].strip() != HEADER:
        raise ValueError("not a Jolpai Dev report")
    for line in lines[1:]:
        p = line.split("\t")
        if p[0] == "info":
            info[p[1]] = p[2]
        elif p[0] == "day":
            days.add(p[1])
        elif p[0] == "t":
            h = timings.setdefault(p[1], {"counts": [0] * SIZE, "count": 0, "sum": 0.0, "max": 0.0})
            h["count"] += int(p[2])
            h["sum"] += float(p[3])
            h["max"] = max(h["max"], float(p[4]))
            for pair in filter(None, p[5].split(",")):
                i, n = pair.split(":")
                h["counts"][int(i)] += int(n)
        elif p[0] == "n":
            counters[p[1]] = counters.get(p[1], 0) + int(p[2])
        elif p[0] == "event":
            events += 1
    return info, timings, counters, len(days), events


def percentile(h, fraction=0.95):
    if not h or not h["count"]:
        return None
    rank = min(max(math.ceil(fraction * h["count"]), 1), h["count"])
    seen = 0
    for i, n in enumerate(h["counts"]):
        seen += n
        if seen >= rank:
            return min(FIRST * STEP ** i, h["max"])
    return h["max"]


def ratio(top, bottom):
    return 100.0 * top / bottom if bottom else None


def row(path):
    info, timings, counters, days, events = read(path)
    ram = timings.get("ram")
    drain = timings.get("drain")
    values = [
        info.get("device", path),
        info.get("android", "?"),
        days,
        timings.get("key", {}).get("count", 0),
        percentile(timings.get("key")),
        percentile(timings.get("suggest")),
        percentile(timings.get("touch")),
        ratio(counters.get("janky", 0), counters.get("frames", 0)),
        ram["sum"] / ram["count"] if ram and ram["count"] else None,
        ratio(counters.get("cpuMs", 0), counters.get("visibleMs", 0)),
        drain["sum"] / drain["count"] if drain and drain["count"] else None,
        info.get("ownMah"),
        info.get("phoneMah"),
        events,
    ]
    return ["-" if v is None else f"{v:.1f}" if isinstance(v, float) else str(v) for v in values]


def main(args):
    as_csv = "--csv" in args
    paths = [a for a in args if a != "--csv"]
    if not paths:
        sys.exit(__doc__)
    rows = []
    for path in paths:
        try:
            rows.append(row(path))
        except (OSError, ValueError, IndexError) as e:
            print(f"skipped {path}: {e}", file=sys.stderr)
    if as_csv:
        out = csv.writer(sys.stdout)
        out.writerow(COLUMNS)
        out.writerows(rows)
        return
    widths = [max(len(str(r[i])) for r in [COLUMNS] + rows) for i in range(len(COLUMNS))]
    for r in [COLUMNS, ["-" * w for w in widths]] + rows:
        print("  ".join(str(v).ljust(w) for v, w in zip(r, widths)))


if __name__ == "__main__":
    main(sys.argv[1:])
