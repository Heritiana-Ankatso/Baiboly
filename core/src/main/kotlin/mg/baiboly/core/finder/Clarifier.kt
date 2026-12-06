package mg.baiboly.core.finder

/**
 * What a book is mostly made of. Only a guide taken from the book, never from the verse: Genesis holds laws and Psalms
 * hold stories, and the question below is worded so that a wrong guess costs one tap, not a lost result.
 */
enum class PassageKind { Narrative, Law, Poetry, Wisdom, Prophets, Gospels, Acts, Epistles, Revelation }

/** The three things the reader is asked to choose between. The wording is fixed in the app's strings, one per choice. */
enum class ClarifyChoice { Story, Teaching, Poem }

/**
 * Where the finder asks one question. [options] are the choices worth offering (two or three, heaviest first),
 * [weights] how much of the candidates' weight each choice carries (all choices, summing to 1).
 */
data class Clarification(val options: List<ClarifyChoice>, val weights: Map<ClarifyChoice, Double>)

object Genre {
    /** The kind of a book (ids of [mg.baiboly.core.bible.Canon]; the deuterocanonical books 67-73 included). */
    fun kindOf(book: Int): PassageKind = when (book) {
        1, 2, 4 -> PassageKind.Narrative            // Genesis, Exodus, Numbers: mostly narrative
        3, 5 -> PassageKind.Law                     // Leviticus, Deuteronomy
        in 6..17, 67, 68, 69, 70 -> PassageKind.Narrative   // Joshua-Esther, Tobit, Judith, 1-2 Maccabees
        27, 32 -> PassageKind.Narrative             // Daniel and Jonah: prophets, but best known for their stories
        18, 19, 22 -> PassageKind.Poetry            // Job, Psalms, Song of Songs
        20, 21, 71, 72 -> PassageKind.Wisdom        // Proverbs, Ecclesiastes, Wisdom, Sirach
        in 23..39, 73 -> PassageKind.Prophets       // Isaiah-Malachi (with Lamentations, Daniel), Baruch
        in 40..43 -> PassageKind.Gospels
        44 -> PassageKind.Acts
        in 45..65 -> PassageKind.Epistles
        66 -> PassageKind.Revelation
        else -> PassageKind.Narrative
    }

    fun choiceOf(kind: PassageKind): ClarifyChoice = when (kind) {
        PassageKind.Narrative, PassageKind.Gospels, PassageKind.Acts -> ClarifyChoice.Story
        PassageKind.Law, PassageKind.Wisdom, PassageKind.Epistles -> ClarifyChoice.Teaching
        PassageKind.Poetry, PassageKind.Prophets, PassageKind.Revelation -> ClarifyChoice.Poem
    }

    fun choiceOfBook(book: Int): ClarifyChoice = choiceOf(kindOf(book))
}

/**
 * The one question of "Find a passage". When the candidates do not agree (no direct match, and the first few fall into
 * different kinds of text) the reader may say whether they remember a story, a teaching or a poem/prophecy. The answer
 * only reorders: a candidate of the chosen kind moves up by [BOOST] places and nothing is removed, so a wrong answer
 * costs little. The question is never written by a model: its wording is fixed per choice.
 * Measured on the draft queries in docs/finder-benchmark.md (tools/finder/clarify_eval.py mirrors this file).
 */
object Clarifier {
    /** How many of the first results are looked at. */
    const val CONSIDERED = 8
    /** At least this many results are needed to ask anything. */
    const val MIN_RESULTS = 5
    /** The second choice must carry at least this share of the weight for the question to be asked. */
    const val MIN_SECOND_SHARE = 0.30
    /** A choice is offered only if it carries at least this share. */
    const val MIN_OPTION_SHARE = 0.15
    /** Places a candidate of the chosen kind moves up. */
    const val BOOST = 3

    /** Weight of the result at [rank] (0 = first): the first results count more. */
    private fun weight(rank: Int): Double = 1.0 / (rank + 1)

    /** The question to ask about [results] (best first), or null: a direct match, one kind only or too few results. */
    fun ask(results: List<FinderResult>): Clarification? {
        if (results.size < MIN_RESULTS || results.any { it.tier == MatchTier.Direct }) return null
        val w = HashMap<ClarifyChoice, Double>()
        var total = 0.0
        results.take(CONSIDERED).forEachIndexed { i, r ->
            val c = Genre.choiceOfBook(r.passage.book)
            w[c] = (w[c] ?: 0.0) + weight(i)
            total += weight(i)
        }
        val shares = ClarifyChoice.values().associateWith { (w[it] ?: 0.0) / total }
        val ranked = ClarifyChoice.values().sortedWith(compareByDescending<ClarifyChoice> { shares[it] }.thenBy { it.ordinal })
        if (shares.getValue(ranked[1]) < MIN_SECOND_SHARE) return null
        val options = ranked.filter { shares.getValue(it) >= MIN_OPTION_SHARE }
        return Clarification(options, shares)
    }

    /**
     * [results] after the reader chose [choice] (null = "not sure": unchanged). A result of that kind moves up [boost]
     * places; the order inside each group is kept, ties go to the chosen kind.
     */
    fun <T> rerank(results: List<T>, choice: ClarifyChoice?, boost: Int = BOOST, bookOf: (T) -> Int): List<T> {
        if (choice == null) return results
        return results.withIndex()
            .sortedWith(compareBy<IndexedValue<T>> { (i, r) -> if (Genre.choiceOfBook(bookOf(r)) == choice) i - boost else i }
                .thenBy { (_, r) -> if (Genre.choiceOfBook(bookOf(r)) == choice) 0 else 1 }
                .thenBy { it.index })
            .map { it.value }
    }

    fun rerank(results: List<FinderResult>, choice: ClarifyChoice?, boost: Int = BOOST): List<FinderResult> =
        rerank(results, choice, boost) { it.passage.book }
}
