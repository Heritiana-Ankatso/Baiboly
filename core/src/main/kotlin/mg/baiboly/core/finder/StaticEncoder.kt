package mg.baiboly.core.finder

import kotlin.math.sqrt

/**
 * The static embedding model: a table of one vector per word piece. A text is its pieces' vectors averaged and
 * normalised to length 1. [rows] holds [dim] signed bytes per piece, each row with its own scale in [scales].
 * No neural network runs on the phone.
 */
class StaticEncoder(
    private val tokenizer: WordPiece,
    private val rows: ByteArray,
    private val scales: FloatArray,
    val dim: Int,
) {
    /** The unit vector of [text], or null when it has no word piece (an empty query). */
    fun encode(text: String): FloatArray? {
        val ids = tokenizer.tokenize(text)
        if (ids.isEmpty()) return null
        val v = FloatArray(dim)
        for (id in ids) {
            if (id < 0 || id >= scales.size) continue
            val s = scales[id]
            val base = id * dim
            for (k in 0 until dim) v[k] += rows[base + k] * s
        }
        var n = 0.0
        for (k in 0 until dim) { v[k] /= ids.size; n += v[k].toDouble() * v[k] }
        val norm = sqrt(n).toFloat()
        if (norm < 1e-9f) return null
        for (k in 0 until dim) v[k] /= norm
        return v
    }
}
