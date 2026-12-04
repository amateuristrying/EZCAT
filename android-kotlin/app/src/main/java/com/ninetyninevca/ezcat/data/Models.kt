package com.ninetyninevca.ezcat.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

// ─── Sections ────────────────────────────────────────────────────────────────

enum class Section(val id: String, val label: String) {
    VARC("varc", "VARC"),
    DILR("dilr", "DILR"),
    QA("qa", "QA");

    companion object {
        fun fromId(id: String?): Section =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.label.equals(id, ignoreCase = true) } ?: QA
    }
}

enum class Level(val id: String, val label: String) {
    BEGINNER("beginner", "Beginner"),
    INTERMEDIATE("intermediate", "Intermediate"),
    ADVANCED("advanced", "Advanced"),
}

// ─── Colleges ────────────────────────────────────────────────────────────────

data class College(val id: String, val part1: String, val part2: String) {
    val label: String get() = "$part1 $part2"
}

data class CollegeMeta(val initials: String, val color: Long)

val BUILT_IN_COLLEGES = listOf(
    College("iim_ahmedabad", "IIM", "Ahmedabad"),
    College("iim_bangalore", "IIM", "Bangalore"),
    College("iim_calcutta", "IIM", "Calcutta"),
    College("iim_lucknow", "IIM", "Lucknow"),
    College("iim_kozhikode", "IIM", "Kozhikode"),
    College("iim_indore", "IIM", "Indore"),
    College("fms_delhi", "FMS", "Delhi"),
    College("spjimr_mumbai", "SPJIMR", "Mumbai"),
    College("xlri_jamshedpur", "XLRI", "Jamshedpur"),
    College("mdi_gurgaon", "MDI", "Gurgaon"),
    College("jbims_mumbai", "JBIMS", "Mumbai"),
    College("isb_hyderabad", "ISB", "Hyderabad"),
)

private val COLLEGE_METADATA = mapOf(
    "iim_ahmedabad" to CollegeMeta("A", 0xFF0B2C74),
    "iim_bangalore" to CollegeMeta("B", 0xFF0D7F3B),
    "iim_calcutta" to CollegeMeta("C", 0xFF8B261D),
    "iim_lucknow" to CollegeMeta("L", 0xFF1E5A34),
    "iim_kozhikode" to CollegeMeta("K", 0xFF0D47A1),
    "iim_indore" to CollegeMeta("I", 0xFF4A148C),
    "fms_delhi" to CollegeMeta("FMS", 0xFFB71C1C),
    "spjimr_mumbai" to CollegeMeta("SPJ", 0xFFE65100),
    "xlri_jamshedpur" to CollegeMeta("XLR", 0xFF0D3C61),
    "mdi_gurgaon" to CollegeMeta("MDI", 0xFF006064),
    "jbims_mumbai" to CollegeMeta("JBI", 0xFF212121),
    "isb_hyderabad" to CollegeMeta("ISB", 0xFF01579B),
)

fun collegeMeta(college: College): CollegeMeta =
    COLLEGE_METADATA[college.id] ?: CollegeMeta(college.part1.take(3).uppercase(), 0xFF0B2C74)

// ─── CAT year & percentile ───────────────────────────────────────────────────

data class YearOption(val id: String, val label: String, val icon: String)

val YEAR_OPTIONS = listOf(
    YearOption("cat2026", "CAT 2026", "📅"),
    YearOption("cat2027", "CAT 2027", "📅"),
    YearOption("cat2028", "CAT 2028", "📅"),
    YearOption("exploring", "Just\nExploring", "🧭"),
)

fun catYearLabel(id: String): String =
    YEAR_OPTIONS.firstOrNull { it.id == id }?.label?.replace("\n", " ") ?: "CAT"

/** Days until the CAT exam (anchored to Nov 24) for a target year id, or null for "exploring". */
fun daysLeftForYear(id: String, today: LocalDate = LocalDate.now()): Long? {
    val year = Regex("(\\d{4})").find(id)?.groupValues?.get(1)?.toIntOrNull() ?: return null
    return ChronoUnit.DAYS.between(today, LocalDate.of(year, 11, 24))
}

val PERCENTILE_STEPS = listOf("80+", "85+", "90+", "95+", "99+", "99.5+", "99.9+")
const val DEFAULT_PERCENTILE_INDEX = 3

// ─── Questions ───────────────────────────────────────────────────────────────

data class QuestionOption(val key: String, val text: String)

/** A question as the UI uses it (mapped from a row of cat_questions.db). */
data class Question(
    val id: String,
    val rawId: Long,
    val prompt: String,
    val options: List<QuestionOption>,
    val correctKey: String,
    val rawCorrectAnswer: String,
    val explanation: String?,
    val section: Section,
    val isTITA: Boolean,
    val hint: String?,
    val year: Int?,
    val slot: Int?,
)

data class DailySetCounts(val varc: Int, val dilr: Int, val qa: Int)

val DEFAULT_DAILY_COUNTS = DailySetCounts(varc = 2, dilr = 2, qa = 3)

data class MockExam(val year: Int, val slot: Int, val sections: Map<Section, List<Question>>) {
    val totalQuestions: Int get() = sections.values.sumOf { it.size }
}

data class PaperOption(val year: Int, val slot: Int, val total: Int) {
    val label: String get() = "CAT $year Slot $slot Full Mock"
}

/** Sittings in the database with complete 3-section data. */
val ELIGIBLE_FULL_MOCKS = listOf(
    PaperOption(2023, 1, 68), PaperOption(2023, 2, 69), PaperOption(2023, 3, 69),
    PaperOption(2022, 1, 76), PaperOption(2022, 2, 65), PaperOption(2022, 3, 70),
    PaperOption(2021, 1, 71), PaperOption(2021, 2, 71), PaperOption(2021, 3, 71),
    PaperOption(2020, 1, 71), PaperOption(2020, 2, 68), PaperOption(2020, 3, 77),
)
