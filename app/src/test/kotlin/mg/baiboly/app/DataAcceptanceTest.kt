package mg.baiboly.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import mg.baiboly.core.bible.Canon
import mg.baiboly.core.list.ServiceList
import mg.baiboly.core.ref.Passage
import mg.baiboly.data.AssetDatabases
import mg.baiboly.data.BibleRepository
import mg.baiboly.data.StudyRepository
import mg.baiboly.data.UserStore
import mg.baiboly.data.VerseRef
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Brief tasks 2, 10, 12 and 13 against the real bundled databases. */
@RunWith(AndroidJUnit4::class)
class DataAcceptanceTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dbs = AssetDatabases(ctx)
    private val bible = BibleRepository(dbs)

    @Test fun task2_textPipeline() {
        assertEquals(73, Canon.books.size) // 66 + 7 deuterocanonical
        val jn = bible.verses("mg1865", 43, 3, 16, 16).single()
        assertTrue(jn.text.startsWith("Fa toy izao no nitiavan’ Andriamanitra izao tontolo izao"), jn.text)
        val ps1 = bible.chapter("mg1865", 19, 1)
        assertEquals(6, ps1.verses.size)
        assertTrue(ps1.verses[0].text.startsWith("Sambatra ny olona"))
        // every translation answers John 3:16
        for (t in bible.translations) {
            assertTrue(bible.verses(t.id, 43, 3, 16, 16).single().text.isNotBlank(), t.id)
        }
        assertEquals(13, bible.translations.size)
        assertTrue(bible.verses("lsv", 43, 3, 16, 16).single().text.contains("God so loved the world"))
        // Catholic Bibles: 73 books, deuterocanonical books readable
        assertEquals(setOf("ncl_fr", "crampon", "webc", "dra"), bible.translations.filter { it.catholic }.map { it.id }.toSet())
        for (id in listOf("ncl_fr", "crampon", "webc", "dra")) {
            assertEquals(73, bible.chapterCounts(id).size, id)
            assertTrue(bible.verses(id, 67, 1, 1, 1).single().text.isNotBlank(), "$id Tobit 1:1")
        }
        assertEquals(66, bible.chapterCounts("kjv").size)
        assertTrue(bible.verses("kjv", 43, 3, 16, 16).single().text.startsWith("For God so loved"), "no ¶ marks")
        assertEquals(listOf("mg1865", "tdx"), bible.translations.filter { it.lang == "mg" }.map { it.id })
        assertTrue(bible.translations.none { it.id == "sbl_fr" })
        assertTrue(bible.verses("ncl_fr", 43, 3, 16, 16).single().text.contains("Dieu a tellement aimé le monde"))
        // Each text keeps its own chapter numbering: Malachi has 4 chapters in the KJV, 3 in Malagasy 1865.
        assertEquals(4, bible.chapterCounts("kjv")[39])
        assertEquals(3, bible.chapterCounts("mg1865")[39])
        assertEquals(6, bible.chapter("kjv", 39, 4).verses.size)
        // Catholic Esther keeps the Greek additions (16 chapters); 66-book Bibles have 10
        assertEquals(16, bible.chapterCounts("ncl_fr")[17])
        assertEquals(10, bible.chapterCounts("lsg1910")[17])
        // no soft hyphens left in the Tandroy text
        assertTrue(bible.verses("tdx", 43, 3, 16, 16).single().text.none { it == '\u00ad' })
        assertEquals(setOf("mg", "fr", "en"), bible.translations.map { it.lang }.toSet())
    }

    @Test fun task10_searchIgnoresAccents() {
        val hits = bible.search("mg1865", "masina")
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.any { it.text.contains("masìna") }, "masina should find masìna")
        assertTrue(bible.search("lsg1910", "eternel").any { it.text.contains("Éternel") })
    }

    /** Corrections to the 1865 transcription (tools/mg1865_fixes.py, tools/mg1865_corrections.tsv). */
    @Test fun mg1865_transcriptionCorrections() {
        fun v(b: Int, c: Int, n: Int) = bible.verses("mg1865", b, c, n, n).single().text
        // John 1:15 was cut off at "Izay avy" in the source
        assertTrue(v(43, 1, 15).endsWith("Izay avy ao aoriako dia efa tonga eo alohako, satria talohako Izy."), v(43, 1, 15))
        // Hosea 10:5 was cut off at "Fa ny olony mitomany azy," in the source
        assertTrue(v(28, 10, 5).endsWith("fa lasan-ko babo izany."), v(28, 10, 5))
        // Judges 11:27 was cut off at "fa miady amiko;" in the source
        assertTrue(v(7, 11, 27).endsWith("ny taranak’ i Amona anio."), v(7, 11, 27))
        // "masina" (holy) has no accent...
        assertTrue(v(43, 19, 36).contains("ny Soratra Masina hoe"), v(43, 19, 36))
        assertTrue(v(44, 9, 17).endsWith("ny Fanahy Masina ianao."), v(44, 9, 17))
        assertTrue(v(3, 19, 2).contains("Aoka ho masina ianareo, satria masina Aho"), v(3, 19, 2))
        assertTrue(v(3, 20, 7).startsWith("Dia manamasina ny tenanareo"), v(3, 20, 7))
        // ...but the polite "masìna ianao" (please) keeps it
        assertTrue(v(1, 12, 13).startsWith("Masìna ianao, lazao"), v(1, 12, 13))
        assertTrue(v(11, 17, 10).contains("Masìna hianao"), v(11, 17, 10))
        // and no other "masìna" is left anywhere
        val polite = Regex("[Mm]asìna,?\\s+h?ianao|[Mm]asìna,?\\s+h?ianareo")
        dbs.get("bible.db").rawQuery(
            "SELECT book, chapter, verse, text FROM verse WHERE translation='mg1865' AND text LIKE '%asìna%'", null,
        ).use { c ->
            while (c.moveToNext()) {
                val t = c.getString(3)
                assertTrue("asìna" !in polite.replace(t, ""), "${c.getInt(0)} ${c.getInt(1)}:${c.getInt(2)} $t")
            }
        }
        dbs.get("bible.db").rawQuery("SELECT count(*) FROM heading WHERE translation='mg1865' AND text LIKE '%asìna%'", null)
            .use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
    }

    @Test fun task13_studyData() {
        val study = StudyRepository(dbs)
        val v = study.verse(VerseRef(55, 2, 25))
        val ack = v.words.first { it.word == "acknowledging" }
        assertEquals("G1922", ack.strongs)
        assertEquals("ἐπίγνωσις", ack.lemma)
        val e = study.entry("G1922")!!
        assertEquals("epignosis", e.translit)
        assertTrue(e.definition!!.contains("recognition"))
        assertTrue(study.verseCount("G1922") > 10)
        assertTrue(study.versesWith("G1922").contains(VerseRef(55, 2, 25)))
        // Open Scriptures (approved CC-BY-SA): Hebrew script and the Greek gaps
        assertEquals("אֱלֹהִים", study.entry("H430")!!.lemma)
        assertEquals("ἑαυτοῦ", study.entry("G1438")!!.lemma)
        // Psalm 3: Malagasy verse 2 is KJV verse 1 (the title is Malagasy verse 1)
        assertEquals(VerseRef(19, 3, 1), study.verse(VerseRef(19, 3, 2)).kjv)
    }

    @Test fun task13b_originalText() {
        val study = StudyRepository(dbs)
        // Genesis 1:1 in Hebrew: בְּרֵאשִׁית בָּרָא אֱלֹהִים ..., right to left, with the parsing in words
        val gen = study.originalText(VerseRef(1, 1, 1))
        assertTrue(gen.hebrew)
        assertEquals("בָּרָא", gen.words[1].word)
        assertEquals("H1254", gen.words[1].strongs)
        assertTrue(gen.words[1].parsing!!.contains("Qal"), gen.words[1].parsing)
        assertEquals("H430", gen.words[2].strongs)
        // John 3:16 in Greek: ἠγάπησεν, aorist active indicative
        val jhn = study.originalText(VerseRef(43, 3, 16))
        assertTrue(!jhn.hebrew)
        val loved = jhn.words.first { it.strongs == "G25" }
        assertEquals("ἠγάπησεν", loved.word)
        assertEquals("verb, aorist active indicative, third person singular", loved.parsing)
        // the Textus Receptus words that Nestle-Aland lacks are flagged (Acts 8:37)
        assertTrue(study.originalText(VerseRef(44, 8, 37)).words.all { it.onlyInReceivedText })
        // the fuller lexicon, and Found N verses by the Greek or Hebrew word
        assertTrue(study.extendedEntry("G1922", null)!!.definition!!.contains("recognition"))
        assertTrue(study.extendedEntry("H430", "H0430G")!!.definition!!.isNotBlank())
        assertTrue(study.originalVerseCount("G1922") > 10)
        assertTrue(study.originalVersesWith("G1922").contains(VerseRef(55, 2, 25)))
        // a psalm's title is part of verse 1 (Malagasy verses 1 and 2): Psalm 3 begins "A psalm of David"
        assertEquals("מִזְמוֹר", study.originalText(VerseRef(19, 3, 1)).words.first().word)
        // Malagasy Exodus 7:26 is Exodus 8:1 in the KJV numbering (the Hebrew verse numbers, by TVTMS)
        assertEquals(VerseRef(2, 8, 1), study.mgToKjv(VerseRef(2, 7, 26)))
        assertEquals(VerseRef(2, 7, 26), study.kjvToMg(VerseRef(2, 8, 1)))
    }

    @Test fun task12_backupRoundTrip() {
        val a = UserStore(ctx)
        var l = a.createList("Fanompoana", "2026-11-22")
        l = l.add(listOf(Passage(43, 3, 16, 16), Passage(49, 2, 8, 9))).toggleSide(1)
        a.saveList(l)
        a.addNote(Passage(43, 3, 16, 16), "Fitiavana")
        a.addHighlight(Passage(19, 23, 1, 1), 3, 12, 0xFFFFE066.toInt())
        a.addHighlight(Passage(19, 23, 2, 4), null, null, 0xFF9BE59B.toInt())
        a.touchRecent(Passage(45, 5, 8, 8), 1000)
        val json = a.exportJson(JSONObject().put("list_id", l.id))
        val before = json.toString()

        // "fresh install": wipe and restore
        a.close()
        ctx.deleteDatabase("user.db")
        val b = UserStore(ctx)
        assertTrue(b.notes().isEmpty())
        val state = b.importJson(JSONObject(before))
        assertEquals(l.id, state.getLong("list_id"))
        val after = b.exportJson(JSONObject().put("list_id", l.id))
        for (t in UserStore.TABLES) assertEquals(json.getJSONArray(t).toString(), after.getJSONArray(t).toString(), t)
        val restored: ServiceList = b.loadList(l.id)!!
        assertEquals(l.items, restored.items)
        assertEquals(listOf(3 to 12), b.highlights().filter { it.charStart != null }.map { it.charStart to it.charEnd })
    }

    @Test fun library_crossRefs_dictionaries_places() {
        val lib = mg.baiboly.data.LibraryRepository(dbs, StudyRepository(dbs))
        // TSK cross-references for John 3:16
        val x = lib.crossRefs(43, 3, 16)
        assertTrue(x.isNotEmpty() && x.all { it.refs.isNotEmpty() }, x.toString())
        // Psalm numbering: KJV Psalm 3:1 is Malagasy Salamo 3:2 (the title is verse 1 there)
        assertEquals(Passage(19, 3, 2, 2), lib.osisToPassage("Ps.3.1"))
        assertEquals(Passage(19, 23, 1, 1), lib.osisToPassage("Ps.23.1")) // same numbering in Psalm 23
        assertEquals(Passage(1, 1, 1, 3), lib.osisToPassage("Gen.1.1-Gen.1.3"))
        // dictionaries
        assertEquals(setOf("easton", "nave", "martin"), lib.sources.map { it.id }.toSet())
        val jerusalem = lib.entry("easton", "Jerusalem")!!
        val parts = lib.markup(jerusalem.body)
        assertTrue(parts.any { it is mg.baiboly.data.Markup.Ref }, "Easton entries link to verses")
        assertTrue(lib.search("easton", "jerus").first().startsWith("JERUSALEM"))
        assertTrue(lib.search("martin", "bouffi").isNotEmpty(), "French glossary")
        assertTrue(lib.search("nave", "prayer").isNotEmpty())
        // places
        assertTrue(lib.places.size > 1000)
        val exodus14 = lib.placesIn(2, 14).map { it.name }
        assertTrue(exodus14.any { it.contains("Red Sea") || it.contains("Pi-hahiroth") || it.contains("Baal-zephon") }, exodus14.toString())
        val jer = lib.places.first { it.name == "Jerusalem" }
        // map weight and timeline: Jerusalem is the most named place, in every period from the patriarchs (Gen 14 Salem aside) to the church
        assertEquals("Jerusalem", lib.places.first().name)
        assertTrue(jer.mentions > 500)
        assertTrue(jer.periods and (1 shl 7) != 0 && jer.periods and (1 shl 8) != 0, "Jerusalem in the Gospels and Acts")
        assertTrue(jer.periodMentions[7] > 50)
        val ephesus = lib.places.first { it.displayName == "Ephesus" }
        assertEquals(1 shl 8, ephesus.periods, "Ephesus only in the early church")
        assertTrue(jer.lat in 31.7..31.8 && jer.lon in 35.2..35.3)
        assertTrue(lib.versesOf(jer.id).size > 500)
    }
}
