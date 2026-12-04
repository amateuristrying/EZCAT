package com.ninetyninevca.ezcat.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

/**
 * Read-only access to the shipped question bank (assets/cat_questions.db, 6,963 questions).
 * The file is copied to the app's database folder on first launch, then opened read-only.
 */
class QuestionRepository(private val context: Context) {

    @Volatile private var db: SQLiteDatabase? = null

    private fun database(): SQLiteDatabase {
        db?.let { return it }
        synchronized(this) {
            db?.let { return it }
            val file = context.getDatabasePath(DB_NAME)
            val prefs = context.getSharedPreferences("ezcat_db", Context.MODE_PRIVATE)
            if (!file.exists() || prefs.getInt("db_version", 0) != DB_VERSION) {
                copyFromAssets(file)
                prefs.edit().putInt("db_version", DB_VERSION).apply()
            }
            return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).also { db = it }
        }
    }

    private fun copyFromAssets(target: File) {
        target.parentFile?.mkdirs()
        val tmp = File(target.path + ".tmp")
        context.assets.open(DB_NAME).use { input -> tmp.outputStream().use { input.copyTo(it) } }
        tmp.renameTo(target)
    }

    /** Warm-up so the first practice load doesn't pay the copy cost. */
    suspend fun prepare() = withContext(Dispatchers.IO) { database(); Unit }

    private suspend fun query(sql: String, vararg args: Any): List<Question> = withContext(Dispatchers.IO) {
        database().rawQuery(sql, args.map { it.toString() }.toTypedArray()).use { c ->
            buildList { while (c.moveToNext()) add(c.toQuestion()) }
        }
    }

    suspend fun dailyPracticeSet(counts: DailySetCounts): List<Question> {
        val out = mutableListOf<Question>()
        for ((section, n) in listOf(Section.VARC to counts.varc, Section.DILR to counts.dilr, Section.QA to counts.qa)) {
            if (n > 0) out += query("SELECT * FROM questions WHERE section = ? ORDER BY RANDOM() LIMIT ?", section.label, n)
        }
        return out
    }

    suspend fun mockExam(year: Int, slot: Int): MockExam {
        val rows = query("SELECT * FROM questions WHERE year = ? AND slot = ? ORDER BY id", year, slot)
        return MockExam(year, slot, Section.entries.associateWith { s -> rows.filter { it.section == s } })
    }

    suspend fun titaQuestion(section: Section?): Question? =
        if (section != null)
            query("SELECT * FROM questions WHERE section = ? AND $TITA_CLAUSE ORDER BY RANDOM() LIMIT 1", section.label).firstOrNull()
        else query("SELECT * FROM questions WHERE $TITA_CLAUSE ORDER BY RANDOM() LIMIT 1").firstOrNull()

    suspend fun similarQuestion(section: Section, excludeId: Long?): Question? =
        if (excludeId != null)
            query("SELECT * FROM questions WHERE section = ? AND id != ? ORDER BY RANDOM() LIMIT 1", section.label, excludeId).firstOrNull()
        else query("SELECT * FROM questions WHERE section = ? ORDER BY RANDOM() LIMIT 1", section.label).firstOrNull()

    private fun Cursor.toQuestion(): Question {
        val id = getLong(getColumnIndexOrThrow("id"))
        val optionsJson = getStringOrNull("options")
        val options = runCatching {
            val arr = JSONArray(optionsJson ?: "[]")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                QuestionOption(o.optString("label"), o.optString("text"))
            }
        }.getOrDefault(emptyList())
        val correct = getStringOrNull("correct_answer") ?: ""
        val explanation = getStringOrNull("explanation")?.takeIf { it.isNotBlank() }
        val isTITA = options.isEmpty()
        val hint = explanation?.lines()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() } ?: explanation?.take(140)
        return Question(
            id = id.toString(),
            rawId = id,
            prompt = getStringOrNull("question_text") ?: "",
            options = options,
            correctKey = if (isTITA) correct else AnswerCheck.extractCorrectKey(correct, options),
            rawCorrectAnswer = correct,
            explanation = explanation,
            section = Section.fromId(getStringOrNull("section")),
            isTITA = isTITA,
            hint = hint,
            year = getIntOrNull("year"),
            slot = getIntOrNull("slot"),
        )
    }

    private fun Cursor.getStringOrNull(col: String): String? =
        getColumnIndex(col).takeIf { it >= 0 && !isNull(it) }?.let { getString(it) }

    private fun Cursor.getIntOrNull(col: String): Int? =
        getColumnIndex(col).takeIf { it >= 0 && !isNull(it) }?.let { getInt(it) }

    companion object {
        private const val DB_NAME = "cat_questions.db"
        /** Bump when a rebuilt cat_questions.db ships, so installs re-copy it. */
        private const val DB_VERSION = 1
        // Avoids json_array_length so it works on every Android SQLite build.
        private const val TITA_CLAUSE = "(options IS NULL OR options = '' OR options = '[]')"
    }
}
