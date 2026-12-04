package com.ninetyninevca.ezcat.state

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ninetyninevca.ezcat.data.AiClient
import com.ninetyninevca.ezcat.data.AiInsights
import com.ninetyninevca.ezcat.data.Analytics
import com.ninetyninevca.ezcat.data.AnswerCheck
import com.ninetyninevca.ezcat.data.BUILT_IN_COLLEGES
import com.ninetyninevca.ezcat.data.ByokConfig
import com.ninetyninevca.ezcat.data.College
import com.ninetyninevca.ezcat.data.DEFAULT_DAILY_COUNTS
import com.ninetyninevca.ezcat.data.DEFAULT_PERCENTILE_INDEX
import com.ninetyninevca.ezcat.data.DailySetCounts
import com.ninetyninevca.ezcat.data.InsightMetrics
import com.ninetyninevca.ezcat.data.Level
import com.ninetyninevca.ezcat.data.MockAttempt
import com.ninetyninevca.ezcat.data.MockExam
import com.ninetyninevca.ezcat.data.OfflineCoach
import com.ninetyninevca.ezcat.data.PERCENTILE_STEPS
import com.ninetyninevca.ezcat.data.Profile
import com.ninetyninevca.ezcat.data.ProgressRules
import com.ninetyninevca.ezcat.data.ProgressStore
import com.ninetyninevca.ezcat.data.Question
import com.ninetyninevca.ezcat.data.QuestionRepository
import com.ninetyninevca.ezcat.data.SecureKeyStore
import com.ninetyninevca.ezcat.data.Section
import com.ninetyninevca.ezcat.data.UserProgress
import kotlinx.coroutines.launch

enum class Tab(val label: String) { HOME("Home"), QUESTIONS("Questions"), MOCKS("Mocks"), COACH("AI Coach") }

data class SectionProgress(val total: Int, val answered: Int)
data class TodayProgress(val total: Int, val answered: Int, val bySection: Map<Section, SectionProgress>)

/** Equivalent of the React Native AppStore + BYOKContext providers. */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    val repo = QuestionRepository(app)
    private val store = ProgressStore(app)
    private val keys = SecureKeyStore(app)

    // ── Onboarding / profile ──
    var profile by mutableStateOf(Profile()); private set
    var targetYear by mutableStateOf("cat2027"); private set
    var percentile by mutableStateOf(PERCENTILE_STEPS[DEFAULT_PERCENTILE_INDEX]); private set
    var colleges by mutableStateOf(listOf("iim_bangalore")); private set
    var levels by mutableStateOf<Map<Section, Level>>(emptyMap()); private set

    // ── Runtime ──
    var activeTab by mutableStateOf(Tab.HOME)
    var answers by mutableStateOf<Map<String, String>>(emptyMap()); private set
    var dailyQuestions by mutableStateOf<List<Question>>(emptyList()); private set
    var isQuestionsLoading by mutableStateOf(false); private set
    var progress by mutableStateOf(UserProgress()); private set
    var isHydrated by mutableStateOf(false); private set

    // ── BYOK ──
    var byok by mutableStateOf(ByokConfig()); private set
    var hasKey by mutableStateOf(false); private set
    var insights by mutableStateOf<AiInsights?>(null); private set
    var insightsLoading by mutableStateOf(false); private set
    var insightError by mutableStateOf<String?>(null); private set

    val allColleges: List<College> get() = BUILT_IN_COLLEGES + progress.customColleges

    /** True once someone has finished onboarding on this device. */
    val hasOnboarded: Boolean get() = progress.profile?.name?.isNotBlank() == true

    init {
        val loaded = store.load()
        progress = loaded
        loaded.profile?.let { profile = it }
        loaded.targetYear?.let { targetYear = it }
        loaded.percentile?.let { percentile = it }
        loaded.colleges?.takeIf { it.isNotEmpty() }?.let { colleges = it }
        levels = loaded.levels
        answers = loaded.attempts.mapValues { it.value.userAnswer }
        byok = keys.loadConfig()
        hasKey = byok.isEnabled && keys.getKey() != null
        isHydrated = true
        viewModelScope.launch { runCatching { repo.prepare() } }
    }

    val todayProgress: TodayProgress
        get() {
            val by = Section.entries.associateWith { s ->
                val qs = dailyQuestions.filter { it.section == s }
                SectionProgress(qs.size, qs.count { answers[it.id] != null })
            }
            return TodayProgress(by.values.sumOf { it.total }, by.values.sumOf { it.answered }, by)
        }

    private fun persist(next: UserProgress) {
        progress = next
        store.save(next)
    }

    // ── Setters ──
    fun saveProfile(p: Profile) { profile = p; persist(progress.copy(profile = p)) }
    fun saveTargetYear(id: String) { targetYear = id; persist(progress.copy(targetYear = id)) }
    fun savePercentile(p: String) { percentile = p; persist(progress.copy(percentile = p)) }
    fun saveColleges(ids: List<String>) { colleges = ids; persist(progress.copy(colleges = ids)) }
    fun saveLevels(l: Map<Section, Level>) { levels = l; persist(progress.copy(levels = l)) }

    fun updateProfileAndGoals(p: Profile, year: String, pct: String, cols: List<String>) {
        profile = p; targetYear = year; percentile = pct; colleges = cols
        persist(progress.copy(profile = p, targetYear = year, percentile = pct, colleges = cols))
    }

    fun addCustomCollege(name: String): College {
        val parts = name.trim().split(Regex("\\s+"))
        val c = College("custom_${System.currentTimeMillis()}", parts.firstOrNull()?.ifBlank { null } ?: "Custom",
            parts.drop(1).joinToString(" ").ifBlank { "College" })
        persist(progress.copy(customColleges = progress.customColleges + c))
        return c
    }

    // ── Practice ──
    fun loadDailyPracticeSet(counts: DailySetCounts = DEFAULT_DAILY_COUNTS) {
        if (isQuestionsLoading) return
        isQuestionsLoading = true
        viewModelScope.launch {
            runCatching {
                val set = repo.dailyPracticeSet(counts).toMutableList()
                if (set.none { it.isTITA }) {
                    repo.titaQuestion(Section.QA)?.let { tita ->
                        val idx = set.indexOfFirst { it.section == Section.QA }
                        if (idx >= 0) set[idx] = tita else set.add(0, tita)
                    }
                }
                dailyQuestions = set
            }
            isQuestionsLoading = false
        }
    }

    fun recordAnswer(q: Question, answer: String): Boolean {
        val correct = AnswerCheck.isCorrect(q, answer)
        answers = answers + (q.id to answer)
        persist(ProgressRules.processAttempt(progress, q, correct, answer))
        return correct
    }

    fun recordMock(m: MockAttempt) = persist(ProgressRules.processMock(progress, m))

    fun toggleBookmark(id: String) {
        val b = progress.bookmarkedQuestionIds
        persist(progress.copy(bookmarkedQuestionIds = if (id in b) b - id else b + id))
    }

    suspend fun fetchSimilar(q: Question): Question? {
        val match = repo.similarQuestion(q.section, q.rawId) ?: return null
        if (dailyQuestions.none { it.id == match.id }) dailyQuestions = dailyQuestions + match
        return match
    }

    suspend fun mockExam(year: Int, slot: Int): MockExam = repo.mockExam(year, slot)

    fun resetSession() {
        profile = Profile(); targetYear = "cat2027"; percentile = PERCENTILE_STEPS[DEFAULT_PERCENTILE_INDEX]
        colleges = listOf("iim_bangalore"); levels = emptyMap(); activeTab = Tab.HOME
        answers = emptyMap(); dailyQuestions = emptyList()
    }

    fun logOut() {
        resetSession()
        persist(progress.copy(profile = null))
    }

    fun clearAllData() {
        store.clear()
        progress = UserProgress()
        resetSession()
    }

    // ── BYOK / AI ──
    suspend fun testConnection(key: String, cfg: ByokConfig): Pair<Boolean, String> {
        val k = key.ifBlank { keys.getKey().orEmpty() }
        return AiClient(cfg, k).validateKey()
    }

    fun saveByok(key: String, cfg: ByokConfig) {
        if (key.isNotBlank()) keys.saveKey(key)
        keys.saveConfig(cfg)
        byok = cfg
        hasKey = cfg.isEnabled && keys.getKey() != null
        insightError = null
    }

    fun clearByok() {
        keys.clearKey()
        val reset = ByokConfig(isEnabled = false)
        keys.saveConfig(reset)
        byok = reset; hasKey = false; insights = null; insightError = null
    }

    fun storedKeyMasked(): String? = keys.getKey()?.let { if (it.length > 8) it.take(4) + "••••" + it.takeLast(4) else "••••" }

    fun fetchInsights() {
        val key = keys.getKey() ?: return
        if (!byok.isEnabled || insightsLoading) return
        insightsLoading = true; insightError = null
        val acc = Analytics.sectionalAccuracy(progress.attempts)
        val topics = Analytics.topicDiagnostics(progress.attempts)
        val metrics = InsightMetrics(
            userName = profile.name.trim().split(" ").firstOrNull()?.ifBlank { null } ?: "Aspirant",
            targetPercentile = percentile,
            readinessScore = Analytics.readinessScore(progress.attempts, levels),
            accuracy = acc.mapValues { it.value.accuracyPct },
            weakTopics = topics.weak.map { it.topic },
            strongTopics = topics.strong.map { it.topic },
            totalAttempts = progress.attempts.size,
        )
        viewModelScope.launch {
            runCatching { AiClient(byok, key).generateInsights(metrics) }
                .onSuccess { insights = it }
                .onFailure { insightError = it.message ?: "Failed to fetch AI insights." }
            insightsLoading = false
        }
    }

    /** Ask AI: uses the BYOK key when configured, otherwise the built-in offline coach. */
    suspend fun askCoach(q: Question, query: String): Pair<String, Boolean> {
        val key = keys.getKey()
        if (key == null || !byok.isEnabled) return OfflineCoach.reply(q, query) to true
        return runCatching { AiClient(byok, key).askCoach(q, query) to false }
            .getOrElse { OfflineCoach.reply(q, query) to true }
    }
}
