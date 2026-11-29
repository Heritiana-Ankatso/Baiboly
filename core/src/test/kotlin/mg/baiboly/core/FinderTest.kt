package mg.baiboly.core

import mg.baiboly.core.finder.FinderEngine
import mg.baiboly.core.finder.FinderUnit
import mg.baiboly.core.finder.LexicalHits
import mg.baiboly.core.finder.MatchTier
import mg.baiboly.core.finder.StaticEncoder
import mg.baiboly.core.finder.UnitIndex
import mg.baiboly.core.finder.WordPiece
import mg.baiboly.core.finder.verseKey
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FinderTest {
    private val vocab = mapOf(
        "[UNK]" to 0, "man" to 1, "tree" to 2, "##s" to 3, "climb" to 4, "##ed" to 5, "cafe" to 6, "," to 7, "." to 8, "jesus" to 9,
    )
    private val wp = WordPiece(vocab, 0)

    @Test fun wordPiecesLowercaseStripAccentsAndSplitPunctuation() {
        assertEquals(listOf(1, 2, 3), wp.tokenize("Man TREES").toList())
        assertEquals(listOf(4, 5), wp.tokenize("climbed").toList())
        assertEquals(listOf(6), wp.tokenize("Café").toList())
        assertEquals(listOf(1, 7, 2, 8), wp.tokenize("man, tree.").toList())
        assertEquals(listOf(9), wp.tokenize("  Jesus\t\n").toList())
    }

    @Test fun anUnknownWordIsOneUnknownPiece() {
        assertEquals(listOf(1, 0, 2), wp.tokenize("man zebra tree").toList())
        assertEquals(listOf(0), wp.tokenize("treeq").toList())      // one piece missing: the whole word is unknown
        assertEquals(listOf(0), wp.tokenize("x".repeat(101)).toList())
        assertEquals(emptyList(), wp.tokenize("").toList())
    }

    @Test fun encoderAveragesAndNormalises() {
        // two pieces with 2-number vectors: man = (4, 0), tree = (0, 4); scale 1
        val rows = ByteArray(2 * 10) { 0 }
        rows[1 * 2] = 4; rows[2 * 2 + 1] = 4
        val enc = StaticEncoder(wp, rows, FloatArray(10) { 1f }, 2)
        val v = assertNotNull(enc.encode("man tree"))
        assertTrue(abs(v[0] - 0.7071f) < 1e-3 && abs(v[1] - 0.7071f) < 1e-3, v.toList().toString())
        assertNull(enc.encode(""))
    }

    // five units in Genesis 1 (book 1): verse 1, verse 2, window 1-2, a section 3-9 and a far verse in chapter 2
    private val units = listOf(
        FinderUnit(0, 1, 1, 1, 1), FinderUnit(0, 1, 1, 2, 2), FinderUnit(1, 1, 1, 1, 2), FinderUnit(2, 1, 1, 3, 9), FinderUnit(0, 1, 2, 4, 4),
    )

    private fun index(vararg v: Pair<Int, Int>): UnitIndex {
        val bytes = ByteArray(units.size * 2)
        v.forEachIndexed { i, (a, b) -> bytes[i * 2] = a.toByte(); bytes[i * 2 + 1] = b.toByte() }
        return UnitIndex(units, bytes, 2, 1f / 127)
    }

    @Test fun meaningAndWordsThatAgreeGiveADirectMatch() {
        val idx = index(100 to 0, 0 to 100, 70 to 70, 0 to 0, -100 to 0)
        val lex = LexicalHits(mapOf(verseKey(1, 1, 1) to 5.0), mapOf(verseKey(1, 1, 1) to listOf("light", "darkness")))
        val r = FinderEngine(idx).search(floatArrayOf(1f, 0f), lex, 5)
        assertEquals(1, r.first().passage.book)
        assertEquals(1, r.first().passage.verseStart)
        assertEquals(MatchTier.Direct, r.first().tier)
        assertEquals(listOf("light", "darkness"), r.first().sharedWords)
        assertTrue(r.first().similarMeaning)
    }

    @Test fun oneSharedWordIsNotEnoughForADirectMatch() {
        // "God helps those who help themselves": Isaiah 50:7 shares only "help(s)" with it; "help" and "helps" count once
        val idx = index(100 to 0, 0 to 100, 70 to 70, 0 to 0, -100 to 0)
        val lex = LexicalHits(mapOf(verseKey(1, 1, 1) to 5.0), mapOf(verseKey(1, 1, 1) to listOf("helps", "help")))
        val r = FinderEngine(idx).search(floatArrayOf(1f, 0f), lex, 5)
        assertEquals(1, r.first().passage.verseStart)
        assertEquals(MatchTier.Possible, r.first().tier)
    }

    @Test fun overlappingUnitsAreMergedKeepingTheBest() {
        val idx = index(100 to 0, 90 to 10, 95 to 5, 0 to 0, -100 to 0)
        val r = FinderEngine(idx).search(floatArrayOf(1f, 0f), LexicalHits.NONE, 5)
        // verse 1 ranks first; the window 1-2 overlaps it and is dropped; verse 2 does not overlap verse 1 and stays
        assertEquals(0, r.count { it.kind == 1 })
        assertEquals(1, r.first().passage.verseStart)
        assertEquals(1, r.count { it.passage.chapter == 1 && it.passage.verseStart == 2 })
    }

    @Test fun oneKindOfEvidenceIsOnlyPossibleAndTheRestRelated() {
        val idx = index(0 to 0, 0 to 0, 0 to 0, 0 to 0, 0 to 0)
        val lex = LexicalHits(mapOf(verseKey(1, 2, 4) to 3.0), mapOf(verseKey(1, 2, 4) to listOf("x")))
        val only = FinderEngine(idx).search(null, lex, 5)
        assertEquals(1, only.size)
        assertEquals(MatchTier.Possible, only.first().tier)   // words alone: never a direct match
        val none = FinderEngine(idx).search(null, LexicalHits.NONE, 5)
        assertTrue(none.isEmpty())
    }

    @Test fun aSectionDoesNotWinByLengthAlone() {
        val idx = index(0 to 0, 0 to 0, 0 to 0, 0 to 0, 0 to 0)
        // eight verses of the section each score 1: the section scores the sum of its two best (2), one verse scoring 3 beats it
        val hits = (3..9).associate { verseKey(1, 1, it) to 1.0 } + (verseKey(1, 2, 4) to 3.0)
        val r = FinderEngine(idx).search(null, LexicalHits(hits, emptyMap()), 5)
        assertEquals(2, r.first().passage.chapter)
    }
}
