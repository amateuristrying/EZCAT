package com.ninetyninevca.ezcat.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// ─── Model ───────────────────────────────────────────────────────────────────

data class QuestionAttempt(
    val questionId: String,
    val rawId: Long,
    val section: Section,
    val isCorrect: Boolean,
    val userAnswer: String,
    val timestamp: String,
)

data class SectionDay(val answered: Int = 0, val correct: Int = 0)

data class DailyProgress(val date: String, val bySection: Map<Section, SectionDay>)

data class SectionScore(
    val attempted: Int = 0,
    val correct: Int = 0,
    val incorrect: Int = 0,
    val unattempted: Int = 0,
    val score: Int = 0,
    val maxScore: Int = 0,
    val accuracyPct: Double = 0.0,
)

enum class MockType(val id: String) { FULL("full"), SECTIONAL("sectional"), MINI("mini") }

data class MockAttempt(
    val id: String,
    val type: MockType,
    val title: String,
    val year: Int?,
    val slot: Int?,
    val section: Section?,
    val timestamp: String,
    val timeTakenSec: Int,
    val totalQuestions: Int,
    val attemptedCount: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unattemptedCount: Int,
    val totalScore: Int,
    val maxPossibleScore: Int,
    val accuracyPct: Double,
    val bySection: Map<Section, SectionScore>,
)

data class Profile(val name: String = "", val age: String = "", val gradYear: String = "")

data class UserProgress(
    val version: Int = 1,
    val currentStreak: Int = 0,
    val lastActiveDate: String? = null,
    val totalSolved: Int = 0,
    val totalCorrect: Int = 0,
    val attempts: Map<String, QuestionAttempt> = emptyMap(),
    val dailyProgress: Map<String, DailyProgress> = emptyMap(),
    val mockAttempts: List<MockAttempt> = emptyList(),
    val customColleges: List<College> = emptyList(),
    val bookmarkedQuestionIds: List<String> = emptyList(),
    val profile: Profile? = null,
    val targetYear: String? = null,
    val percentile: String? = null,
    val colleges: List<String>? = null,
    val levels: Map<Section, Level> = emptyMap(),
)

// ─── Rules (ported 1:1 from progressStorage.ts) ──────────────────────────────

object ProgressRules {

    fun today(): String = LocalDate.now().toString()

    fun updateStreak(lastActive: String?, today: String, current: Int): Int {
        if (lastActive == null) return 1
        if (lastActive == today) return if (current > 0) current else 1
        val diff = runCatching { ChronoUnit.DAYS.between(LocalDate.parse(lastActive), LocalDate.parse(today)) }.getOrDefault(2)
        return when {
            diff == 1L -> current + 1
            diff > 1L -> 1
            else -> current
        }
    }

    fun processAttempt(prev: UserProgress, q: Question, isCorrect: Boolean, answer: String): UserProgress {
        val today = today()
        val firstAttempt = !prev.attempts.containsKey(q.id)
        val attempts = prev.attempts + (q.id to QuestionAttempt(q.id, q.rawId, q.section, isCorrect, answer, Instant.now().toString()))
        val existing = prev.dailyProgress[today] ?: DailyProgress(today, Section.entries.associateWith { SectionDay() })
        val cur = existing.bySection[q.section] ?: SectionDay()
        val updatedDay = existing.copy(
            bySection = existing.bySection + (q.section to SectionDay(
                answered = cur.answered + if (firstAttempt) 1 else 0,
                correct = cur.correct + if (isCorrect) 1 else 0,
            ))
        )
        return prev.copy(
            currentStreak = updateStreak(prev.lastActiveDate, today, prev.currentStreak),
            lastActiveDate = today,
            totalSolved = prev.totalSolved + if (firstAttempt) 1 else 0,
            totalCorrect = prev.totalCorrect + if (isCorrect) 1 else 0,
            attempts = attempts,
            dailyProgress = prev.dailyProgress + (today to updatedDay),
        )
    }

    fun processMock(prev: UserProgress, mock: MockAttempt): UserProgress {
        val today = today()
        return prev.copy(
            currentStreak = updateStreak(prev.lastActiveDate, today, prev.currentStreak),
            lastActiveDate = today,
            totalSolved = prev.totalSolved + mock.attemptedCount,
            totalCorrect = prev.totalCorrect + mock.correctCount,
            mockAttempts = listOf(mock) + prev.mockAttempts,
        )
    }
}

// ─── Persistence ─────────────────────────────────────────────────────────────

/**
 * Stores progress as one JSON document in SharedPreferences, mirroring the
 * AsyncStorage key the React Native app used (@EZCAT_USER_PROGRESS_V1).
 */
class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("ezcat_progress", Context.MODE_PRIVATE)

    fun load(): UserProgress = runCatching {
        prefs.getString(KEY, null)?.let { fromJson(JSONObject(it)) }
    }.getOrNull() ?: UserProgress()

    fun save(p: UserProgress) {
        prefs.edit().putString(KEY, toJson(p).toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private fun toJson(p: UserProgress) = JSONObject().apply {
        put("version", p.version)
        put("currentStreak", p.currentStreak)
        put("lastActiveDate", p.lastActiveDate ?: JSONObject.NULL)
        put("totalSolved", p.totalSolved)
        put("totalCorrect", p.totalCorrect)
        put("attempts", JSONObject().apply {
            p.attempts.forEach { (k, a) ->
                put(k, JSONObject().apply {
                    put("questionId", a.questionId); put("rawId", a.rawId); put("section", a.section.id)
                    put("isCorrect", a.isCorrect); put("userAnswer", a.userAnswer); put("timestamp", a.timestamp)
                })
            }
        })
        put("dailyProgress", JSONObject().apply {
            p.dailyProgress.forEach { (date, d) ->
                put(date, JSONObject().apply {
                    put("date", d.date)
                    put("bySection", JSONObject().apply {
                        d.bySection.forEach { (s, v) -> put(s.id, JSONObject().put("answered", v.answered).put("correct", v.correct)) }
                    })
                })
            }
        })
        put("mockAttempts", JSONArray().apply { p.mockAttempts.forEach { put(mockToJson(it)) } })
        put("customColleges", JSONArray().apply {
            p.customColleges.forEach { put(JSONObject().put("id", it.id).put("part1", it.part1).put("part2", it.part2)) }
        })
        put("bookmarkedQuestionIds", JSONArray(p.bookmarkedQuestionIds))
        p.profile?.let { put("profile", JSONObject().put("name", it.name).put("age", it.age).put("gradYear", it.gradYear)) }
        p.targetYear?.let { put("targetYear", it) }
        p.percentile?.let { put("percentile", it) }
        p.colleges?.let { put("colleges", JSONArray(it)) }
        put("levels", JSONObject().apply { p.levels.forEach { (s, l) -> put(s.id, l.id) } })
    }

    private fun mockToJson(m: MockAttempt) = JSONObject().apply {
        put("id", m.id); put("type", m.type.id); put("title", m.title)
        put("year", m.year ?: JSONObject.NULL); put("slot", m.slot ?: JSONObject.NULL)
        put("section", m.section?.id ?: JSONObject.NULL); put("timestamp", m.timestamp)
        put("timeTakenSec", m.timeTakenSec); put("totalQuestions", m.totalQuestions)
        put("attemptedCount", m.attemptedCount); put("correctCount", m.correctCount)
        put("incorrectCount", m.incorrectCount); put("unattemptedCount", m.unattemptedCount)
        put("totalScore", m.totalScore); put("maxPossibleScore", m.maxPossibleScore); put("accuracyPct", m.accuracyPct)
        put("bySection", JSONObject().apply {
            m.bySection.forEach { (s, d) ->
                put(s.id, JSONObject().apply {
                    put("attempted", d.attempted); put("correct", d.correct); put("incorrect", d.incorrect)
                    put("unattempted", d.unattempted); put("score", d.score); put("maxScore", d.maxScore)
                    put("accuracyPct", d.accuracyPct)
                })
            }
        })
    }

    private fun fromJson(o: JSONObject): UserProgress {
        val attempts = o.optJSONObject("attempts")?.let { a ->
            a.keys().asSequence().mapNotNull { k ->
                a.optJSONObject(k)?.let { j ->
                    k to QuestionAttempt(
                        j.optString("questionId", k), j.optLong("rawId"), Section.fromId(j.optString("section")),
                        j.optBoolean("isCorrect"), j.optString("userAnswer"), j.optString("timestamp"),
                    )
                }
            }.toMap()
        } ?: emptyMap()
        val daily = o.optJSONObject("dailyProgress")?.let { d ->
            d.keys().asSequence().mapNotNull { date ->
                d.optJSONObject(date)?.let { j ->
                    val bs = j.optJSONObject("bySection")
                    date to DailyProgress(date, Section.entries.associateWith { s ->
                        bs?.optJSONObject(s.id)?.let { SectionDay(it.optInt("answered"), it.optInt("correct")) } ?: SectionDay()
                    })
                }
            }.toMap()
        } ?: emptyMap()
        val mocks = o.optJSONArray("mockAttempts")?.let { arr ->
            List(arr.length()) { i -> arr.getJSONObject(i) }.map { j ->
                val bs = j.optJSONObject("bySection")
                MockAttempt(
                    id = j.optString("id"),
                    type = MockType.entries.firstOrNull { it.id == j.optString("type") } ?: MockType.MINI,
                    title = j.optString("title"),
                    year = j.optIntOrNull("year"), slot = j.optIntOrNull("slot"),
                    section = j.optString("section").takeIf { it.isNotEmpty() && it != "null" }?.let { Section.fromId(it) },
                    timestamp = j.optString("timestamp"), timeTakenSec = j.optInt("timeTakenSec"),
                    totalQuestions = j.optInt("totalQuestions"), attemptedCount = j.optInt("attemptedCount"),
                    correctCount = j.optInt("correctCount"), incorrectCount = j.optInt("incorrectCount"),
                    unattemptedCount = j.optInt("unattemptedCount"), totalScore = j.optInt("totalScore"),
                    maxPossibleScore = j.optInt("maxPossibleScore"), accuracyPct = j.optDouble("accuracyPct", 0.0),
                    bySection = Section.entries.associateWith { s ->
                        bs?.optJSONObject(s.id)?.let {
                            SectionScore(
                                it.optInt("attempted"), it.optInt("correct"), it.optInt("incorrect"), it.optInt("unattempted"),
                                it.optInt("score"), it.optInt("maxScore"), it.optDouble("accuracyPct", 0.0),
                            )
                        } ?: SectionScore()
                    },
                )
            }
        } ?: emptyList()
        val custom = o.optJSONArray("customColleges")?.let { arr ->
            List(arr.length()) { i -> arr.getJSONObject(i) }.map { College(it.optString("id"), it.optString("part1"), it.optString("part2")) }
        } ?: emptyList()
        return UserProgress(
            version = o.optInt("version", 1),
            currentStreak = o.optInt("currentStreak"),
            lastActiveDate = o.optString("lastActiveDate").takeIf { it.isNotEmpty() && it != "null" },
            totalSolved = o.optInt("totalSolved"),
            totalCorrect = o.optInt("totalCorrect"),
            attempts = attempts,
            dailyProgress = daily,
            mockAttempts = mocks,
            customColleges = custom,
            bookmarkedQuestionIds = o.optJSONArray("bookmarkedQuestionIds")?.strings() ?: emptyList(),
            profile = o.optJSONObject("profile")?.let { Profile(it.optString("name"), it.optString("age"), it.optString("gradYear")) },
            targetYear = o.optString("targetYear").takeIf { it.isNotEmpty() },
            percentile = o.optString("percentile").takeIf { it.isNotEmpty() },
            colleges = o.optJSONArray("colleges")?.strings(),
            levels = o.optJSONObject("levels")?.let { l ->
                Section.entries.mapNotNull { s -> Level.entries.firstOrNull { it.id == l.optString(s.id) }?.let { s to it } }.toMap()
            } ?: emptyMap(),
        )
    }

    private fun JSONArray.strings() = List(length()) { optString(it) }
    private fun JSONObject.optIntOrNull(k: String): Int? = if (isNull(k) || !has(k)) null else optInt(k)

    private companion object {
        const val KEY = "@EZCAT_USER_PROGRESS_V1"
    }
}
