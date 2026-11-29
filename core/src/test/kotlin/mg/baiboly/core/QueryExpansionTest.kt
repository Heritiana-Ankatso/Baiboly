package mg.baiboly.core

import mg.baiboly.core.finder.QueryExpansion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QueryExpansionTest {
    @Test fun typedWordsKeepFullWeightAndTheBiblesWordsAreAddedLower() {
        val w = QueryExpansion.expand("That guy whose hair got stuck on a tree")
        assertEquals(1.0, w["hair"])
        assertEquals(1.0, w["tree"])
        assertEquals(QueryExpansion.WEIGHT, w["oak"])
        assertEquals(QueryExpansion.WEIGHT, w["caught"])
        assertEquals(QueryExpansion.WEIGHT, w["man"])
    }

    @Test fun aWordTypedIsNeverLoweredByAnotherWordsExpansion() {
        // "kid" adds "son"; "son" typed keeps its full weight
        val w = QueryExpansion.expand("the kid, the son")
        assertEquals(1.0, w["son"])
    }

    @Test fun wordsWithoutAnEntryAddNothing() {
        val w = QueryExpansion.expand("Zacchaeus sycamore")
        assertEquals(setOf("zacchaeus", "sycamore"), w.keys)
        assertFalse(w.values.any { it != 1.0 })
        assertTrue(QueryExpansion.expand("").isEmpty())
    }
}
