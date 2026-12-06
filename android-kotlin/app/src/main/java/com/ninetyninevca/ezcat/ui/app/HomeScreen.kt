package com.ninetyninevca.ezcat.ui.app

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.R
import com.ninetyninevca.ezcat.data.Analytics
import com.ninetyninevca.ezcat.data.NotifType
import com.ninetyninevca.ezcat.data.Section
import com.ninetyninevca.ezcat.data.catYearLabel
import com.ninetyninevca.ezcat.data.daysLeftForYear
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.state.Tab
import com.ninetyninevca.ezcat.ui.components.AnimatedBar
import com.ninetyninevca.ezcat.ui.components.Delta
import com.ninetyninevca.ezcat.ui.components.DividerLine
import com.ninetyninevca.ezcat.ui.components.Emoji
import com.ninetyninevca.ezcat.ui.components.EzCard
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.HGap
import com.ninetyninevca.ezcat.ui.components.IconBadge
import com.ninetyninevca.ezcat.ui.components.SemiGauge
import com.ninetyninevca.ezcat.ui.motion.CountUp
import com.ninetyninevca.ezcat.ui.motion.animatedFraction
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.motion.wiggle
import com.ninetyninevca.ezcat.ui.sheets.AccountMenu
import com.ninetyninevca.ezcat.ui.sheets.ConfirmDialog
import com.ninetyninevca.ezcat.ui.sheets.LeaderboardSheet
import com.ninetyninevca.ezcat.ui.sheets.NewsSheet
import com.ninetyninevca.ezcat.ui.sheets.NotificationSheet
import com.ninetyninevca.ezcat.ui.sheets.ProfileSheet
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText
import java.time.LocalTime

fun initialsOf(name: String, fallback: String = "EZ"): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> "${parts.first()[0]}${parts.last()[0]}".uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> fallback
    }
}

fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

@Composable
fun HomeScreen(vm: AppViewModel, onSignedOut: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    var notifOpen by remember { mutableStateOf(false) }
    var profileOpen by remember { mutableStateOf(false) }
    var newsOpen by remember { mutableStateOf(false) }
    var leaderOpen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { if (vm.dailyQuestions.isEmpty()) vm.loadDailyPracticeSet() }

    val firstName = vm.profile.name.trim().split(" ").firstOrNull()?.ifBlank { null } ?: "Aspirant"
    val attempts = vm.progress.attempts
    val predicted = Analytics.predictedPercentile(attempts, vm.percentile)
    val weekly = Analytics.weeklyConsistency(attempts, vm.progress.dailyProgress)
    val today = vm.todayProgress
    val streak = vm.progress.currentStreak.coerceAtLeast(1)
    val daysLeft = daysLeftForYear(vm.targetYear)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)) {
            // Header
            Row(Modifier.fillMaxWidth().reveal(0), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ez_mark), "EZCAT", Modifier.height(30.dp).aspectRatio(57.6f / 32.7f))
                Box(Modifier.weight(1f))
                Box(Modifier.size(44.dp).clip(CircleShape).background(Ez.Background).pressable { notifOpen = true }, contentAlignment = Alignment.Center) {
                    Box(Modifier.wiggle(14f, 2600)) { Emoji("🔔", 18) }
                    Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(8.dp).clip(CircleShape).background(Ez.Danger))
                }
                HGap(10.dp)
                Box(
                    Modifier.size(44.dp).shadow(6.dp, CircleShape).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Ez.Primary, Ez.AccentBlue))).pressable { menuOpen = !menuOpen },
                    contentAlignment = Alignment.Center,
                ) { Text(initialsOf(vm.profile.name), style = ezText(15.sp, FontWeight.Bold, Color.White)) }
            }
            Gap(14.dp)
            Text("${greeting()}, $firstName! 👋", style = ezText(22.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.reveal(1))
            Text("Let's make today a productive step forward.", style = ezText(14.sp, color = Ez.TextSecondary), modifier = Modifier.reveal(2))
            Gap(16.dp)

            // Streak + countdown
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).reveal(3), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.weight(1.25f).fillMaxSize().shadow(10.dp, RoundedCornerShape(20.dp), spotColor = Ez.Primary)
                        .clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Ez.Primary, Color(0xFF1B47A8)))).padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                            Box(Modifier.wiggle()) { Emoji("🔥", 22) }
                        }
                        HGap(10.dp)
                        Column {
                            Text("Current Streak", style = ezText(12.sp, color = Color.White.copy(alpha = 0.75f)))
                            Row(verticalAlignment = Alignment.Bottom) {
                                CountUp(streak.toDouble(), ezText(22.sp, FontWeight.ExtraBold, Color.White))
                                Text(if (streak == 1) " Day" else " Days", style = ezText(16.sp, FontWeight.Bold, Color.White))
                            }
                            Text("Keep it going!", style = ezText(11.sp, color = Color.White.copy(alpha = 0.7f)))
                        }
                    }
                    Gap(14.dp)
                    StreakDots(weekly.bars, onDark = true)
                }
                EzCard(Modifier.weight(1f).fillMaxSize()) {
                    IconBadge(Ez.VarcBg, 40.dp, 13.dp) { Emoji("📅", 18) }
                    Gap(8.dp)
                    Text(catYearLabel(vm.targetYear), style = ezText(12.sp, FontWeight.SemiBold, Ez.TextSecondary))
                    when {
                        daysLeft == null -> Text("—", style = ezText(28.sp, FontWeight.ExtraBold, Ez.Primary))
                        daysLeft < 0 -> Text("Done", style = ezText(28.sp, FontWeight.ExtraBold, Ez.Primary))
                        else -> CountUp(daysLeft.toDouble(), ezText(28.sp, FontWeight.ExtraBold, Ez.Primary), durationMs = 1500)
                    }
                    Text(
                        if (daysLeft != null && daysLeft < 0) "Exam over · update target" else "Days Left",
                        style = ezText(12.sp, color = Ez.TextSecondary),
                        modifier = if (daysLeft != null && daysLeft < 0) Modifier.pressable { profileOpen = true } else Modifier,
                    )
                    Gap(8.dp)
                    DividerLine()
                    Gap(8.dp)
                    Text(buildAnnotatedString {
                        append("Target: ")
                        withStyle(SpanStyle(color = Ez.AccentBlue, fontWeight = FontWeight.Bold)) { append("${vm.percentile} Percentile") }
                    }, style = ezText(11.sp, color = Ez.TextSecondary))
                }
            }
            Gap(12.dp)

            // Today's progress
            EzCard(Modifier.fillMaxWidth().reveal(4)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Today's Progress", style = ezText(16.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.weight(1f))
                    Text(buildAnnotatedString {
                        withStyle(SpanStyle(color = Ez.AccentBlue, fontWeight = FontWeight.Bold)) { append("${today.answered}") }
                        append(" / ${today.total} Questions")
                    }, style = ezText(13.sp, color = Ez.TextSecondary))
                }
                Gap(12.dp)
                AnimatedBar(if (today.total > 0) today.answered / today.total.toFloat() else 0f, height = 10.dp)
                Gap(16.dp)
                Row(Modifier.fillMaxWidth()) {
                    listOf(Section.VARC, Section.QA, Section.DILR).forEach { s ->
                        val sp = today.bySection[s]!!
                        val (status, color) = when {
                            sp.total > 0 && sp.answered >= sp.total -> "Completed" to Ez.Varc
                            sp.answered > 0 -> "In Progress" to Ez.Qa
                            else -> "Pending" to Ez.TextMuted
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            SectionGlyph(s)
                            Gap(6.dp)
                            Text(s.label, style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                            Text("${sp.answered} / ${sp.total}", style = ezText(12.sp, color = Ez.TextSecondary))
                            Text(status, style = ezText(11.sp, FontWeight.SemiBold, color))
                        }
                    }
                }
                Gap(14.dp)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ez.PageBg).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Emoji("🕐", 16); HGap(8.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Estimated Time Left", style = ezText(11.sp, color = Ez.TextSecondary))
                        Text("${(today.total - today.answered).coerceAtLeast(0) * 2} mins", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                    }
                    Box(Modifier.width(1.dp).height(30.dp).background(Ez.Border)); HGap(12.dp)
                    Emoji("🎯", 16); HGap(8.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Daily Goal", style = ezText(11.sp, color = Ez.TextSecondary))
                        Text("20 mins", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                    }
                }
            }
            Gap(12.dp)

            // Continue practice CTA with shimmer
            ContinueButton(Modifier.reveal(5)) { vm.activeTab = Tab.QUESTIONS }
            Gap(12.dp)

            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).reveal(6), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EzCard(Modifier.weight(1f).fillMaxSize()) {
                    Text("Weekly Consistency", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                    Gap(12.dp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                            weekly.bars.forEachIndexed { i, b ->
                                val h = animatedFraction(1f, 700, 300 + i * 60)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.width(8.dp).height((b.height * h).dp).clip(RoundedCornerShape(4.dp)).background(if (b.active) Ez.AccentBlue else Ez.Track))
                                    Gap(4.dp)
                                    Text(b.dayLabel, style = ezText(9.sp, color = Ez.TextMuted))
                                }
                            }
                        }
                        HGap(8.dp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${weekly.activeDays}/7", style = ezText(18.sp, FontWeight.ExtraBold, Ez.AccentBlue))
                            Text("Days", style = ezText(11.sp, color = Ez.TextSecondary))
                        }
                    }
                    Gap(10.dp); DividerLine(); Gap(8.dp)
                    Text(if (weekly.activeDays >= 4) "↗ Great consistency!" else "Keep practicing daily!", style = ezText(12.sp, FontWeight.SemiBold, Ez.Success))
                }
                EzCard(Modifier.weight(1f).fillMaxSize()) {
                    Text("Predicted Percentile ⓘ", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                    Gap(10.dp)
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SemiGauge(predicted.progressRatio, 120.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CountUp(predicted.percentile, ezText(20.sp, FontWeight.ExtraBold, Ez.Primary), decimals = 1, durationMs = 1400)
                                Text("Percentile", style = ezText(10.sp, color = Ez.TextSecondary))
                            }
                        }
                    }
                    Gap(8.dp)
                    Text("Keep practicing to reach 99+", style = ezText(12.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { vm.activeTab = Tab.QUESTIONS })
                }
            }
            Gap(12.dp)

            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).reveal(7), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EzCard(Modifier.weight(1f).fillMaxSize()) {
                    Text("✦ AI Insight", style = ezText(13.sp, FontWeight.Bold, Ez.Purple))
                    Gap(8.dp)
                    Text(buildAnnotatedString {
                        append("You're doing well in ")
                        withStyle(SpanStyle(color = Ez.AccentBlue, fontWeight = FontWeight.Bold)) { append("QA!") }
                        append(" Focus a bit more on ")
                        withStyle(SpanStyle(color = Ez.Success, fontWeight = FontWeight.Bold)) { append("DILR") }
                        append(" sets to improve accuracy.")
                    }, style = ezText(12.sp, color = Ez.TextBody, lineHeight = 17.sp), modifier = Modifier.weight(1f))
                    Gap(8.dp); DividerLine(); Gap(8.dp)
                    Text("View Details ›", style = ezText(12.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { vm.activeTab = Tab.COACH })
                }
                EzCard(Modifier.weight(1f).fillMaxSize()) {
                    Text("Upcoming Mock", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                    Gap(10.dp)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconBadge(Ez.DilrBg, 38.dp, 12.dp) { Emoji("📆", 16) }
                        HGap(8.dp)
                        Column {
                            Text("Mini Mock Test", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                            Text("Tomorrow, 9:00 AM", style = ezText(11.sp, color = Ez.TextSecondary))
                        }
                    }
                    Gap(8.dp); DividerLine(); Gap(8.dp)
                    Text("Prepare Now ›", style = ezText(12.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { vm.activeTab = Tab.MOCKS })
                }
            }
            Gap(12.dp)

            EzCard(Modifier.fillMaxWidth().reveal(8)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent Performance", style = ezText(16.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.weight(1f))
                    Text("View All ›", style = ezText(12.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { vm.activeTab = Tab.COACH })
                }
                Gap(14.dp)
                val solved = vm.progress.totalSolved
                val accuracy = if (solved > 0) (vm.progress.totalCorrect * 100 / solved).coerceAtMost(100) else 84
                Row(Modifier.fillMaxWidth()) {
                    PerfItem("🎯", Ez.DilrBg, "Accuracy", Modifier.weight(1f), { CountUp(accuracy.toDouble(), ezText(18.sp, FontWeight.ExtraBold, Ez.TextDark), suffix = "%") }) { Delta("6%") }
                    PerfItem("🕐", Ez.VarcBg, "Avg. Time / Q", Modifier.weight(1f), { Text("1m 24s", style = ezText(18.sp, FontWeight.ExtraBold, Ez.TextDark)) }) { Delta("10s", up = false) }
                    PerfItem("📋", Ez.PurpleBg, "Questions Solved", Modifier.weight(1f), { CountUp(solved.toDouble(), ezText(18.sp, FontWeight.ExtraBold, Ez.TextDark)) }) { Delta("18") }
                }
            }
            Gap(16.dp)
        }

        // Account dropdown
        AnimatedVisibility(
            menuOpen,
            enter = fadeIn(tween(160)) + scaleIn(spring(0.7f, 600f), initialScale = 0.85f, transformOrigin = TransformOrigin(1f, 0f)),
            exit = fadeOut(tween(120)) + scaleOut(tween(150), targetScale = 0.9f, transformOrigin = TransformOrigin(1f, 0f)),
        ) {
            AccountMenu(
                onClose = { menuOpen = false },
                onProfile = { menuOpen = false; profileOpen = true },
                onNews = { menuOpen = false; newsOpen = true },
                onLeaderboard = { menuOpen = false; leaderOpen = true },
                onReset = { menuOpen = false; confirmReset = true },
                onLogout = { menuOpen = false; vm.logOut(); onSignedOut() },
            )
        }
    }

    if (notifOpen) NotificationSheet(onDismiss = { notifOpen = false }) { type ->
        notifOpen = false
        vm.activeTab = when (type) { NotifType.MOCK -> Tab.MOCKS; NotifType.COACH -> Tab.COACH; else -> Tab.QUESTIONS }
    }
    if (profileOpen) ProfileSheet(vm) { profileOpen = false }
    if (newsOpen) NewsSheet { newsOpen = false }
    if (leaderOpen) LeaderboardSheet(vm) { leaderOpen = false }
    if (confirmReset) ConfirmDialog(
        title = "Reset All Application Data",
        message = "Are you sure you want to reset all application data? This will permanently clear all saved progress, attempts, streak, custom colleges, and bookmarks.",
        confirm = "Reset Data",
        destructive = true,
        onDismiss = { confirmReset = false },
        onConfirm = { confirmReset = false; vm.clearAllData(); onSignedOut() },
    )
}

@Composable
fun SectionGlyph(s: Section, size: Int = 44) {
    val glyph = when (s) { Section.VARC -> "A"; Section.QA -> "×÷"; Section.DILR -> "☰" }
    IconBadge(Ez.sectionBg(s), size.dp, (size / 3.1f).dp) {
        Text(glyph, style = ezText(if (glyph.length > 1) 14.sp else 18.sp, FontWeight.Bold, Ez.sectionColor(s)))
    }
}

@Composable
fun StreakDots(bars: List<Analytics.Bar>, onDark: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        bars.forEachIndexed { i, b ->
            val s = animatedFraction(1f, 500, 400 + i * 70)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(22.dp).graphicsLayer { scaleX = s; scaleY = s }.clip(CircleShape)
                        .background(
                            when {
                                b.active -> if (onDark) Color(0xFFFFB020) else Ez.Success
                                onDark -> Color.White.copy(alpha = 0.15f)
                                else -> Ez.Track
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) { if (b.active) Text("✓", style = ezText(11.sp, FontWeight.Bold, Color.White)) }
                Gap(3.dp)
                Text(b.dayLabel, style = ezText(10.sp, color = if (onDark) Color.White.copy(alpha = 0.7f) else Ez.TextMuted))
            }
        }
    }
}

@Composable
private fun PerfItem(icon: String, bg: Color, label: String, modifier: Modifier, value: @Composable () -> Unit, delta: @Composable () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        IconBadge(bg, 40.dp, 20.dp) { Emoji(icon, 16) }
        Gap(6.dp)
        Text(label, style = ezText(11.sp, color = Ez.TextSecondary))
        value()
        delta()
    }
}

@Composable
private fun ContinueButton(modifier: Modifier, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "shine")
    val shine by t.animateFloat(-0.4f, 1.4f, infiniteRepeatable(tween(2400, 800), RepeatMode.Restart), label = "s")
    Box(
        modifier.fillMaxWidth().height(58.dp).shadow(12.dp, RoundedCornerShape(18.dp), spotColor = Ez.Primary)
            .clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(listOf(Ez.Primary, Color(0xFF1E4FBF))))
            .pressable(onClick = onClick)
    ) {
        // Moving highlight sweep
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(
                    0f to Color.Transparent, (shine - 0.15f).coerceIn(0f, 1f) to Color.Transparent,
                    shine.coerceIn(0f, 1f) to Color.White.copy(alpha = 0.18f),
                    (shine + 0.15f).coerceIn(0f, 1f) to Color.Transparent, 1f to Color.Transparent,
                )
            )
        )
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) { Emoji("📖", 16) }
            HGap(12.dp)
            Text("Continue Practice", style = ezText(16.sp, FontWeight.Bold, Color.White), modifier = Modifier.weight(1f))
            Text("→", style = ezText(20.sp, FontWeight.Bold, Color.White))
        }
    }
}
