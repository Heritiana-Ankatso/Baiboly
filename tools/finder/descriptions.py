"""Human descriptions of passages from the app's public-domain dictionaries, for Find a passage: every sentence of
Easton's Bible Dictionary and every line of Nave's Topical Bible that cites verses, as "ENTRY: what it says", with the
passages it cites (KJV numbering, as the index). "GOLIATH: a famous giant of Gath ... slain by David with a stone from
a sling (1 Sam 17:4)" is how a description that never names David or Goliath can still find 1 Samuel 17."""
import re, sqlite3, sys, os
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

REF = re.compile(r"⟦([^|⟧]+)\|[^⟧]*⟧")


def _parse(osis, ids):
    """'1Sam.17.4' or '2Sam.13.23-2Sam.13.38' -> (book, chapter, v1, v2) in one chapter, or None."""
    parts = osis.split("-")
    a = parts[0].split(".")
    if len(a) != 3 or a[0] not in ids or ids[a[0]] > 66:
        return None
    b, c, v = ids[a[0]], int(a[1]), int(a[2])
    if len(parts) == 1:
        return b, c, v, v
    z = parts[1].split(".")
    if len(z) == 3 and z[0] == a[0] and int(z[1]) == c:
        return b, c, v, max(v, int(z[2]))
    return b, c, v, v + 5  # a range over chapters: its opening verses


def _text(s):
    s = REF.sub("", s)
    s = re.sub(r"\(\s*[,;:\s]*\)", "", s)
    s = re.sub(r"\s+", " ", s).strip(" ;,")
    return s


def load(library_db, osis_ids):
    out = []
    with sqlite3.connect(library_db) as db:
        rows = db.execute("SELECT source, key, body FROM dict_entry WHERE source IN ('easton', 'nave') ORDER BY source, key").fetchall()
    for source, key, body in rows:
        name = key.title()
        if source == "easton":
            for para in body.split("\n"):
                for sent in re.split(r"(?<=[.!?])\s+(?=[A-Z(“])", para):
                    refs = [r for r in (_parse(m.group(1), osis_ids) for m in REF.finditer(sent)) if r]
                    t = _text(sent)
                    if refs and len(t.split()) >= 3:
                        out.append((f"{name}: {t}", refs))
        else:
            head = ""
            for line in body.split("\n"):
                line = line.strip()
                if not line:
                    continue
                if line.startswith("→"):
                    line = line.lstrip("→ ").strip()
                    head = _text(line)
                    t = head
                else:
                    t = (head + " " + _text(line)).strip()
                if line.startswith("See ") or "⟦@" in line:
                    continue
                refs = [r for r in (_parse(m.group(1), osis_ids) for m in REF.finditer(line)) if r]
                if refs and t:
                    out.append((f"{name}: {t}", refs[:12]))
    return out


if __name__ == "__main__":
    from build_data import OSIS_IDS
    d = load(sys.argv[1], OSIS_IDS)
    print(len(d))
    for x in d:
        if x[0].startswith(("Goliath", "Absalom")): print(x[0][:150], x[1][:3])
