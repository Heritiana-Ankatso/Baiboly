#!/usr/bin/env python3
"""Retrieval benchmark on the draft evaluation set: dense vs BM25 vs hybrid, per model and language.
    python3 tools/finder/bench.py --db app/src/debug/assets/databases/text-web.db --tr web --model minilm --lang en
A result "hits" when its verse range overlaps an expected `direct` passage. Drafts are unverified: numbers are
indicative until a Bible reader has confirmed the expected passages."""
import argparse, json, os, re, sys, time, pathlib
import numpy as np
HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE)); sys.path.insert(0, str(HERE.parent / "vendor"))
from sword_canons import CANONS
from units import load_chapters, build_units
from embed import Embedder

BOOKS = {}
n = 0
for part in ("ot", "nt"):
    for name, _a, chs in CANONS["kjv"][part]:
        n += 1
        BOOKS[name.replace("III ", "3 ").replace("II ", "2 ").replace("I ", "1 ").replace("Revelation of John", "Revelation")] = (n, chs)
BOOKS["Psalm"] = BOOKS["Psalms"]
R = re.compile(r"^((?:[123] )?[A-Za-z ]+?) (\d+)(?::(\d+))?(?:-(?:(\d+):)?(\d+))?$")

def parse(ref):
    m = R.match(ref); b, chs = BOOKS[m.group(1)]; c = int(m.group(2))
    v1 = int(m.group(3) or 1); c2 = int(m.group(4) or c)
    v2 = int(m.group(5)) if m.group(5) else (v1 if m.group(3) else chs[c - 1])
    return b, (c, v1), (c2, v2)

def overlaps(unit, ranges):
    for b, lo, hi in ranges:
        if unit.book == b and (unit.ch, unit.v1) <= hi and lo <= (unit.ch, unit.v2): return True
    return False

TOK = re.compile(r"[a-zà-ÿ']+")
STOP = set("the a an of and to in is was were be that this it for on with as by at from or are who what which where does did his her their him them he she they i you we my me not but have has had said unto".split())
def toks(s): return [w for w in TOK.findall(s.lower()) if w not in STOP]

def rrf(rankings, k=60):
    sc = {}
    for r in rankings:
        for i, u in enumerate(r): sc[u] = sc.get(u, 0) + 1 / (k + i + 1)
    return sorted(sc, key=sc.get, reverse=True)

def dedupe(order, units, top=10):
    got = []
    for u in order:
        if all(not (units[u].book == units[g].book and (units[u].ch, units[u].v1) <= (units[g].ch, units[g].v2) and (units[g].ch, units[g].v1) <= (units[u].ch, units[u].v2)) for g in got):
            got.append(u)
            if len(got) == top: break
    return got

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--db", required=True); ap.add_argument("--tr", required=True); ap.add_argument("--model", required=True)
    ap.add_argument("--lang", default="en"); ap.add_argument("--models-dir", default=os.environ.get("MODELS", ""))
    ap.add_argument("--cache", default=os.environ.get("CACHE", "/tmp")); ap.add_argument("--queries", default=str(HERE.parent / "finder_eval" / "drafts_en_fr.jsonl"))
    ap.add_argument("--bounds", default=str(HERE.parents[1] / "app/src/main/assets/databases/bible.db"))
    ap.add_argument("--kinds", default="verse,window,pericope")
    a = ap.parse_args()
    chapters, heads = load_chapters(a.db, a.tr)
    if not heads:
        # the English and French texts carry no section headings: the Malagasy 1865 headings give the boundaries
        # (titles are dropped: they are Malagasy, and the text of a unit stays the authoritative verse text)
        import sqlite3
        for b, c, v in sqlite3.connect(a.bounds).execute("SELECT book, chapter, verse FROM heading WHERE translation='mg1865'"):
            heads.setdefault((b, c), {}).setdefault(v, []).append((1, ""))
    units = [u for u in build_units(chapters, heads) if u.kind in a.kinds.split(",")]
    print(f"{len(units)} units", {k: sum(1 for u in units if u.kind == k) for k in a.kinds.split(',')})
    from embed import make
    emb = make(a.models_dir, a.model)
    cp = f"{a.cache}/{a.tr}-{a.model}-{a.kinds.replace(',', '_')}.npy"
    if os.path.exists(cp): D = np.load(cp)
    else:
        t = time.time(); D = emb.encode([u.text for u in units], "doc"); np.save(cp, D); print(f"embedded in {time.time() - t:.0f}s")
    from rank_bm25 import BM25Okapi
    bm = BM25Okapi([toks(u.text) for u in units])
    qs = [json.loads(l) for l in open(a.queries, encoding="utf-8")]
    qs = [q for q in qs if q["lang"] == a.lang and q["direct"]]
    Q = emb.encode([q["query"] for q in qs], "query")
    res = {"dense": [], "bm25": [], "hybrid": []}
    for q, qv in zip(qs, Q):
        rng = [parse(r) for r in q["direct"]]
        dense = list(np.argsort(-(D @ qv))[:200])
        bms = list(np.argsort(-bm.get_scores(toks(q["query"])))[:200])
        for name, order in (("dense", dense), ("bm25", bms), ("hybrid", rrf([dense, bms]))):
            top = dedupe(order, units)
            rank = next((i + 1 for i, u in enumerate(top) if overlaps(units[u], rng)), None)
            res[name].append(rank)
    print(f"model={a.model} lang={a.lang} queries={len(qs)}")
    print("          @1    @3    @5    @10   MRR")
    for name, ranks in res.items():
        f = lambda k: sum(1 for r in ranks if r and r <= k) / len(ranks)
        mrr = sum(1 / r for r in ranks if r) / len(ranks)
        print(f"{name:8} {f(1):.2f}  {f(3):.2f}  {f(5):.2f}  {f(10):.2f}  {mrr:.2f}")
    json.dump({"args": vars(a), "ranks": {k: v for k, v in res.items()}, "ids": [q["id"] for q in qs]}, open(f"{a.cache}/bench-{a.tr}-{a.model}-{a.lang}.json", "w"))

if __name__ == "__main__":
    main()
