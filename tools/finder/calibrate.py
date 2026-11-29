#!/usr/bin/env python3
"""Calibrates the match tiers (direct / possible / related) on the draft queries: for the top fused result, how often is it
correct as a function of (agreement between meaning and keyword search, cosine of the best unit)?
    python3 tools/finder/calibrate.py --db ...text-bsb.db --tr bsb --model minilm"""
import argparse, json, os, sys, pathlib
import numpy as np
HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import bench as B
from units import load_chapters, build_units
from embed import Embedder

ap = argparse.ArgumentParser()
ap.add_argument("--db", required=True); ap.add_argument("--tr", required=True); ap.add_argument("--model", required=True)
ap.add_argument("--lang", default="en")
a = ap.parse_args()
MODELS, CACHE = os.environ["MODELS"], os.environ["CACHE"]
import sqlite3
chapters, heads = load_chapters(a.db, a.tr)
for b, c, v in sqlite3.connect(str(HERE.parents[1] / "app/src/main/assets/databases/bible.db")).execute("SELECT book, chapter, verse FROM heading WHERE translation='mg1865'"):
    heads.setdefault((b, c), {}).setdefault(v, []).append((1, ""))
units = build_units(chapters, heads)
from embed import make
emb = make(MODELS, a.model)
D = np.load(f"{CACHE}/{a.tr}-{a.model}-verse_window_pericope.npy")
from rank_bm25 import BM25Okapi
bm = BM25Okapi([B.toks(u.text) for u in units])
qs = [json.loads(l) for l in open(HERE.parent / "finder_eval" / "drafts_en_fr.jsonl", encoding="utf-8")]
qs = [q for q in qs if q["lang"] == a.lang]
Q = emb.encode([q["query"] for q in qs], "query")
rows = []
for q, qv in zip(qs, Q):
    sims = D @ qv
    dense = list(np.argsort(-sims)[:200]); bms = list(np.argsort(-bm.get_scores(B.toks(q["query"])))[:200])
    top = B.dedupe(B.rrf([dense, bms]), units, 10)
    rng = [B.parse(r) for r in q["direct"]]
    best = top[0]
    # agreement: does the leader (or a unit overlapping it) appear in the top 3 of both retrievers?
    d3 = B.dedupe(dense, units, 3); b3 = B.dedupe(bms, units, 3)
    ov = lambda x, ys: any(units[x].book == units[y].book and (units[x].ch, units[x].v1) <= (units[y].ch, units[y].v2) and (units[y].ch, units[y].v1) <= (units[x].ch, units[x].v2) for y in ys)
    rows.append(dict(id=q["id"], cat=q["category"], no_direct=q["no_direct"], ok=(not q["no_direct"]) and B.overlaps(units[best], rng),
                     cos=float(sims[dense[0]]), both=ov(best, d3) and ov(best, b3), in_dense=ov(best, d3), in_bm=ov(best, b3)))
def show(name, f):
    sel = [r for r in rows if f(r)]
    if not sel: print(f"{name:34} n=0"); return
    print(f"{name:34} n={len(sel):3}  top result correct: {sum(r['ok'] for r in sel)/len(sel):.2f}  (not-in-Bible among them: {sum(r['no_direct'] for r in sel)})")
show("all queries", lambda r: True)
show("both retrievers agree (top 3)", lambda r: r["both"])
show("only meaning agrees", lambda r: r["in_dense"] and not r["both"])
show("only keywords agree", lambda r: r["in_bm"] and not r["both"])
show("neither", lambda r: not r["in_dense"] and not r["in_bm"])
for t in (0.4, 0.5, 0.6, 0.7):
    show(f"agree and cos>={t}", lambda r, t=t: r["both"] and r["cos"] >= t)
    show(f"not agree and cos>={t}", lambda r, t=t: not r["both"] and r["cos"] >= t)
print("not-in-Bible queries: ", [(r["id"], round(r["cos"], 2), r["both"]) for r in rows if r["no_direct"]])
json.dump(rows, open(f"{CACHE}/calib-{a.tr}-{a.model}-{a.lang}.json", "w"))
