package com.wordforge.domain

import com.wordforge.data.LearningItemType
import com.wordforge.data.Word
import org.json.JSONArray
import org.json.JSONObject

internal fun buildExercisePrompt(items: List<Word>): String = buildString {
    appendLine("Act as my Spanish tutor. Use the study items below as reference data.")
    appendLine()
    appendLine("Give me one exercise at a time and wait for my answer before revealing the solution.")
    appendLine("Cover every item before repeating any. After each answer, give a brief explanation and correct any mistakes.")
    appendLine()
    appendLine("For vocabulary, use translation, fill-in-the-blank, or sentence-writing exercises that practice the saved meaning.")
    appendLine("For verbs with a saved tense, ask for a conjugated form in that tense, name the subject and tense, and vary the subject across exercises. Use the saved forms to check answers when available.")
    appendLine("For verbs without a saved tense, practice the infinitive in context.")
    appendLine()
    appendLine("Start with the first exercise.")
    appendLine()
    appendLine("Study items (JSON)")
    append(JSONArray(items.map(::exerciseItem)).toString(2))
}

private fun exerciseItem(item: Word): JSONObject = when (item.itemType) {
    LearningItemType.SIMPLE_WORD -> JSONObject()
        .put("term", item.word)
        .put("meaning", item.meaning)

    LearningItemType.VERB_CONJUGATION -> JSONObject().apply {
        put("infinitive", item.word)
        item.verbConjugation?.let { verb ->
            put("tense", verb.tense.takeIf { it.isNotBlank() })
            val forms = verb.rows().filter { it.form.isNotBlank() }
            if (forms.isNotEmpty()) {
                put("forms", JSONObject(forms.associate { it.person to it.form }))
            }
        }
    }
}
