package mg.baiboly.core

import mg.baiboly.core.finder.E5Encoder
import mg.baiboly.core.finder.E5Layer
import mg.baiboly.core.finder.E5Linear
import mg.baiboly.core.finder.E5Tokenizer
import mg.baiboly.core.finder.E5Weights
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.sql.Connection
import java.sql.DriverManager
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The Kotlin tokenizer and encoder against what tools/finder/e5.py computed for the same descriptions (table e5_check of
 * the index the data build made). Skipped when the index has not been built (the CI and release builds make it).
 */
class E5Test {
    private val index = listOf("../app/src/debug/assets/databases/finder-en.db", "app/src/debug/assets/databases/finder-en.db")
        .map(::File).firstOrNull { it.exists() }

    private fun floats(b: ByteArray?): FloatArray {
        if (b == null) return FloatArray(0)
        val fb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
        return FloatArray(fb.remaining()).also { fb.get(it) }
    }

    private fun open(): Connection? {
        val f = index ?: return null
        val c = DriverManager.getConnection("jdbc:sqlite:${f.path}")
        val has = c.createStatement().executeQuery("SELECT count(*) FROM sqlite_master WHERE name = 'e5_check'").use { it.next(); it.getInt(1) }
        return if (has == 1) c else { c.close(); null }
    }

    private fun load(c: Connection): Pair<E5Tokenizer, E5Encoder> {
        val pieces = ArrayList<String>()
        val scores = ArrayList<Double>()
        val rowsW = ArrayList<FloatArray>()
        c.createStatement().executeQuery("SELECT piece, score, scale, vec FROM e5_piece ORDER BY id").use { r ->
            while (r.next()) {
                pieces.add(r.getString(1)); scores.add(r.getDouble(2))
                val s = r.getFloat(3); val v = r.getBytes(4)
                rowsW.add(FloatArray(v.size) { v[it] * s })
            }
        }
        class Row(val rows: Int, val cols: Int, val w: ByteArray?, val scale: FloatArray, val bias: FloatArray)
        val rows = HashMap<String, Row>()
        c.createStatement().executeQuery("SELECT name, rows, cols, w, scale, bias FROM e5_weight").use { r ->
            while (r.next()) rows[r.getString(1)] = Row(r.getInt(2), r.getInt(3), r.getBytes(4), floats(r.getBytes(5)), floats(r.getBytes(6)))
        }
        fun lin(n: String) = rows.getValue(n).let { E5Linear(it.rows, it.cols, it.w!!, it.scale, it.bias) }
        val layers = (0 until 12).map { i ->
            E5Layer(lin("$i.q"), lin("$i.k"), lin("$i.v"), lin("$i.o"), lin("$i.f1"), lin("$i.f2"),
                rows.getValue("$i.ln1").scale, rows.getValue("$i.ln1").bias, rows.getValue("$i.ln2").scale, rows.getValue("$i.ln2").bias)
        }
        val w = E5Weights(rows.getValue("pos").bias, rows.getValue("type").bias, rows.getValue("ln_e").scale, rows.getValue("ln_e").bias, layers) { rowsW[it] }
        return E5Tokenizer(pieces, scores.toDoubleArray()) to E5Encoder(w)
    }

    @Test fun tokensAndVectorsMatchTheReference() {
        val c = open()
        assumeTrue("no Find a passage index with the e5 model built", c != null)
        c!!.use {
            val (tok, enc) = load(it)
            var n = 0
            it.createStatement().executeQuery("SELECT text, ids, vec FROM e5_check ORDER BY id").use { r ->
                while (r.next()) {
                    val text = r.getString(1)
                    val want = r.getString(2).split(' ').map(String::toInt)
                    val ids = tok.encode("query: $text")
                    assertEquals(want, ids.toList(), "tokens of \"$text\"")
                    val ref = floats(r.getBytes(3))
                    val t0 = System.nanoTime()
                    val v = enc.encode(ids)
                    val ms = (System.nanoTime() - t0) / 1e6
                    var cos = 0.0
                    for (d in v.indices) cos += v[d] * ref[d]
                    assertTrue(cos > 0.9995, "vector of \"$text\": cosine $cos")
                    println("e5 \"$text\": ${ids.size} tokens, ${"%.1f".format(ms)} ms, cosine ${"%.6f".format(cos)}")
                    n++
                }
            }
            assertTrue(n >= 10)
        }
    }

    @Test fun erfIsAccurate() {
        for ((x, want) in listOf(0.0 to 0.0, 0.5 to 0.5204998778, 1.0 to 0.8427007929, -2.0 to -0.9953222650, 3.0 to 0.9999779095)) {
            assertTrue(abs(E5Encoder.erf(x) - want) < 2e-7, "erf($x)")
        }
    }
}
