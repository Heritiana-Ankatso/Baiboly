package mg.baiboly.core

import mg.baiboly.core.finder.QueryLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class QueryLanguageTest {
    @Test fun eachLanguageIsRecognised() {
        assertEquals("en", QueryLanguage.guess("The man who climbed a tree to see Jesus."))
        assertEquals("en", QueryLanguage.guess("A kid kills a giant with a rock"))
        assertEquals("en", QueryLanguage.guess("I remember a story where an angel opens a prison"))
        assertEquals("fr", QueryLanguage.guess("Le bon Samaritain"))
        assertEquals("fr", QueryLanguage.guess("Un homme jeté aux lions pour la nuit"))
        assertEquals("mg", QueryLanguage.guess("Ilay lehilahy nianika hazo mba hahitany an'i Jesosy"))
        assertEquals("mg", QueryLanguage.guess("Ilay lehilahy nananika aviavy mba hahita an'i Jesosy"))
        assertEquals("mg", QueryLanguage.guess("Ilay vehivavy natsipy avy teo am-baravarankely"))
    }

    @Test fun aWordOfTwoLanguagesDecidesNothing() {
        // "an" is English and Malagasy, "i" English and Malagasy ("an'i"): before, they made this description English
        assertEquals("mg", QueryLanguage.guess("Zakaiosy nananika aviavy hizaha an'i Jesosy"))
    }
}
