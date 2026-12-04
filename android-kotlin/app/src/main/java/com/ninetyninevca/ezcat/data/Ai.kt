package com.ninetyninevca.ezcat.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// ─── BYOK config ─────────────────────────────────────────────────────────────

enum class Provider(val id: String, val label: String, val baseUrl: String, val hint: String) {
    OPENAI("openai", "OpenAI", "https://api.openai.com/v1", "sk-..."),
    OPENROUTER("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "Unified access to multiple models (sk-or-v1-...)"),
    DEEPSEEK("deepseek", "DeepSeek", "https://api.deepseek.com/v1", "DeepSeek key"),
    GROQ("groq", "Groq", "https://api.groq.com/openai/v1", "gsk_..."),
    CUSTOM("custom", "Custom / Local", "http://localhost:11434/v1", "Any OpenAI-compatible endpoint"),
}

data class ByokConfig(
    val provider: Provider = Provider.OPENAI,
    val baseUrl: String = Provider.OPENAI.baseUrl,
    val model: String = "gpt-4o-mini",
    val isEnabled: Boolean = false,
)

/**
 * The API key is encrypted with an AES-GCM key held in the Android Keystore
 * (never leaves the device; excluded from backups in backup_rules.xml).
 */
class SecureKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("ezcat_secure", Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
        }.generateKey()
    }

    fun saveKey(key: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        val enc = cipher.doFinal(key.trim().toByteArray())
        prefs.edit()
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("key", Base64.encodeToString(enc, Base64.NO_WRAP))
            .apply()
    }

    fun getKey(): String? = runCatching {
        val iv = Base64.decode(prefs.getString("iv", null) ?: return null, Base64.NO_WRAP)
        val enc = Base64.decode(prefs.getString("key", null) ?: return null, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv)) }
        String(cipher.doFinal(enc))
    }.getOrNull()

    fun clearKey() {
        prefs.edit().remove("iv").remove("key").apply()
    }

    fun loadConfig(): ByokConfig {
        val p = Provider.entries.firstOrNull { it.id == prefs.getString("provider", null) } ?: Provider.OPENAI
        return ByokConfig(
            provider = p,
            baseUrl = prefs.getString("baseUrl", null) ?: p.baseUrl,
            model = prefs.getString("model", null) ?: "gpt-4o-mini",
            isEnabled = prefs.getBoolean("enabled", false),
        )
    }

    fun saveConfig(c: ByokConfig) {
        prefs.edit().putString("provider", c.provider.id).putString("baseUrl", c.baseUrl)
            .putString("model", c.model).putBoolean("enabled", c.isEnabled).apply()
    }

    private companion object { const val ALIAS = "ezcat_byok_api_key" }
}

// ─── OpenAI-compatible client ────────────────────────────────────────────────

data class RoadmapItem(val title: String, val subtitle: String, val priority: String)
data class AiInsights(val roadmap: List<RoadmapItem>, val deepDiagnostic: String, val examStrategy: String)

data class InsightMetrics(
    val userName: String,
    val targetPercentile: String,
    val readinessScore: Int,
    val accuracy: Map<Section, Int>,
    val weakTopics: List<String>,
    val strongTopics: List<String>,
    val totalAttempts: Int,
)

data class CoachReply(val content: String, val isOfflineFallback: Boolean)

class AiClient(private val config: ByokConfig, private val apiKey: String) {

    private val base = config.baseUrl.trim().trimEnd('/')

    private fun open(path: String, method: String): HttpURLConnection =
        (URL("$base$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 30_000
            setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            setRequestProperty("Content-Type", "application/json")
            if (config.provider == Provider.OPENROUTER || base.contains("openrouter.ai")) {
                setRequestProperty("HTTP-Referer", "https://ezcat.app")
                setRequestProperty("X-Title", "EZCAT AI Mentor")
            }
        }

    suspend fun validateKey(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext false to "API Key is empty."
        runCatching {
            val c = open("/models", "GET")
            when (val code = c.responseCode) {
                in 200..299 -> true to "Connection successful! (${config.model} ready)"
                401 -> false to "Invalid API Key (401 Unauthorized)."
                429 -> false to "Rate limit or quota exceeded (429 Too Many Requests)."
                else -> false to "Server error ($code): ${c.errorStream?.bufferedReader()?.readText().orEmpty().take(80)}"
            }
        }.getOrElse { false to "Network request failed: ${it.message ?: "Check Base URL and connection."}" }
    }

    private suspend fun chat(system: String, user: String, temperature: Double, maxTokens: Int): String = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("model", config.model.trim())
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", system))
                .put(JSONObject().put("role", "user").put("content", user)))
            .put("temperature", temperature)
            .put("max_tokens", maxTokens)
        val c = open("/chat/completions", "POST").apply { doOutput = true }
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = c.responseCode
        if (code !in 200..299) {
            throw IllegalStateException("LLM API Error ($code): ${c.errorStream?.bufferedReader()?.readText().orEmpty().take(120)}")
        }
        val text = c.inputStream.bufferedReader().readText()
        JSONObject(text).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
    }

    suspend fun generateInsights(m: InsightMetrics): AiInsights {
        val system = """You are EZCAT's Master CAT Exam Mentor. Analyze student data and generate structured, highly actionable study insights for premier Indian B-Schools (IIMs, FMS, XLRI).
Respond ONLY with raw, valid JSON matching this exact schema:
{
  "roadmap": [ { "title": "Action title", "subtitle": "Specific study guidance", "priority": "High Priority" | "Medium Priority" | "Low Priority" } ],
  "deepDiagnostic": "Comprehensive 2-3 sentence cognitive analysis of student's accuracy, speed, and weak sub-topics.",
  "examStrategy": "Targeted advice for time management, section skipping strategy, and target percentile milestone."
}"""
        val user = """Student Performance Profile:
- Aspirant Name: ${m.userName}
- Target Percentile: ${m.targetPercentile}
- Current Prep Readiness Score: ${m.readinessScore}/100
- Section Accuracy: VARC ${m.accuracy[Section.VARC]}%, DILR ${m.accuracy[Section.DILR]}%, QA ${m.accuracy[Section.QA]}%
- Weak Sub-Topics: ${m.weakTopics.ifEmpty { listOf("None (<70% accuracy)") }.joinToString()}
- Strong Sub-Topics: ${m.strongTopics.ifEmpty { listOf("General foundational topics") }.joinToString()}
- Total Questions Solved: ${m.totalAttempts}

Generate 3 roadmap recommendations prioritizing the weak sub-topics, followed by deep diagnostic analysis and exam strategy."""
        val raw = chat(system, user, 0.7, 800).replace(Regex("```json\\s*|\\s*```"), "").trim()
        val o = runCatching { JSONObject(raw) }.getOrElse { throw IllegalStateException("Failed to parse AI output into JSON: ${it.message}") }
        val arr = o.optJSONArray("roadmap") ?: throw IllegalStateException("Invalid roadmap array in AI response")
        return AiInsights(
            roadmap = List(arr.length()) { i ->
                val r = arr.getJSONObject(i)
                RoadmapItem(r.optString("title"), r.optString("subtitle"), r.optString("priority", "Medium Priority"))
            },
            deepDiagnostic = o.optString("deepDiagnostic"),
            examStrategy = o.optString("examStrategy"),
        )
    }

    suspend fun askCoach(q: Question, userQuery: String): String {
        val qType = if (q.isTITA) "TITA (Non-MCQ, +3 / 0 marking)" else "MCQ (+3 for correct, -1 for wrong answer)"
        val system = """You are EZCAT's Master CAT Exam Mentor & AI Problem Coach. You specialize in training aspirants for 99+ percentiles in IIM CAT (Common Admission Test).

Core Instructions:
1. Provide concise, clear, and pedagogically sound explanations.
2. Structure your response into:
   - 🎯 **Core Concept / Approach**
   - 📐 **Step-by-Step Mathematical / Logical Breakdown**
   - 💡 **CAT Shortcut / Exam Strategy & Trap Alert**
3. Write maths in plain readable text (e.g. x = (-b ± √(b² - 4ac)) / 2a); avoid LaTeX.
4. EXAM CONTEXT: Question Type: $qType. Encourage fast elimination of distractors and time-saving shortcuts.
5. Directly address the student's specific question or confusion. Keep tone motivating, tactical, and direct."""
        val options = if (q.options.isEmpty()) "   [No options / TITA Question]"
        else q.options.joinToString("\n") { "   Option ${it.key}: ${it.text}" }
        val user = """### [${q.section.label}] CAT Question
${q.prompt}

$options

**Correct Answer:** ${q.rawCorrectAnswer.ifBlank { q.correctKey }}
${q.explanation?.let { "**Existing Solution Summary:** $it" } ?: ""}

"$userQuery"

Provide an intuitive, step-by-step coaching explanation and CAT exam strategy."""
        return chat(system, user, 0.6, 700).trim().ifEmpty { throw IllegalStateException("Empty response from LLM") }
    }
}

// ─── Offline coach (used when no key is configured or the API fails) ─────────

object OfflineCoach {
    fun reply(q: Question, userQuery: String): String {
        val ql = userQuery.lowercase()
        val existing = q.explanation ?: q.hint ?: ""
        val correct = q.rawCorrectAnswer
        val sec = q.section.label
        return when {
            listOf("shortcut", "formula", "trick", "fast").any { it in ql } -> """### 💡 CAT Tactical Shortcut & Formula Breakdown
${if (q.section == Section.QA) "Effective percentage multiplier: M = 1 ± r/100" else "Constraint matrix mapping method"}

1. **Option back-substitution:** when options are integers, plug the middle option in to see whether you need a higher or lower value.
2. **Unitary heuristic:** instead of three simultaneous variables, assume a convenient base value (100, or the LCM of the coefficients).
3. **CAT marking tip:** MCQs carry +3 / −1. If you can eliminate 2 of 4 options, the expected value of a guess is +1.0."""
            listOf("step 1", "start", "first step", "how to begin").any { it in ql } -> """### 🎯 How to Start This Problem
1. **Identify the core variable & given conditions** — pull the unknown and its boundary conditions out of the statement.
2. **Translate the statement into a relation** before doing any arithmetic.
3. **Initial step:** ${if (existing.isNotBlank()) "From the solution: \"${existing.take(140)}…\"" else "Set up the constraint table or equation first."}
4. **Target time:** keep the setup under 30 seconds."""
            listOf("option", "why", "incorrect", "wrong").any { it in ql } -> """### 🔍 Option Elimination & Trap Analysis
1. **Why distractors fail:** in CAT $sec, wrong options are engineered around common slips — boundary conditions, sign flips, base errors.
2. **Verification:** ${if (correct.isNotBlank()) "the correct answer is **$correct**." else "test extreme cases or parity to eliminate impossible options."}
3. **Negative-marking safeguard:** eliminate at least 2 options with certainty before guessing an MCQ."""
            else -> """### 🤖 AI Coach Step-by-Step Breakdown
${existing.ifBlank { "Break the problem into distinct constraints and apply first principles." }}

- **Step A:** define variables and check domain constraints.
- **Step B:** apply the standard CAT theorem or elimination rule.
- **Step C:** ${if (correct.isNotBlank()) "arrive at the validated answer: **$correct**." else "calculate and verify against the constraints."}

In CAT $sec, aim to solve standard questions in under 90 seconds. Remember: +3 correct, −1 wrong MCQ, 0 for TITA."""
        }
    }
}
