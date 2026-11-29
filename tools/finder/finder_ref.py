#!/usr/bin/env python3
"""Reference implementation of the on-device finder (the Kotlin engine mirrors it). Reads ONLY finder-en.db and the verse database
(text_norm, verse_fts) of the translation being read. Used to check the index end to end and to generate golden values.
    python3 tools/finder/finder_ref.py FINDER.db TEXT.db [--lang en]"""
import json, math, re, sqlite3, sys, pathlib, unicodedata
import numpy as np
HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import bench as B
import e5 as E5

def norm(s):
    s = s.replace("’", "'").replace("‘", "'").replace("ʼ", "'")
    d = unicodedata.normalize("NFD", s.lower())
    return unicodedata.normalize("NFC", re.sub(r"[̀-ͯ]+", "", d))
WORD = re.compile(r"[^\W_]+", re.UNICODE)
def words(s): return WORD.findall(norm(s))

# QueryExpansion.kt is the one table: read it from there (everyday English word -> the Bible's words, at a lower weight)
_QE = (HERE.parents[1] / "core/src/main/kotlin/mg/baiboly/core/finder/QueryExpansion.kt").read_text(encoding="utf-8")
EXPAND = {w.strip(): b.split() for a, b in re.findall(r'add\("([^"]+)", "([^"]+)"\)', _QE) for w in a.split(",")}
EXPAND_WEIGHT = float(re.search(r"const val WEIGHT = ([0-9.]+)", _QE).group(1))
STOP = set(" ".join(re.findall(r'"([a-z ]+)"', _QE[_QE.index("private val stop"):_QE.index(").split(' ')")])).split())
def expand(q):
    ws = list(dict.fromkeys(w for w in words(q) if len(w) >= 2 and w not in STOP))
    out = {w: 1.0 for w in ws}
    for w in ws:
        for e in EXPAND.get(w, []): out.setdefault(e, EXPAND_WEIGHT)
    return out

def books(q):
    n = " " + " ".join(words(q)) + " "
    if any(f" {x} " in n for x in ("old testament", "ancien testament", "testamenta taloha")): return range(1, 40)
    if any(f" {x} " in n for x in ("new testament", "nouveau testament", "testamenta vaovao")): return range(40, 67)
    return None

_FE = (HERE.parents[1] / "core/src/main/kotlin/mg/baiboly/core/finder/FinderEngine.kt").read_text(encoding="utf-8")
SECTION_WEIGHT = float(re.search(r"SECTION_WEIGHT = ([0-9.]+)", _FE).group(1))
DESC_VOTES = True
BOTH_MEANING_VOTE = False
TWO_WORDS = True
def _stem(w):
    """help, helps, helped, helping -> help: one word for the two-words rule."""
    for suf in ("ing", "ed", "es", "s"):
        if w.endswith(suf) and len(w) - len(suf) >= 3:
            return w[: -len(suf)]
    return w
DESC_WEIGHT = float(re.search(r"DESCRIPTION_WEIGHT = ([0-9.]+)", _FE).group(1))
DESC_TOP = int(re.search(r"DESCRIPTION_TOP = ([0-9]+)", _FE).group(1))
DESC_SPAN = int(re.search(r"DESCRIPTION_SPAN = ([0-9]+)", _FE).group(1))
STATIC_WEIGHT_WITH_E5 = float(re.search(r"STATIC_WEIGHT_WITH_E5 = ([0-9.]+)", _FE).group(1))
_SI = (HERE.parents[1] / "core/src/main/kotlin/mg/baiboly/core/finder/SectionIndex.kt").read_text(encoding="utf-8")
SEC_MAX_SHARE = float(re.search(r"MAX_SHARE = ([0-9.]+)", _SI).group(1))
SEC_COVER = float(re.search(r"COVER = ([0-9.]+)", _SI).group(1))

class Finder:
    def __init__(self, finder_db, text_db):
        self.finder_db = finder_db
        f = sqlite3.connect(finder_db)
        self.meta = dict(f.execute("SELECT key, value FROM meta"))
        self.vscale = float(self.meta["vec_scale"])
        rows = f.execute("SELECT id, kind, book, chapter, v1, v2, vec FROM unit ORDER BY id").fetchall()
        self.units = [(r[1], r[2], r[3], r[4], r[5]) for r in rows]
        self.V = np.stack([np.frombuffer(r[6], dtype=np.int8) for r in rows]).astype(np.float32) * self.vscale
        self.vocab = {p: i for i, p in f.execute("SELECT id, piece FROM token")}
        n = len(self.vocab)
        es = np.zeros((n, 256), dtype=np.float32)
        for i, s, v in f.execute("SELECT id, scale, v FROM emb"): es[i] = np.frombuffer(v, dtype=np.int8) * s
        self.E = es
        from tokenizers import Tokenizer
        self.tok = None
        self.t = sqlite3.connect(text_db)
        self.N = self.t.execute("SELECT count(*) FROM verse").fetchone()[0]
        self.avg = self.t.execute("SELECT avg(length(text_norm) - length(replace(text_norm, ' ', '')) + 1) FROM verse").fetchone()[0]
        self.tokenizer_path = None

    def encode(self, tokenizer, q):
        ids = tokenizer.encode(q, add_special_tokens=False).ids
        if not ids: return None
        v = self.E[ids].mean(0); return v / max(np.linalg.norm(v), 1e-9)

    def lexical(self, q, max_df=0.08, k1=1.2, b=0.75, expand_en=False):
        weights = expand(q) if expand_en else {w: 1.0 for w in dict.fromkeys(words(q))}
        idf, keep = {}, []
        for w in weights:
            df = self.t.execute("SELECT count(*) FROM verse_fts WHERE verse_fts MATCH ?", (w,)).fetchone()[0]
            if 0 < df <= max_df * self.N:
                idf[w] = weights[w] * math.log(1 + (self.N - df + .5) / (df + .5)); keep.append(w)
        if not keep:
            self._last_terms = {}
            return {}
        sc, terms = {}, {}
        for vid, book, ch, v, tn in self.t.execute(
                "SELECT v.id, v.book, v.chapter, v.verse, v.text_norm FROM verse_fts f JOIN verse v ON v.id = f.docid WHERE verse_fts MATCH ?",
                (" OR ".join(keep),)):
            ws = words(tn); L = len(ws); s = 0.0
            for w in keep:
                tf = ws.count(w)
                if tf: s += idf[w] * tf * (k1 + 1) / (tf + k1 * (1 - b + b * L / self.avg))
            sc[(book, ch, v)] = s
            terms[(book, ch, v)] = [w for w in keep if w in ws]
        self._last_terms = terms
        return sc

    def sections(self):
        """The section headings of the index (data-15 on), as SectionIndex.kt reads them."""
        if not hasattr(self, "_secs"):
            f = sqlite3.connect(self.finder_db)
            has = f.execute("SELECT count(*) FROM sqlite_master WHERE name='section'").fetchone()[0]
            self._secs = f.execute("SELECT book, chapter, v1, v2, title FROM section ORDER BY book, chapter, v1").fetchall() if has else []
            self._sw = [set(words(t)) for *_, t in self._secs]
            self._sl = [len(words(t)) for *_, t in self._secs]
            self._sdf = {}
            for ws in self._sw:
                for w in ws: self._sdf[w] = self._sdf.get(w, 0) + 1
        return self._secs

    def section_match(self, weights):
        secs = self.sections(); n = len(secs)
        if not n: return []
        cand = {w: math.log(1 + (n - self._sdf.get(w, 0) + .5) / (self._sdf.get(w, 0) + .5)) for w in weights if self._sdf.get(w, 0) <= SEC_MAX_SHARE * n}
        idf = {w: v for w, v in cand.items() if self._sdf.get(w, 0) > 0}
        typed = sum(v for w, v in cand.items() if weights[w] == 1.0)  # words in no heading count against coverage
        if not idf or typed <= 0: return []
        avg = sum(self._sl) / n; out = []
        for i, sec in enumerate(secs):
            hit = [w for w in idf if w in self._sw[i]]
            if not hit or sum(idf[w] for w in hit if weights[w] == 1.0) / typed < SEC_COVER: continue
            norm = 2.2 / (1 + 1.2 * (.25 + .75 * self._sl[i] / avg))
            out.append((sec, sum(weights[w] * idf[w] * norm for w in hit)))
        return sorted(out, key=lambda x: -x[1])

    def e5(self):
        """(tokenizer, encoder, unit vectors) of the index's e5 tables (data-16 on), or None."""
        if not hasattr(self, "_e5"):
            self._e5 = E5.from_db(sqlite3.connect(self.finder_db))
        return self._e5

    def desc(self):
        """(vectors, refs) of the dictionaries' descriptions of passages (e5_desc), or None."""
        if not hasattr(self, "_desc"):
            db = sqlite3.connect(self.finder_db)
            if not db.execute("SELECT count(*) FROM sqlite_master WHERE name = 'e5_desc'").fetchone()[0]:
                self._desc = None
            else:
                meta = dict(db.execute("SELECT key, value FROM meta"))
                rows = db.execute("SELECT vec, refs FROM e5_desc ORDER BY id").fetchall()
                V = np.stack([np.frombuffer(v, dtype=np.int8) for v, _ in rows]).astype(np.float32) * float(meta["e5_desc_scale"])
                refs = [[tuple(map(int, r.split("."))) for r in x.split()] for _, x in rows]
                self._desc = (V, refs)
        return self._desc

    def desc_rank(self, ev, dense_all, ok):
        """DescriptionIndex: the [DESC_TOP] descriptions closest to the description's e5 vector; the units within (or, for a
        single verse, around) the passages each cites, the closest description first, then the closest in meaning."""
        V, refs = self.desc()
        sims = V @ ev
        best = np.argsort(-sims, kind="stable")[:DESC_TOP]
        pos = {u: i for i, u in enumerate(dense_all)}
        if not hasattr(self, "_bych"):
            self._bych = {}
            for i, u in enumerate(self.units): self._bych.setdefault((u[1], u[2]), []).append(i)
        seen, out = set(), []
        for r, d in enumerate(best):
            cand = []
            for b, c, v1, v2 in refs[d]:
                for i in self._bych.get((b, c), []):
                    u = self.units[i]
                    if u[3] <= v2 and u[4] >= v1 and u[4] - u[3] <= DESC_SPAN and i not in seen and ok(i):
                        cand.append(i)
            for i in sorted(set(cand), key=lambda i: pos.get(i, 1 << 31)):
                seen.add(i); out.append(i)
        return out[:200]

    def search(self, tokenizer, q, dense=True, lex=True, top=10, with_tiers=False, lang=None, use_e5=True):
        """FinderEngine.search as AppViewModel calls it: [dense] = the description is English (static model, expanded words,
        headings); e5 for English and French ([lang]) when the index has it; weighted RRF, the testament limit, tiers."""
        lang = lang or ("en" if dense else "fr")
        keep = books(q)
        ok = (lambda i: self.units[i][1] in keep) if keep else (lambda i: True)
        static_all, e5_all, lex_rank, sec_rank, ev = [], [], [], [], None
        self._lexterms = {}
        if dense:
            qv = self.encode(tokenizer, q)
            if qv is not None:
                static_all = [int(i) for i in np.argsort(-(self.V @ qv), kind="stable") if ok(int(i))]
        if use_e5 and lang in ("en", "fr") and self.e5() is not None and q.strip():
            etok, enc, EV = self.e5()
            ev = enc.encode(etok.encode("query: " + q))
            e5_all = [int(i) for i in np.argsort(-(EV @ ev), kind="stable") if ok(int(i))]
        dense_all = e5_all or static_all
        second = static_all[:200] if e5_all else []
        desc_rank = self.desc_rank(ev, dense_all, ok) if e5_all and self.desc() is not None else []
        if lex:
            vs = self.lexical(q, expand_en=dense)  # English descriptions (the ones read by meaning) are expanded
            self._lexterms = self._last_terms
            if vs:
                sc = {}
                for i, (kind, b, c, v1, v2) in enumerate(self.units):
                    if not ok(i): continue
                    hits = [vs[(b, c, v)] for v in range(v1, v2 + 1) if (b, c, v) in vs]
                    if hits: sc[i] = sum(sorted(hits)[-2:])
                lex_rank = sorted(sc, key=sc.get, reverse=True)[:200]
        if dense:
            matched = self.section_match(expand(q))
            if matched:
                pos = {u: i for i, u in enumerate(dense_all)}
                rows = [(-score, pos.get(i, 1 << 31), i) for (b, c, v1, v2, _), score in matched
                        for i, u in enumerate(self.units) if u[1] == b and u[2] == c and u[3] >= v1 and u[4] <= v2]
                sec_rank = [i for i in (r[2] for r in sorted(rows)) if ok(i)][:200]
        dense_rank = dense_all[:200]
        score = {}
        for L, w in ((dense_rank, 1.0), (second, STATIC_WEIGHT_WITH_E5), (lex_rank, 1.0), (sec_rank, SECTION_WEIGHT), (desc_rank, DESC_WEIGHT)):
            for r, u in enumerate(L): score[u] = score.get(u, 0) + w / (60 + r + 1)
        order = sorted(score, key=lambda u: (-score[u], u))
        class UU:  # adapter so bench.dedupe works
            def __init__(s, u): s.kind, s.book, s.ch, s.v1, s.v2 = u
        units = [UU(u) for u in self.units]
        got = B.dedupe(order, units, top)
        lists = [L for L in (dense_rank, lex_rank, sec_rank) if L]
        typed = set(expand(q)) if dense else set(words(q))
        if dense:
            typed = {w for w in typed if expand(q).get(w) == 1.0}
        def stems(u):
            k, b, c, v1, v2 = self.units[u]
            ws = set()
            for v in range(v1, v2 + 1):
                ws |= set(self._lexterms.get((b, c, v), ()))
            return {_stem(w) for w in ws & typed}
        lex_vote = [u for u in lex_rank if not TWO_WORDS or len(stems(u)) >= 2]
        lex_top_strict = B.dedupe(lex_vote, units, 3)
        tops = [B.dedupe(dense_rank, units, 3) + (B.dedupe(second, units, 3) if BOTH_MEANING_VOTE else []), B.dedupe(lex_rank, units, 3), B.dedupe(sec_rank, units, 3),
                B.dedupe(desc_rank, units, 3) if DESC_VOTES else []]
        def agree(u): return sum(any(B.overlaps(units[t], [(units[u].book, (units[u].ch, units[u].v1), (units[u].ch, units[u].v2))]) for t in T) for T in tops)
        def strict(u):  # the word vote for Direct needs two different words of the description
            span = [(units[u].book, (units[u].ch, units[u].v1), (units[u].ch, units[u].v2))]
            return sum(any(B.overlaps(units[t], span) for t in T) for T in (tops[0], lex_top_strict, tops[2], tops[3]))
        tiers = ["Direct" if strict(u) >= 2 else "Possible" if agree(u) >= 1 else "Related" for u in got]
        pairs = sorted(zip(got, tiers), key=lambda x: x[1] == "Related")  # Related after the rest, as FinderEngine
        if not with_tiers: return [u for u, _ in pairs], lists
        return [u for u, _ in pairs], lists, [t for _, t in pairs]

if __name__ == "__main__":
    from tokenizers import Tokenizer
    import glob, os
    # the tokenizer the data build pinned (tools/.cache), else a Hugging Face cache copy
    tk = Tokenizer.from_file((glob.glob(str(HERE.parent / ".cache" / "potion-base-8M-*-tokenizer.json"))
                              + glob.glob(os.path.expanduser("~/.cache/huggingface/hub/models--minishlab--potion-base-8M/snapshots/*/tokenizer.json")))[0])
    fd = Finder(sys.argv[1], sys.argv[2])
    lang = sys.argv[sys.argv.index("--lang") + 1] if "--lang" in sys.argv else "en"
    qs = [json.loads(l) for l in open(HERE.parent / "finder_eval" / "drafts_en_fr.jsonl", encoding="utf-8")]
    qs = [q for q in qs if q["lang"] == lang and q["direct"]]
    dense_on = lang == "en"
    ranks = []
    class UU:
        def __init__(s, u): s.kind, s.book, s.ch, s.v1, s.v2 = u
    for q in qs:
        rng = [B.parse(r) for r in q["direct"]]
        top, _ = fd.search(tk, q["query"], dense=dense_on)
        ranks.append(next((i + 1 for i, u in enumerate(top) if B.overlaps(UU(fd.units[u]), rng)), None))
    f = lambda k: sum(1 for r in ranks if r and r <= k) / len(ranks)
    print(f"{lang}: {len(qs)} queries  @1 {f(1):.2f}  @3 {f(3):.2f}  @5 {f(5):.2f}  @10 {f(10):.2f}  MRR {sum(1/r for r in ranks if r)/len(ranks):.2f}")
