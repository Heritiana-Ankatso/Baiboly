package mg.baiboly.core.ref

import mg.baiboly.core.bible.Canon

/**
 * A contiguous range of verses. [verseStart] == 0 means the whole chapter (the user typed a chapter
 * number alone). Normally it lies in one chapter; with [endChapter] > [chapter] it runs on into later
 * chapters of the same book ("Isa 8: 23-9: 6"): [verseStart] is then a verse of [chapter] and
 * [verseEnd] a verse of [endChapter].
 */
data class Passage(
    val book: Int,
    val chapter: Int,
    val verseStart: Int = 0,
    val verseEnd: Int = verseStart,
    val endChapter: Int = chapter,
) {
    init {
        require(book in 1..Canon.BOOK_COUNT) { "book $book" }
        require(endChapter >= chapter) { "chapters $chapter-$endChapter" }
        if (endChapter == chapter) require(verseStart >= 0 && verseEnd >= verseStart) { "range $verseStart-$verseEnd" }
        else require(verseStart >= 1 && verseEnd >= 1) { "range $chapter: $verseStart-$endChapter: $verseEnd" }
    }

    val isWholeChapter: Boolean get() = verseStart == 0

    /** True when the passage runs across a chapter boundary. */
    val isMultiChapter: Boolean get() = endChapter > chapter

    /** The chapters the passage touches, first to last. */
    val chapters: IntRange get() = chapter..endChapter

    /** Whether verse [verse] of the first chapter belongs to the passage. */
    fun contains(verse: Int): Boolean = covers(chapter, verse)

    /** Whether verse [verse] of chapter [ch] (of the passage's book) belongs to the passage. */
    fun covers(ch: Int, verse: Int): Boolean = when {
        ch < chapter || ch > endChapter -> false
        isWholeChapter -> true
        ch > chapter && ch < endChapter -> true
        ch == chapter && ch == endChapter -> verse in verseStart..verseEnd
        ch == chapter -> verse >= verseStart
        else -> verse <= verseEnd
    }

    /** Whether the two passages share a verse (a whole chapter shares with anything in it). */
    fun overlaps(o: Passage): Boolean {
        if (o.book != book) return false
        val myEnd = if (isWholeChapter) Int.MAX_VALUE else verseEnd
        val otherEnd = if (o.isWholeChapter) Int.MAX_VALUE else o.verseEnd
        fun before(c1: Int, v1: Int, c2: Int, v2: Int) = c1 < c2 || (c1 == c2 && v1 <= v2)
        return before(chapter, verseStart, o.endChapter, otherEnd) && before(o.chapter, o.verseStart, endChapter, myEnd)
    }

    /** The first and last verse the passage takes in chapter [ch] ([lastVerse] = the chapter's length), or null outside it. */
    fun versesIn(ch: Int, lastVerse: Int): IntRange? = when {
        ch < chapter || ch > endChapter -> null
        isWholeChapter -> 1..lastVerse
        else -> (if (ch == chapter) verseStart else 1)..(if (ch == endChapter) verseEnd else lastVerse)
    }

    /** First verse to scroll to. */
    val firstVerse: Int get() = if (isWholeChapter) 1 else verseStart

    /** "Jao 3: 16", "Efe 2: 8-9", "Sal 23" (chip label, the user's own style). */
    fun shortLabel(): String = Canon.book(book).shortLabel + " " + numbers()

    /** In the interface language: "Jao 3: 16" (mg), "Jn 3:16" (fr), "John 3:16" (en). */
    fun shortLabel(lang: String): String =
        if (lang == "mg" || lang.isEmpty()) shortLabel() else Canon.book(book).abbr(lang) + " " + numbers().replace(": ", ":")

    /** "Jaona 3: 16" */
    fun longLabel(lang: String = "mg"): String = Canon.book(book).name(lang) + " " + numbers()

    fun numbers(): String = when {
        isWholeChapter -> "$chapter"
        isMultiChapter -> "$chapter: $verseStart-$endChapter: $verseEnd"
        verseStart == verseEnd -> "$chapter: $verseStart"
        else -> "$chapter: $verseStart-$verseEnd"
    }

    companion object {
        /** Formats several passages the way the user writes them: "Efesiana 2: 4, 8-9; 3: 1". */
        fun describe(passages: List<Passage>, lang: String = "mg"): String {
            val sb = StringBuilder()
            var lastBook = -1
            var lastChapter = -1
            for (p in passages) {
                when {
                    p.book != lastBook -> {
                        if (sb.isNotEmpty()) sb.append("; ")
                        sb.append(Canon.book(p.book).name(lang)).append(' ').append(p.numbers())
                    }
                    p.chapter != lastChapter || p.isWholeChapter -> sb.append("; ").append(p.numbers())
                    else -> sb.append(", ").append(if (p.verseStart == p.verseEnd) "${p.verseStart}" else "${p.verseStart}-${p.verseEnd}")
                }
                lastBook = p.book
                lastChapter = p.endChapter
            }
            return sb.toString()
        }
    }
}
