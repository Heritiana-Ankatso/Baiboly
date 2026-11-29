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
 * Finds passages from a description: meaning (the query vector against every unit) and words (BM25 over the verses,
 * gathered into the units) each give a ranking of up to 200 units; reciprocal-rank fusion merges them, overlapping
 * units are merged keeping the best, and each result gets a tier from how the two rankings agree on it.
 *
 * Calibrated on the draft evaluation set (tools/finder/calibrate.py): when both rankings put the leader in their
 * top three it is right 81% of the time, with one 53-60%, with neither 8%. These are tiers, not percentages.
 * The model proposes where to look; the Bible text, read from the database, says what is there.
 */
class FinderEngine(private val index: UnitIndex) {

    fun search(query: FloatArray?, lexical: LexicalHits, top: Int = 10): List<FinderResult> {
        val dense: List<Int> = if (query == null) emptyList() else {
            val n = index.units.size
            val s = FloatArray(n) { index.similarity(it, query) }
            (0 until n).sortedByDescending { s[it] }.take(CANDIDATES)
        }
        val lex: Map<Int, Double> = unitScores(lexical)
        val lexRank: List<Int> = lex.keys.sortedByDescending { lex[it] }.take(CANDIDATES)
        if (dense.isEmpty() && lexRank.isEmpty()) return emptyList()

        val fused = fuse(listOf(dense, lexRank).filter { it.isNotEmpty() })
        val picked = distinct(fused, top)
        val denseTop = distinct(dense, AGREE)
        val lexTop = distinct(lexRank, AGREE)
        val both = dense.isNotEmpty() && lexRank.isNotEmpty()
        return picked.map { u ->
            val inDense = denseTop.any { overlaps(it, u) }
            val inLex = lexTop.any { overlaps(it, u) }
            val tier = when {
                both && inDense && inLex -> MatchTier.Direct
                inDense || inLex -> MatchTier.Possible
                else -> MatchTier.Related
            }
            val unit = index.units[u]
            FinderResult(Passage(unit.book, unit.chapter, unit.v1, unit.v2), tier, inDense, termsOf(unit, lexical), unit.kind)
        }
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

    private fun fuse(rankings: List<List<Int>>): List<Int> {
        val score = HashMap<Int, Double>()
        for (r in rankings) r.forEachIndexed { i, u -> score[u] = (score[u] ?: 0.0) + 1.0 / (RRF_K + i + 1) }
        return score.keys.sortedWith(compareByDescending<Int> { score[it] }.thenBy { it })
    }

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
    }
}
