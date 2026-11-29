package mg.baiboly.core.finder

import mg.baiboly.core.text.TextNorm

/**
 * Everyday English words and the words the English Bibles use for the same thing, so that a description told the way
 * people retell a story still meets the text: "That guy whose hair got stuck on a tree" against "Absalom's head got
 * caught in the oak" (2 Sam 18:9). Used only for English descriptions and only by the word search; the meaning search
 * reads the description as typed.
 *
 * The added words count for [WEIGHT] of a word typed, and are never listed as "words in common". Keep entries plain
 * vocabulary (no names of passages or people), so they help every story. Measured with the headings and the small
 * words in tools/finder (see FinderEngine).
 */
object QueryExpansion {
    const val WEIGHT = 0.6

    private val table: Map<String, List<String>> = buildMap {
        fun add(words: String, bible: String) {
            val b = bible.split(' ').filter { it.isNotEmpty() }
            for (w in words.split(',')) put(w.trim(), b)
        }
        add("tree,trees", "oak terebinth sycamore fig cedar palm olive tamarisk branches bough")
        add("stuck", "caught entangled fastened")
        add("guy,guys,dude,fellow,bloke", "man men")
        add("kid,kids", "child children boy son")
        add("baby", "child infant babe")
        add("mom,mum,mommy", "mother")
        add("dad,daddy", "father")
        add("boat", "ship vessel")
        add("killed,murdered", "slew struck")
        add("kill,murder", "slay strike")
        add("died", "dead death")
        add("hanged,hanging,hung", "hanging hanged hung")
        add("burned,burnt", "fire")
        add("swallowed", "swallow fish")
        add("whale", "fish")
        add("talking", "spoke speak")
        add("talked", "spoke")
        add("ill", "sick illness disease")
        add("cured", "healed restored")
        add("paralyzed,paralysed", "paralytic lame")
        add("lame", "crippled")
        add("leper,lepers", "leprosy leprous")
        add("crowd", "multitude")
        add("rich", "wealthy riches")
        add("poor", "needy")
        add("money", "silver coins")
        add("coin,coins", "drachma denarius silver")
        add("party,feast", "feast banquet wedding")
        add("wedding", "marriage bridegroom")
        add("soldier,soldiers", "army")
        add("army", "host troops")
        add("fight,battle", "battle war fought")
        add("giant", "gigantic anakim")
        add("rock", "stone stones")
        add("jail,prison", "prison dungeon")
        add("chains", "bonds fetters")
        add("storm", "wind tempest")
        add("lake", "sea waters")
        add("ladder,stairway", "ladder stairway")
        add("dream,dreams", "dreamed vision")
        add("devil", "satan")
        add("demon,demons", "spirits unclean")
        add("ghost", "spirit")
        add("bread", "loaves")
        add("sheep", "flock lamb")
        add("brothers", "brethren")
        add("roof", "housetop")
        add("pit,hole", "pit cistern")
        add("furnace,oven", "furnace")
        add("statue,idol", "image idol statue")
        add("snake", "serpent")
        add("brass", "bronze")
        add("horns", "trumpets rams")
        add("balcony,windows", "window lattice")
        add("thrown,pushed,tossed", "throw threw thrown")
        add("throw,push", "throw cast")
        add("eaten", "ate devoured")
    }

    /**
     * Small words of English descriptions that say nothing about which passage is meant ("her", "got", "down", "story"),
     * left out of the word search and the headings: rarer than the 8% cut, they still matched at random ("her" in
     * Proverbs 5 for a woman thrown from a window). Nouns such as "woman" and "man" stay: they tell what the story is about.
     */
    private val stop: Set<String> = (
        "the a an of and to in is was were be been being that this these those it its for on with as by at from or are who whom " +
            "whose what which where when does did do done his her hers him he she they them their theirs i me my you your we us " +
            "our not but have has had said says say unto about into onto out up down over under off go goes went gone going get " +
            "got gets come came comes one some any all there here then than so if no yes very just also story passage verse " +
            "bible book chapter remember tell told find someone somebody thing things old new testament"
        ).split(' ').filter { it.isNotEmpty() }.toSet()

    /**
     * The books a description limits itself to: "in the Old Testament" (Genesis-Malachi) or "the New Testament"
     * (Matthew-Revelation), in English, French or Malagasy; null when it names neither.
     */
    fun books(query: String): IntRange? {
        val n = " " + TextNorm.norm(query).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }.joinToString(" ") + " "
        return when {
            " old testament " in n || " ancien testament " in n || " testamenta taloha " in n -> 1..39
            " new testament " in n || " nouveau testament " in n || " testamenta vaovao " in n -> 40..66
            else -> null
        }
    }

    /**
     * The meaningful words of an English [query] (weight 1, small words left out) and the Bible's words for them
     * (weight [WEIGHT]), normalised as the texts' index.
     */
    fun expand(query: String): Map<String, Double> {
        val words = TextNorm.norm(query).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 2 && it !in stop }.distinct()
        val out = LinkedHashMap<String, Double>()
        for (w in words) out[w] = 1.0
        for (w in words) for (e in table[w].orEmpty()) out.putIfAbsent(e, WEIGHT)
        return out
    }
}
