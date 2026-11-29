"""ONNX Runtime sentence embeddings (no torch): tokenizers + mean pooling (or CLS for bge), L2-normalised."""
import numpy as np, onnxruntime as ort
from tokenizers import Tokenizer

MODELS = {
    "minilm":  dict(dir="all-MiniLM-L6-v2", pool="mean", qpre="", dpre=""),
    "bge":     dict(dir="bge-small-en-v1.5", pool="cls", qpre="Represent this sentence for searching relevant passages: ", dpre=""),
    "e5":      dict(dir="multilingual-e5-small", pool="mean", qpre="query: ", dpre="passage: "),
}

class Embedder:
    def __init__(self, root, name, max_len=256, threads=None):
        m = MODELS[name]; self.m = m
        self.tok = Tokenizer.from_file(f"{root}/{m['dir']}/tokenizer.json")
        self.tok.enable_truncation(max_len); self.tok.enable_padding()
        so = ort.SessionOptions()
        if threads: so.intra_op_num_threads = threads
        self.sess = ort.InferenceSession(f"{root}/{m['dir']}/onnx/model.onnx", so, providers=["CPUExecutionProvider"])
        self.inputs = {i.name for i in self.sess.get_inputs()}

    def _run(self, texts):
        enc = self.tok.encode_batch(texts)
        ids = np.array([e.ids for e in enc], dtype=np.int64); mask = np.array([e.attention_mask for e in enc], dtype=np.int64)
        feed = {"input_ids": ids, "attention_mask": mask}
        if "token_type_ids" in self.inputs: feed["token_type_ids"] = np.zeros_like(ids)
        h = self.sess.run(None, feed)[0]
        v = h[:, 0] if self.m["pool"] == "cls" else (h * mask[..., None]).sum(1) / mask.sum(1, keepdims=True)
        return v / np.linalg.norm(v, axis=1, keepdims=True)

    def encode(self, texts, kind, batch=64):
        pre = self.m["qpre"] if kind == "query" else self.m["dpre"]
        order = np.argsort([len(t) for t in texts]); out = np.zeros((len(texts), 0), dtype=np.float32); res = [None] * len(texts)
        for i in range(0, len(texts), batch):
            idx = order[i:i + batch]
            vecs = self._run([pre + texts[j] for j in idx])
            for j, v in zip(idx, vecs): res[j] = v
        return np.stack(res).astype(np.float32)


STATIC = {"potion8": "minishlab/potion-base-8M", "potion32r": "minishlab/potion-retrieval-32M", "potionm": "minishlab/potion-multilingual-128M"}

class StaticEmbedder:
    """Static (model2vec) embeddings: a token lookup table averaged over the text. No neural network at query time."""
    def __init__(self, root, name, max_len=256, threads=None):
        from model2vec import StaticModel
        self.model = StaticModel.from_pretrained(STATIC[name])

    def encode(self, texts, kind, batch=64):
        v = np.asarray(self.model.encode(texts, show_progress_bar=False), dtype=np.float32)
        return v / np.maximum(np.linalg.norm(v, axis=1, keepdims=True), 1e-9)

def make(root, name):
    return StaticEmbedder(root, name) if name in STATIC else Embedder(root, name)
