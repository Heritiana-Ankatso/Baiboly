package mg.baiboly.data

import mg.baiboly.core.finder.FinderEngine
import mg.baiboly.core.finder.FinderUnit
import mg.baiboly.core.finder.Section
import mg.baiboly.core.finder.SectionIndex
import mg.baiboly.core.finder.StaticEncoder
import mg.baiboly.core.finder.UnitIndex
import mg.baiboly.core.finder.WordPiece

/** The finder's index in memory: the engine over the passages, and the encoder that turns a description into a vector. */
class FinderModel(val engine: FinderEngine, val encoder: StaticEncoder, val units: Int)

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
        return FinderModel(FinderEngine(UnitIndex(units, vectors, dim, scale), sections), encoder, n).also { model = it }
    }

    /** Frees the memory (the index is about 20 MB once loaded). */
    @Synchronized fun unload() { model = null }
}
