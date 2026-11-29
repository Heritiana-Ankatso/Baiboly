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

# The clarifying question

When the finder has no direct match and its first candidates are of different kinds of text, it asks one question: *what
kind of passage was it?* (a story or event · a teaching or instruction · a poem, prayer or prophecy · not sure / show all).
The answer reorders the results, it never filters them. Logic: `core/.../finder/Clarifier.kt`; the Python mirror and the
evaluation: `tools/finder/clarify_eval.py` (`python3 tools/finder/clarify_eval.py FINDER.db TEXT.db [--sweep]`).

**How it decides.** The kind comes from the book of each candidate (`Genre`): Genesis, Exodus, Numbers, the historical
books, Daniel, Jonah, the Gospels and Acts count as stories; Leviticus, Deuteronomy, Proverbs, Ecclesiastes and the epistles
as teachings; Psalms, Job, Song of Songs, the prophets and Revelation as poems/prophecy. It is a guide taken from the book,
not from the verse (Matthew 5 is a teaching, but Matthew is a "story" book). The question is asked only if (1) no result is
Direct, (2) there are at least 5 results, and (3) among the first 8 results (weight 1/rank) the second choice carries at
least 30% of the weight. Choices carrying under 15% are not offered. A chosen kind moves up 3 places (`BOOST`), the order
inside each group is kept and nothing is removed.

**Set-up.** The 150 English draft queries (147 with an expected passage), BSB text, the real index (`finder-en.db`), the same
search as the app (meaning + words, fused, merged, tiers). "Correct option" = the option of the book of the expected passage
(the app's own classification, so a little flattering). Baseline: hit@1 0.67, hit@3 0.83, hit@10 0.95; a Direct match for
126 of 150 queries.

| | Result |
|---|---|
| (a) Question asked | **7 of 150 queries (5%)**; 24 queries have no Direct match, so it appears on 7 of those |
| (d) Asked although a Direct match exists | **0** (also enforced in `Clarifier.ask` and covered by a unit test) |
| Asked, with an expected passage | 6 (the 7th is one of the three not-in-the-Bible queries) |
| The correct option was among those offered | 5 of 6 |
| (b) Correct option picked (5 queries) | hit@1 1/5 → 2/5, hit@3 2/5 → 4/5 |
| (c) A wrong option picked (7 query/option pairs) | hit@1 1/7 → 0/7, hit@3 2/7 → 2/7 |
| By category | stories 4 of 48 asked, quotations 1 of 57, themes 1 of 32, ambiguous 0 of 5, mixed-up 0 of 5 |

Variants tried on the same queries (correct pick hit@1/hit@3 after · wrong pick hit@1/hit@3 after):

| Boost | Share needed for 2nd choice | Asked | Correct pick | Wrong pick |
|---|---|---|---|---|
| 1 | 0.3 | 7 | 0.40 / 0.60 | 0.00 / 0.29 |
| **3** | **0.3** | **7** | **0.40 / 0.80** | **0.00 / 0.29** |
| whole group first | 0.3 | 7 | 0.40 / 0.80 | 0.00 / 0.14 |
| 3 | 0.2 | 10 | 0.43 / 0.71 | 0.00 / 0.33 |
| 3 | 0.4 | 2 | 0.00 / 1.00 | 0.00 / 0.00 |

**Reading it honestly.**

* The question is rare (5%) and the sample is tiny: the "improvement" is one extra first place and two extra top-3 places among
  five queries. It is anecdotal, not a measurement. It matches the design intent (it targets the queries the finder is
  worst at: for the 21 queries with an expected passage and no Direct match, hit@1 is 6/21 and hit@3 9/21, against 0.67 and
  0.83 overall), but the drafts are unverified and written by the author of the finder.
* A wrong answer cost one first place (one query) and no top-3 place at boost 3. Putting the whole group first costs more
  (a top-3 place lost) for the same gain, hence a boost of 3 places.
* A lower threshold (0.2) asks on 10 queries for about the same gain; a higher one (0.4) almost never asks. 0.3 stays.
* Not measured: whether real readers pick the "correct" option (a reader may call a saying of Jesus a teaching although the
  Gospels count as stories), French and Malagasy queries (the finder's meaning search is English only), real queries.
* Nothing in the question is generated: the wording is fixed per choice (strings in English, French, Malagasy; the Malagasy
  needs a native check).

## Headings, everyday words and small words (data-15)

`tools/finder/finder_ref.py` (the Kotlin engine's mirror), 147 draft English queries on the BSB with potion-base-8M:

| | @1 | @3 | @10 |
|---|---|---|---|
| meaning + words (1.15.0) | 0.67 | 0.83 | 0.95 |
| + everyday words → the Bible's (QueryExpansion, weight 0.6), small words left out, testament limit | 0.67 | 0.86 | 0.95 |
| + BSB section headings (weight 2 in the fusion, a heading must cover 75% of the description) | **0.69** | **0.86** | **0.96** |

A leader marked *Direct* (two of the three rankings agree) was right 91 times out of 115 (79%); *Possible* 10 of 30 (33%).

Descriptions reported by the owner, first result on MG1865 (English words from the BSB):

| Description | 1.15.0 | data-15 |
|---|---|---|
| The good Samaritan | 3 | 1 |
| The prodigal son | not in 10 | 1 |
| That guy whose hair got stuck on a tree (2 Sam 18:9) | 9 | 1 |
| The woman who got thrown down from her balcony, in the Old Testament (2 Kgs 9:30-37) | 8 | 3 |
| the Lord's prayer | not in 10 | 2 (Luke 11:1-4 first, the same prayer) |

Without the coverage rule, one shared word ("woman") let a heading ("The Wise Woman", Prov 14) outrank everything.

## A meaning model that reads paraphrase and French (data-16)

The static model (potion-base-8M, averaged word vectors) cannot bridge a retelling ("hair stuck on a tree") and the text
("his head got caught in the oak"). Compared on the real index (`tools/finder/finder_ref.py`, which mirrors the app),
draft queries and the retellings (`tools/finder_eval/retell_en_fr_mg.jsonl`); hits @1 / @3 / @10:

| Meaning model(s) | English drafts | English retellings | French drafts | French retellings | Malagasy retellings |
|---|---|---|---|---|---|
| potion-base-8M (1.15.1) | 0.69 / 0.86 / 0.96 | 0.55 / 0.70 / 0.85 | 0.67 / 0.76 / 0.86 (words only) | 0.30 / 0.35 / 0.50 | 0.35 / 0.45 / 0.55 |
| potion-retrieval-32M instead | 0.63 / 0.82 / 0.93 | 0.50 / 0.65 / 0.80 | — | — | — |
| potion-multilingual-128M instead | 0.63 / 0.77 / 0.88 | 0.40 / 0.60 / 0.80 | 0.40 / 0.67 / 0.84 | 0.25 / 0.40 / 0.65 | 0.10 / 0.35 / 0.45 |
| multilingual-e5-small instead | 0.71 / 0.86 / 0.94 | 0.50 / 0.85 / 0.95 | 0.64 / 0.81 / 0.86 | 0.40 / 0.55 / 0.70 | 0.10 / 0.35 / 0.45 |
| **e5 (1) + potion-base-8M (0.5)** | 0.76 / 0.87 / 0.96 | 0.65 / 0.85 / 0.95 | 0.63 / 0.81 / 0.86 | 0.40 / 0.60 / 0.70 | not used |
| **+ the dictionaries' descriptions (0.5)** | **0.79 / 0.88 / 0.98** | 0.60 / 0.85 / **1.00** | **0.67 / 0.82 / 0.88** | **0.55 / 0.70 / 0.80** | 0.35 / 0.45 / 0.55 (words) |

* e5 hurts Malagasy descriptions (it lists Malagasy among its languages, but 0.45 -> 0.35 @3): they keep the words of a
  Malagasy Bible alone. Malagasy retellings are the weakest case left: the text's own verbs (*nananika aviavy*) must be used.
* The phone runs e5 in plain Kotlin (`E5Encoder.kt`), int8 weights per output row, vocabulary cut to 36,376 Latin-script
  pieces: the same rankings as the full float model on every test above; the Kotlin vectors equal the Python reference
  (cosine 1.000000 on the index's 12 check descriptions). 0.04-0.22 s per description on a 4-core JVM.
* Descriptions (`tools/finder/descriptions.py`): 31,868 sentences of Easton and lines of Nave that cite verses, matched
  by e5; the 30 closest cite the passages of a fifth ranking. Weights 1 and 2 were worse than 0.5.
* Tiers count four kinds of evidence (meaning = e5's top three, words, headings, descriptions); Direct needs two, and the
  word evidence counts towards Direct only when the passage shares two different words with the description (help/helps
  count once); the results no evidence supports (Related) come after the others. Final: English drafts 0.80 / 0.90 /
  0.98, English retellings 0.65 / 0.85 / 1.00, French drafts 0.67 / 0.82 / 0.88, French retellings 0.60 / 0.75 / 0.80.
  A leader marked Direct was right 92/104 (88%) in English, 71/81 (88%) in French; Possible 25/43 and 28/66; none of the
  six sayings that are not in the Bible (3 English, 3 French) gets a Direct match (with the static model's top three as
  a second meaning vote and one shared word enough, two did: "Cleanliness is next to godliness", "God helps those who
  help themselves").
* Cost: the Find a passage download grows from 17 MB to about 78 MB (96 MB on the phone).
