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

## Forum questions (real people, 16 queries): first measurement

Set: `tools/finder_eval/forum_en.jsonl`, questions from Christianity.SE and Biblical Hermeneutics.SE where someone asks to *locate*
a passage (CC BY-SA 4.0; link and author kept in each row). Measured with `tools/finder/eval_forum.py` (reference implementation,
tiers computed as in `FinderEngine.kt`; on the 147 English drafts it reproduces the numbers above: top 3 = 0.83).

**Read this first.**
* **n = 16.** One query is 6 points. These numbers show a direction, not a rate.
* **Expected passages are NOT verified.** They are what the accepted answer cites (`status: candidate`); a Bible reader must confirm
  them. Several are open-ended (a topic has many valid passages), so a "miss" can be a different, acceptable passage.
* Only Stack Exchange could be collected: Reddit refuses this cloud container (HTTP 403) and a third-party Reddit mirror was
  not used. **Reddit, r/Bible and other forums are still to be collected from a browser on your own machine.**
  Of 1,718 Stack Exchange questions retrieved by "where in the Bible / which verse / ..." searches, only 16 are real
  "find the passage I half-remember" questions (the rest ask about doctrine, origin of an idea, or interpretation).
  Question title is the query (the asker's own words); a second run adds the first 300 characters of the question body.

| Set | n | hit@1 | @3 | @5 | @10 | MRR |
|---|---|---|---|---|---|---|
| Drafts, English (written by Claude) | 147 | 0.67 | 0.83 | 0.90 | 0.95 | 0.765 |
| Forum, title only | 16 | 0.06 | 0.12 | 0.12 | 0.12 | 0.094 |
| Forum, title + 300 characters of detail | 16 | 0.00 | 0.00 | 0.12 | 0.19 | 0.039 |

Tiers (results in the top 10, forum, title only):

| Tier | Results returned | Is the expected passage | Precision |
|---|---|---|---|
| Direct | 5 | 1 | 0.20 (drafts: 111 of 177, 0.63) |
| Possible | 63 | 0 | 0.00 |
| Related | 92 | 1 | 0.01 |

* Top result tier: Direct 4 queries (1 correct), Possible 4 (0 correct), Related 8 (0 correct).
* Expected passage found only as *Related*: 1 query (fo-en-005, "Verse about two sons", rank 2). Found as Direct: 1 (fo-en-007).
* **Wrong Direct results (the dangerous misses): 4 of 16 queries** (fo-en-001, -007 at rank 2, -013, -015). On the drafts 55 of 147
  queries had one, so Direct is not rarer on forum questions, it is just almost never right there (1 of 5).
* Adding the question body made things worse (long, chatty text dilutes a mean-of-word-vectors query); do not read much into it at n = 16.

The forum set is much harder than the drafts, as expected: the drafts are partly near-quotations (57 of 150) and were
written knowing the passage. Real askers describe an idea, a theological label or a half-memory, often with several valid answers.

### Ten worst failures (expected passage not in the top 10)

| Id | Query | Expected (unverified) | Top result (tier) | Guess why |
|---|---|---|---|---|
| fo-en-001 | passage where Peter hopes that all will be saved | 2 Peter 3:9 | Romans 8:24 (Direct) | paraphrase: the verse says "not wanting any to perish", no shared words; wrong Direct from "hope"/"saved" |
| fo-en-004 | nature will speak the word if men don't | Luke 19:40; Romans 1:20 | 1 Corinthians 14:1-20 (Possible) | paraphrase: "stones cry out" shares no vocabulary with "nature" / "speak" |
| fo-en-015 | Who never died in the Bible? | Genesis 5:21-24; 2 Kings 2:11 | Romans 6:7-10 (Direct) | question about *absence* of an event, answer is two stories; wrong Direct on the word "died" |
| fo-en-013 | Where in OT does someone ask another to be his father? | Judges 17:10; 18:19 | John 14 (Direct) | the query says OT but the index is not testament-aware; "father" matches the Gospels |
| fo-en-012 | Where in the Bible does Jesus refute that He is just a prophet | John 8:53-58 | Luke 4:1-20 (Related) | theological framing, no narrative words; answer is one of many valid passages |
| fo-en-009 | which scriptures tell us Jesus laughed or was happy | Matthew 11:16; 9:15 | Luke 6:1-20 (Related) | multi-passage answer; expected refs are weak (the answer lists jokes, not the word "laughed") |
| fo-en-010 | where does it say God is creating a new earth | 2 Peter 3:10-13; Isaiah 65:17 ... | Isaiah 45:1-20 (Related) | multi-passage answer; "create" matches Isaiah 40-45 creation passages (Revelation 21 is also a good answer, absent from expected) |
| fo-en-016 | scripture regarding having something stolen | Luke 6:29-30 | Leviticus 6:1-4 (Related) | vocabulary gap: Luke says "takes away your goods", not "stolen"; the top result is a different, relevant passage (restitution for theft) |
| fo-en-003 | angels disguised as humans | Judges 13:16 | Revelation 17:1-18 (Related) | vocabulary gap: the passage never says "disguised" |
| fo-en-002 | Where does the Bible say to read itself? | Joshua 1:8 | Job 8:1-20 (Related) | self-reference question: "Bible", "read" are generic; the answer says "this book of the law" |

(Also missed: fo-en-006 boasting of Christ's death, fo-en-008 Israelites worshipping gods on the way to the Promised Land,
fo-en-011 extent of the Promised Land, fo-en-014 Holy Spirit speaking: all multi-passage answers.) The "guess why" column is my
reading of the result, not a tested diagnosis.

Not done: tuning on this set (deliberately), French forums (no source found that could be reached from here), a reader's verification.

