package mg.baiboly.core.finder

import mg.baiboly.core.ref.Passage

/** A passage of the index: [kind] 0 = one verse, 1 = a window of four, 2 = a section (pericope). Verses [v1]..[v2] of one chapter. */
data class FinderUnit(val kind: Int, val book: Int, val chapter: Int, val v1: Int, val v2: Int)

fun verseKey(book: Int, chapter: Int, verse: Int): Int = book * 1_000_000 + chapter * 1_000 + verse

/**
 * What the words of the query say about the verses of the translation being read: a BM25 score per verse and the
 * query words each verse contains. Comes from that translation's own full-text index, so it works in any language.
 */
class LexicalHits(val verseScores: Map<Int, Double>, val verseTerms: Map<Int, List<String>>) {
    val isEmpty: Boolean get() = verseScores.isEmpty()

    companion object { val NONE = LexicalHits(emptyMap(), emptyMap()) }
}

/** The vectors of the index, one signed-byte vector of [dim] numbers per unit (each number is byte × [scale]). */
class UnitIndex(val units: List<FinderUnit>, private val vectors: ByteArray, val dim: Int, private val scale: Float) {
    init { require(vectors.size == units.size * dim) { "vectors do not match the units" } }

    private val byChapter: Map<Long, IntArray> = units.indices.groupBy { chapterKey(units[it]) }.mapValues { it.value.toIntArray() }

    fun chapterUnits(book: Int, chapter: Int): IntArray = byChapter[book * 1000L + chapter] ?: IntArray(0)

    fun similarity(unit: Int, q: FloatArray): Float {
        var s = 0f
        val base = unit * dim
        for (k in 0 until dim) s += vectors[base + k] * q[k]
        return s * scale
    }

    private fun chapterKey(u: FinderUnit): Long = u.book * 1000L + u.chapter
}

/** How sure the finder is: both kinds of evidence agree ([Direct]), one does ([Possible]), or the passage only shares a theme ([Related]). */
enum class MatchTier { Direct, Possible, Related }

data class FinderResult(
    val passage: Passage,
    val tier: MatchTier,
    /** The meaning of the query is close to the passage's. */
    val similarMeaning: Boolean,
    /** Words of the query occur in the passage. */
    val sharedWords: List<String>,
    /** 0 verse, 1 window, 2 section. */
    val kind: Int,
)

/**
 * Finds passages from a description, from up to three rankings of up to 200 units each:
 * - meaning: the query vector against every unit;
 * - words: BM25 over the verses (of an English Bible for an English description), gathered into the units;
 * - headings (English descriptions): the section headings that name what the description says, each over its units, the
 *   closest in meaning first ([SectionIndex]).
 * Weighted reciprocal-rank fusion merges them (a heading counts [SECTION_WEIGHT] times: a name such as "the prodigal son"
 * is strong evidence, and the text itself never says it), overlapping units are merged keeping the best, and each result
 * gets a tier from how many kinds of evidence (meaning, words, headings, descriptions) put it in their top three. [books] limits the search ("in the Old Testament").
 *
 * Measured (tools/finder/finder_ref.py mirrors this class; docs/finder-benchmark.md): 147 draft English queries, the right
 * passage first 80% of the time, in the first three 90%, in the first ten 98%; a leader marked Direct was right 88% of
 * the time (French 88%), Possible about 50%; none of the six sayings that are not in the Bible gets a Direct match.
 * These are tiers, not percentages.
 * The model proposes where to look; the Bible text, read from the database, says what is there.
 */
class FinderEngine(
    private val index: UnitIndex,
    private val sections: SectionIndex = SectionIndex.NONE,
    /** The passages' vectors from multilingual-e5-small (data-16 on), same units as [index]; null with an older index. */
    private val e5: UnitIndex? = null,
    /** The dictionaries' descriptions of passages, matched with e5 (data-16 on). */
    private val descriptions: DescriptionIndex? = null,
) {
    val hasE5: Boolean get() = e5 != null

    /**
     * [query]: the description's vector from the static English model (English descriptions); [e5Query]: from
     * multilingual-e5-small (English and French). With both, e5 counts fully and the static model half
     * ([STATIC_WEIGHT_WITH_E5]): measured best on the draft and retold queries.
     */
    fun search(
        query: FloatArray?,
        lexical: LexicalHits,
        top: Int = 10,
        headingWords: Map<String, Double> = emptyMap(),
        books: IntRange? = null,
        e5Query: FloatArray? = null,
    ): List<FinderResult> {
        val n = index.units.size
        val allowed = { u: Int -> books == null || index.units[u].book in books }
        fun ranked(ix: UnitIndex, q: FloatArray): List<Int> {
            val s = FloatArray(n) { ix.similarity(it, q) }
            return (0 until n).filter(allowed).sortedByDescending { s[it] }
        }
        val staticAll: List<Int> = if (query == null) emptyList() else ranked(index, query)
        val e5All: List<Int> = if (e5Query == null || e5 == null) emptyList() else ranked(e5, e5Query)
        val denseAll = e5All.ifEmpty { staticAll }
        val dense = denseAll.take(CANDIDATES)
        val second: List<Int> = if (e5All.isNotEmpty()) staticAll.take(CANDIDATES) else emptyList()
        val described: List<Int> = if (e5All.isEmpty() || e5Query == null || descriptions == null) emptyList()
            else describedUnits(descriptions, e5Query, e5All, allowed)
        val lex: Map<Int, Double> = unitScores(lexical).filterKeys(allowed)
        val lexRank: List<Int> = lex.keys.sortedByDescending { lex[it] }.take(CANDIDATES)
        val sectionRank: List<Int> = sectionUnits(headingWords, denseAll).filter(allowed).take(CANDIDATES)
        if (dense.isEmpty() && lexRank.isEmpty() && sectionRank.isEmpty()) return emptyList()

        val fused = fuse(
            listOf(dense to 1.0, second to STATIC_WEIGHT_WITH_E5, lexRank to 1.0, sectionRank to SECTION_WEIGHT, described to DESCRIPTION_WEIGHT)
                .filter { it.first.isNotEmpty() },
        )
        val picked = distinct(fused, top)
        // the meaning vote is e5's when it read the description (the static model's top three as well made agreement too
        // easy: "Cleanliness is next to godliness" became a direct match)
        val denseTop = distinct(dense, AGREE)
        val lexTop = distinct(lexRank, AGREE)
        val sectionTop = distinct(sectionRank, AGREE)
        val describedTop = distinct(described, AGREE)
        // for a direct match the words must share at least two different words with the description: one ("helps") is
        // not agreement ("God helps those who help themselves" is not in the Bible, Isaiah 50:7 only says "the Lord GOD
        // helps me")
        val lexTopStrict = distinct(lexRank.filter { u -> stems(termsOf(index.units[u], lexical)).size >= 2 }, AGREE)
        val results = picked.map { u ->
            val inDense = denseTop.any { overlaps(it, u) }
            val inLex = lexTop.any { overlaps(it, u) }
            val inLexStrict = lexTopStrict.any { overlaps(it, u) }
            val inSection = sectionTop.any { overlaps(it, u) }
            val inDescribed = describedTop.any { overlaps(it, u) }
            val strict = listOf(inDense, inLexStrict, inSection, inDescribed).count { it }
            val any = listOf(inDense, inLex, inSection, inDescribed).count { it }
            val tier = when {
                strict >= 2 -> MatchTier.Direct
                any >= 1 -> MatchTier.Possible
                else -> MatchTier.Related
            }
            val unit = index.units[u]
            FinderResult(Passage(unit.book, unit.chapter, unit.v1, unit.v2), tier, inDense, termsOf(unit, lexical), unit.kind)
        }
        // a passage no kind of evidence puts in its top three comes after those some evidence supports (measured: better
        // or equal on every test set; a leader marked Related was right 2 times in 20)
        return results.sortedBy { it.tier == MatchTier.Related }
    }

    /**
     * The units of the passages cited by the [DESCRIPTION_TOP] descriptions closest to [q]: for each description in turn,
     * the units (at most [DESCRIPTION_SPAN] verses long) that overlap a passage it cites, the closest in meaning first.
     */
    private fun describedUnits(d: DescriptionIndex, q: FloatArray, denseOrder: List<Int>, allowed: (Int) -> Boolean): List<Int> {
        val pos = HashMap<Int, Int>(denseOrder.size * 2).also { m -> denseOrder.forEachIndexed { i, u -> m[u] = i } }
        val seen = HashSet<Int>()
        val out = ArrayList<Int>()
        for (di in d.closest(q, DESCRIPTION_TOP)) {
            val cand = LinkedHashSet<Int>()
            for (p in d.cited[di]) {
                for (u in index.chapterUnits(p.book, p.chapter)) {
                    val unit = index.units[u]
                    if (unit.v1 <= p.v2 && unit.v2 >= p.v1 && unit.v2 - unit.v1 <= DESCRIPTION_SPAN && u !in seen && allowed(u)) cand.add(u)
                }
            }
            for (u in cand.sortedBy { pos[it] ?: Int.MAX_VALUE }) { seen.add(u); out.add(u) }
        }
        return out.take(CANDIDATES)
    }

    /** The units within the headings matched by [words], the best heading first, and within one heading the closest in meaning. */
    private fun sectionUnits(words: Map<String, Double>, denseOrder: List<Int>): List<Int> {
        if (words.isEmpty() || sections.sections.isEmpty()) return emptyList()
        val matched = sections.match(words)
        if (matched.isEmpty()) return emptyList()
        val pos = HashMap<Int, Int>(denseOrder.size * 2).also { m -> denseOrder.forEachIndexed { i, u -> m[u] = i } }
        val out = ArrayList<Triple<Double, Int, Int>>()
        for ((sec, score) in matched) {
            for (u in index.chapterUnits(sec.book, sec.chapter)) {
                val unit = index.units[u]
                if (unit.v1 >= sec.v1 && unit.v2 <= sec.v2) out.add(Triple(-score, pos[u] ?: Int.MAX_VALUE, u))
            }
        }
        return out.sortedWith(compareBy<Triple<Double, Int, Int>> { it.first }.thenBy { it.second }.thenBy { it.third }).map { it.third }
    }

    /** Each unit scores the sum of its two best verses, so a long section does not win by length alone. */
    private fun unitScores(l: LexicalHits): Map<Int, Double> {
        if (l.isEmpty) return emptyMap()
        val chapters = l.verseScores.keys.map { it / 1_000 }.distinct()
        val out = HashMap<Int, Double>()
        for (c in chapters) {
            val book = c / 1_000
            val chapter = c % 1_000
            for (u in index.chapterUnits(book, chapter)) {
                val unit = index.units[u]
                var best = 0.0
                var second = 0.0
                for (v in unit.v1..unit.v2) {
                    val s = l.verseScores[verseKey(book, chapter, v)] ?: continue
                    if (s > best) { second = best; best = s } else if (s > second) second = s
                }
                if (best > 0.0) out[u] = best + second
            }
        }
        return out
    }

    private fun termsOf(u: FinderUnit, l: LexicalHits): List<String> {
        val out = LinkedHashSet<String>()
        for (v in u.v1..u.v2) l.verseTerms[verseKey(u.book, u.chapter, v)]?.let { out.addAll(it) }
        return out.toList()
    }

    private fun fuse(rankings: List<Pair<List<Int>, Double>>): List<Int> {
        val score = HashMap<Int, Double>()
        for ((r, w) in rankings) r.forEachIndexed { i, u -> score[u] = (score[u] ?: 0.0) + w / (RRF_K + i + 1) }
        return score.keys.sortedWith(compareByDescending<Int> { score[it] }.thenBy { it })
    }

    /** help, helps, helped, helping: one word for the two-words rule. */
    private fun stems(words: List<String>): Set<String> = words.map { w ->
        val suf = listOf("ing", "ed", "es", "s").firstOrNull { w.endsWith(it) && w.length - it.length >= 3 }
        if (suf == null) w else w.dropLast(suf.length)
    }.toSet()

    /** The first [n] units of [ranked] that do not overlap one already kept. */
    private fun distinct(ranked: List<Int>, n: Int): List<Int> {
        val out = ArrayList<Int>()
        for (u in ranked) {
            if (out.none { overlaps(it, u) }) { out.add(u); if (out.size == n) break }
        }
        return out
    }

    private fun overlaps(a: Int, b: Int): Boolean {
        val x = index.units[a]
        val y = index.units[b]
        return x.book == y.book && x.chapter == y.chapter && x.v1 <= y.v2 && y.v1 <= x.v2
    }

    companion object {
        const val CANDIDATES = 200
        const val AGREE = 3
        const val RRF_K = 60
        const val SECTION_WEIGHT = 2.0
        const val STATIC_WEIGHT_WITH_E5 = 0.5
        const val DESCRIPTION_WEIGHT = 0.5
        const val DESCRIPTION_TOP = 30
        const val DESCRIPTION_SPAN = 20
    }
}
