#!/usr/bin/env python3
"""
Builds finder-en.db, the index of "Find a passage" (an optional download, see tools/packs.py).

What it holds (no Bible text: only references and numbers; the text shown to the reader always comes from the
verse database of the translation being read):
    unit(id, kind, book, chapter, v1, v2, vec)  verses (0), four-verse windows (1) and pericopes (2, cut at the section
                                                headings of the Malagasy 1865 text, at most 20 verses), each with an int8
                                                vector made from the English text (Berean Standard Bible)
    section(book, chapter, v1, v2, title)       the section headings of the Berean Standard Bible (public domain), each over
                                                its verses up to the next heading: the names people give passages ("The
                                                Parable of the Prodigal Son"), which a description often uses
    e5_piece, e5_weight, e5_unit, e5_check      the meaning model for English and French descriptions (build_e5.py)
    token(id, piece), emb(id, scale, v)         the static embedding model, so the phone needs no other file:
                                                minishlab/potion-base-8M (MIT): BERT uncased WordPiece tokens, the
                                                average of their 256-number vectors, normalised
    meta                                        data_version, model, revision, dim, vec_scale, source text, unit count

    python3 tools/finder/build_finder.py   # standalone: needs the data build's bible.db and text-bsb.db
"""
import hashlib, json, os, sqlite3, struct, sys, time
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from units import load_chapters, build_units  # noqa: E402

REV = "bf8b056651a2c21b8d2565580b8569da283cab23"
HF = f"https://huggingface.co/minishlab/potion-base-8M/resolve/{REV}/{{}}"
PINS = {  # SHA-256 of the pinned files: a changed file on the server stops the build
    "model.safetensors": "f65d0f325faadc1e121c319e2faa41170d3fa07d8c89abd48ca5358d9a223de2",
    "tokenizer.json": "e67e803f624fb4d67dea1c730d06e1067e1b14d830e2c2202569e3ef0f70bb50",
}
KIND = {"verse": 0, "window": 1, "pericope": 2}
EBIBLE = "https://ebible.org/Scriptures/{}"
USFM_CODES = ("GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SNG ISA "
              "JER LAM EZK DAN HOS JOL AMO OBA JON MIC NAM HAB ZEP HAG ZEC MAL MAT MRK LUK JHN ACT ROM 1CO "
              "2CO GAL EPH PHP COL 1TH 2TH 1TI 2TI TIT PHM HEB JAS 1PE 2PE 1JN 2JN 3JN JUD REV").split()


def load_sections(fetch, offline, chapters):
    """The BSB's section headings (\\s1, \\s2 of its USFM edition on eBible, the same text as text-bsb.db), each with the
    verses it heads: from the first verse after it to the verse before the next heading in the chapter, or the chapter's end."""
    import re, zipfile
    zf = zipfile.ZipFile(fetch(EBIBLE.format("engbsb_usfm.zip"), "engbsb_usfm.zip", offline))
    codes = {c: i + 1 for i, c in enumerate(USFM_CODES)}
    heads = []
    for name in sorted(n for n in zf.namelist() if n.endswith(".usfm")):
        txt = zf.read(name).decode("utf-8-sig")
        m = re.search(r"^\\id (\w+)", txt, re.M)
        book = codes.get(m.group(1)) if m else None
        if not book:
            continue
        ch, pending = 0, []
        for line in txt.splitlines():
            if (m := re.match(r"^\\c (\d+)", line)):
                ch = int(m.group(1))  # a heading just before \c heads the new chapter's first verse
            elif ch and (m := re.match(r"^\\s[12]? (.+?)\s*$", line)):
                pending.append(re.sub(r"\\\w+\*?", "", m.group(1)).strip())
            elif pending and (m := re.match(r"^\\v (\d+)", line)):
                heads.append((book, ch, int(m.group(1)), " ".join(pending)))
                pending = []
    out = []
    for i, (b, c, v, t) in enumerate(heads):
        nxt = heads[i + 1] if i + 1 < len(heads) else None
        last = max(x for x, _ in chapters.get((b, c), [(v, "")]))
        end = nxt[2] - 1 if nxt and nxt[:2] == (b, c) else last
        out.append((b, c, v, max(v, end), t))
    if len(out) < 2500:
        sys.exit(f"BSB section headings: only {len(out)} found, the USFM edition has changed")
    return out
TEXT = "bsb"


def sha(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def load_model(fetch, offline):
    paths = {}
    for name, want in PINS.items():
        p = fetch(HF.format(name), f"potion-base-8M-{REV[:8]}-{name}", offline)
        if sha(p) != want:
            sys.exit(f"{name} of potion-base-8M does not match its pinned SHA-256")
        paths[name] = p
    readme = fetch(HF.format("README.md"), f"potion-base-8M-{REV[:8]}-README.md", offline)
    with open(readme, encoding="utf-8") as f:
        head = f.read(600)
    if "license: mit" not in head:
        sys.exit("LICENCE CHECK FAILED: potion-base-8M is no longer marked MIT")
    with open(paths["model.safetensors"], "rb") as f:
        n = struct.unpack("<Q", f.read(8))[0]
        header = json.loads(f.read(n))["embeddings"]
        assert header["dtype"] == "F32" and len(header["shape"]) == 2
        lo, hi = header["data_offsets"]
        f.seek(8 + n + lo)
        emb = np.frombuffer(f.read(hi - lo), dtype="<f4").reshape(header["shape"])
    from tokenizers import Tokenizer
    tok = Tokenizer.from_file(paths["tokenizer.json"])
    with open(paths["tokenizer.json"], encoding="utf-8") as f:
        vocab = json.load(f)["model"]["vocab"]
    return emb, tok, vocab


def encode(tok, emb, texts):
    """Mean of the token vectors (no [CLS] / [SEP]), normalised: exactly what the app does."""
    out = np.zeros((len(texts), emb.shape[1]), dtype=np.float32)
    for i, ids in enumerate(t.ids for t in tok.encode_batch(texts, add_special_tokens=False)):
        if ids:
            v = emb[ids].mean(0)
            out[i] = v / max(np.linalg.norm(v), 1e-9)
    return out


def build(fetch, assets, pack_version, licences, offline):
    emb, tok, vocab = load_model(fetch, offline)
    licences.append((
        "potion-base-8M", "Static embedding model for Find a passage (token vectors, 256 numbers each; vocabulary of 29,528 word pieces)",
        "minishlab/potion-base-8M on Hugging Face", f"https://huggingface.co/minishlab/potion-base-8M/tree/{REV}",
        "MIT, © MinishLab (the model itself; the index of passages built with it is derived from the Berean Standard Bible, public domain)",
        "https://huggingface.co/minishlab/potion-base-8M"))
    licences.append((
        "engbsb-headings", "Section headings of the Berean Standard Bible, for Find a passage (names of passages)",
        "eBible.org engbsb (USFM edition)", EBIBLE.format("engbsb_usfm.zip"),
        "Public Domain (the same text as eBible.org engbsb, licence-checked with it)", "http://ebible.org/engbsb/"))
    chapters, heads = load_chapters(os.path.join(assets, f"text-{TEXT}.db"), TEXT)
    # section boundaries come from the Malagasy 1865 headings (the English texts carry none); titles are not used
    with sqlite3.connect(os.path.join(assets, "bible.db")) as db:
        for b, c, v in db.execute("SELECT book, chapter, verse FROM heading WHERE translation='mg1865'"):
            heads.setdefault((b, c), {}).setdefault(v, []).append((1, ""))
    units = build_units(chapters, heads)
    vecs = encode(tok, emb, [u.text for u in units])
    vscale = float(np.abs(vecs).max())
    q = np.clip(np.rint(vecs / vscale * 127), -127, 127).astype(np.int8)
    erow = np.abs(emb).max(1)
    erow[erow == 0] = 1.0
    eq = np.clip(np.rint(emb / erow[:, None] * 127), -127, 127).astype(np.int8)

    path = os.path.join(assets, "finder-en.db")
    if os.path.exists(path):
        os.remove(path)
    db = sqlite3.connect(path)
    db.executescript("""
        PRAGMA page_size = 4096;
        CREATE TABLE meta(key TEXT PRIMARY KEY, value TEXT) WITHOUT ROWID;
        CREATE TABLE unit(id INTEGER PRIMARY KEY, kind INTEGER NOT NULL, book INTEGER NOT NULL, chapter INTEGER NOT NULL,
            v1 INTEGER NOT NULL, v2 INTEGER NOT NULL, vec BLOB NOT NULL);
        CREATE TABLE token(id INTEGER PRIMARY KEY, piece TEXT NOT NULL);
        CREATE TABLE emb(id INTEGER PRIMARY KEY, scale REAL NOT NULL, v BLOB NOT NULL);
        CREATE TABLE section(book INTEGER NOT NULL, chapter INTEGER NOT NULL, v1 INTEGER NOT NULL, v2 INTEGER NOT NULL,
            title TEXT NOT NULL, PRIMARY KEY(book, chapter, v1)) WITHOUT ROWID;
    """)
    db.executemany("INSERT INTO unit VALUES(?,?,?,?,?,?,?)",
                   [(i, KIND[u.kind], u.book, u.ch, u.v1, u.v2, q[i].tobytes()) for i, u in enumerate(units)])
    db.executemany("INSERT INTO token VALUES(?,?)", sorted((i, p) for p, i in vocab.items()))
    sections = load_sections(fetch, offline, chapters)
    db.executemany("INSERT OR IGNORE INTO section VALUES(?,?,?,?,?)", sections)
    db.executemany("INSERT INTO emb VALUES(?,?,?)", [(i, float(erow[i] / 127), eq[i].tobytes()) for i in range(len(eq))])
    import build_e5
    e5meta = build_e5.build(fetch, offline, db, units, assets, os.path.join(os.path.dirname(HERE), ".cache"), licences)
    meta = {"data_version": str(pack_version), "kind": "finder", "lang": "en", "model": "minishlab/potion-base-8M",
            "revision": REV, "dim": str(emb.shape[1]), "vec_scale": repr(vscale / 127), "source_text": TEXT,
            "units": str(len(units)), "sections": str(len(sections)), "unk_id": str(vocab["[UNK]"]), "built": time.strftime("%Y-%m-%d"), **e5meta}
    db.executemany("INSERT INTO meta VALUES(?,?)", sorted(meta.items()))
    db.commit()
    db.execute("VACUUM")
    db.close()
    print(f"  finder-en.db: {len(units)} units, {len(sections)} sections, {os.path.getsize(path) / 1e6:.1f} MB")
    return os.path.getsize(path)
