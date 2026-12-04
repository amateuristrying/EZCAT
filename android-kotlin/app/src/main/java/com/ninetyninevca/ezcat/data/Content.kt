package com.ninetyninevca.ezcat.data

/** Static content carried over from the React Native components. */

enum class NotifType { PRACTICE, MOCK, COACH, STREAK }

data class AppNotification(
    val id: String, val icon: String, val tint: String, val title: String, val body: String,
    val time: String, val read: Boolean, val type: NotifType,
)

val DEFAULT_NOTIFICATIONS = listOf(
    AppNotification("n1", "🎯", "dilr", "Daily Practice Goal Ready", "Your 7 customized CAT practice questions for today are ready to solve.", "10m ago", false, NotifType.PRACTICE),
    AppNotification("n2", "🤖", "varc", "AI Coach Insight Updated", "Accuracy in Arithmetic is up 12%! Check your updated topic diagnostics.", "2h ago", false, NotifType.COACH),
    AppNotification("n3", "🔥", "qa", "Streak Warning", "Solve at least 1 question today to keep your daily study streak active.", "5h ago", true, NotifType.STREAK),
    AppNotification("n4", "📆", "purple", "Upcoming Mock Reminder", "Mini Mock Test #3 scheduled for tomorrow at 9:00 AM.", "1d ago", true, NotifType.MOCK),
)

data class NewsItem(
    val id: String, val title: String, val category: String, val date: String, val badge: String,
    val badgeType: String, val summary: String, val details: String, val source: String, val url: String,
)

val NEWS_CATEGORIES = listOf("All", "Circular", "Pattern", "Dates", "Admissions")

val CAT_NEWS = listOf(
    NewsItem(
        "news-1", "CAT 2026 Official Notification & Information Bulletin Released", "Circular", "Aug 14, 2026", "OFFICIAL", "urgent",
        "IIM Kozhikode releases the official CAT 2026 media release, candidate registration timeline, and participating institute matrix.",
        "The Common Admission Test 2026 will be conducted across 170 test cities in 3 discrete test sessions. The registration portal will remain active from August 1, 2026 until September 20, 2026 (5:00 PM IST). Test duration is confirmed at 120 minutes with 40-minute sectional countdowns.",
        "iimcat.ac.in", "https://iimcat.ac.in",
    ),
    NewsItem(
        "news-2", "Exam Pattern & Marking Scheme Confirmed: +3 / -1 Rule", "Pattern", "Aug 08, 2026", "EXAM SPECS", "info",
        "Sectional time limit of 40 minutes strictly enforced with 66 total questions across VARC, DILR, and QA.",
        "Multiple Choice Questions (MCQs) carry +3 marks for correct responses and -1 mark penalty for incorrect attempts. Non-MCQ / Type In The Answer (TITA) questions carry +3 marks with zero negative marking. On-screen basic virtual calculator will be accessible throughout the exam.",
        "CAT Convening Committee", "https://iimcat.ac.in",
    ),
    NewsItem(
        "news-3", "Admit Card Download Window & Test City Allocation", "Dates", "Jul 28, 2026", "KEY DATES", "info",
        "Registered candidates can download official admit cards starting October 28, 2026 until exam day.",
        "Test city preferences submitted during registration will be allotted strictly based on candidate preferences and test center capacity. Scribe guidelines and PwD candidate accommodation documents have also been updated on the official portal.",
        "Admissions Secretariat", "https://iimcat.ac.in",
    ),
    NewsItem(
        "news-4", "115+ Non-IIM Member B-Schools Join CAT 2026 Score Sharing", "Admissions", "Jul 15, 2026", "B-SCHOOLS", "success",
        "FMS Delhi, SPJIMR Mumbai, MDI Gurgaon, and IIT Management Departments confirm CAT 2026 score acceptance.",
        "Over 115 premier non-IIM management institutions across India have officially registered with the CAT 2026 score-sharing agreement. Candidates are advised to check individual B-school application deadlines as they maintain independent admission schedules.",
        "Ministry of Education / IIM Matrix", "https://iimcat.ac.in",
    ),
    NewsItem(
        "news-5", "Official Mock Practice Test Interface Launch Announcement", "Pattern", "Jul 02, 2026", "PRACTICE", "info",
        "Official navigation simulator and sample paper interface to go live in the first week of November.",
        "Candidates can familiarize themselves with screen layouts, question palette status flags (Answered, Not Answered, Marked for Review), and keyboard controls for TITA numeric inputs.",
        "Technical Committee", "https://iimcat.ac.in",
    ),
)

data class LeaderEntry(
    val name: String, val avatar: String, val avatarBg: Long, val streak: Int, val solved: Int,
    val accuracy: Int, val college: String, val isUser: Boolean = false,
)

val COMMUNITY_LEADERBOARD = listOf(
    LeaderEntry("Aarav Sharma", "AS", 0xFFFEF3C7, 64, 842, 94, "IIM Ahmedabad"),
    LeaderEntry("Priya Iyer", "PI", 0xFFE0E7FF, 52, 710, 91, "IIM Bangalore"),
    LeaderEntry("Rohan Mehta", "RM", 0xFFDCFCE7, 45, 685, 89, "FMS Delhi"),
    LeaderEntry("Ananya Gupta", "AG", 0xFFFCE7F3, 38, 590, 88, "IIM Calcutta"),
    LeaderEntry("Kabir Verma", "KV", 0xFFEDE9FE, 34, 520, 86, "XLRI Jamshedpur"),
    LeaderEntry("Tanvi Deshmukh", "TD", 0xFFFEE2E2, 29, 480, 87, "IIM Kozhikode"),
    LeaderEntry("Aditya Nair", "AN", 0xFFE0F2FE, 25, 445, 85, "IIM Lucknow"),
    LeaderEntry("Sneha Patel", "SP", 0xFFFEF9C3, 21, 390, 84, "SPJIMR Mumbai"),
    LeaderEntry("Vikram Sengupta", "VS", 0xFFF1F5F9, 18, 360, 83, "IIM Indore"),
    LeaderEntry("Divya Reddy", "DR", 0xFFE0E7FF, 15, 310, 82, "MDI Gurgaon"),
)

val REPORT_CATEGORIES = listOf("Typo / Math Error", "Incorrect Key", "Unclear Solution", "Formatting Issue")

val QUICK_PROMPTS = listOf(
    "💡 Explain step 1",
    "⚡ What is the shortcut formula?",
    "🔍 Why is option B incorrect?",
    "⏱️ How to solve in <90s?",
    "🎯 What is the core theorem?",
)
