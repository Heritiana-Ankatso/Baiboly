#!/usr/bin/env python3
"""The on-device design: dense = static embeddings over reference units (window, pericope[, verse]); lexical = BM25 over VERSES of the
displayed translation (the app's existing full-text index), aggregated into the units. Compares aggregations."""
import json, math, os, re, sys, pathlib, sqlite3
import numpy as np
HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import bench as B
from units import load_chapters, build_units
from embed import make

def run(db, tr, model, lang, kinds, agg, dense_on=True, lex_on=True, k1=1.2, b=0.75):
    chapters, heads = load_chapters(db, tr)
    for bk, c, v in sqlite3.connect(str(HERE.parents[1] / "app/src/main/assets/databases/bible.db")).execute("SELECT book, chapter, verse FROM heading WHERE translation='mg1865'"):
        heads.setdefault((bk, c), {}).setdefault(v, []).append((1, ""))
    allu = build_units(chapters, heads)
    units = [u for u in allu if u.kind in kinds]
    vidx = {}   # (book, ch, verse) -> verse tokens
    for (bk, c), vs in chapters.items():
        for v, t in vs: vidx[(bk, c, v)] = B.toks(t)
    N = len(vidx); avg = sum(len(t) for t in vidx.values()) / N
    df = {}
    for t in vidx.values():
        for w in set(t): df[w] = df.get(w, 0) + 1
    post = {}
    for key, t in vidx.items():
        for w in set(t): post.setdefault(w, []).append(key)
    emb = make(os.environ.get("MODELS", ""), model)
    D = emb.encode([u.text for u in units], "doc")
    by_ch = {}
    for i, u in enumerate(units): by_ch.setdefault((u.book, u.ch), []).append(i)
    qs = [json.loads(l) for l in open(HERE.parent / "finder_eval" / "drafts_en_fr.jsonl", encoding="utf-8")]
    qs = [q for q in qs if q["lang"] == lang and q["direct"]]
    Q = emb.encode([q["query"] for q in qs], "query")
    ranks = []
    for q, qv in zip(qs, Q):
        rng = [B.parse(r) for r in q["direct"]]
        lists = []
        if dense_on: lists.append(list(np.argsort(-(D @ qv))[:200]))
        if lex_on:
            vs = {}
            for w in set(B.toks(q["query"])):
                if w not in df: continue
                idf = math.log(1 + (N - df[w] + .5) / (df[w] + .5))
                for key in post[w]:
                    tf = vidx[key].count(w); L = len(vidx[key])
                    vs[key] = vs.get(key, 0) + idf * tf * (k1 + 1) / (tf + k1 * (1 - b + b * L / avg))
            sc = {}
            for i, u in enumerate(units):
                hits = [vs[(u.book, u.ch, v)] for v in range(u.v1, u.v2 + 1) if (u.book, u.ch, v) in vs]
                if not hits: continue
                n = u.v2 - u.v1 + 1
                sc[i] = {"sum": sum(hits), "max": max(hits), "sqrt": sum(hits) / math.sqrt(n), "top2": sum(sorted(hits)[-2:])}[agg]
            lists.append(sorted(sc, key=sc.get, reverse=True)[:200])
        order = B.rrf(lists) if len(lists) > 1 else lists[0]
        top = B.dedupe(order, units, 10)
        ranks.append(next((i + 1 for i, u in enumerate(top) if B.overlaps(units[u], rng)), None))
    f = lambda k: sum(1 for r in ranks if r and r <= k) / len(ranks)
    return f(1), f(3), f(10), sum(1 / r for r in ranks if r) / len(ranks)

if __name__ == "__main__":
    for kinds in (("window", "pericope"), ("verse", "window", "pericope")):
        for agg in ("sum", "sqrt", "max", "top2"):
            r = run("app/src/debug/assets/databases/text-bsb.db", "bsb", "potion8", "en", kinds, agg)
            print(f"{'+'.join(kinds):24} agg={agg:5} hybrid @1 {r[0]:.2f} @3 {r[1]:.2f} @10 {r[2]:.2f} MRR {r[3]:.2f}")
    for name, kw in (("dense only", dict(lex_on=False)), ("lexical only", dict(dense_on=False))):
        r = run("app/src/debug/assets/databases/text-bsb.db", "bsb", "potion8", "en", ("window", "pericope"), "sqrt", **kw)
        print(f"{name:24} @1 {r[0]:.2f} @3 {r[1]:.2f} @10 {r[2]:.2f} MRR {r[3]:.2f}")
