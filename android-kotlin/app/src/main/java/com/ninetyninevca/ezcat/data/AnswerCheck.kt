package com.ninetyninevca.ezcat.data

import kotlin.math.abs

/**
 * Answer matching, ported from the React Native adapter.
 *
 * One addition: about two thirds of the MCQs in cat_questions.db store their answer as
 * "Option 3" or "Option D: All of the above" rather than a bare letter. The original
 * matcher could not resolve those, so a correct pick on them was scored as wrong.
 * [extractCorrectKey] now maps "Option N" to the N-th option and "Option X" to label X.
 */
object AnswerCheck {

    private val optionNumber = Regex("^option\\s*(\\d+)\\b", RegexOption.IGNORE_CASE)
    private val optionLetter = Regex("^option\\s*([a-z])\\b", RegexOption.IGNORE_CASE)

    fun extractCorrectKey(correctAnswer: String?, options: List<QuestionOption>): String {
        if (correctAnswer.isNullOrBlank()) return ""
        val trimmed = correctAnswer.trim()
        val upper = trimmed.uppercase()

        // 1. Direct label match ("A", "B" …)
        options.firstOrNull { it.key.equals(trimmed, ignoreCase = true) }?.let { return it.key }

        // 2. "Option 3" → third option, "Option D: …" → D
        optionNumber.find(trimmed)?.let { m ->
            val n = m.groupValues[1].toInt()
            if (n in 1..options.size) return options[n - 1].key
        }
        optionLetter.find(trimmed)?.let { m ->
            val l = m.groupValues[1].uppercase()
            options.firstOrNull { it.key.equals(l, ignoreCase = true) }?.let { return it.key }
        }

        // 3. Prefix match ("C) 10.4%", "B. 91", "Choice A")
        for (opt in options) {
            val k = opt.key.uppercase()
            if (upper.startsWith("$k)") || upper.startsWith("$k.") || upper.startsWith("$k -") ||
                upper.startsWith("$k:") || upper.startsWith("CHOICE $k")
            ) return opt.key
        }

        // 4. Normalised option-text match
        val normCorr = normalize(trimmed)
        if (normCorr.isNotEmpty()) {
            options.firstOrNull { normalize(it.text).let { t -> t.isNotEmpty() && t == normCorr } }
                ?.let { return it.key }
        }
        return trimmed
    }

    private fun normalize(str: String): String =
        str.replace(Regex("^(choice\\s+)?[a-d][.):\\-]\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^\\([a-d]\\)\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[^a-zA-Z0-9]"), "")
            .lowercase()

    /** TITA checker: plain numbers, units ("40 days"), currency ("Rs. 6,000"), ratios, text. */
    fun checkTITA(userAnswer: String?, correctAnswer: String?): Boolean {
        if (userAnswer.isNullOrBlank() || correctAnswer.isNullOrBlank()) return false
        val u = userAnswer.trim().lowercase().replace(",", "")
        val c = correctAnswer.trim().lowercase().replace(",", "")
        if (u == c) return true
        val nu = normalize(u)
        val nc = normalize(c)
        if (nu.isNotEmpty() && nu == nc) return true
        val num = Regex("-?\\d+(\\.\\d+)?")
        val uv = num.find(u)?.value?.toDoubleOrNull()
        val cv = num.find(c)?.value?.toDoubleOrNull()
        return uv != null && cv != null && abs(uv - cv) < 1e-5
    }

    fun checkMCQ(selectedKey: String?, correctAnswer: String?, options: List<QuestionOption>): Boolean {
        if (selectedKey.isNullOrBlank()) return false
        val target = extractCorrectKey(correctAnswer, options)
        if (selectedKey.equals(target, ignoreCase = true)) return true
        val selected = options.firstOrNull { it.key.equals(selectedKey, ignoreCase = true) } ?: return false
        return normalize(selected.text) == normalize(correctAnswer ?: "")
    }

    fun isCorrect(q: Question, answer: String?): Boolean =
        if (q.isTITA) checkTITA(answer, q.rawCorrectAnswer) else checkMCQ(answer, q.rawCorrectAnswer, q.options)
}
