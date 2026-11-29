"""The meaning model for English and French descriptions, added to finder-en.db (tables e5_*), from intfloat/multilingual-e5-small
(MIT), pinned to a revision and to the SHA-256 of each file.

What goes into the index (the phone runs it in plain Kotlin, core/.../finder/E5Encoder.kt; no neural-network library):
    e5_piece(id, piece, score, scale, vec)   the tokenizer's pieces kept (Latin script: those the app's Bibles use, the
                                             20,000 commonest whole words, and every single character) with their int8
                                             word-embedding row and its scale
    e5_weight(name, rows, cols, w, scale, bias)  every other matrix as int8 per output row (weight-only), vectors as float32
    e5_unit(id, vec)                         the passages' vectors (int8 x meta.e5_vec_scale), same ids as unit
    e5_check(id, text, ids, vec)             what tools/finder/e5.py gives for sample descriptions: the Kotlin test compares
    e5_desc(id, vec, refs)                   the dictionaries' descriptions of passages (descriptions.py: Easton, Nave), int8
                                             x meta.e5_desc_scale, with the passages each cites ("book.chapter.v1.v2 ...")
meta: e5_model, e5_revision, e5_dim, e5_vec_scale, e5_pieces, e5_desc_scale

The passages are embedded with the official ONNX export (float32) and the Hugging Face tokenizer, "passage: " + text,
256 tokens at most, mean pooling; descriptions are embedded on the phone with the int8 weights ("query: " + text).
Measured (tools/finder, real index): the int8 encoder with the cut vocabulary gives the same rankings as the full model.
"""
import glob, hashlib, json, os, sqlite3, sys, unicodedata
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import e5 as E  # noqa: E402

REV = "614241f622f53c4eeff9890bdc4f31cfecc418b3"
HF = f"https://huggingface.co/intfloat/multilingual-e5-small/resolve/{REV}/{{}}"
PINS = {
    "model.safetensors": "1a55775f53449dac10a2bcbc312469fac40b96d53198c407081a831f81c98477",
    "tokenizer.json": "0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39",
    "onnx/model.onnx": "ca456c06b3a9505ddfd9131408916dd79290368331e7d76bb621f1cba6bc8665",
}
COMMON_WORDS = 20000
CHECKS = [
    "That guy whose hair got stuck on a tree", "The prodigal son", "the man who climbed a tree to see Jesus",
    "Le bon Samaritain", "Un homme jeté aux lions pour la nuit qui en sort sans une égratignure",
    "Ilay lehilahy nianika hazo mba hahitany an'i Jesosy", "Jésus’ disciples — «quotes»…", "  double  spaces​ ",
    "ﬁ ligature ① 2 Sam 18:9", "中文 Ελληνικά mixed", "", "Zacchaeus sycamore-fig",
]


def _sha(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def _latin(piece):
    for ch in piece.replace("▁", ""):
        cat = unicodedata.category(ch)
        if cat[0] == "L":
            if "LATIN" not in unicodedata.name(ch, ""):
                return False
        elif cat[0] == "M":
            continue
        elif cat[0] in "NPSZ":
            if ord(ch) > 0x2BFF and not 0xFB00 <= ord(ch) <= 0xFB06:
                return False
        else:
            return False
    return True


def _keep(vocab, hf, assets):
    """The pieces the phone keeps: Latin-script pieces that the app's Bibles use, the commonest whole words, single characters."""
    special = {0, 1, 2, 3}
    latin = {i for i, (p, s) in enumerate(vocab) if i in special or _latin(p)}
    used = set(special)
    texts = []
    for f in sorted(glob.glob(os.path.join(assets, "text-*.db"))) + [os.path.join(assets, "bible.db")]:
        with sqlite3.connect(f) as db:
            texts += [r[0] for r in db.execute("SELECT text FROM verse")]
    for i in range(0, len(texts), 5000):
        for e in hf.encode_batch(texts[i:i + 5000], add_special_tokens=False):
            used.update(e.ids)
    single = {i for i, (p, s) in enumerate(vocab) if len(p.replace("▁", "")) <= 1}
    words = sorted((i for i in latin if vocab[i][0].startswith("▁") and len(vocab[i][0]) > 2), key=lambda i: -vocab[i][1])
    return sorted(((used | single) & latin) | set(words[:COMMON_WORDS]))


def _embed_units(onnx_path, tok_path, texts, cache, kind="units"):
    key = hashlib.sha256(("\n".join(texts) + REV).encode()).hexdigest()[:16]
    path = os.path.join(cache, f"e5-{kind}-{key}.npy")
    if os.path.exists(path):
        return np.load(path)
    import onnxruntime as ort
    from tokenizers import Tokenizer
    tok = Tokenizer.from_file(tok_path)
    tok.enable_truncation(256)
    tok.enable_padding()
    sess = ort.InferenceSession(onnx_path, providers=["CPUExecutionProvider"])
    names = {i.name for i in sess.get_inputs()}
    order = np.argsort([len(t) for t in texts])
    out = np.zeros((len(texts), E.DIM), dtype=np.float32)
    for k in range(0, len(texts), 32):
        idx = order[k:k + 32]
        enc = tok.encode_batch(["passage: " + texts[j] for j in idx])
        ids = np.array([e.ids for e in enc], dtype=np.int64)
        mask = np.array([e.attention_mask for e in enc], dtype=np.int64)
        feed = {"input_ids": ids, "attention_mask": mask}
        if "token_type_ids" in names:
            feed["token_type_ids"] = np.zeros_like(ids)
        h = sess.run(None, feed)[0]
        v = (h * mask[..., None]).sum(1) / mask.sum(1, keepdims=True)
        out[idx] = v / np.linalg.norm(v, axis=1, keepdims=True)
        if k % 6400 == 0:
            print(f"    passages {k}/{len(texts)}", flush=True)
    np.save(path, out)
    return out


def build(fetch, offline, db, units, assets, cache, licences):
    paths = {}
    for name, want in PINS.items():
        p = fetch(HF.format(name), f"e5-small-{REV[:8]}-{name.replace('/', '-')}", offline)
        if _sha(p) != want:
            sys.exit(f"{name} of multilingual-e5-small does not match its pinned SHA-256")
        paths[name] = p
    readme = fetch(HF.format("README.md"), f"e5-small-{REV[:8]}-README.md", offline)
    with open(readme, encoding="utf-8") as f:
        if "license: mit" not in f.read(4000):
            sys.exit("LICENCE CHECK FAILED: multilingual-e5-small is no longer marked MIT")
    licences.append((
        "multilingual-e5-small", "Meaning model for Find a passage, English and French descriptions (int8 weights, vocabulary cut to Latin script)",
        "intfloat/multilingual-e5-small on Hugging Face", f"https://huggingface.co/intfloat/multilingual-e5-small/tree/{REV}",
        "MIT (the model; the passage vectors are derived from the Berean Standard Bible, public domain)",
        "https://huggingface.co/intfloat/multilingual-e5-small"))
    from tokenizers import Tokenizer
    hf = Tokenizer.from_file(paths["tokenizer.json"])
    with open(paths["tokenizer.json"], encoding="utf-8") as f:
        vocab = [tuple(x) for x in json.load(f)["model"]["vocab"]]
    keep = _keep(vocab, hf, assets)
    w = E.load_safetensors(paths["model.safetensors"])
    q = E.quantize(w, keep)

    vecs = _embed_units(paths["onnx/model.onnx"], paths["tokenizer.json"], [u.text for u in units], cache)
    vscale = float(np.abs(vecs).max())
    vq = np.clip(np.rint(vecs / vscale * 127), -127, 127).astype(np.int8)

    db.executescript("""
        CREATE TABLE e5_piece(id INTEGER PRIMARY KEY, piece TEXT NOT NULL, score REAL NOT NULL, scale REAL NOT NULL, vec BLOB NOT NULL);
        CREATE TABLE e5_weight(name TEXT PRIMARY KEY, rows INTEGER NOT NULL, cols INTEGER NOT NULL, w BLOB, scale BLOB, bias BLOB) WITHOUT ROWID;
        CREATE TABLE e5_unit(id INTEGER PRIMARY KEY, vec BLOB NOT NULL);
        CREATE TABLE e5_check(id INTEGER PRIMARY KEY, text TEXT NOT NULL, ids TEXT NOT NULL, vec BLOB NOT NULL);
    """)
    ww, ws = q["word"]
    db.executemany("INSERT INTO e5_piece VALUES(?,?,?,?,?)",
                   [(n, vocab[o][0], float(vocab[o][1]), float(ws[n]), ww[n].tobytes()) for n, o in enumerate(keep)])
    f32 = lambda a: np.asarray(a, dtype="<f4").tobytes()  # noqa: E731
    rows = [("pos", *q["pos"].shape, None, None, f32(q["pos"])), ("type", 1, E.DIM, None, None, f32(q["type"])),
            ("ln_e", 2, E.DIM, None, f32(q["ln_e"][0]), f32(q["ln_e"][1]))]
    for i in range(E.LAYERS):
        for k in ("q", "k", "v", "o", "f1", "f2"):
            m, s, b = q[f"{i}.{k}"]
            rows.append((f"{i}.{k}", m.shape[0], m.shape[1], m.astype(np.int8).tobytes(), f32(s), f32(b)))
        for k in ("ln1", "ln2"):
            g, b = q[f"{i}.{k}"]
            rows.append((f"{i}.{k}", 2, E.DIM, None, f32(g), f32(b)))
    db.executemany("INSERT INTO e5_weight VALUES(?,?,?,?,?,?)", rows)
    db.executemany("INSERT INTO e5_unit VALUES(?,?)", [(i, vq[i].tobytes()) for i in range(len(vq))])

    import descriptions
    from build_data import OSIS_IDS
    desc = descriptions.load(os.path.join(assets, "library.db"), OSIS_IDS)
    dv = _embed_units(paths["onnx/model.onnx"], paths["tokenizer.json"], [t for t, _ in desc], cache, "desc")
    dscale = float(np.abs(dv).max())
    dq = np.clip(np.rint(dv / dscale * 127), -127, 127).astype(np.int8)
    db.execute("CREATE TABLE e5_desc(id INTEGER PRIMARY KEY, vec BLOB NOT NULL, refs TEXT NOT NULL)")
    db.executemany("INSERT INTO e5_desc VALUES(?,?,?)",
                   [(i, dq[i].tobytes(), " ".join(".".join(map(str, r)) for r in refs)) for i, (_, refs) in enumerate(desc)])
    enc, tok = E.Encoder(q), E.Unigram([vocab[o] for o in keep])
    checks = []
    for n, t in enumerate(CHECKS):
        ids = tok.encode("query: " + t)
        checks.append((n, t, " ".join(map(str, ids)), f32(enc.encode(ids))))
    db.executemany("INSERT INTO e5_check VALUES(?,?,?,?)", checks)
    print(f"  e5: {len(keep)} pieces, {len(vq)} passages, {len(desc)} descriptions from the dictionaries")
    return {"e5_model": "intfloat/multilingual-e5-small", "e5_revision": REV, "e5_dim": str(E.DIM),
            "e5_vec_scale": repr(vscale / 127), "e5_pieces": str(len(keep)),
            "e5_desc_scale": repr(dscale / 127)}
