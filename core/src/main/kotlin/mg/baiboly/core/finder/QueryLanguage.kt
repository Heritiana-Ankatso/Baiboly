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
    )

    /** "en", "fr" or "mg". */
    fun guess(query: String): String {
        val words = TextNorm.norm(query).split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
        val en = words.count { it in english }
        val fr = words.count { it in french }
        val mg = words.count { it in malagasy }
        return when {
            fr > en && fr >= mg -> "fr"
            mg > en && mg > fr -> "mg"
            else -> "en"
        }
    }
}
