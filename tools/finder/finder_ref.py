#!/usr/bin/env python3
"""Reference implementation of the on-device finder (the Kotlin engine mirrors it). Reads ONLY finder-en.db and the verse database
(text_norm, verse_fts) of the translation being read. Used to check the index end to end and to generate golden values.
    python3 tools/finder/finder_ref.py FINDER.db TEXT.db [--lang en]"""
import json, math, re, sqlite3, sys, pathlib, unicodedata
import numpy as np
HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import bench as B

def norm(s):
    s = s.replace("’", "'").replace("‘", "'").replace("ʼ", "'")
    d = unicodedata.normalize("NFD", s.lower())
    return unicodedata.normalize("NFC", re.sub(r"[̀-ͯ]+", "", d))
WORD = re.compile(r"[^\W_]+", re.UNICODE)
def words(s): return WORD.findall(norm(s))

class Finder:
    def __init__(self, finder_db, text_db):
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

    def lexical(self, q, max_df=0.08, k1=1.2, b=0.75):
        terms = list(dict.fromkeys(words(q)))
        idf, keep = {}, []
        for w in terms:
            df = self.t.execute("SELECT count(*) FROM verse_fts WHERE verse_fts MATCH ?", (w,)).fetchone()[0]
            if 0 < df <= max_df * self.N:
                idf[w] = math.log(1 + (self.N - df + .5) / (df + .5)); keep.append(w)
        if not keep: return {}
        sc = {}
        for vid, book, ch, v, tn in self.t.execute(
                "SELECT v.id, v.book, v.chapter, v.verse, v.text_norm FROM verse_fts f JOIN verse v ON v.id = f.docid WHERE verse_fts MATCH ?",
                (" OR ".join(keep),)):
            ws = words(tn); L = len(ws); s = 0.0
            for w in keep:
                tf = ws.count(w)
                if tf: s += idf[w] * tf * (k1 + 1) / (tf + k1 * (1 - b + b * L / self.avg))
            sc[(book, ch, v)] = s
        return sc

    def search(self, tokenizer, q, dense=True, lex=True, top=10):
        lists = []
        if dense:
            qv = self.encode(tokenizer, q)
            if qv is not None:
                lists.append([int(i) for i in np.argsort(-(self.V @ qv))[:200]])
        lexs = {}
        if lex:
            vs = self.lexical(q)
            if vs:
                sc = {}
                for i, (kind, b, c, v1, v2) in enumerate(self.units):
                    hits = [vs[(b, c, v)] for v in range(v1, v2 + 1) if (b, c, v) in vs]
                    if hits: sc[i] = sum(sorted(hits)[-2:])
                lists.append(sorted(sc, key=sc.get, reverse=True)[:200]); lexs = sc
        order = B.rrf(lists) if len(lists) > 1 else (lists[0] if lists else [])
        U = [B.__dict__["Unit"](*(("x",) + u[1:] + ("",))) if False else None for _ in []]
        class UU:  # adapter so bench.dedupe works
            def __init__(s, u): s.kind, s.book, s.ch, s.v1, s.v2 = u
        units = [UU(u) for u in self.units]
        got = B.dedupe(order, units, top)
        return got, lists

if __name__ == "__main__":
    from tokenizers import Tokenizer
    import glob, os
    tk = Tokenizer.from_file(glob.glob(os.path.expanduser("~/.cache/huggingface/hub/models--minishlab--potion-base-8M/snapshots/*/tokenizer.json"))[0])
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
