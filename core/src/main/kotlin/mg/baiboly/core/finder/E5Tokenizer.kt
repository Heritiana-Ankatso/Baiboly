package mg.baiboly.core.finder

import java.text.Normalizer

/**
 * The tokenizer of multilingual-e5-small (SentencePiece Unigram) over the pieces kept in the index: NFKC, split at white
 * space, each word prefixed with "▁", then the Viterbi segmentation that maximises the sum of the pieces' scores;
 * a character no piece covers becomes <unk> (consecutive ones fused). Mirrors tools/finder/e5.py `Unigram`, which matches
 * the Hugging Face tokenizer on ~4,900 texts; the index carries reference ids (e5_check) that the tests compare.
 * Ids 0-3 are <s> <pad> </s> <unk>.
 */
class E5Tokenizer(pieces: List<String>, private val scores: DoubleArray) {
    private val ids = HashMap<String, Int>(pieces.size * 2).also { m -> pieces.forEachIndexed { i, p -> m[p] = i } }
    private val maxLen = pieces.maxOf { it.codePointCount(0, it.length) }
    private val bos = ids.getValue("<s>")
    private val eos = ids.getValue("</s>")
    private val unk = ids.getValue("<unk>")
    private val special = listOf("<s>", "<pad>", "</s>", "<unk>", "<mask>").mapNotNull { ids[it] }.toSet()
    private val unkScore = pieces.indices.filter { it !in special }.minOf { scores[it] } - 10.0

    /** "<s> pieces… </s>", at most [maxTokens] ids. */
    fun encode(text: String, maxTokens: Int = 128): IntArray {
        val out = ArrayList<Int>()
        out.add(bos)
        for (w in words(text)) out.addAll(word("▁" + w))
        val body = if (out.size > maxTokens - 1) out.subList(0, maxTokens - 1) else out
        return (body + eos).toIntArray()
    }

    private fun words(text: String): List<String> {
        val noZw = text.filter { it != '​' && it != '‌' && it != '‍' && it != '﻿' }
        val n = Normalizer.normalize(noZw, Normalizer.Form.NFKC)
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var i = 0
        while (i < n.length) {
            val cp = n.codePointAt(i)
            if (isSpace(cp)) {
                if (sb.isNotEmpty()) { out.add(sb.toString()); sb.setLength(0) }
            } else sb.appendCodePoint(cp)
            i += Character.charCount(cp)
        }
        if (sb.isNotEmpty()) out.add(sb.toString())
        return out
    }

    /** Python's str.isspace(), which tools/finder/e5.py splits on. */
    private fun isSpace(cp: Int): Boolean =
        Character.isWhitespace(cp) || Character.isSpaceChar(cp) || cp in 0x1c..0x1f || cp == 0x85

    private fun word(w: String): List<Int> {
        val cps = w.codePoints().toArray()
        val n = cps.size
        val best = DoubleArray(n + 1) { Double.NEGATIVE_INFINITY }
        val from = IntArray(n + 1) { -1 }
        val piece = IntArray(n + 1) { -1 }
        best[0] = 0.0
        for (i in 0 until n) {
            if (best[i] == Double.NEGATIVE_INFINITY) continue
            var single = false
            for (j in i + 1..minOf(n, i + maxLen)) {
                val pid = ids[String(cps, i, j - i)] ?: continue
                if (pid in special) continue
                val s = best[i] + scores[pid]
                if (s > best[j]) { best[j] = s; from[j] = i; piece[j] = pid }
                if (j == i + 1) single = true
            }
            if (!single) {
                val s = best[i] + unkScore
                if (s > best[i + 1]) { best[i + 1] = s; from[i + 1] = i; piece[i + 1] = unk }
            }
        }
        val rev = ArrayList<Int>()
        var j = n
        while (j > 0) { rev.add(piece[j]); j = from[j] }
        val out = ArrayList<Int>(rev.size)
        for (k in rev.indices.reversed()) {
            val p = rev[k]
            if (!(p == unk && out.isNotEmpty() && out.last() == unk)) out.add(p)
        }
        return out
    }
}
