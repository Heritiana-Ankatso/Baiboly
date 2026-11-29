package mg.baiboly.core.finder

/** A passage cited by a description: verses [v1]..[v2] of one chapter (KJV numbering, as the index). */
data class CitedPassage(val book: Int, val chapter: Int, val v1: Int, val v2: Int)

/**
 * Human descriptions of passages from the app's public-domain dictionaries (Easton, Nave; tools/finder/descriptions.py):
 * "GOLIATH: a famous giant of Gath … slain by David with a stone from a sling (1 Sam 17:4)", "ABSALOM: Death and burial
 * (2 Sam 18:9-17)". A description is matched to them by meaning (multilingual-e5-small, so French too); the passages they
 * cite form one more ranking. That is how "a kid kills a giant with a rock" can reach 1 Samuel 17, whose text says neither
 * "kid" nor "giant". [vectors] are int8 [count × dim] × [scale].
 */
class DescriptionIndex(private val vectors: ByteArray, val dim: Int, private val scale: Float, val cited: List<List<CitedPassage>>) {
    init { require(vectors.size == cited.size * dim) { "vectors do not match the descriptions" } }

    /** The descriptions closest to [q] (a unit vector), closest first, at most [n]. */
    fun closest(q: FloatArray, n: Int): List<Int> {
        val s = FloatArray(cited.size) { i ->
            var x = 0f
            val base = i * dim
            for (k in 0 until dim) x += vectors[base + k] * q[k]
            x * scale
        }
        return cited.indices.sortedByDescending { s[it] }.take(n)
    }
}
