package mg.baiboly.core

import mg.baiboly.core.finder.FinderEngine
import mg.baiboly.core.finder.FinderUnit
import mg.baiboly.core.finder.LexicalHits
import mg.baiboly.core.finder.QueryExpansion
import mg.baiboly.core.finder.Section
import mg.baiboly.core.finder.SectionIndex
import mg.baiboly.core.finder.UnitIndex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SectionIndexTest {
    /** Enough headings that common words ("the", "of") pass the 5% cut, as in the real index of about 3,000. */
    private val sections = buildList {
        add(Section(42, 15, 11, 32, "The Parable of the Prodigal Son"))
        add(Section(42, 10, 25, 37, "The Parable of the Good Samaritan"))
        add(Section(20, 14, 1, 1, "The Wise Woman"))
        add(Section(12, 9, 30, 37, "Jezebel’s Violent Death"))
        for (i in 1..60) add(Section(1, i, 1, 2, "The Genealogy of the Family Number $i"))
    }
    private val index = SectionIndex(sections)

    @Test fun aNameFindsItsSection() {
        val m = index.match(QueryExpansion.expand("The prodigal son"))
        assertEquals("The Parable of the Prodigal Son", m.first().first.title)
    }

    @Test fun oneSharedWordOfALongDescriptionIsNotAName() {
        // "woman" is in a heading, "thrown" and "balcony" in none: the heading covers too little of the description
        assertTrue(index.match(QueryExpansion.expand("The woman who got thrown down from her balcony")).isEmpty())
    }

    @Test fun testamentLimits() {
        assertEquals(1..39, QueryExpansion.books("The woman thrown from a window, in the Old Testament"))
        assertEquals(40..66, QueryExpansion.books("dans le Nouveau Testament"))
        assertNull(QueryExpansion.books("the prodigal son"))
    }

    @Test fun theEngineRanksAHeadingMatchFirstAndKeepsToTheBooksAsked() {
        // three units with equal vectors: only the heading tells them apart
        val units = listOf(FinderUnit(2, 1, 1, 1, 2), FinderUnit(2, 42, 15, 11, 32), FinderUnit(2, 20, 14, 1, 1))
        val engine = FinderEngine(UnitIndex(units, ByteArray(units.size * 2) { 1 }, 2, 1f), index)
        val q = floatArrayOf(1f, 0f)
        val found = engine.search(q, LexicalHits.NONE, 3, QueryExpansion.expand("the prodigal son"))
        assertEquals(42, found.first().passage.book)
        val ot = engine.search(q, LexicalHits.NONE, 3, QueryExpansion.expand("the prodigal son"), 1..39)
        assertTrue(ot.all { it.passage.book <= 39 })
    }
}
