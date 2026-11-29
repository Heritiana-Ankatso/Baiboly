#!/usr/bin/env python3
"""Per-category recall from a bench-*.json file: python3 tools/finder/by_category.py bench-bsb-minilm-en.json"""
import json, pathlib, sys
HERE = pathlib.Path(__file__).resolve().parent
cat = {}
for l in open(HERE.parent / "finder_eval" / "drafts_en_fr.jsonl", encoding="utf-8"):
    r = json.loads(l); cat[r["id"]] = r["category"]
d = json.load(open(sys.argv[1]))
for sysname, ranks in d["ranks"].items():
    print(sysname)
    by = {}
    for i, r in zip(d["ids"], ranks): by.setdefault(cat[i], []).append(r)
    for c, rs in sorted(by.items()):
        f = lambda k: sum(1 for r in rs if r and r <= k) / len(rs)
        print(f"  {c:12} n={len(rs):3}  @1 {f(1):.2f}  @3 {f(3):.2f}  @10 {f(10):.2f}")
