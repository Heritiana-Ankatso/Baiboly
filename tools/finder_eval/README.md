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
