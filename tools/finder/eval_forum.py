#!/usr/bin/env python3
"""Measures the finder on a JSONL query file (default: tools/finder_eval/forum_en.jsonl) with the reference implementation,
INCLUDING the tiers (Direct / Possible / Related), which are computed exactly as FinderEngine.kt does: a result is Direct when
the leader overlaps the top-3 (overlap-merged) of BOTH the meaning ranking and the keyword ranking, Possible when of one, else Related.

    python3 tools/finder/eval_forum.py FINDER.db TEXT.db TOKENIZER.json [queries.jsonl] [--out results.json]

Expected passages come from the `expected` field (or `direct` in the draft file). Nothing here tunes the engine."""
import json, pathlib, sys
HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import bench as B
from finder_ref import Finder
from tokenizers import Tokenizer

AGREE, CANDIDATES, TOP = 3, 200, 10


class U:
    def __init__(s, u): s.kind, s.book, s.ch, s.v1, s.v2 = u


def run(fd, tk, query):
    import numpy as np
    units = [U(u) for u in fd.units]
    qv = fd.encode(tk, query)
    dense = [int(i) for i in np.argsort(-(fd.V @ qv))[:CANDIDATES]] if qv is not None else []
    vs = fd.lexical(query)
    sc = {}
    for i, (kind, b, c, v1, v2) in enumerate(fd.units):
        hits = [vs[(b, c, v)] for v in range(v1, v2 + 1) if (b, c, v) in vs]
        if hits: sc[i] = sum(sorted(hits)[-2:])
    lex = sorted(sc, key=lambda i: (-sc[i], i))[:CANDIDATES]
    lists = [l for l in (dense, lex) if l]
    if not lists: return [], units
    order = B.rrf(lists) if len(lists) > 1 else lists[0]
    picked = B.dedupe(order, units, TOP)
    dtop, ltop = B.dedupe(dense, units, AGREE), B.dedupe(lex, units, AGREE)
    ov = lambda a, b: (units[a].book == units[b].book and (units[a].ch, units[a].v1) <= (units[b].ch, units[b].v2)
                       and (units[b].ch, units[b].v1) <= (units[a].ch, units[a].v2))
    both = bool(dense) and bool(lex)
    out = []
    for u in picked:
        ind, inl = any(ov(d, u) for d in dtop), any(ov(l, u) for l in ltop)
        tier = "Direct" if both and ind and inl else "Possible" if ind or inl else "Related"
        out.append((u, tier))
    return out, units


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    outp = sys.argv[sys.argv.index("--out") + 1] if "--out" in sys.argv else None
    if outp: args.remove(outp)
    fdb, tdb, tokp = args[:3]
    qfile = args[3] if len(args) > 3 else str(HERE.parent / "finder_eval" / "forum_en.jsonl")
    fd, tk = Finder(fdb, tdb), Tokenizer.from_file(tokp)
    rows = [json.loads(l) for l in open(qfile, encoding="utf-8")]
    res = []
    for r in rows:
        exp = r.get("expected") or r.get("direct") or []
        if not exp or r.get("lang", "en") != "en": continue  # French/Malagasy use words only in the app: not this script
        rng = [B.parse(x) for x in exp]
        got, units = run(fd, tk, r["query"])
        rank = next((i + 1 for i, (u, _) in enumerate(got) if B.overlaps(units[u], rng)), None)
        res.append(dict(id=r["id"], query=r["query"], expected=exp, rank=rank,
                        tier_of_hit=got[rank - 1][1] if rank else None,
                        top=[(f"{fd.units[u][1]}:{fd.units[u][2]}:{fd.units[u][3]}-{fd.units[u][4]}", t, B.overlaps(units[u], rng)) for u, t in got[:3]],
                        direct_wrong=[(i + 1) for i, (u, t) in enumerate(got) if t == "Direct" and not B.overlaps(units[u], rng)]))
    n = len(res)
    f = lambda k: sum(1 for r in res if r["rank"] and r["rank"] <= k) / n
    print(f"{qfile}: n={n}  hit@1 {f(1):.2f}  @3 {f(3):.2f}  @5 {f(5):.2f}  @10 {f(10):.2f}  MRR {sum(1/r['rank'] for r in res if r['rank'])/n:.3f}")
    # per tier, over every returned result (top 10) and over the top result only
    allres = {"Direct": [0, 0], "Possible": [0, 0], "Related": [0, 0]}
    for r in res:
        got, units = run(fd, tk, r["query"]); rng = [B.parse(x) for x in r["expected"]]
        for u, t in got:
            allres[t][0] += 1; allres[t][1] += B.overlaps(units[u], rng)
    for t, (m, c) in allres.items():
        print(f"  {t:9} results returned {m:4}  of which the expected passage {c:4}  precision {c/m if m else 0:.2f}")
    tops = [r["top"][0] for r in res if r["top"]]
    for t in allres:
        s = [x for x in tops if x[1] == t]
        print(f"  top result tier {t:9} n={len(s):3}  correct {sum(x[2] for x in s)}")
    hit_tier = {}
    for r in res:
        k = r["tier_of_hit"] or "miss"; hit_tier[k] = hit_tier.get(k, 0) + 1
    print("  tier of the expected passage when found in top 10:", hit_tier)
    dw = [r for r in res if r["direct_wrong"]]
    print(f"  queries with at least one WRONG Direct result in the top 10: {len(dw)} of {n}")
    if outp: json.dump(res, open(outp, "w"), indent=1, ensure_ascii=False)


if __name__ == "__main__":
    main()
