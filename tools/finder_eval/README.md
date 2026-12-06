# Passage-finder evaluation set (in progress)

`fetch_se.py` collects candidate queries from Stack Exchange (Christianity, Biblical Hermeneutics; CC BY-SA 4.0,
link and author kept). It only *suggests* expected passages from accepted answers. A row is a test only after a
Bible reader sets `status` to `verified` and confirms or corrects the expected passage(s).

First run: 1,983 questions, 1,289 with a reference in the accepted answer, but only a small share are "find the
passage I half-remember" questions; most are doctrinal or interpretive and must be dropped by hand.

## Title pass (done)

Of the 1,289 questions, `candidates_en.jsonl` keeps the 12 that really ask to *find a passage* (the rest are doctrinal,
historical or textual-critical). Suggested references come from accepted answers and are NOT verified. A larger set
needs written queries (marked as drafts) in addition.

## Drafts (English + French)

`make_drafts.py` writes `drafts_en_fr.jsonl`: 150 hand-written queries, each as an English/French pair (300 rows, so a
French query is also tested against the same expected passages): 48 stories, 57 quotations (incomplete or paraphrased),
32 themes, 5 ambiguous, 5 mixed-up, 3 "not in the Bible" (nothing should come back as a direct match).
They are drafts written from memory by Claude, status `draft-unverified`: a Bible reader must confirm each expected
passage, and the French wording should be read by a French speaker. `check_refs.py` only checks that references exist
(KJV versification), not that they are the right answer. Still missing for the 300-500 target: Malagasy (out of scope for
now) and a larger share of ambiguous and mixed-up queries.

## Forum set (`forum_en.jsonl`)

16 English queries from Stack Exchange (CC BY-SA 4.0; source link, author and licence in each row), `expected` taken from the accepted
answer, `status: candidate`. Collected from the cloud container, which can reach Stack Exchange but not Reddit (HTTP 403): Reddit and other
forums remain to be collected from a browser on the maintainer's machine. Measure with
`python3 tools/finder/eval_forum.py FINDER.db TEXT.db TOKENIZER.json` (see `docs/finder-benchmark.md`).

## Retellings (English + French + Malagasy)

`retell_en_fr_mg.jsonl`: 20 well-known stories told in everyday words, avoiding the Bible's own wording ("A kid kills a
giant with a rock", "The guy who got eaten by a big fish"), each in English, French and Malagasy, including the owner's
reported descriptions. They test paraphrase, which the drafts (many near-quotations) barely do. Drafts by Claude,
`draft-unverified`; the Malagasy needs a native speaker. Too few to measure finely (one query = 5 points).
