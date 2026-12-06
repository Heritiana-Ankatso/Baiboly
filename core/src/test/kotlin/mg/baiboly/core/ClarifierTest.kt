package mg.baiboly.core

import mg.baiboly.core.finder.ClarifyChoice
import mg.baiboly.core.finder.Clarifier
import mg.baiboly.core.finder.FinderResult
import mg.baiboly.core.finder.Genre
import mg.baiboly.core.finder.MatchTier
import mg.baiboly.core.finder.PassageKind
import mg.baiboly.core.ref.Passage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClarifierTest {
    private fun r(book: Int, tier: MatchTier = MatchTier.Possible, chapter: Int = 1) =
        FinderResult(Passage(book, chapter, 1, 3), tier, true, emptyList(), 2)

    private fun list(vararg books: Int, tier: MatchTier = MatchTier.Possible) = books.mapIndexed { i, b -> r(b, tier, i + 1) }

    @Test fun booksFallIntoKindsAndChoices() {
        assertEquals(PassageKind.Narrative, Genre.kindOf(1))     // Genesis
        assertEquals(PassageKind.Law, Genre.kindOf(5))           // Deuteronomy
        assertEquals(PassageKind.Poetry, Genre.kindOf(19))       // Psalms
        assertEquals(PassageKind.Wisdom, Genre.kindOf(20))       // Proverbs
        assertEquals(PassageKind.Prophets, Genre.kindOf(23))     // Isaiah
        assertEquals(PassageKind.Narrative, Genre.kindOf(32))    // Jonah
        assertEquals(PassageKind.Gospels, Genre.kindOf(42))      // Luke
        assertEquals(PassageKind.Acts, Genre.kindOf(44))
        assertEquals(PassageKind.Epistles, Genre.kindOf(52))     // Colossians
        assertEquals(PassageKind.Revelation, Genre.kindOf(66))
        assertEquals(PassageKind.Wisdom, Genre.kindOf(72))       // Sirach
        assertEquals(ClarifyChoice.Story, Genre.choiceOfBook(42))
        assertEquals(ClarifyChoice.Teaching, Genre.choiceOfBook(45))
        assertEquals(ClarifyChoice.Poem, Genre.choiceOfBook(66))
        // every book of the canon has a choice, and all three choices are used
        assertEquals(ClarifyChoice.values().toSet(), (1..73).map { Genre.choiceOfBook(it) }.toSet())
    }

    @Test fun mixedKindsWithoutADirectMatchAskOneQuestion() {
        // stories first, then a letter and a psalm
        val c = assertNotNull(Clarifier.ask(list(42, 45, 52, 9, 19, 11, 44, 23)))
        assertEquals(ClarifyChoice.Story, c.options.first())
        assertTrue(ClarifyChoice.Teaching in c.options)
        assertTrue(c.options.size in 2..3)
        assertTrue(c.weights.getValue(ClarifyChoice.Teaching) >= Clarifier.MIN_SECOND_SHARE)
        assertEquals(1.0, c.weights.values.sum(), 1e-9)
    }

    @Test fun neverAsksWhenThereIsADirectMatchOrOneKindOrTooFewResults() {
        val mixed = list(42, 45, 52, 9, 19, 11, 44, 23)
        assertNull(Clarifier.ask(mixed.mapIndexed { i, x -> if (i == 6) x.copy(tier = MatchTier.Direct) else x }), "a Direct match anywhere in the list")
        assertNull(Clarifier.ask(list(42, 9, 11, 44, 1, 2, 7, 8)), "all stories")
        assertNull(Clarifier.ask(list(42, 45, 19, 11)), "four results")
        assertNull(Clarifier.ask(emptyList()))
    }

    @Test fun aLoneStragglerLowInTheListDoesNotTriggerTheQuestion() {
        // seven stories and one psalm at rank 8: its weight is a few per cent
        assertNull(Clarifier.ask(list(42, 9, 11, 44, 1, 2, 7, 19)))
        // results past the first eight are not looked at
        assertNull(Clarifier.ask(list(42, 9, 11, 44, 1, 2, 7, 8, 45, 45, 45, 45, 45)))
    }

    @Test fun anOptionBelowTheShareIsNotOffered() {
        // the psalm at rank 5 and the prophet at rank 8 carry about a tenth of the weight: only two choices are offered
        val c = assertNotNull(Clarifier.ask(list(42, 45, 52, 9, 19, 11, 44, 23)))
        assertEquals(listOf(ClarifyChoice.Story, ClarifyChoice.Teaching), c.options)
    }

    @Test fun choosingMovesThatKindUpAndRemovesNothing() {
        val results = list(45, 52, 42, 9, 19, 11)           // T T S S P S
        val story = Clarifier.rerank(results, ClarifyChoice.Story, boost = 3)
        assertEquals(results.size, story.size)
        assertEquals(results.toSet(), story.toSet())
        // the third (a story) overtakes the two teachings; the story at index 3 follows it
        assertEquals(listOf(42, 9, 45, 52, 11, 19), story.map { it.passage.book })
        assertTrue(story.indexOf(results[2]) < story.indexOf(results[0]))
    }

    @Test fun aWrongAnswerCostsAtMostTheBoost() {
        // a letter at rank 1, stories after it; the reader wrongly chooses Story: the letter falls by the boost, not to the bottom
        val results = list(45, 42, 9, 11, 44, 1, 19)
        for (boost in 1..4) {
            val after = Clarifier.rerank(results, ClarifyChoice.Story, boost)
            assertTrue(after.indexOfFirst { it.passage.book == 45 } <= boost, "boost $boost")
        }
    }

    @Test fun notSureLeavesTheOrderUnchanged() {
        val results = list(45, 42, 9, 19)
        assertEquals(results, Clarifier.rerank(results, null))
    }

    @Test fun rerankKeepsTheOrderInsideEachGroup() {
        val results = list(42, 45, 9, 52, 11, 50)
        val teaching = Clarifier.rerank(results, ClarifyChoice.Teaching, boost = 99)
        assertEquals(listOf(45, 52, 50, 42, 9, 11), teaching.map { it.passage.book })
    }
}
