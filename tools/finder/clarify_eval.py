#!/usr/bin/env python3
"""Evaluates the one clarifying question of "Find a passage" (core/.../finder/Clarifier.kt, mirrored here line by line)
on the draft queries, with the real index and the real text:

  (a) in what share of queries the question would be asked,
  (b) when it is and the reader picks the correct option: hit@1 / hit@3 before and after,
  (c) when they pick a wrong option: the same,
  (d) that it is never asked when a Direct match exists.

    python3 tools/finder/clarify_eval.py app/src/debug/assets/databases/finder-en.db app/src/debug/assets/databases/text-bsb.db [--sweep]

"Correct option" = the option of the book of the expected passage (the better ranked one if there are several). That is
the app's own classification of the book, so it flatters the question a little: a reader may call Matthew 5 a teaching
although Matthew is classed with the stories. The drafts are unverified (see docs/finder-benchmark.md)."""
import json, os, sys, glob, pathlib
HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import bench as B
from finder_ref import Finder
from tokenizers import Tokenizer

STORY, TEACHING, POEM = "Story", "Teaching", "Poem"
CHOICES = (STORY, TEACHING, POEM)

def choice_of_book(b):
    """Mirror of Genre.kindOf + Genre.choiceOf."""
    if b in (1, 2, 4) or 6 <= b <= 17 or b in (67, 68, 69, 70, 27, 32): return STORY
    if b in (3, 5, 20, 21, 71, 72): return TEACHING
    if b in (18, 19, 22) or 23 <= b <= 39 or b == 73: return POEM
    if 40 <= b <= 44: return STORY
    if 45 <= b <= 65: return TEACHING
    if b == 66: return POEM
    return STORY

class P:  # clarifier parameters (defaults = Clarifier.kt)
    considered, min_results, min_second, min_option, boost = 8, 5, 0.30, 0.15, 3

def ask(books, has_direct, p=P):
    if len(books) < p.min_results or has_direct: return None
    w = {c: 0.0 for c in CHOICES}; tot = 0.0
    for i, b in enumerate(books[:p.considered]):
        w[choice_of_book(b)] += 1 / (i + 1); tot += 1 / (i + 1)
    shares = {c: w[c] / tot for c in CHOICES}
    ranked = sorted(CHOICES, key=lambda c: (-shares[c], CHOICES.index(c)))
    if shares[ranked[1]] < p.min_second: return None
    return [c for c in ranked if shares[c] >= p.min_option]

def rerank(idx, books, choice, boost):
    """idx: result positions 0..n-1; returns the new order of positions."""
    if choice is None: return list(idx)
    key = lambda i: (i - boost if choice_of_book(books[i]) == choice else i, 0 if choice_of_book(books[i]) == choice else 1, i)
    return sorted(idx, key=key)

def run(fd, tk, qs):
    rows = []
    class UU:
        def __init__(s, u): s.kind, s.book, s.ch, s.v1, s.v2 = u
    for q in qs:
        qv = fd.encode(tk, q["query"])
        dense = [int(i) for i in (-(fd.V @ qv)).argsort()[:200]] if qv is not None else []
        vs = fd.lexical(q["query"])
        sc = {}
        for i, (kind, b, c, v1, v2) in enumerate(fd.units):
            hits = [vs[(b, c, v)] for v in range(v1, v2 + 1) if (b, c, v) in vs]
            if hits: sc[i] = sum(sorted(hits)[-2:])
        lex = sorted(sc, key=sc.get, reverse=True)[:200]
        lists = [l for l in (dense, lex) if l]
        order = B.rrf(lists) if len(lists) > 1 else (lists[0] if lists else [])
        units = [UU(u) for u in fd.units]
        got = B.dedupe(order, units, 10)
        dtop, ltop = B.dedupe(dense, units, 3), B.dedupe(lex, units, 3)
        ov = lambda a, ys: any(B.overlaps(units[a], [(units[y].book, (units[y].ch, units[y].v1), (units[y].ch, units[y].v2))]) for y in ys)
        tiers = ["Direct" if (dense and lex and ov(u, dtop) and ov(u, ltop)) else "Possible" if (ov(u, dtop) or ov(u, ltop)) else "Related" for u in got]
        gold = [B.parse(r) for r in q["direct"]]
        hit = [B.overlaps(units[u], gold) for u in got]
        rows.append(dict(id=q["id"], cat=q["category"], no_direct=q["no_direct"], books=[units[u].book for u in got], tiers=tiers,
                         hit=hit, gold_books=[g[0] for g in gold]))
    return rows

def rank_of(hit_flags):
    return next((i + 1 for i, h in enumerate(hit_flags) if h), None)

def correct_choice(r):
    """The choice of the best ranked expected passage in the results, else of the first expected passage."""
    first = rank_of(r["hit"])
    b = r["books"][first - 1] if first else r["gold_books"][0]
    return choice_of_book(b)

def evaluate(rows, p, verbose=True):
    n = len(rows); asked = []; direct_asked = 0
    for r in rows:
        opts = ask(r["books"], "Direct" in r["tiers"], p)
        if opts and "Direct" in r["tiers"]: direct_asked += 1
        if opts: asked.append((r, opts))
    out = {"queries": n, "asked": len(asked), "direct_asked": direct_asked}
    scored = [(r, o) for r, o in asked if not r["no_direct"]]
    agg = {k: [0, 0, 0] for k in ("base", "right", "wrong")}  # hit@1, hit@3, count
    cnt = {"right_offered": 0, "gold_in_top10": 0}
    for r, opts in scored:
        idx = list(range(len(r["books"])))
        def h(order):
            fl = [r["hit"][i] for i in order]; rk = rank_of(fl)
            return (1 if rk == 1 else 0, 1 if rk and rk <= 3 else 0)
        base = h(idx)
        agg["base"][0] += base[0]; agg["base"][1] += base[1]; agg["base"][2] += 1
        cc = correct_choice(r)
        if cc in opts:
            cnt["right_offered"] += 1
            x = h(rerank(idx, r["books"], cc, p.boost))
            agg["right"][0] += x[0]; agg["right"][1] += x[1]; agg["right"][2] += 1
        for o in opts:
            if o != cc:
                x = h(rerank(idx, r["books"], o, p.boost))
                agg["wrong"][0] += x[0]; agg["wrong"][1] += x[1]; agg["wrong"][2] += 1
    out["agg"] = agg; out["scored"] = len(scored); out["cnt"] = cnt
    # the same queries, base metrics restricted to those where the correct option was offered
    sub = [r for r, o in scored if correct_choice(r) in o]
    out["sub_base"] = (sum(rank_of(r["hit"]) == 1 for r in sub), sum(1 for r in sub if (rank_of(r["hit"]) or 99) <= 3), len(sub))
    # pairs for the wrong picks: base on the same (query, wrong option) pairs
    wb = [0, 0, 0]
    for r, opts in scored:
        rk = rank_of(r["hit"]); cc = correct_choice(r)
        for o in opts:
            if o != cc:
                wb[0] += rk == 1; wb[1] += bool(rk and rk <= 3); wb[2] += 1
    out["wrong_base"] = wb
    return out

def report(rows, p, title):
    o = evaluate(rows, p)
    a = o["agg"]; sb = o["sub_base"]; wb = o["wrong_base"]
    f = lambda x, n: f"{x / n:.2f}" if n else "n/a"
    print(f"{title}: asked {o['asked']}/{o['queries']} = {o['asked']/o['queries']:.0%}; asked on a Direct match: {o['direct_asked']}")
    print(f"   with an expected passage, asked: {o['scored']}; the correct option was among those offered: {o['cnt']['right_offered']}")
    print(f"   correct pick ({sb[2]} queries): hit@1 {f(sb[0], sb[2])} -> {f(a['right'][0], a['right'][2])}, hit@3 {f(sb[1], sb[2])} -> {f(a['right'][1], a['right'][2])}")
    print(f"   wrong pick ({wb[2]} query-option pairs): hit@1 {f(wb[0], wb[2])} -> {f(a['wrong'][0], a['wrong'][2])}, hit@3 {f(wb[1], wb[2])} -> {f(a['wrong'][1], a['wrong'][2])}")
    return o

def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    tk = Tokenizer.from_file(str(HERE.parents[1] / "tools/.cache/potion-base-8M-bf8b0566-tokenizer.json"))
    fd = Finder(args[0], args[1])
    qs = [json.loads(l) for l in open(HERE.parent / "finder_eval" / "drafts_en_fr.jsonl", encoding="utf-8")]
    qs = [q for q in qs if q["lang"] == "en"]
    rows = run(fd, tk, qs)
    base = [rank_of(r["hit"]) for r in rows if not r["no_direct"]]
    f = lambda k: sum(1 for x in base if x and x <= k) / len(base)
    print(f"{len(rows)} English queries ({len(base)} with an expected passage); baseline hit@1 {f(1):.2f} @3 {f(3):.2f} @10 {f(10):.2f}")
    print("Direct on top result:", sum(1 for r in rows if r["tiers"] and r["tiers"][0] == "Direct"), " any Direct:", sum(1 for r in rows if "Direct" in r["tiers"]))
    report(rows, P, "defaults")
    if "--sweep" in args or "--sweep" in sys.argv:
        print("\n-- sweep --")
        for boost in (1, 2, 3, 5, 99):
            for sec in (0.2, 0.3, 0.4):
                class Q(P): pass
                Q.boost, Q.min_second = boost, sec
                report(rows, Q, f"boost={boost:2} min_second={sec}")
        print("\n-- by category (defaults) --")
        for cat in sorted({r["cat"] for r in rows}):
            report([r for r in rows if r["cat"] == cat], P, cat)
    json.dump(rows, open(os.environ.get("OUT", "/dev/null"), "w"))

if __name__ == "__main__":
    main()
