package mg.baiboly.data

import android.database.sqlite.SQLiteDatabase
import mg.baiboly.core.finder.CitedPassage
import mg.baiboly.core.finder.DescriptionIndex
import mg.baiboly.core.finder.E5Encoder
import mg.baiboly.core.finder.E5Layer
import mg.baiboly.core.finder.E5Linear
import mg.baiboly.core.finder.E5Tokenizer
import mg.baiboly.core.finder.E5Weights
import mg.baiboly.core.finder.FinderEngine
import mg.baiboly.core.finder.FinderUnit
import mg.baiboly.core.finder.Section
import mg.baiboly.core.finder.SectionIndex
import mg.baiboly.core.finder.StaticEncoder
import mg.baiboly.core.finder.UnitIndex
import mg.baiboly.core.finder.WordPiece

/**
 * The finder's index in memory: the engine over the passages, the static encoder (English) and, from data-16, the
 * multilingual meaning model ([e5], English and French) that turn a description into vectors.
 */
class FinderModel(val engine: FinderEngine, val encoder: StaticEncoder, val units: Int, val e5: E5Model? = null)

/** multilingual-e5-small: a description's vector ("query: " + text). */
class E5Model(private val tokenizer: E5Tokenizer, private val encoder: E5Encoder) {
    fun encode(text: String): FloatArray? = if (text.isBlank()) null else encoder.encode(tokenizer.encode("query: $text"))
}

/**
 * Reads finder-en.db (an optional download, tools/finder/build_finder.py): about 47,000 passages as references with
 * their vectors, and the static embedding model. No Bible text is in it. Loading takes a moment: call from a
 * background thread; the result is kept.
 */
class FinderRepository(private val dbs: AssetDatabases) {
    companion object { const val FILE = "finder-en.db" }

    @Volatile private var model: FinderModel? = null

    /** The index is on the phone, readable, and this build of the app offers it. */
    fun isInstalled(): Boolean = dbs.catalogue.pack(FILE) != null && dbs.isUsable(FILE)

    @Synchronized
    fun load(): FinderModel {
        model?.let { return it }
        val db = dbs.get(FILE)
        val meta = db.rawQuery("SELECT key, value FROM meta", null).use { c -> buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1)) } }
        val dim = meta.getValue("dim").toInt()
        val scale = meta.getValue("vec_scale").toFloat()
        val n = meta.getValue("units").toInt()
        val units = ArrayList<FinderUnit>(n)
        val vectors = ByteArray(n * dim)
        db.rawQuery("SELECT kind, book, chapter, v1, v2, vec FROM unit ORDER BY id", null).use { c ->
            var i = 0
            while (c.moveToNext()) {
                units.add(FinderUnit(c.getInt(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4)))
                System.arraycopy(c.getBlob(5), 0, vectors, i * dim, dim)
                i++
            }
        }
        val vocab = HashMap<String, Int>(40_000)
        db.rawQuery("SELECT id, piece FROM token", null).use { c -> while (c.moveToNext()) vocab[c.getString(1)] = c.getInt(0) }
        val pieces = vocab.size
        val rows = ByteArray(pieces * dim)
        val scales = FloatArray(pieces)
        db.rawQuery("SELECT id, scale, v FROM emb ORDER BY id", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                scales[id] = c.getFloat(1)
                System.arraycopy(c.getBlob(2), 0, rows, id * dim, dim)
            }
        }
        val encoder = StaticEncoder(WordPiece(vocab, meta.getValue("unk_id").toInt()), rows, scales, dim)
        // the section headings came with data-15; an older index has none and searches without them
        val sections = if (!meta.containsKey("sections")) SectionIndex.NONE else SectionIndex(
            db.rawQuery("SELECT book, chapter, v1, v2, title FROM section ORDER BY book, chapter, v1", null).use { c ->
                buildList { while (c.moveToNext()) add(Section(c.getInt(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getString(4))) }
            },
        )
        // the multilingual meaning model came with data-16; an older index searches without it
        val e5 = if (!meta.containsKey("e5_model")) null else loadE5(db, meta, units)
        val descriptions = if (!meta.containsKey("e5_desc_scale")) null else loadDescriptions(db, meta)
        val engine = FinderEngine(UnitIndex(units, vectors, dim, scale), sections, e5?.first, descriptions)
        return FinderModel(engine, encoder, n, e5?.second).also { model = it }
    }

    private fun loadDescriptions(db: SQLiteDatabase, meta: Map<String, String>): DescriptionIndex {
        val dim = meta.getValue("e5_dim").toInt()
        val n = db.rawQuery("SELECT count(*) FROM e5_desc", null).use { c -> c.moveToFirst(); c.getInt(0) }
        val vectors = ByteArray(n * dim)
        val cited = ArrayList<List<CitedPassage>>(n)
        db.rawQuery("SELECT id, vec, refs FROM e5_desc ORDER BY id", null).use { c ->
            while (c.moveToNext()) {
                System.arraycopy(c.getBlob(1), 0, vectors, c.getInt(0) * dim, dim)
                cited.add(c.getString(2).split(' ').filter { it.isNotEmpty() }.map { r ->
                    val (b, ch, v1, v2) = r.split('.').map(String::toInt)
                    CitedPassage(b, ch, v1, v2)
                })
            }
        }
        return DescriptionIndex(vectors, dim, meta.getValue("e5_desc_scale").toFloat(), cited)
    }

    private fun loadE5(db: SQLiteDatabase, meta: Map<String, String>, units: List<FinderUnit>): Pair<UnitIndex, E5Model> {
        val dim = meta.getValue("e5_dim").toInt()
        val vectors = ByteArray(units.size * dim)
        db.rawQuery("SELECT id, vec FROM e5_unit ORDER BY id", null).use { c ->
            while (c.moveToNext()) System.arraycopy(c.getBlob(1), 0, vectors, c.getInt(0) * dim, dim)
        }
        val index = UnitIndex(units, vectors, dim, meta.getValue("e5_vec_scale").toFloat())
        val pieces = ArrayList<String>()
        val scores = ArrayList<Double>()
        db.rawQuery("SELECT piece, score FROM e5_piece ORDER BY id", null).use { c ->
            while (c.moveToNext()) { pieces.add(c.getString(0)); scores.add(c.getDouble(1)) }
        }
        fun floats(b: ByteArray?): FloatArray {
            if (b == null) return FloatArray(0)
            val bb = java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
            return FloatArray(bb.remaining()).also { bb.get(it) }
        }
        class Row(val rows: Int, val cols: Int, val w: ByteArray?, val scale: FloatArray, val bias: FloatArray)
        val rows = HashMap<String, Row>()
        db.rawQuery("SELECT name, rows, cols, w, scale, bias FROM e5_weight", null).use { c ->
            while (c.moveToNext()) rows[c.getString(0)] = Row(c.getInt(1), c.getInt(2), c.getBlob(3), floats(c.getBlob(4)), floats(c.getBlob(5)))
        }
        fun lin(name: String): E5Linear = rows.getValue(name).let { E5Linear(it.rows, it.cols, it.w!!, it.scale, it.bias) }
        val layers = (0 until 12).map { i ->
            E5Layer(
                lin("$i.q"), lin("$i.k"), lin("$i.v"), lin("$i.o"), lin("$i.f1"), lin("$i.f2"),
                rows.getValue("$i.ln1").scale, rows.getValue("$i.ln1").bias, rows.getValue("$i.ln2").scale, rows.getValue("$i.ln2").bias,
            )
        }
        // a description needs a dozen of the 36,000 word rows: read them from the database when asked
        val wordRow = { id: Int ->
            db.rawQuery("SELECT scale, vec FROM e5_piece WHERE id = ?", arrayOf(id.toString())).use { c ->
                c.moveToFirst()
                val sc = c.getFloat(0)
                val v = c.getBlob(1)
                FloatArray(v.size) { v[it] * sc }
            }
        }
        val weights = E5Weights(rows.getValue("pos").bias, rows.getValue("type").bias, rows.getValue("ln_e").scale, rows.getValue("ln_e").bias, layers, wordRow)
        return index to E5Model(E5Tokenizer(pieces, scores.toDoubleArray()), E5Encoder(weights))
    }

    /** Frees the memory (the index is about 20 MB once loaded). */
    @Synchronized fun unload() { model = null }
}
