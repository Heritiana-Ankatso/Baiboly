package mg.baiboly.core.finder

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/** y = x Wᵀ · scale + bias, W stored as int8 [rows × cols] with one scale per output row. */
class E5Linear(val rows: Int, val cols: Int, val w: ByteArray, val scale: FloatArray, val bias: FloatArray)

class E5Layer(
    val q: E5Linear, val k: E5Linear, val v: E5Linear, val o: E5Linear, val f1: E5Linear, val f2: E5Linear,
    val ln1g: FloatArray, val ln1b: FloatArray, val ln2g: FloatArray, val ln2b: FloatArray,
)

/**
 * The weights of multilingual-e5-small as the index stores them (tools/finder/build_e5.py): position and token-type
 * embeddings, the embedding LayerNorm, 12 layers. The word embeddings are read one row at a time ([wordRow]): a
 * description needs a dozen of the 36,000 rows.
 */
class E5Weights(
    val pos: FloatArray, val type: FloatArray, val lnG: FloatArray, val lnB: FloatArray, val layers: List<E5Layer>,
    val wordRow: (Int) -> FloatArray,
)

/**
 * The meaning model for English and French descriptions: the forward pass of BertModel (hidden 384, 12 heads, exact GELU,
 * LayerNorm eps 1e-12), mean pooling over every token, normalised. Plain Kotlin, no library: it runs the same on every
 * phone and in the JVM tests. Mirrors tools/finder/e5.py `Encoder` (the tests compare it with the index's e5_check
 * vectors). About 250 million multiply-adds for a twelve-token description.
 */
class E5Encoder(private val wt: E5Weights) {
    private val dim = wt.lnG.size
    private val heads = 12

    fun encode(ids: IntArray): FloatArray {
        val n = ids.size
        var x = FloatArray(n * dim)
        for (t in 0 until n) {
            val row = wt.wordRow(ids[t])
            for (d in 0 until dim) x[t * dim + d] = row[d] + wt.pos[t * dim + d] + wt.type[d]
        }
        layerNorm(x, n, wt.lnG, wt.lnB)
        val hd = dim / heads
        val inv = 1f / sqrt(hd.toFloat())
        val att = FloatArray(n)
        for (l in wt.layers) {
            val q = linear(x, n, l.q)
            val k = linear(x, n, l.k)
            val v = linear(x, n, l.v)
            val ctx = FloatArray(n * dim)
            for (h in 0 until heads) {
                val off = h * hd
                for (t1 in 0 until n) {
                    var max = Float.NEGATIVE_INFINITY
                    for (t2 in 0 until n) {
                        var s = 0f
                        for (d in 0 until hd) s += q[t1 * dim + off + d] * k[t2 * dim + off + d]
                        s *= inv
                        att[t2] = s
                        if (s > max) max = s
                    }
                    var sum = 0f
                    for (t2 in 0 until n) { att[t2] = exp(att[t2] - max); sum += att[t2] }
                    for (t2 in 0 until n) {
                        val a = att[t2] / sum
                        for (d in 0 until hd) ctx[t1 * dim + off + d] += a * v[t2 * dim + off + d]
                    }
                }
            }
            val o = linear(ctx, n, l.o)
            for (i in x.indices) o[i] += x[i]
            layerNorm(o, n, l.ln1g, l.ln1b)
            x = o
            val f = linear(x, n, l.f1)
            for (i in f.indices) f[i] = gelu(f[i])
            val y = linear(f, n, l.f2)
            for (i in x.indices) y[i] += x[i]
            layerNorm(y, n, l.ln2g, l.ln2b)
            x = y
        }
        val out = FloatArray(dim)
        for (t in 0 until n) for (d in 0 until dim) out[d] += x[t * dim + d]
        var norm = 0.0
        for (d in 0 until dim) { out[d] /= n; norm += out[d].toDouble() * out[d] }
        val s = sqrt(norm).toFloat()
        for (d in 0 until dim) out[d] /= s
        return out
    }

    /** The rows of a matrix are spread over the phone's cores in blocks; each writes its own outputs. */
    private fun linear(x: FloatArray, n: Int, l: E5Linear): FloatArray {
        val out = FloatArray(n * l.rows)
        val cols = l.cols
        val block = 48
        java.util.stream.IntStream.range(0, (l.rows + block - 1) / block).parallel().forEach { bi ->
            for (r in bi * block until minOf(l.rows, (bi + 1) * block)) {
                val base = r * cols
                val sc = l.scale[r]
                val b = l.bias[r]
                for (t in 0 until n) {
                    val xo = t * cols
                    var s = 0f
                    for (c in 0 until cols) s += x[xo + c] * l.w[base + c]
                    out[t * l.rows + r] = s * sc + b
                }
            }
        }
        return out
    }

    private fun layerNorm(x: FloatArray, n: Int, g: FloatArray, b: FloatArray) {
        for (t in 0 until n) {
            val o = t * dim
            var mean = 0f
            for (d in 0 until dim) mean += x[o + d]
            mean /= dim
            var v = 0f
            for (d in 0 until dim) { val e = x[o + d] - mean; v += e * e }
            v /= dim
            val inv = 1f / sqrt(v + 1e-12f)
            for (d in 0 until dim) x[o + d] = (x[o + d] - mean) * inv * g[d] + b[d]
        }
    }

    companion object {
        /** Exact GELU, x·Φ(x), as BERT's "gelu". */
        fun gelu(x: Float): Float = (0.5 * x * (1.0 + erf(x / 1.4142135623730951))).toFloat()

        /** erf with a relative error under 1.2e-7 (Numerical Recipes' erfc, Chebyshev fit). */
        fun erf(x: Double): Double {
            val z = abs(x)
            val t = 1.0 / (1.0 + 0.5 * z)
            val r = t * exp(
                -z * z - 1.26551223 + t * (1.00002368 + t * (0.37409196 + t * (0.09678418 + t * (-0.18628806 +
                    t * (0.27886807 + t * (-1.13520398 + t * (1.48851587 + t * (-0.82215223 + t * 0.17087277)))))))),
            )
            return if (x >= 0) 1.0 - r else r - 1.0
        }
    }
}
