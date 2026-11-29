"""multilingual-e5-small for Find a passage, without torch or ONNX: the reference of what the app computes.

* `load_safetensors(path)`: the original weights (float32) by name.
* `quantize(weights, keep)`: the app's form: every matrix as int8 with one scale per output row (weight-only: the
  activations stay float), the word embeddings cut to the pieces in `keep` (Latin-script pieces the texts or common words
  use; any Latin word can still be spelled from single characters).
* `Encoder(q)`: the forward pass of BertModel (12 layers, 384 wide, 12 heads, exact GELU, LayerNorm eps 1e-12), mean pooling,
  normalised: the Kotlin E5Encoder mirrors it line by line.
* `Unigram`: the tokenizer (NFKC, whitespace split, "▁" prefix, Viterbi over the pieces' scores, unknown characters
  fused into one <unk>), checked against the Hugging Face tokenizer on ~4,900 texts (identical once spaces are collapsed).
"""
import json, math, struct, unicodedata
import numpy as np

LAYERS, HEADS, DIM, FF = 12, 12, 384, 1536


def load_safetensors(path):
    with open(path, "rb") as f:
        n = struct.unpack("<Q", f.read(8))[0]
        header = json.loads(f.read(n))
        base = 8 + n
        out = {}
        for name, h in header.items():
            if name == "__metadata__" or name.endswith("position_ids"):
                continue
            assert h["dtype"] == "F32", (name, h["dtype"])
            lo, hi = h["data_offsets"]
            f.seek(base + lo)
            out[name.removeprefix("bert.")] = np.frombuffer(f.read(hi - lo), dtype="<f4").reshape(h["shape"])
    return out


def _q(m):
    """int8 per output row: m is [out, in] (the PyTorch layout); returns (int8 [out, in], float32 scale [out])."""
    s = np.abs(m).max(1) / 127.0
    s[s == 0] = 1.0
    return np.clip(np.rint(m / s[:, None]), -127, 127).astype(np.int8), s.astype(np.float32)


def quantize(w, keep):
    """The app's weights: a dict of arrays, matrices as (int8, scale) pairs, vectors float32."""
    q = {"word": _q(w["embeddings.word_embeddings.weight"][keep]),
         "pos": w["embeddings.position_embeddings.weight"].astype(np.float32),
         "type": w["embeddings.token_type_embeddings.weight"][0].astype(np.float32),
         "ln_e": (w["embeddings.LayerNorm.weight"], w["embeddings.LayerNorm.bias"])}
    for i in range(LAYERS):
        p = f"encoder.layer.{i}."
        for k, n in (("q", "attention.self.query"), ("k", "attention.self.key"), ("v", "attention.self.value"),
                     ("o", "attention.output.dense"), ("f1", "intermediate.dense"), ("f2", "output.dense")):
            q[f"{i}.{k}"] = (*_q(w[p + n + ".weight"]), w[p + n + ".bias"].astype(np.float32))
        q[f"{i}.ln1"] = (w[p + "attention.output.LayerNorm.weight"], w[p + "attention.output.LayerNorm.bias"])
        q[f"{i}.ln2"] = (w[p + "output.LayerNorm.weight"], w[p + "output.LayerNorm.bias"])
    return q


def _ln(x, g, b, eps=1e-12):
    m = x.mean(-1, keepdims=True)
    v = ((x - m) ** 2).mean(-1, keepdims=True)
    return (x - m) / np.sqrt(v + eps) * g + b


_erf = np.vectorize(math.erf)


class Encoder:
    def __init__(self, q):
        self.q = q

    def _lin(self, x, k):
        w, s, b = self.q[k]
        return (x @ w.T.astype(np.float32)) * s + b

    def hidden(self, ids):
        q = self.q
        w, s = q["word"]
        x = w[ids].astype(np.float32) * s[ids][:, None] + q["pos"][: len(ids)] + q["type"]
        x = _ln(x, *q["ln_e"])
        n, hd = len(ids), DIM // HEADS
        for i in range(LAYERS):
            qh = self._lin(x, f"{i}.q").reshape(n, HEADS, hd).transpose(1, 0, 2)
            kh = self._lin(x, f"{i}.k").reshape(n, HEADS, hd).transpose(1, 0, 2)
            vh = self._lin(x, f"{i}.v").reshape(n, HEADS, hd).transpose(1, 0, 2)
            a = qh @ kh.transpose(0, 2, 1) / math.sqrt(hd)
            a = np.exp(a - a.max(-1, keepdims=True))
            a /= a.sum(-1, keepdims=True)
            ctx = (a @ vh).transpose(1, 0, 2).reshape(n, DIM)
            x = _ln(x + self._lin(ctx, f"{i}.o"), *q[f"{i}.ln1"])
            h = self._lin(x, f"{i}.f1")
            h = 0.5 * h * (1.0 + _erf(h / math.sqrt(2.0)))
            x = _ln(x + self._lin(h, f"{i}.f2"), *q[f"{i}.ln2"])
        return x

    def encode(self, ids):
        v = self.hidden(ids).mean(0)
        return (v / np.linalg.norm(v)).astype(np.float32)


class Unigram:
    """pieces: list of (piece, score) in the app's id order; ids 0-3 are <s> <pad> </s> <unk>."""
    def __init__(self, pieces):
        self.ids = {p: i for i, (p, s) in enumerate(pieces)}
        self.score = [s for p, s in pieces]
        self.maxlen = max(len(p) for p, s in pieces)
        self.unk = self.ids["<unk>"]
        special = {"<s>", "<pad>", "</s>", "<unk>", "<mask>"}
        self.special = {self.ids[p] for p in special if p in self.ids}
        self.unk_score = min(s for p, s in pieces if p not in special) - 10.0

    @staticmethod
    def clean(text):
        """What the app does to a description first: zero-width characters out, spaces collapsed, trimmed."""
        return " ".join(unicodedata.normalize("NFKC", "".join(c for c in text if c not in "​‌‍﻿")).split())

    def word(self, w):
        n = len(w)
        best = [-math.inf] * (n + 1)
        back = [None] * (n + 1)
        best[0] = 0.0
        for i in range(n):
            if best[i] == -math.inf:
                continue
            single = False
            for j in range(i + 1, min(n, i + self.maxlen) + 1):
                pid = self.ids.get(w[i:j])
                if pid is not None and pid not in self.special:
                    sc = best[i] + self.score[pid]
                    if sc > best[j]:
                        best[j], back[j] = sc, (i, pid)
                    if j == i + 1:
                        single = True
            if not single:
                sc = best[i] + self.unk_score
                if sc > best[i + 1]:
                    best[i + 1], back[i + 1] = sc, (i, self.unk)
        out, j = [], n
        while j > 0:
            i, pid = back[j]
            out.append(pid)
            j = i
        out.reverse()
        fused = []
        for p in out:
            if not (p == self.unk and fused and fused[-1] == self.unk):
                fused.append(p)
        return fused

    def encode(self, text, max_len=128):
        ids = [self.ids["<s>"]]
        for w in self.clean(text).split(" "):
            if w:
                ids += self.word("▁" + w)
        return ids[: max_len - 1] + [self.ids["</s>"]]


def from_db(db):
    """(Unigram, Encoder, unit vectors) from the e5_* tables of finder-en.db, read as the app reads them; None without them."""
    if not db.execute("SELECT count(*) FROM sqlite_master WHERE name = 'e5_piece'").fetchone()[0]:
        return None
    meta = dict(db.execute("SELECT key, value FROM meta"))
    rows = db.execute("SELECT piece, score, scale, vec FROM e5_piece ORDER BY id").fetchall()
    tok = Unigram([(p, s) for p, s, _, _ in rows])
    word = (np.stack([np.frombuffer(v, dtype=np.int8) for *_, v in rows]), np.array([s for _, _, s, _ in rows], dtype=np.float32))
    f = lambda b: None if b is None else np.frombuffer(b, dtype="<f4")  # noqa: E731
    w = {n: (r, c, None if m is None else np.frombuffer(m, dtype=np.int8).reshape(r, c), f(s), f(b))
         for n, r, c, m, s, b in db.execute("SELECT name, rows, cols, w, scale, bias FROM e5_weight")}
    q = {"word": word, "pos": w["pos"][4].reshape(-1, DIM), "type": w["type"][4], "ln_e": (w["ln_e"][3], w["ln_e"][4])}
    for i in range(LAYERS):
        for k in ("q", "k", "v", "o", "f1", "f2"):
            q[f"{i}.{k}"] = (w[f"{i}.{k}"][2], w[f"{i}.{k}"][3], w[f"{i}.{k}"][4])
        for k in ("ln1", "ln2"):
            q[f"{i}.{k}"] = (w[f"{i}.{k}"][3], w[f"{i}.{k}"][4])
    units = np.stack([np.frombuffer(v, dtype=np.int8) for (v,) in db.execute("SELECT vec FROM e5_unit ORDER BY id")]).astype(np.float32)
    return tok, Encoder(q), units * float(meta["e5_vec_scale"])
