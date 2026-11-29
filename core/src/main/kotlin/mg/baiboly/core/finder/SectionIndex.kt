package mg.baiboly.core.finder

import mg.baiboly.core.text.TextNorm
import kotlin.math.ln

/** A section heading of the English text (Berean Standard Bible) and the verses [v1]..[v2] it heads. */
data class Section(val book: Int, val chapter: Int, val v1: Int, val v2: Int, val title: String)

/**
 * The section headings: the names people give passages ("The Parable of the Prodigal Son", "The Lord's Prayer"),
 * which a description often uses although the Bible's text never does. A heading counts only when it holds most of
 * what the description says ([COVER] of the weight of its meaningful words): one shared word in a long description
 * is not a name. Calibrated in tools/finder on the draft evaluation set and on well-known names of passages.
 */
class SectionIndex(val sections: List<Section>) {
    private val split = Regex("[^\\p{L}\\p{N}]+")
    private val words: List<Set<String>> = sections.map { s -> TextNorm.norm(s.title).split(split).filter { it.isNotEmpty() }.toSet() }
    private val lengths: IntArray = sections.map { s -> TextNorm.norm(s.title).split(split).count { it.isNotEmpty() } }.toIntArray()
    private val avg: Double = if (lengths.isEmpty()) 1.0 else lengths.average()
    private val df: Map<String, Int> = HashMap<String, Int>().also { m -> for (ws in words) for (w in ws) m[w] = (m[w] ?: 0) + 1 }

    /**
     * The headings matching [weights] (the description's words, from [QueryExpansion.expand]): each with its score,
     * best first. Words in more than [MAX_SHARE] of the headings ("the", "of", "jesus") carry nothing.
     */
    fun match(weights: Map<String, Double>): List<Pair<Section, Double>> {
        val n = sections.size
        if (n == 0) return emptyList()
        val idf = HashMap<String, Double>()
        // what the description says, to be covered: its typed words, those in no heading counted at their full weight
        // (otherwise "woman" alone would cover "the woman thrown down from her balcony")
        var typed = 0.0
        for ((w, weight) in weights) {
            val d = df[w] ?: 0
            if (d > MAX_SHARE * n) continue
            val v = ln(1 + (n - d + 0.5) / (d + 0.5))
            if (d > 0) idf[w] = v
            if (weight == 1.0) typed += v
        }
        if (idf.isEmpty() || typed <= 0.0) return emptyList()
        val out = ArrayList<Pair<Section, Double>>()
        for (i in sections.indices) {
            val hit = idf.keys.filter { it in words[i] }
            if (hit.isEmpty()) continue
            if (hit.filter { weights[it] == 1.0 }.sumOf { idf.getValue(it) } / typed < COVER) continue
            val norm = 2.2 / (1 + 1.2 * (0.25 + 0.75 * lengths[i] / avg))
            out.add(sections[i] to hit.sumOf { weights.getValue(it) * idf.getValue(it) * norm })
        }
        return out.sortedByDescending { it.second }
    }

    companion object {
        const val MAX_SHARE = 0.05
        const val COVER = 0.75

        val NONE = SectionIndex(emptyList())
    }
}
