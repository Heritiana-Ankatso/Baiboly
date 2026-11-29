#!/usr/bin/env python3
"""Checks that every expected reference in a JSONL file exists in the KJV versification (book, chapter, verse range).
It cannot say a reference is the RIGHT answer, only that it is a real one."""
import json, re, sys, pathlib
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "vendor"))
from sword_canons import CANONS
BOOKS = {}
for part in ("ot", "nt"):
    for name, _abbr, chs in CANONS["kjv"][part]:
        BOOKS[name.replace("III ", "3 ").replace("II ", "2 ").replace("I ", "1 ").replace("Revelation of John", "Revelation")] = chs
BOOKS["Psalm"] = BOOKS["Psalms"]
R = re.compile(r"^((?:[123] )?[A-Za-z ]+?) (\d+)(?::(\d+))?(?:-(?:(\d+):)?(\d+))?$")
bad = 0
for line in open(sys.argv[1], encoding="utf-8"):
    row = json.loads(line)
    for ref in row.get("direct", []) + row.get("related", []) + row.get("expected", []):
        m = R.match(ref)
        ok = False
        if m and m.group(1) in BOOKS:
            chs = BOOKS[m.group(1)]; c = int(m.group(2))
            if 1 <= c <= len(chs):
                v1 = int(m.group(3) or 1); c2 = int(m.group(4) or c)
                v2 = int(m.group(5)) if m.group(5) else (v1 if m.group(3) else chs[c - 1])
                ok = c2 <= len(chs) and 1 <= v1 <= chs[c - 1] and 1 <= v2 <= chs[c2 - 1]
        if not ok: bad += 1; print("BAD", row["id"], ref)
print("bad references:", bad)
