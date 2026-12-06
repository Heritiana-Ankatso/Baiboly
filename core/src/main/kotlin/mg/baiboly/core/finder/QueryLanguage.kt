package mg.baiboly.core.finder

import mg.baiboly.core.text.TextNorm

/**
 * A rough guess of the language of a description, from its small words. The finder's meaning model reads English only:
 * a French or Malagasy description is searched by its words alone, because English vectors of foreign words are noise.
 * No marker either way counts as English (names, references and single words carry no language).
 */
object QueryLanguage {
    private val english = setOf(
        "the", "of", "and", "to", "in", "is", "that", "who", "where", "about", "was", "were", "for", "it", "with", "as", "his", "her", "he",
        "she", "they", "i", "you", "we", "a", "an", "on", "by", "at", "from", "which", "what", "when", "not", "but", "this", "there", "does",
        "do", "did", "are", "be", "been", "has", "have", "had", "said", "says", "about", "remember", "story", "passage", "verse",
    )
    private val french = setOf(
        "le", "la", "les", "des", "du", "un", "une", "est", "qui", "où", "ou", "dans", "pour", "sur", "avec", "de", "que", "et", "à", "au", "aux",
        "il", "elle", "ils", "ce", "cette", "ces", "son", "sa", "ses", "je", "tu", "nous", "vous", "ne", "pas", "par", "sont", "était",
        "comment", "quel", "quelle", "histoire", "verset", "dit", "parle", "souviens", "en", "lors", "cela", "aussi", "toujours", "sans",
        "l", "d", "qu", "n", "j", "c", "soyez", "priez",
    )
    private val malagasy = setOf(
        "ny", "sy", "ary", "izay", "fa", "tamin", "ao", "no", "dia", "ho", "amin", "an", "ka", "teo", "inona", "iza", "aiza", "izany", "izy",
        "ireo", "mba", "tsy", "misy", "hoe", "nanao", "namaky", "andalana", "tantara", "baiboly", "fahatsiarovana",
        "i", "ilay", "lehilahy", "vehivavy", "zazalahy", "zazavavy", "nisy", "azy", "aho", "ahy", "ianao", "anao", "hoy", "raha", "rehefa",
        "avy", "teny", "tany", "ireny", "olona", "nandritra", "teo", "tao", "nefa", "koa", "satria", "mbola", "efa", "taorian", "nankany",
    )

    /** A word in two lists ("an": English and Malagasy; "i": English and Malagasy "an'i") says nothing about the language. */
    private val shared: Set<String> = (english intersect malagasy) + (english intersect french) + (french intersect malagasy)

    private val malagasyJoin = Regex("\\p{L}+'(i|ny)(?![\\p{L}])")

    /** "en", "fr" or "mg". */
    fun guess(query: String): String {
        val words = TextNorm.norm(query).split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
        val en = words.count { it in english && it !in shared }
        val fr = words.count { it in french && it !in shared }
        // Malagasy joins a word to the article "i" or "ny" with an apostrophe (an'i Jesosy, amin'ny, zanak'i): a sure sign
        val mg = words.count { it in malagasy && it !in shared } + malagasyJoin.findAll(TextNorm.norm(query)).count()
        return when {
            fr > en && fr >= mg -> "fr"
            mg > en && mg > fr -> "mg"
            else -> "en"
        }
    }
}
