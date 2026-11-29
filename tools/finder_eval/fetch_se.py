#!/usr/bin/env python3
"""Collects "where is this passage?" questions from Stack Exchange (Christianity, Biblical Hermeneutics)
as CANDIDATES for the passage-finder evaluation set. Content is CC BY-SA 4.0: the question link and
author are kept. Expected passages are only *suggested* from the accepted answer's text; every row
stays status="candidate" until a Bible reader verifies it (see README.md in this folder).

    python3 tools/finder_eval/fetch_se.py out.jsonl
"""
import gzip, html, json, re, sys, time, urllib.parse, urllib.request

SITES = ["christianity", "hermeneutics"]
QUERIES = [
    "where in the Bible", "which verse", "which passage", "what chapter", "bible story about",
    "verse that says", "scripture about", "where does the Bible say", "where does Paul say",
    "where does Jesus say", "I remember a verse", "can't remember where", "story of a man who",
]
BOOKS = ("Genesis Exodus Leviticus Numbers Deuteronomy Joshua Judges Ruth Samuel Kings Chronicles Ezra Nehemiah Esther Job "
         "Psalms? Proverbs Ecclesiastes Song Isaiah Jeremiah Lamentations Ezekiel Daniel Hosea Joel Amos Obadiah Jonah Micah "
         "Nahum Habakkuk Zephaniah Haggai Zechariah Malachi Matthew Mark Luke John Acts Romans Corinthians Galatians "
         "Ephesians Philippians Colossians Thessalonians Timothy Titus Philemon Hebrews James Peter Jude Revelation").split()
REF = re.compile(r"\b(?:[123]\s)?(?:%s)\.?\s\d{1,3}(?::|\.)\d{1,3}(?:[-–]\d{1,3})?" % "|".join(BOOKS))

def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "baiboly-eval-research/0.1", "Accept-Encoding": "gzip"})
    with urllib.request.urlopen(req, timeout=30) as r:
        data = r.read()
        return json.loads(gzip.decompress(data) if r.headers.get("Content-Encoding") == "gzip" else data)

def clean(s):
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", s))).strip()

def main(out):
    seen, rows = set(), []
    for site in SITES:
        for q in QUERIES:
            for page in (1, 2):
                params = dict(order="desc", sort="votes", q=q, accepted="True", site=site, page=page, pagesize=100, filter="withbody")
                try:
                    d = get("https://api.stackexchange.com/2.3/search/advanced?" + urllib.parse.urlencode(params))
                except Exception as e:
                    print("skip", site, q, page, e, file=sys.stderr); continue
                for it in d.get("items", []):
                    key = (site, it["question_id"])
                    if key in seen: continue
                    seen.add(key)
                    rows.append(dict(site=site, qid=it["question_id"], title=html.unescape(it["title"]), body=clean(it["body"]),
                                     link=it["link"], author=it.get("owner", {}).get("display_name", ""),
                                     accepted=it.get("accepted_answer_id"), score=it["score"], tags=it.get("tags", [])))
                time.sleep(0.4)
                if not d.get("has_more"): break
    # accepted answers, in batches of 100
    by_site = {}
    for r in rows: by_site.setdefault(r["site"], []).append(r)
    for site, rs in by_site.items():
        for i in range(0, len(rs), 100):
            batch = rs[i:i + 100]
            ids = ";".join(str(r["accepted"]) for r in batch)
            d = get(f"https://api.stackexchange.com/2.3/answers/{ids}?site={site}&filter=withbody&pagesize=100")
            ans = {a["answer_id"]: clean(a["body"]) for a in d.get("items", [])}
            for r in batch:
                text = ans.get(r["accepted"], "")
                r["suggested"] = sorted(set(m.group(0) for m in REF.finditer(text)))[:6]
                r["answer_excerpt"] = text[:500]
            time.sleep(0.4)
    keep = [r for r in rows if r.get("suggested")]
    with open(out, "w", encoding="utf-8") as f:
        for r in keep:
            r["status"] = "candidate"; r["licence"] = "CC BY-SA 4.0, Stack Exchange contributors"
            f.write(json.dumps(r, ensure_ascii=False) + "\n")
    print(f"{len(rows)} questions, {len(keep)} with a suggested reference -> {out}")

if __name__ == "__main__":
    main(sys.argv[1])
