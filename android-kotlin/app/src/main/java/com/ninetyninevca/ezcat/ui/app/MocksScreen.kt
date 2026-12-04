package com.ninetyninevca.ezcat.ui.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.data.AnswerCheck
import com.ninetyninevca.ezcat.data.DailySetCounts
import com.ninetyninevca.ezcat.data.ELIGIBLE_FULL_MOCKS
import com.ninetyninevca.ezcat.data.MockAttempt
import com.ninetyninevca.ezcat.data.MockType
import com.ninetyninevca.ezcat.data.Question
import com.ninetyninevca.ezcat.data.Section
import com.ninetyninevca.ezcat.data.SectionScore
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.ui.components.ConfettiHost
import com.ninetyninevca.ezcat.ui.components.Emoji
import com.ninetyninevca.ezcat.ui.components.EzCard
import com.ninetyninevca.ezcat.ui.components.EzSheet
import com.ninetyninevca.ezcat.ui.components.EzTextField
import com.ninetyninevca.ezcat.ui.components.FullScreenOverlay
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.HGap
import com.ninetyninevca.ezcat.ui.components.IconBadge
import com.ninetyninevca.ezcat.ui.components.OverlayHeader
import com.ninetyninevca.ezcat.ui.components.PrimaryButton
import com.ninetyninevca.ezcat.ui.components.ProgressRing
import com.ninetyninevca.ezcat.ui.components.richText
import com.ninetyninevca.ezcat.ui.motion.CountUp
import com.ninetyninevca.ezcat.ui.motion.Ease
import com.ninetyninevca.ezcat.ui.motion.pop
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.sheets.ConfirmDialog
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class MockSession(
    val type: MockType, val title: String, val year: Int?, val slot: Int?, val section: Section?,
    val questions: List<Question>, val durationMinutes: Int,
)

private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")
private val dateTimeFmt = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a")
fun fmtDate(iso: String, withTime: Boolean = false): String = runCatching {
    Instant.parse(iso).atZone(ZoneId.systemDefault()).format(if (withTime) dateTimeFmt else dateFmt)
}.getOrDefault("Today")

@Composable
fun MocksScreen(vm: AppViewModel) {
    var selectorOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var session by remember { mutableStateOf<MockSession?>(null) }
    var analysis by remember { mutableStateOf<MockAttempt?>(null) }
    val scope = rememberCoroutineScope()

    val mocks = vm.progress.mockAttempts
    val total = mocks.size
    val best = mocks.maxOfOrNull { it.totalScore } ?: 0
    val avgAcc = if (total > 0) mocks.sumOf { it.accuracyPct } / total else 0.0
    val avgScore = if (total > 0) mocks.sumOf { it.totalScore * 100.0 / it.maxPossibleScore.coerceAtLeast(1) } / total else 0.0

    fun start(block: suspend () -> MockSession?) {
        loading = true
        scope.launch {
            session = runCatching { block() }.getOrNull()
            loading = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth().reveal(0), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mock Tests", style = ezText(26.sp, FontWeight.ExtraBold, Ez.TextDark))
                    Text("Practice like it's CAT day.", style = ezText(14.sp, color = Ez.TextSecondary))
                }
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Ez.Background).border(1.dp, Ez.Border, RoundedCornerShape(12.dp))
                        .pressable { historyOpen = true }.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) { Emoji("🗓️", 13); HGap(5.dp); Text("History ($total)", style = ezText(12.sp, FontWeight.SemiBold, Ez.Primary)) }
            }
            Gap(14.dp)

            // Performance hero
            Column(
                Modifier.fillMaxWidth().reveal(1).shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Ez.Primary)
                    .clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Ez.Primary, Color(0xFF3A2D9C)))).padding(16.dp)
            ) {
                Text("Your Mock Performance", style = ezText(15.sp, FontWeight.Bold, Color.White))
                Gap(12.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PerfTile("Mocks Taken", total.toDouble(), "", "📄", Modifier.weight(1f))
                    PerfTile("Best Raw Score", best.toDouble(), "", "🏆", Modifier.weight(1f))
                }
                Gap(10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PerfTile("Avg. Score %", avgScore, "%", "🎯", Modifier.weight(1f))
                    PerfTile("Avg. Accuracy", avgAcc, "%", "🛡️", Modifier.weight(1f))
                }
            }
            AnimatedVisibility(loading) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(14.dp)).background(Ez.VarcBg).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Ez.Primary, strokeWidth = 2.dp); HGap(10.dp)
                    Text("Preparing real exam paper from database...", style = ezText(13.sp, FontWeight.Medium, Ez.Primary))
                }
            }
            Gap(18.dp)
            Text("Choose Your Mock", style = ezText(17.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.reveal(2))
            Gap(10.dp)

            MockCard(3, "⏱️", Ez.DilrBg, "Mini Mock", "10 Questions | 15 Mins mixed speed test.", badge = "Quick") {
                CtaPill("Start Mini Mock ›", Ez.Dilr, Ez.DilrBg) {
                    start {
                        val qs = vm.repo.dailyPracticeSet(DailySetCounts(varc = 3, dilr = 3, qa = 4))
                        MockSession(MockType.MINI, "Daily Mini Mock (15 Min Speed Test)", null, null, null, qs, 15)
                    }
                }
            }
            Gap(12.dp)
            MockCard(4, "📖", Ez.VarcBg, "Sectional Mock", "40 Mins timed single-section test.") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Section.VARC, Section.DILR, Section.QA).forEach { s ->
                        CtaPill("${s.label} ›", Ez.sectionColor(s), Ez.sectionBg(s), Modifier.weight(1f)) {
                            start {
                                val paper = ELIGIBLE_FULL_MOCKS.random()
                                val exam = vm.mockExam(paper.year, paper.slot)
                                MockSession(MockType.SECTIONAL, "${s.label} Sectional Mock (CAT ${paper.year})", paper.year, paper.slot, s, exam.sections[s].orEmpty(), 40)
                            }
                        }
                    }
                }
            }
            Gap(12.dp)
            MockCard(5, "🏆", Ez.PurpleBg, "Full CAT Mock", "120 Mins complete 3-section exam sitting.") {
                CtaPill("Select Paper ›", Ez.Purple, Ez.PurpleBg) { selectorOpen = true }
            }
            Gap(18.dp)

            Row(Modifier.fillMaxWidth().reveal(6), verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Completed Mocks", style = ezText(17.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.weight(1f))
                if (mocks.isNotEmpty()) Text("View History (${mocks.size})", style = ezText(12.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { historyOpen = true })
            }
            Gap(10.dp)
            EzCard(Modifier.fillMaxWidth().reveal(7)) {
                if (mocks.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Emoji("📝", 32); Gap(8.dp)
                        Text("No completed mocks yet", style = ezText(15.sp, FontWeight.Bold, Ez.TextDark))
                        Gap(4.dp)
                        Text("Take your first Full, Sectional, or Mini Mock above to track score analytics!", style = ezText(13.sp, color = Ez.TextSecondary), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                } else mocks.take(3).forEachIndexed { i, m ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Ez.Border))
                    HistoryRow(m) { analysis = m }
                }
            }
            Gap(16.dp)
        }
    }

    // Paper selector
    FullScreenOverlay(selectorOpen, onBack = { selectorOpen = false }) {
        OverlayHeader("Select Full CAT Mock Paper", onClose = { selectorOpen = false })
        Text("Eligible sittings with complete 3-section data (VARC, DILR & QA):", style = ezText(13.sp, color = Ez.TextSecondary), modifier = Modifier.padding(16.dp))
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(ELIGIBLE_FULL_MOCKS) { i, p ->
                EzCard(Modifier.fillMaxWidth().reveal(i, step = 40, baseDelay = 200), padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Ez.PurpleBg, 44.dp, 14.dp) { Emoji("🎓", 20) }
                        HGap(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(p.label, style = ezText(14.sp, FontWeight.Bold, Ez.TextDark))
                            Text("${p.total} Questions • 120 Mins", style = ezText(12.sp, color = Ez.TextSecondary))
                        }
                        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Ez.Primary).pressable {
                            selectorOpen = false
                            start {
                                val exam = vm.mockExam(p.year, p.slot)
                                MockSession(MockType.FULL, p.label, p.year, p.slot, null,
                                    exam.sections[Section.VARC].orEmpty() + exam.sections[Section.DILR].orEmpty() + exam.sections[Section.QA].orEmpty(), 120)
                            }
                        }.padding(horizontal = 14.dp, vertical = 9.dp)) { Text("Start ›", style = ezText(13.sp, FontWeight.Bold, Color.White)) }
                    }
                }
            }
            item { Gap(20.dp) }
        }
    }

    // Full history
    FullScreenOverlay(historyOpen, onBack = { historyOpen = false }) {
        OverlayHeader("Complete Mock History", onClose = { historyOpen = false })
        if (mocks.isEmpty()) Text("No mock attempts recorded yet.", style = ezText(14.sp, color = Ez.TextSecondary), modifier = Modifier.padding(20.dp))
        LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(mocks) { i, m ->
                EzCard(Modifier.fillMaxWidth().reveal(i, step = 40, baseDelay = 150), padding = 14.dp) {
                    Row(Modifier.pressable { historyOpen = false; analysis = m }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.title, style = ezText(14.sp, FontWeight.Bold, Ez.TextDark))
                            Text("${fmtDate(m.timestamp, true)} • ${m.attemptedCount}/${m.totalQuestions} Attempted", style = ezText(12.sp, color = Ez.TextSecondary))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Ez.Primary)) { append("${m.totalScore}") }
                                append(" / ${m.maxPossibleScore}")
                            }, style = ezText(14.sp, color = Ez.TextSecondary))
                            Text("${m.accuracyPct.roundToInt()}% Accuracy", style = ezText(11.sp, FontWeight.SemiBold, Ez.Success))
                        }
                    }
                }
            }
        }
    }

    MockSessionOverlay(vm, session, onClose = { session = null }) { attempt -> session = null; analysis = attempt }
    MockAnalysisOverlay(analysis) { analysis = null }
}

@Composable
private fun PerfTile(label: String, value: Double, suffix: String, icon: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.1f)).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = ezText(11.sp, FontWeight.Medium, Color.White.copy(alpha = 0.75f)), modifier = Modifier.weight(1f))
            Emoji(icon, 13)
        }
        CountUp(value, ezText(24.sp, FontWeight.ExtraBold, Color.White), suffix = suffix)
    }
}

@Composable
private fun MockCard(i: Int, icon: String, bg: Color, name: String, desc: String, badge: String? = null, cta: @Composable () -> Unit) {
    EzCard(Modifier.fillMaxWidth().reveal(i, step = 80)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(bg, 52.dp, 26.dp) { Emoji(icon, 24) }
            HGap(14.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = ezText(16.sp, FontWeight.Bold, Ez.TextDark))
                    if (badge != null) {
                        HGap(8.dp)
                        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(Ez.Warning).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text(badge, style = ezText(10.sp, FontWeight.Bold, Color.White))
                        }
                    }
                }
                Text(desc, style = ezText(12.sp, color = Ez.TextSecondary))
            }
        }
        Gap(12.dp)
        cta()
    }
}

@Composable
private fun CtaPill(text: String, fg: Color, bg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg).pressable(onClick = onClick).padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
        Text(text, style = ezText(13.sp, FontWeight.Bold, fg))
    }
}

@Composable
private fun HistoryRow(m: MockAttempt, onClick: () -> Unit) {
    val (icon, bg) = when (m.type) { MockType.FULL -> "🏆" to Ez.PurpleBg; MockType.SECTIONAL -> "📖" to Ez.VarcBg; MockType.MINI -> "⏱️" to Ez.DilrBg }
    Row(Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(bg, 40.dp, 12.dp) { Emoji(icon, 18) }
        HGap(10.dp)
        Column(Modifier.weight(1f)) {
            Text(m.title, style = ezText(13.sp, FontWeight.Bold, Ez.TextDark), maxLines = 1)
            Text("${fmtDate(m.timestamp)} • ${m.attemptedCount}/${m.totalQuestions} Attempted", style = ezText(11.sp, color = Ez.TextSecondary))
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("${m.totalScore}", style = ezText(16.sp, FontWeight.ExtraBold, Ez.Primary))
            Text("${m.accuracyPct.roundToInt()}% Acc", style = ezText(10.sp, color = Ez.TextSecondary))
        }
        HGap(6.dp)
        Text("›", style = ezText(18.sp, color = Ez.TextMuted))
    }
}

// ─── Mock session (exam mode) ────────────────────────────────────────────────

@Composable
private fun MockSessionOverlay(vm: AppViewModel, session: MockSession?, onClose: () -> Unit, onComplete: (MockAttempt) -> Unit) {
    var kept by remember { mutableStateOf<MockSession?>(null) }
    if (session != null) kept = session
    val s = kept
    var confirmExit by remember { mutableStateOf(false) }
    FullScreenOverlay(session != null, onBack = { confirmExit = true }) {
        if (s != null) MockSessionContent(vm, s, onExit = { confirmExit = true }, onComplete = onComplete)
    }
    if (confirmExit) ConfirmDialog(
        "Leave this mock?", "Your answers in this sitting won't be saved.", "Leave", destructive = true,
        onDismiss = { confirmExit = false }, onConfirm = { confirmExit = false; onClose() },
    )
}

@Composable
private fun MockSessionContent(vm: AppViewModel, s: MockSession, onExit: () -> Unit, onComplete: (MockAttempt) -> Unit) {
    val sections = remember(s) { listOf(Section.QA, Section.DILR, Section.VARC).filter { sec -> s.questions.any { it.section == sec } } }
    var active by remember(s) { mutableStateOf(s.section ?: sections.firstOrNull() ?: Section.QA) }
    var indexBy by remember(s) { mutableStateOf(Section.entries.associateWith { 0 }) }
    var answers by remember(s) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var timeLeft by remember(s) { mutableIntStateOf(s.durationMinutes * 60) }
    var paletteOpen by remember { mutableStateOf(false) }
    var confirmSubmit by remember { mutableStateOf(false) }
    var forward by remember { mutableStateOf(true) }

    fun submit() {
        val spent = (s.durationMinutes * 60 - timeLeft).coerceAtLeast(1)
        val by = Section.entries.associateWith { SectionScore() }.toMutableMap()
        var totalScore = 0; var max = 0; var att = 0; var cor = 0; var inc = 0; var un = 0
        s.questions.forEach { q ->
            var d = by[q.section]!!.copy(maxScore = by[q.section]!!.maxScore + 3); max += 3
            val a = answers[q.id]
            if (!a.isNullOrBlank()) {
                att++; d = d.copy(attempted = d.attempted + 1)
                if (AnswerCheck.isCorrect(q, a)) { cor++; totalScore += 3; d = d.copy(correct = d.correct + 1, score = d.score + 3) }
                else { inc++; d = d.copy(incorrect = d.incorrect + 1); if (!q.isTITA) { totalScore -= 1; d = d.copy(score = d.score - 1) } }
            } else { un++; d = d.copy(unattempted = d.unattempted + 1) }
            by[q.section] = d
        }
        val final = by.mapValues { (_, d) -> d.copy(accuracyPct = if (d.attempted > 0) d.correct * 100.0 / d.attempted else 0.0) }
        val attempt = MockAttempt(
            id = "mock_${System.currentTimeMillis()}", type = s.type, title = s.title, year = s.year, slot = s.slot, section = s.section,
            timestamp = Instant.now().toString(), timeTakenSec = spent, totalQuestions = s.questions.size,
            attemptedCount = att, correctCount = cor, incorrectCount = inc, unattemptedCount = un,
            totalScore = totalScore, maxPossibleScore = max, accuracyPct = if (att > 0) cor * 100.0 / att else 0.0, bySection = final,
        )
        vm.recordMock(attempt)
        onComplete(attempt)
    }

    LaunchedEffect(s) {
        while (timeLeft > 0) { delay(1000); timeLeft-- }
        submit()
    }

    val sectionQs = s.questions.filter { it.section == active }
    val idx = (indexBy[active] ?: 0).coerceIn(0, (sectionQs.size - 1).coerceAtLeast(0))
    val q = sectionQs.getOrNull(idx)
    val urgent = timeLeft < 5 * 60

    // Header with live timer
    Row(Modifier.fillMaxWidth().background(Ez.Background).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(Ez.PageBg).pressable(onClick = onExit), contentAlignment = Alignment.Center) {
            Text("✕", style = ezText(14.sp, FontWeight.Bold, Ez.TextSecondary))
        }
        HGap(10.dp)
        Text(s.title, style = ezText(14.sp, FontWeight.Bold, Ez.Primary), maxLines = 1, modifier = Modifier.weight(1f))
        val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(1f, if (urgent) 1.08f else 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "p")
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).background(if (urgent) Ez.DangerBg else Ez.VarcBg)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Emoji("⏱️", 12); HGap(4.dp)
            Text(
                "%02d:%02d".format(timeLeft / 60, timeLeft % 60),
                style = ezText((13 * pulse.value).sp, FontWeight.ExtraBold, if (urgent) Ez.Danger else Ez.Primary),
            )
        }
        HGap(8.dp)
        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Ez.Success).pressable { confirmSubmit = true }.padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text("Submit", style = ezText(13.sp, FontWeight.Bold, Color.White))
        }
    }
    // Section tabs
    Row(Modifier.fillMaxWidth().background(Ez.Background).padding(horizontal = 14.dp).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        sections.forEach { sec ->
            val on = sec == active
            val bg by animateColorAsState(if (on) Ez.Primary else Ez.PageBg, tween(220), label = "st")
            val count = s.questions.count { it.section == sec }
            val done = s.questions.count { it.section == sec && !answers[it.id].isNullOrBlank() }
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(bg).pressable { forward = sec.ordinal > active.ordinal; active = sec }.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text("${sec.label} ($done/$count)", style = ezText(12.sp, FontWeight.Bold, if (on) Color.White else Ez.TextSecondary))
            }
        }
        Box(Modifier.weight(1f))
        Box(Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, Ez.Border, RoundedCornerShape(10.dp)).pressable { paletteOpen = true }.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text("▦ Palette", style = ezText(12.sp, FontWeight.Bold, Ez.Primary))
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(buildAnnotatedString {
                append("Question ")
                withStyle(SpanStyle(color = Ez.AccentBlue, fontWeight = FontWeight.ExtraBold)) { append("${idx + 1}") }
                append(" of ${sectionQs.size}")
            }, style = ezText(15.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.weight(1f))
            if (q != null) Text("Clear Answer", style = ezText(12.sp, FontWeight.SemiBold, Ez.Danger), modifier = Modifier.pressable { answers = answers - q.id })
        }
        Gap(10.dp)
        if (q == null) Text("No questions in this section.", style = ezText(14.sp, color = Ez.TextSecondary))
        else AnimatedContent(
            q,
            transitionSpec = {
                val d = if (forward) 1 else -1
                (slideInHorizontally(tween(420, easing = Ease.ExpoOut)) { d * it / 2 } + fadeIn(tween(280))) togetherWith
                    (slideOutHorizontally(tween(320)) { -d * it / 3 } + fadeOut(tween(180)))
            },
            contentKey = { it.id }, label = "mockq",
        ) { qq ->
            val cur = answers[qq.id].orEmpty()
            EzCard(Modifier.fillMaxWidth()) {
                Text(richText(qq.prompt), style = ezText(15.sp, FontWeight.Medium, Ez.TextBody, lineHeight = 22.sp))
                Gap(14.dp)
                if (!qq.isTITA) qq.options.forEach { opt ->
                    val on = cur.equals(opt.key, true)
                    val bg by animateColorAsState(if (on) Ez.SelectedBg else Ez.Background, tween(200), label = "mo")
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(14.dp)).background(bg)
                            .border(BorderStroke(1.5.dp, if (on) Ez.Primary else Ez.Border), RoundedCornerShape(14.dp))
                            .pressable(pressedScale = 0.98f) { answers = answers + (qq.id to opt.key) }.pop(on).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (on) Ez.Primary else Ez.PageBg), contentAlignment = Alignment.Center) {
                            Text(opt.key, style = ezText(13.sp, FontWeight.Bold, if (on) Color.White else Ez.TextSecondary))
                        }
                        HGap(12.dp)
                        Text(richText(displayOption(opt)), style = ezText(14.sp, color = Ez.TextBody, lineHeight = 20.sp), modifier = Modifier.weight(1f))
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Ez.PurpleBg).padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text("⌨️ Type In The Answer (TITA)", style = ezText(11.sp, FontWeight.SemiBold, Ez.Purple))
                        }
                        HGap(8.dp); Text("No negative marking", style = ezText(11.sp, color = Ez.TextSecondary))
                    }
                    Gap(10.dp)
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ez.PageBg)
                            .border(1.5.dp, if (cur.isNotEmpty()) Ez.Primary else Ez.Border, RoundedCornerShape(14.dp)).padding(16.dp)
                    ) { EzTextField(cur, { answers = answers + (qq.id to it) }, "Type your numeric or word answer...", style = ezText(16.sp, FontWeight.SemiBold, Ez.TextBody)) }
                }
            }
        }
        Gap(12.dp)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ez.WarningBg).padding(12.dp)) {
            Text("🔒 Official Exam Mode", style = ezText(13.sp, FontWeight.Bold, Ez.Warning))
            Text("Hint and Ask AI are disabled during active mock sessions to mirror real CAT testing conditions.", style = ezText(12.sp, color = Ez.TextBody))
        }
        Gap(14.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (idx == 0) Ez.Track else Ez.Background)
                    .border(1.dp, Ez.Border, RoundedCornerShape(14.dp))
                    .pressable(enabled = idx > 0) { forward = false; indexBy = indexBy + (active to (idx - 1).coerceAtLeast(0)) }.padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) { Text("← Previous", style = ezText(14.sp, FontWeight.Bold, if (idx == 0) Ez.TextMuted else Ez.Primary)) }
            Box(
                Modifier.weight(1.3f).clip(RoundedCornerShape(14.dp)).background(Ez.Primary)
                    .pressable { if (sectionQs.isNotEmpty()) { forward = true; indexBy = indexBy + (active to (idx + 1) % sectionQs.size) } }.padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) { Text(if (idx == sectionQs.size - 1) "Review / Next" else "Save & Next →", style = ezText(14.sp, FontWeight.Bold, Color.White)) }
        }
        Gap(30.dp)
    }

    if (paletteOpen) EzSheet(onDismiss = { paletteOpen = false }) {
        PaletteContent(
            "Question Palette - ${active.label}", sectionQs.size, idx,
            answered = { i -> !answers[sectionQs[i].id].isNullOrBlank() },
            onPick = { forward = it > idx; indexBy = indexBy + (active to it); paletteOpen = false },
            onClose = { paletteOpen = false },
        )
    }
    if (confirmSubmit) ConfirmDialog(
        "Submit Mock Test",
        "Are you sure you want to finish this mock? You have answered ${answers.values.count { it.isNotBlank() }} of ${s.questions.size} questions.",
        "Submit", destructive = false,
        onDismiss = { confirmSubmit = false }, onConfirm = { confirmSubmit = false; submit() },
    )
}

// ─── Analysis report ─────────────────────────────────────────────────────────

@Composable
private fun MockAnalysisOverlay(attempt: MockAttempt?, onClose: () -> Unit) {
    var kept by remember { mutableStateOf<MockAttempt?>(null) }
    if (attempt != null) kept = attempt
    val a = kept
    var burst by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt?.id) { if (attempt != null && attempt.accuracyPct >= 60 && attempt.attemptedCount > 0) burst++ }
    FullScreenOverlay(attempt != null, onBack = onClose) {
        if (a != null) Box {
            Column {
                OverlayHeader("Mock Analysis Report", onClose = onClose)
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Column(
                        Modifier.fillMaxWidth().reveal(0, baseDelay = 250).shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Ez.Primary)
                            .clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Ez.Primary, Color(0xFF1E4FBF)))).padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text(a.title, style = ezText(16.sp, FontWeight.Bold, Color.White))
                                Text("Completed on ${fmtDate(a.timestamp)}", style = ezText(12.sp, color = Color.White.copy(alpha = 0.75f)))
                            }
                            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text(a.type.id.uppercase(), style = ezText(10.sp, FontWeight.Bold, Color.White))
                            }
                        }
                        Gap(16.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Raw Score", style = ezText(12.sp, color = Color.White.copy(alpha = 0.75f)))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    CountUp(a.totalScore.toDouble(), ezText(40.sp, FontWeight.ExtraBold, Color.White), durationMs = 1400, delayMs = 500)
                                    Text(" / ${a.maxPossibleScore}", style = ezText(16.sp, FontWeight.SemiBold, Color.White.copy(alpha = 0.7f)), modifier = Modifier.padding(bottom = 8.dp))
                                }
                            }
                            ProgressRing((a.accuracyPct / 100).toFloat(), 74.dp, 8.dp, Color(0xFF7CF0B0)) {
                                Text("${a.accuracyPct.roundToInt()}%", style = ezText(14.sp, FontWeight.ExtraBold, Color.White))
                            }
                        }
                        Text("+3 for Correct | -1 for Wrong MCQ | 0 for Wrong TITA", style = ezText(11.sp, color = Color.White.copy(alpha = 0.7f)))
                    }
                    Gap(12.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Metric(1, "🎯", Ez.DilrBg, "Accuracy", "${a.accuracyPct.roundToInt()}%", Modifier.weight(1f))
                        Metric(2, "⏱️", Ez.VarcBg, "Time Taken", "${a.timeTakenSec / 60}m ${a.timeTakenSec % 60}s", Modifier.weight(1f))
                        Metric(3, "📋", Ez.PurpleBg, "Attempted", "${a.attemptedCount} / ${a.totalQuestions}", Modifier.weight(1f))
                    }
                    Gap(12.dp)
                    EzCard(Modifier.fillMaxWidth().reveal(4, baseDelay = 250)) {
                        Text("Question Breakdown", style = ezText(15.sp, FontWeight.Bold, Ez.TextDark))
                        Gap(12.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Breakdown(a.correctCount, "Correct", Ez.Success, Ez.SuccessBg, Modifier.weight(1f))
                            Breakdown(a.incorrectCount, "Incorrect", Ez.Danger, Ez.DangerBg, Modifier.weight(1f))
                            Breakdown(a.unattemptedCount, "Unattempted", Ez.TextSecondary, Ez.Track, Modifier.weight(1f))
                        }
                    }
                    Gap(12.dp)
                    EzCard(Modifier.fillMaxWidth().reveal(5, baseDelay = 250)) {
                        Text("Section Breakdown", style = ezText(15.sp, FontWeight.Bold, Ez.TextDark))
                        listOf(Section.VARC, Section.DILR, Section.QA).forEach { sec ->
                            val d = a.bySection[sec] ?: return@forEach
                            if (d.maxScore == 0) return@forEach
                            Gap(12.dp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(sec.label, style = ezText(14.sp, FontWeight.ExtraBold, Ez.sectionColor(sec)))
                                    Text("${d.correct} Correct | ${d.incorrect} Incorrect | ${d.unattempted} Left", style = ezText(11.sp, color = Ez.TextSecondary))
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${d.score} / ${d.maxScore}", style = ezText(14.sp, FontWeight.Bold, Ez.TextDark))
                                    Text("${d.accuracyPct.roundToInt()}% Acc", style = ezText(11.sp, color = Ez.TextSecondary))
                                }
                            }
                            Gap(6.dp)
                            com.ninetyninevca.ezcat.ui.components.AnimatedBar(
                                (d.score.coerceAtLeast(0).toFloat() / d.maxScore), color = Ez.sectionColor(sec), height = 6.dp, delayMs = 600,
                            )
                        }
                    }
                    Gap(16.dp)
                    PrimaryButton("Back to Mocks", height = 56.dp, onClick = onClose)
                    Gap(20.dp)
                }
            }
            ConfettiHost(burst, delayMs = 600)
        }
    }
}

@Composable
private fun Metric(i: Int, icon: String, bg: Color, label: String, value: String, modifier: Modifier) {
    EzCard(modifier.reveal(i, baseDelay = 250), padding = 12.dp) {
        IconBadge(bg, 34.dp, 10.dp) { Emoji(icon, 15) }
        Gap(6.dp)
        Text(label, style = ezText(11.sp, color = Ez.TextSecondary))
        Text(value, style = ezText(14.sp, FontWeight.ExtraBold, Ez.TextDark), maxLines = 1)
    }
}

@Composable
private fun Breakdown(v: Int, label: String, fg: Color, bg: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(bg).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CountUp(v.toDouble(), ezText(22.sp, FontWeight.ExtraBold, fg), delayMs = 500)
        Text(label, style = ezText(11.sp, FontWeight.Medium, Ez.TextSecondary))
    }
}
