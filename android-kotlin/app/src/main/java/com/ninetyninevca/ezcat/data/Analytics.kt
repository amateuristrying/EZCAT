package com.ninetyninevca.ezcat.data

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Ported 1:1 from utils/analyticsEngine.ts. */
object Analytics {

    data class SectionAccuracy(val total: Int, val correct: Int, val accuracyPct: Int)
    data class TopicItem(val topic: String, val section: Section, val accuracy: Int, val total: Int, val correct: Int) {
        val pct: String get() = "$accuracy%"
    }
    data class TopicDiagnostics(val weak: List<TopicItem>, val strong: List<TopicItem>, val totalAttempts: Int)
    data class Predicted(val percentile: Double, val formatted: String, val deltaStr: String, val progressRatio: Float)
    data class Bar(val dayLabel: String, val height: Int, val count: Int, val active: Boolean, val date: String)
    data class Weekly(val bars: List<Bar>, val activeDays: Int, val totalAttempts: Int)

    private val QA_TOPICS = listOf("Arithmetic", "Algebra", "Geometry", "Number Systems")
    private val DILR_TOPICS = listOf("Arrangements", "Caselets", "Charts & Graphs", "Games & Tournaments")
    private val VARC_TOPICS = listOf("Reading Comprehension", "Para Jumbles", "Para Summary", "Odd One Out")

    fun topicFor(a: QuestionAttempt): String {
        val list = when (a.section) {
            Section.QA -> QA_TOPICS
            Section.DILR -> DILR_TOPICS
            Section.VARC -> VARC_TOPICS
        }
        return list[(abs(a.rawId) % list.size).toInt()]
    }

    fun sectionalAccuracy(attempts: Map<String, QuestionAttempt>): Map<Section, SectionAccuracy> =
        Section.entries.associateWith { s ->
            val list = attempts.values.filter { it.section == s }
            val correct = list.count { it.isCorrect }
            SectionAccuracy(list.size, correct, if (list.isEmpty()) 0 else (correct * 100.0 / list.size).roundToInt())
        }

    fun topicDiagnostics(attempts: Map<String, QuestionAttempt>): TopicDiagnostics {
        if (attempts.isEmpty()) return TopicDiagnostics(emptyList(), emptyList(), 0)
        val items = attempts.values.groupBy { topicFor(it) }.map { (topic, list) ->
            val correct = list.count { it.isCorrect }
            TopicItem(topic, list.first().section, (correct * 100.0 / list.size).roundToInt(), list.size, correct)
        }
        return TopicDiagnostics(
            weak = items.filter { it.accuracy < 70 }.sortedBy { it.accuracy },
            strong = items.filter { it.accuracy >= 70 }.sortedByDescending { it.accuracy },
            totalAttempts = attempts.size,
        )
    }

    fun readinessScore(attempts: Map<String, QuestionAttempt>, levels: Map<Section, Level>): Int {
        if (attempts.isEmpty()) {
            return when {
                levels.values.contains(Level.ADVANCED) -> 65
                levels.values.contains(Level.INTERMEDIATE) -> 55
                else -> 50
            }
        }
        val acc = attempts.values.count { it.isCorrect }.toDouble() / attempts.size
        val volume = min(1.0, attempts.size / 40.0)
        return (acc * 65 + volume * 30 + 5).roundToInt().coerceIn(10, 99)
    }

    fun predictedPercentile(attempts: Map<String, QuestionAttempt>, goal: String?): Predicted {
        val target = Regex("([\\d.]+)").find(goal ?: "95+")?.value?.toDoubleOrNull() ?: 95.0
        if (attempts.isEmpty()) {
            val base = min(95.0, max(75.0, target - 5.0))
            return Predicted(base, "%.1f".format(base), "↑ 0.0", min(1.0, base / 100).toFloat())
        }
        val acc = attempts.values.count { it.isCorrect }.toDouble() / attempts.size
        val bonus = min(4.0, attempts.size * 0.2)
        val raw = (75.0 + acc * 20.0 + bonus).coerceIn(50.0, 99.9)
        val rounded = (raw * 10).roundToInt() / 10.0
        val delta = ((rounded - 90.0) * 10).roundToInt() / 10.0
        val deltaStr = if (delta >= 0) "↑ %.1f".format(delta) else "↓ %.1f".format(abs(delta))
        return Predicted(rounded, "%.1f".format(rounded), deltaStr, min(1.0, rounded / 100).toFloat())
    }

    fun weeklyConsistency(attempts: Map<String, QuestionAttempt>, daily: Map<String, DailyProgress>): Weekly {
        val today = LocalDate.now()
        val bars = (6 downTo 0).map { i ->
            val d = today.minusDays(i.toLong())
            val date = d.toString()
            val count = daily[date]?.bySection?.values?.sumOf { it.answered }
                ?: attempts.values.count { it.timestamp.startsWith(date) }
            val label = when (d.dayOfWeek) {
                DayOfWeek.MONDAY -> "M"; DayOfWeek.TUESDAY -> "T"; DayOfWeek.WEDNESDAY -> "W"
                DayOfWeek.THURSDAY -> "T"; DayOfWeek.FRIDAY -> "F"; DayOfWeek.SATURDAY -> "S"; else -> "S"
            }
            val active = count > 0
            Bar(label, if (active) min(32, 14 + count * 4) else 8, count, active, date)
        }
        return Weekly(bars, bars.count { it.active }, bars.sumOf { it.count })
    }
}
