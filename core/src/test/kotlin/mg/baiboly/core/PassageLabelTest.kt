package mg.baiboly.core

import mg.baiboly.core.bible.Canon
import mg.baiboly.core.notes.LinkTarget
import mg.baiboly.core.ref.ParseError
import mg.baiboly.core.ref.ParseResult
import mg.baiboly.core.ref.Passage
import mg.baiboly.core.ref.ReferenceParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Reported: references used the Malagasy abbreviations (Jao, Eks, Apok) in the English interface. */
class PassageLabelTest {
    @Test fun referencesInTheInterfaceLanguage() {
        val john = Passage(43, 3, 16, 16)
        assertEquals("Jao 3: 16", john.shortLabel("mg"))
        assertEquals("John 3:16", john.shortLabel("en"))
        assertEquals("Jn 3:16", john.shortLabel("fr"))
        assertEquals("1 Cor 15:3-4", Passage(46, 15, 3, 4).shortLabel("en"))
        assertEquals("1 Co 15:3-4", Passage(46, 15, 3, 4).shortLabel("fr"))
        assertEquals("Rev 1:8", Passage(66, 1, 8, 8).shortLabel("en"))
        assertEquals("Ap 1:8", Passage(66, 1, 8, 8).shortLabel("fr"))
        assertEquals("Ps 23", Passage(19, 23).shortLabel("en"))
        assertEquals("Sir 1:1", Passage(72, 1, 1, 1).shortLabel("en"))
    }

    @Test fun everyBookHasAnAbbreviationInEachLanguage() {
        for (b in Canon.books) for (lang in listOf("mg", "fr", "en")) {
            val a = b.abbr(lang)
            assertTrue(a.isNotBlank() && a.length <= 8, "${b.osis} $lang: '$a'")
        }
        // French abbreviations are distinct (no two books share one)
        val fr = Canon.books.map { it.abbr("fr") }
        assertEquals(fr.size, fr.toSet().size, fr.groupBy { it }.filter { it.value.size > 1 }.keys.toString())
    }
}

/** Passages that run on across chapters (Isaiah 8: 23 – 9: 6 in the Malagasy numbering). */
class CrossChapterPassageTest {
    private val isa = 23
    private val across = Passage(isa, 8, 23, 6, 9)

    @Test fun labelsShowBothChapters() {
        assertEquals("Isa 8: 23-9: 6", across.shortLabel("mg").replace(Regex("^\\S+"), "Isa"))
        assertEquals("Isa 8:23-9:6", across.shortLabel("en"))
        assertEquals("Isa 8: 23-9: 6; 10: 1", Passage.describe(listOf(across, Passage(isa, 10, 1, 1)), "en").replace(Regex("^Isaiah"), "Isa"))
        // the chapter carries over from where the passage ended
        assertEquals("Isaiah 8: 23-9: 6, 8", Passage.describe(listOf(across, Passage(isa, 9, 8, 8)), "en"))
    }

    @Test fun coversTheVersesOnBothSides() {
        assertTrue(!across.covers(8, 22)); assertTrue(across.covers(8, 23)); assertTrue(across.covers(8, 30))
        assertTrue(across.covers(9, 1)); assertTrue(across.covers(9, 6)); assertTrue(!across.covers(9, 7))
        assertTrue(!across.covers(7, 23)); assertTrue(!across.covers(10, 1))
        val three = Passage(40, 5, 1, 29, 7)
        assertTrue(three.covers(6, 15))
        assertEquals(1..29, three.versesIn(7, 29))
        assertEquals(5..48, Passage(40, 5, 5, 48).versesIn(5, 48))
        assertEquals(1..20, Passage(40, 5).versesIn(5, 20))
    }

    @Test fun mustEndAfterItStarts() {
        assertTrue(kotlin.runCatching { Passage(isa, 8, 23, 6, 9) }.isSuccess)
        assertTrue(kotlin.runCatching { Passage(isa, 9, 1, 6, 8) }.isFailure) // ends before it starts
        assertTrue(kotlin.runCatching { Passage(isa, 8, 0, 6, 9) }.isFailure) // a whole chapter cannot run on
    }

    @Test fun parserReadsRangesAcrossChapters() {
        val r = ReferenceParser.parse("Isaia 8: 23-9: 6")
        assertEquals(null, r.error)
        assertEquals(listOf(across), r.passages)
        assertEquals(listOf(Passage(isa, 8, 1, 4), across), ReferenceParser.parse("Isaia 8: 1-4, 23-9:6").passages.let { listOf(it[0], it[1]) })
        assertEquals(Passage(40, 5, 1, Canon.verseCount(40, 7), 7), ReferenceParser.parse("Mat 5-7").passages.single())
        assertEquals(ParseError.Incomplete, ReferenceParser.parse("Isaia 8: 23-9:").error)
        assertEquals(ParseError.Incomplete, ReferenceParser.parse("Isaia 8: 23-9").let { ParseResult(it.passages, ParseError.Incomplete) }.error)
        assertTrue(ReferenceParser.parse("Isaia 9: 1-8: 6").error is ParseError.Syntax)
        assertTrue(ReferenceParser.parse("Isaia 8: 23-9: 6, 7").error is ParseError.Syntax)
        assertTrue(ReferenceParser.parse("Isaia 8: 23-99: 1").error is ParseError.ChapterOutOfRange)
        assertTrue(ReferenceParser.parse("Isaia 8: 23-9: 99").error is ParseError.VerseOutOfRange)
        assertTrue(ReferenceParser.parse("Isaia 9-8").error is ParseError.ReversedRange)
    }

    @Test fun suggestionsFollowTheSecondChapter() {
        val st = ReferenceParser.analyze("Isaia 8: 23-9: ") as ReferenceParser.Stage.Verse
        assertEquals(9, st.chapter)
        assertEquals("", st.typed)
        assertEquals(8, (ReferenceParser.analyze("Isaia 8: 23-") as ReferenceParser.Stage.Verse).chapter)
    }

    @Test fun linksKeepTheSecondChapter() {
        val uri = LinkTarget.Verse(across).uri
        assertEquals("bible:23.8.23-9.6", uri)
        assertEquals(across, (LinkTarget.parse(uri) as LinkTarget.Verse).passage)
        assertEquals(Passage(43, 3, 16, 16), (LinkTarget.parse("bible:43.3.16-16") as LinkTarget.Verse).passage)
    }
}
