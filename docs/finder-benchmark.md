# Passage finder: first retrieval benchmark

Setup (`tools/finder/bench.py`): 47,430 units per text (31k verses, 14k four-verse windows, 2.3k pericopes cut at the
Malagasy 1865 section headings), brute-force cosine search, BM25 for the lexical side, reciprocal-rank fusion for the
hybrid, overlapping results merged. fp32 ONNX models on CPU. A hit is a result overlapping an expected passage.

**Caveat: the 147 queries per language are unverified drafts** (`tools/finder_eval/drafts_en_fr.jsonl`), written by the
same author as this benchmark, and 57 of them are near-quotations that favour keyword search. Treat every number as
indicative until a Bible reader has verified the expected passages and the set has grown past 300 queries.

## English queries on the BSB

| Model | Hybrid @1 / @3 / @10 | Dense @3 | Stories @3 | Themes @3 | Download size |
|---|---|---|---|---|---|
| all-MiniLM-L6-v2 | 0.71 / 0.87 / 0.95 | 0.81 | 0.81 | 0.84 | ~23 MB (int8) |
| bge-small-en-v1.5 | 0.72 / 0.90 / 0.93 | 0.87 | 0.81 | 0.94 | 133 MB (fp32) |
| multilingual-e5-small | 0.71 / 0.84 / 0.92 | 0.78 | 0.71 | 0.88 | ~118 MB (int8) |
| BM25 alone | 0.69 / 0.80 / 0.88 | | | | none |

## French queries (multilingual-e5-small only; the other two are English models)

| Text searched | Dense @3 | BM25 @3 | Hybrid @1 / @3 / @10 |
|---|---|---|---|
| Louis Segond 1910 (French) | 0.58 | 0.75 | 0.62 / 0.75 / 0.84 |
| BSB (English) | 0.54 | 0.03 | 0.31 / 0.44 / 0.62 |

## Reading the numbers

* Hybrid beats either method alone in English. Meaning-based search earns its keep on stories and themes, not quotations.
* French is clearly weaker (top 3: 0.75 against 0.90) and the semantic side adds little over keywords with this small model.
* A query in a language other than the text's: use meaning-only search; keyword matching adds noise (hybrid 0.44 against dense 0.54).
* Mixed-up recollections (5 queries) are weak for every model (0.40 @3): too few queries to conclude.
* Not measured yet: int8 accuracy loss, speed on a phone, the not-in-the-Bible queries, a reranker, a small LLM, Malagasy.
