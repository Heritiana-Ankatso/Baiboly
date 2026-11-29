package mg.baiboly.core.finder

import java.text.Normalizer

/**
 * The BERT "uncased" tokenizer of the finder's embedding model (potion-base-8M), as the Python `tokenizers` library
 * applies it: clean the text, put spaces around Chinese characters, lowercase, strip accents, split at spaces and
 * punctuation, then cut each word into the longest word pieces found in [vocab] ("##" marks a continuation). A word
 * with a piece that is not in the vocabulary, or longer than 100 letters, becomes one [unkId]. No [CLS] / [SEP].
 */
class WordPiece(private val vocab: Map<String, Int>, private val unkId: Int) {

    fun tokenize(text: String): IntArray {
        val out = ArrayList<Int>()
        for (word in words(normalize(text))) pieces(word, out)
        return out.toIntArray()
    }

    private fun normalize(s: String): String {
        val sb = StringBuilder(s.length + 8)
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i)
            i += Character.charCount(cp)
            if (cp == 0 || cp == 0xFFFD || isControl(cp)) continue
            when {
                isWhitespace(cp) -> sb.append(' ')
                isCjk(cp) -> sb.append(' ').appendCodePoint(cp).append(' ')
                else -> sb.appendCodePoint(cp)
            }
        }
        val lower = sb.toString().lowercase()
        val d = Normalizer.normalize(lower, Normalizer.Form.NFD)
        val out = StringBuilder(d.length)
        var j = 0
        while (j < d.length) {
            val cp = d.codePointAt(j)
            j += Character.charCount(cp)
            if (Character.getType(cp) != Character.NON_SPACING_MARK.toInt()) out.appendCodePoint(cp)
        }
        return out.toString()
    }

    /** Split at whitespace; each punctuation character is a word of its own. */
    private fun words(s: String): List<String> {
        val out = ArrayList<String>()
        val cur = StringBuilder()
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i)
            i += Character.charCount(cp)
            when {
                cp == ' '.code -> { if (cur.isNotEmpty()) { out.add(cur.toString()); cur.setLength(0) } }
                isPunctuation(cp) -> {
                    if (cur.isNotEmpty()) { out.add(cur.toString()); cur.setLength(0) }
                    out.add(String(Character.toChars(cp)))
                }
                else -> cur.appendCodePoint(cp)
            }
        }
        if (cur.isNotEmpty()) out.add(cur.toString())
        return out
    }

    private fun pieces(word: String, out: MutableList<Int>) {
        val chars = word.codePointCount(0, word.length)
        if (chars > MAX_WORD) { out.add(unkId); return }
        val found = ArrayList<Int>()
        var start = 0
        while (start < word.length) {
            var end = word.length
            var hit = -1
            var hitEnd = -1
            while (end > start) {
                val piece = (if (start > 0) "##" else "") + word.substring(start, end)
                val id = vocab[piece]
                if (id != null) { hit = id; hitEnd = end; break }
                end = word.offsetByCodePoints(end, -1)
            }
            if (hit < 0) { out.add(unkId); return }
            found.add(hit)
            start = hitEnd
        }
        out.addAll(found)
    }

    private fun isWhitespace(cp: Int) = cp == ' '.code || cp == '\t'.code || cp == '\n'.code || cp == '\r'.code ||
        Character.getType(cp) == Character.SPACE_SEPARATOR.toInt()

    private fun isControl(cp: Int): Boolean {
        if (cp == '\t'.code || cp == '\n'.code || cp == '\r'.code) return false
        val t = Character.getType(cp)
        return t == Character.CONTROL.toInt() || t == Character.FORMAT.toInt()
    }

    private fun isPunctuation(cp: Int): Boolean {
        if (cp in 33..47 || cp in 58..64 || cp in 91..96 || cp in 123..126) return true
        return when (Character.getType(cp)) {
            Character.CONNECTOR_PUNCTUATION.toInt(), Character.DASH_PUNCTUATION.toInt(), Character.START_PUNCTUATION.toInt(),
            Character.END_PUNCTUATION.toInt(), Character.INITIAL_QUOTE_PUNCTUATION.toInt(), Character.FINAL_QUOTE_PUNCTUATION.toInt(),
            Character.OTHER_PUNCTUATION.toInt() -> true
            else -> false
        }
    }

    private fun isCjk(cp: Int) = cp in 0x4E00..0x9FFF || cp in 0x3400..0x4DBF || cp in 0x20000..0x2A6DF || cp in 0x2A700..0x2B73F ||
        cp in 0x2B740..0x2B81F || cp in 0x2B820..0x2CEAF || cp in 0xF900..0xFAFF || cp in 0x2F800..0x2FA1F

    private companion object { const val MAX_WORD = 100 }
}
