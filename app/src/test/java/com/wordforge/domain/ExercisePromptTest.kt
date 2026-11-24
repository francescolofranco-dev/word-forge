package com.wordforge.domain

import com.wordforge.data.LearningItemType
import com.wordforge.data.VerbConjugation
import com.wordforge.data.Word
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExercisePromptTest {
    @Test
    fun mixedItemsKeepSavedMeaningsAndVerbTensesWithAllSixForms() {
        val term = word("banco", "a \"bench\"\n(in a park)")
        val conjugation = VerbConjugation(
            tense = "pretérito perfecto simple",
            yo = "tuve", tu = "tuviste", elEllaUsted = "tuvo",
            nosotros = "tuvimos", vosotros = "tuvisteis", ellosEllasUstedes = "tuvieron",
        )
        val past = word("tener", "unused meaning").copy(
            itemType = LearningItemType.VERB_CONJUGATION,
            verbConjugation = conjugation,
        )
        val present = past.copy(id = "present", verbConjugation = VerbConjugation(
            tense = "presente de indicativo",
            yo = "tengo", tu = "tienes", elEllaUsted = "tiene",
            nosotros = "tenemos", vosotros = "tenéis", ellosEllasUstedes = "tienen",
        ))

        val prompt = buildExercisePrompt(listOf(term, past, present))
        val contents = studyItems(prompt)

        assertTrue(prompt.contains("one exercise at a time"))
        assertEquals(3, contents.length())
        val vocabulary = contents.getJSONObject(0)
        assertEquals("banco", vocabulary.getString("term"))
        assertEquals(term.meaning, vocabulary.getString("meaning"))
        assertEquals(2, vocabulary.length())
        val verb = contents.getJSONObject(1)
        assertEquals("tener", verb.getString("infinitive"))
        assertEquals(conjugation.tense, verb.getString("tense"))
        assertFalse(verb.has("meaning"))
        val forms = verb.getJSONObject("forms")
        assertEquals(6, forms.length())
        conjugation.rows().forEach { row -> assertEquals(row.form, forms.getString(row.person)) }
        assertEquals("presente de indicativo", contents.getJSONObject(2).getString("tense"))
    }

    @Test
    fun verbsWithoutSavedFormsStillProduceUsableStudyItems() {
        val missing = word("ser", "").copy(itemType = LearningItemType.VERB_CONJUGATION)
        val partial = missing.copy(
            word = "ir",
            verbConjugation = VerbConjugation.Empty.copy(tense = "presente de indicativo", yo = "voy"),
        )

        val contents = studyItems(buildExercisePrompt(listOf(missing, partial)))

        val infinitive = contents.getJSONObject(0)
        assertEquals("ser", infinitive.getString("infinitive"))
        assertFalse(infinitive.has("tense"))
        assertFalse(infinitive.has("forms"))
        val forms = contents.getJSONObject(1).getJSONObject("forms")
        assertEquals(1, forms.length())
        assertEquals("voy", forms.getString("Yo"))
    }

    private fun word(term: String, meaning: String) =
        Word(word = term, meaning = meaning, nextPromptAt = 1, createdAt = 1)

    private fun studyItems(prompt: String) = JSONArray(prompt.substringAfter("Study items (JSON)\n"))
}
