package com.ninetyninevca.ezcat

import com.ninetyninevca.ezcat.data.AnswerCheck
import com.ninetyninevca.ezcat.data.ProgressRules
import com.ninetyninevca.ezcat.data.QuestionOption
import com.ninetyninevca.ezcat.ui.components.MathText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    private val opts = listOf(QuestionOption("A", "42"), QuestionOption("B", "41"), QuestionOption("C", "40"), QuestionOption("D", "All of the above"))

    @Test fun optionNumberAnswersResolve() {
        assertEquals("B", AnswerCheck.extractCorrectKey("Option 2", opts))
        assertEquals("D", AnswerCheck.extractCorrectKey("Option D: All of the above", opts))
        assertEquals("C", AnswerCheck.extractCorrectKey("C", opts))
        assertEquals("A", AnswerCheck.extractCorrectKey("A) 42", opts))
        assertTrue(AnswerCheck.checkMCQ("B", "Option 2", opts))
        assertFalse(AnswerCheck.checkMCQ("C", "Option 2", opts))
    }

    @Test fun titaMatching() {
        assertTrue(AnswerCheck.checkTITA("1120", "1120 litres"))
        assertTrue(AnswerCheck.checkTITA("6000", "Rs. 6,000"))
        assertTrue(AnswerCheck.checkTITA("7:3", "7:3"))
        assertFalse(AnswerCheck.checkTITA("12", "13"))
    }

    @Test fun streakRules() {
        assertEquals(1, ProgressRules.updateStreak(null, "2026-12-04", 0))
        assertEquals(4, ProgressRules.updateStreak("2026-12-03", "2026-12-04", 3))
        assertEquals(3, ProgressRules.updateStreak("2026-12-04", "2026-12-04", 3))
        assertEquals(1, ProgressRules.updateStreak("2026-12-01", "2026-12-04", 9))
    }

    @Test fun latexToUnicode() {
        assertEquals("If a and b are", MathText.pretty("If \\(a\\) and \\(b\\) are"))
        assertEquals("3/4", MathText.pretty("\\frac{3}{4}"))
        assertEquals("(x+1)/(2y)", MathText.pretty("\\dfrac{x+1}{2y}"))
        assertEquals("√(x+1) ≤ 5", MathText.pretty("\\sqrt{x+1} \\leq 5"))
        assertEquals("x² + y²", MathText.pretty("x^2 + y^{2}"))
        assertEquals("2π r", MathText.pretty("2\\pi r"))
        assertEquals("a ≠ b", MathText.pretty("a \\neq b"))
        assertEquals("log₂ 8", MathText.pretty("\\log_2 8"))
    }
}
