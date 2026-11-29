"""Passage units for the finder index, built from a reading-text database (text-<id>.db or bible.db).
The authoritative text is only ever READ from the verse table; units hold references, never copies that get edited."""
import sqlite3
from dataclasses import dataclass

@dataclass(frozen=True)
class Unit:
    kind: str      # verse | window | pericope
    book: int
    ch: int
    v1: int
    v2: int
    text: str

    @property
    def key(self): return (self.book, self.ch, self.v1, self.v2)

def load_chapters(db_path, translation):
    db = sqlite3.connect(db_path)
    chapters, heads = {}, {}
    for b, c, v, t in db.execute("SELECT book, chapter, verse, text FROM verse WHERE translation=? ORDER BY book, chapter, verse", (translation,)):
        chapters.setdefault((b, c), []).append((v, t))
    for b, c, v, seq, t in db.execute("SELECT book, chapter, verse, seq, text FROM heading WHERE translation=?", (translation,)):
        heads.setdefault((b, c), {}).setdefault(v, []).append((seq, t))
    return chapters, heads

def build_units(chapters, heads, window=4, stride=2, max_pericope=20):
    out = []
    for (b, c), verses in chapters.items():
        for v, t in verses:
            out.append(Unit("verse", b, c, v, v, t))
        for i in range(0, max(1, len(verses) - window + 1), stride):
            w = verses[i:i + window]
            if len(w) >= 2:
                out.append(Unit("window", b, c, w[0][0], w[-1][0], " ".join(t for _, t in w)))
        # pericopes: sections between headings; long ones are cut so a unit stays within the model's reach
        starts = sorted(set([verses[0][0]] + [v for v in heads.get((b, c), {}) if any(v == x for x, _ in verses)]))
        for si, s in enumerate(starts):
            e = starts[si + 1] if si + 1 < len(starts) else verses[-1][0] + 1
            sec = [(v, t) for v, t in verses if s <= v < e]
            title = " ".join(t for _, t in sorted(heads.get((b, c), {}).get(s, [])))
            for j in range(0, len(sec), max_pericope):
                part = sec[j:j + max_pericope]
                if len(part) >= 2 or len(sec) == 1:
                    out.append(Unit("pericope", b, c, part[0][0], part[-1][0], (title + ". " if title and j == 0 else "") + " ".join(t for _, t in part)))
    return out
