"""
Corrections to the Malagasy 1865 text (CrossWire Mg1865), applied by
tools/build_data.py after the source is read.

Every digital copy of the 1865 text (CrossWire Mg1865, DavidHaslam's GitHub
USFM, bible.com MG1865) comes from the same transcription, so they share its
mistakes. Two kinds are corrected here:

1. Accent on "masina". The transcription writes "masìna" (stress mark on the
   i) everywhere. In Malagasy "masina" (holy) takes no accent: "Soratra
   Masina", "Fanahy Masina", "fitoerana masina", "Masina Ianao" (You are
   Holy), "manamasina" (to sanctify). "Masìna ianao" / "masìna ianareo", the
   polite way of asking something ("please"), is a different word and keeps
   the accent. See fix_masina().

2. Verses cut off in the middle of a sentence (John 1:15 stops at "Izay
   avy"). Restored from tools/mg1865_corrections.tsv; each line names its
   evidence. find_cut_verses() finds such verses by comparing their length
   with the KJV, so the build stops when a new one appears.
"""
import csv
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))
CORRECTIONS_TSV = os.path.join(HERE, "mg1865_corrections.tsv")
SUSPECTED_CUTS_TSV = os.path.join(HERE, "mg1865_suspected_cuts.tsv")

# Words before "masìna ianao/ianareo" that make it "holy", not "please":
# "ho masìna ianareo" (be holy), "ny fitoerana masìna ianareo" (your holy place),
# "ny olona masìna ianareo" (the saints, you...), "ny Fanahy Masìna ianao".
HOLY_BEFORE = {"ho", "fitoerana", "fitoerako", "olona", "fanahy"}

_WORD = re.compile(r"(\w*)([Mm])asìna(\w*)")
_POLITE_AFTER = re.compile(r",?\s+(?:h?ianao|h?ianareo)\b")  # lower case only: "Masina Ianao" is "You are Holy"


def _is_polite(text, m):
    """True when this "masìna" is the polite "masìna ianao/ianareo" (please)."""
    if m.group(1) or m.group(3):  # part of a longer word (manamasìna)
        return False
    if not _POLITE_AFTER.match(text, m.end()):
        return False
    before = re.findall(r"[\w’']+", text[:m.start()])
    prev = before[-1].lower() if before else ""
    # "Ho" after an opening quote, "ho" inside a sentence: be holy
    return prev not in HOLY_BEFORE


def fix_masina(text):
    """Returns (text, number of words changed). Removes the accent from
    "masìna" (holy) and its derived words; keeps it in the polite
    "masìna ianao" / "masìna ianareo"."""
    out, last, changed = [], 0, 0
    for m in _WORD.finditer(text):
        if _is_polite(text, m):
            continue
        out.append(text[last:m.start()])
        out.append(m.group(1) + m.group(2) + "asina" + m.group(3))
        last = m.end()
        changed += 1
    out.append(text[last:])
    return "".join(out), changed


def polite_uses(text):
    """The "masìna" words kept with their accent (for the report and the check)."""
    return [m.start() for m in _WORD.finditer(text) if _is_polite(text, m)]


def read_tsv(path):
    with open(path, encoding="utf-8") as f:
        rows = [r for r in csv.DictReader((line for line in f if not line.startswith("#")), delimiter="\t")]
    for r in rows:
        for k in ("book", "chapter", "verse"):
            r[k] = int(r[k])
    return rows


def apply_corrections(verses, path=CORRECTIONS_TSV):
    """Applies tools/mg1865_corrections.tsv to {(book, chapter, verse): text}.
    Each `find` must occur exactly once in its verse, so a change in the source
    stops the build instead of being silently skipped. Returns the rows applied."""
    rows = read_tsv(path)
    for r in rows:
        key = (r["book"], r["chapter"], r["verse"])
        t = verses.get(key)
        if t is None:
            raise SystemExit(f"MG1865 CORRECTION: no verse {key}")
        n = t.count(r["find"])
        if n != 1:
            raise SystemExit(f"MG1865 CORRECTION: {key} {r['find']!r} found {n} times (source changed?)")
        verses[key] = t.replace(r["find"], r["replace"])
    return rows


_CLOSED = re.compile(r"[.!?»”)\]]\s*$")
_NEW_SENTENCE = re.compile(r"[A-ZÀ-Ý]")


def find_cut_verses(mg, kjv, ratio=0.5):
    """Verses that look cut off mid-sentence: much shorter than the KJV verse
    (in chapters numbered alike), with no closing punctuation, while the next
    verse starts a new sentence. John 1:15, Judges 11:27 and Hosea 10:5 in the
    source all match; no complete verse did when this was written."""
    counts_mg, counts_kjv = {}, {}
    for (b, c, _v) in mg:
        counts_mg[(b, c)] = counts_mg.get((b, c), 0) + 1
    for (b, c, _v) in kjv:
        counts_kjv[(b, c)] = counts_kjv.get((b, c), 0) + 1
    found = []
    for (b, c, v), t in sorted(mg.items()):
        if counts_mg[(b, c)] != counts_kjv.get((b, c)):
            continue
        e = kjv.get((b, c, v), "")
        nxt = mg.get((b, c, v + 1), "")
        t = t.strip()
        if len(e) < 40 or len(t) < 3 or not nxt:
            continue
        if len(t) / len(e) < ratio and not _CLOSED.search(t) and not t.endswith(":") \
                and _NEW_SENTENCE.match(nxt):
            found.append((b, c, v))
    return found
