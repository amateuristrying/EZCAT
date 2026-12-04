package com.ninetyninevca.ezcat.ui.app

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.data.AnswerCheck
import com.ninetyninevca.ezcat.data.Question
import com.ninetyninevca.ezcat.data.Section
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.state.Tab
import com.ninetyninevca.ezcat.ui.components.AnimatedBar
import com.ninetyninevca.ezcat.ui.components.ConfettiHost
import com.ninetyninevca.ezcat.ui.components.Emoji
import com.ninetyninevca.ezcat.ui.components.EzCard
import com.ninetyninevca.ezcat.ui.components.EzSheet
import com.ninetyninevca.ezcat.ui.components.EzTextField
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.HGap
import com.ninetyninevca.ezcat.ui.components.IconBadge
import com.ninetyninevca.ezcat.ui.components.PrimaryButton
import com.ninetyninevca.ezcat.ui.components.CloseCircle
import com.ninetyninevca.ezcat.ui.components.richText
import com.ninetyninevca.ezcat.ui.motion.Ease
import com.ninetyninevca.ezcat.ui.motion.pop
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.motion.shake
import com.ninetyninevca.ezcat.ui.sheets.AskAiSheet
import com.ninetyninevca.ezcat.ui.sheets.ReportSheet
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText
import kotlinx.coroutines.launch

private val SECTION_ORDER = listOf(Section.QA, Section.DILR, Section.VARC)

@Composable
fun QuestionsScreen(vm: AppViewModel) {
    var active by remember { mutableStateOf(Section.QA) }
    var indexBy by remember { mutableStateOf(Section.entries.associateWith { 0 }) }
    var paletteOpen by remember { mutableStateOf(false) }
    var askOpen by remember { mutableStateOf(false) }
    var reportOpen by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var fetching by remember { mutableStateOf(false) }
    var forward by remember { mutableStateOf(true) }
    var confetti by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { if (vm.dailyQuestions.isEmpty()) vm.loadDailyPracticeSet() }

    if (vm.isQuestionsLoading && vm.dailyQuestions.isEmpty()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator(color = Ez.Primary)
            Gap(14.dp)
            Text("Loading Today's Practice Questions...", style = ezText(14.sp, FontWeight.Medium, Ez.TextSecondary))
        }
        return
    }

    val sectionQs = vm.dailyQuestions.filter { it.section == active }
    val idx = (indexBy[active] ?: 0).coerceIn(0, (sectionQs.size - 1).coerceAtLeast(0))
    val q = sectionQs.getOrNull(idx)
    val today = vm.todayProgress

    fun go(to: Int, fwd: Boolean = true) { forward = fwd; indexBy = indexBy + (active to to); notice = null }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth().reveal(0), verticalAlignment = Alignment.CenterVertically) {
                Text("Questions", style = ezText(26.sp, FontWeight.ExtraBold, Ez.TextDark), modifier = Modifier.weight(1f))
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Ez.DangerBg).pressable { vm.activeTab = Tab.HOME }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("⏻", style = ezText(13.sp, FontWeight.Bold, Ez.Danger)); HGap(6.dp)
                    Text("End Session", style = ezText(13.sp, FontWeight.SemiBold, Ez.Danger))
                }
            }
            Gap(10.dp)
            Row(Modifier.fillMaxWidth().reveal(1), verticalAlignment = Alignment.CenterVertically) {
                Text("Today's Plan", style = ezText(13.sp, FontWeight.SemiBold, Ez.TextSecondary), modifier = Modifier.weight(1f))
                Section.entries.forEach { s ->
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Ez.sectionColor(s))); HGap(4.dp)
                    Text("${s.label} ${today.bySection[s]?.total ?: 0}", style = ezText(11.sp, FontWeight.Medium, Ez.TextSecondary)); HGap(10.dp)
                }
            }
            Gap(12.dp)

            // Section tabs + palette
            Row(Modifier.fillMaxWidth().reveal(2), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SECTION_ORDER.forEach { s ->
                        val on = s == active
                        val bg by animateColorAsState(if (on) Ez.Primary else Ez.Background, tween(250), label = "tb")
                        val sp = today.bySection[s]
                        Row(
                            Modifier.weight(1f).shadow(if (on) 8.dp else 2.dp, RoundedCornerShape(14.dp), spotColor = Ez.Primary)
                                .clip(RoundedCornerShape(14.dp)).background(bg).pressable { if (!on) { forward = s.ordinal > active.ordinal; active = s; notice = null } }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBadge(if (on) Color.White.copy(alpha = 0.16f) else Ez.sectionBg(s), 26.dp, 8.dp) {
                                Text(if (s == Section.VARC) "A" else "☰", style = ezText(12.sp, FontWeight.Bold, if (on) Color.White else Ez.sectionColor(s)))
                            }
                            HGap(6.dp)
                            Column {
                                Text(s.label, style = ezText(12.sp, FontWeight.Bold, if (on) Color.White else Ez.TextDark))
                                Text("${sp?.answered ?: 0} / ${sp?.total ?: 0}", style = ezText(10.sp, color = if (on) Color.White.copy(alpha = 0.75f) else Ez.TextSecondary))
                            }
                        }
                    }
                }
                HGap(8.dp)
                Column(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(Ez.Background).border(1.dp, Ez.Border, RoundedCornerShape(14.dp))
                        .pressable { paletteOpen = true }.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("▦", style = ezText(15.sp, FontWeight.Bold, Ez.Primary))
                    Text("Palette", style = ezText(10.sp, FontWeight.SemiBold, Ez.Primary))
                }
            }
            Gap(12.dp)

            if (q == null) {
                Column(Modifier.fillMaxWidth().padding(vertical = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No questions available for ${active.label}.", style = ezText(15.sp, FontWeight.Medium, Ez.TextSecondary))
                    Gap(16.dp)
                    PrimaryButton("Reload Questions", height = 52.dp) { vm.loadDailyPracticeSet() }
                }
            } else {
                // Position + bookmark
                EzCard(Modifier.fillMaxWidth().reveal(3), padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(buildAnnotatedString {
                            append("Question ")
                            withStyle(SpanStyle(color = Ez.AccentBlue, fontWeight = FontWeight.ExtraBold)) { append("${idx + 1}") }
                            append(" of ${sectionQs.size}")
                        }, style = ezText(15.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.weight(1f))
                        Emoji("🕐", 14); HGap(4.dp)
                        Column { Text("12:45", style = ezText(12.sp, FontWeight.Bold, Ez.TextDark)); Text("Est. Time", style = ezText(9.sp, color = Ez.TextSecondary)) }
                        HGap(14.dp)
                        val saved = q.id in vm.progress.bookmarkedQuestionIds
                        Column(Modifier.pressable { vm.toggleBookmark(q.id) }.pop(saved, 1.3f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Emoji(if (saved) "🔖" else "📑", 16)
                            Text(if (saved) "Saved" else "Bookmark", style = ezText(9.sp, FontWeight.SemiBold, if (saved) Ez.AccentBlue else Ez.TextSecondary))
                        }
                    }
                    Gap(10.dp)
                    AnimatedBar((idx + 1f) / sectionQs.size.coerceAtLeast(1), height = 6.dp, delayMs = 0)
                }
                Gap(12.dp)

                AnimatedContent(
                    targetState = q,
                    transitionSpec = {
                        val d = if (forward) 1 else -1
                        (slideInHorizontally(tween(450, easing = Ease.ExpoOut)) { d * it / 2 } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(tween(350)) { -d * it / 3 } + fadeOut(tween(200)))
                    },
                    contentKey = { it.id },
                    label = "question",
                ) { question ->
                    QuestionCard(vm, question, notice)
                }
                Gap(12.dp)

                // Actions
                EzCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                    var hintToggle by remember(q.id) { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth()) {
                        ActionButton("💡", "Hint", Modifier.weight(1f)) { hintToggle = !hintToggle; hintShownFor = if (hintToggle) q.id else null }
                        ActionButton("💬", "Ask AI", Modifier.weight(1f)) { askOpen = true }
                        ActionButton("⚠️", "Report", Modifier.weight(1f)) { reportOpen = true }
                        ActionButton("↻", if (fetching) "Loading..." else "Similar", Modifier.weight(1f)) {
                            if (!fetching) {
                                fetching = true
                                scope.launch {
                                    val m = runCatching { vm.fetchSimilar(q) }.getOrNull()
                                    if (m != null) {
                                        val list = vm.dailyQuestions.filter { it.section == active }
                                        go(list.indexOfFirst { it.id == m.id }.coerceAtLeast(0))
                                        notice = "Loaded a similar concept ${active.label} question!"
                                    } else notice = "No additional similar questions available for ${active.label}."
                                    fetching = false
                                }
                            }
                        }
                    }
                }
                Gap(14.dp)

                val revealed = vm.answers[q.id] != null
                val pending = pendingAnswer[q.id].orEmpty()
                PrimaryButton(
                    if (revealed) "Next Question" else "Check Answer",
                    showArrow = true,
                    height = 58.dp,
                    enabled = revealed || pending.isNotBlank(),
                ) {
                    if (!revealed) {
                        val ok = vm.recordAnswer(q, pending)
                        if (ok) confetti++ else shakeTick[q.id] = (shakeTick[q.id] ?: 0) + 1
                    } else go((idx + 1) % sectionQs.size)
                }
                Gap(16.dp)
            }
        }
        ConfettiHost(confetti)
    }

    if (paletteOpen) {
        EzSheet(onDismiss = { paletteOpen = false }) {
            PaletteContent(
                title = "Question Palette — ${active.label}",
                count = sectionQs.size, current = idx,
                answered = { i -> vm.answers[sectionQs[i].id]?.isNotEmpty() == true },
                bookmarked = { i -> sectionQs[i].id in vm.progress.bookmarkedQuestionIds },
                onPick = { forward = it > idx; go(it, it > idx); paletteOpen = false },
                onClose = { paletteOpen = false },
            )
        }
    }
    if (askOpen && q != null) AskAiSheet(vm, q) { askOpen = false }
    if (reportOpen && q != null) ReportSheet(q.id, onDismiss = { reportOpen = false }) { cat -> notice = "Reported issue '$cat'. Thank you for your feedback!" }
}

// Answer state shared between the card and the primary button (kept outside recomposition scopes).
private val pendingAnswer = androidx.compose.runtime.mutableStateMapOf<String, String>()
private val shakeTick = androidx.compose.runtime.mutableStateMapOf<String, Int>()
private var hintShownFor by mutableStateOf<String?>(null)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionCard(vm: AppViewModel, q: Question, notice: String?) {
    val recorded = vm.answers[q.id]
    val revealed = recorded != null
    val pending = pendingAnswer[q.id] ?: recorded.orEmpty()
    val correct = revealed && AnswerCheck.isCorrect(q, recorded)
    val view = LocalView.current

    LaunchedEffect(revealed) {
        if (revealed) view.performHapticFeedback(if (correct) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT)
    }

    EzCard(Modifier.fillMaxWidth().shake(shakeTick[q.id] ?: 0)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Ez.sectionBg(q.section)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                Text(q.section.label, style = ezText(10.sp, FontWeight.Bold, Ez.sectionColor(q.section)))
            }
            if (q.year != null) {
                HGap(6.dp)
                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Ez.PageBg).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text("CAT ${q.year}${q.slot?.let { " · Slot $it" } ?: ""}", style = ezText(10.sp, FontWeight.SemiBold, Ez.TextSecondary))
                }
            }
        }
        Gap(10.dp)
        Text(richText(q.prompt), style = ezText(15.sp, FontWeight.Medium, Ez.TextBody, lineHeight = 22.sp))
        Gap(14.dp)

        if (!q.isTITA) {
            q.options.forEachIndexed { i, opt ->
                val isCorrectKey = opt.key.equals(q.correctKey, true)
                val isPicked = opt.key.equals(pending, true)
                val state = when {
                    revealed && isCorrectKey -> 2
                    revealed && isPicked -> 3
                    !revealed && isPicked -> 1
                    else -> 0
                }
                val border by animateColorAsState(listOf(Ez.Border, Ez.Primary, Ez.Success, Ez.Danger)[state], tween(250), label = "ob")
                val bg by animateColorAsState(listOf(Ez.Background, Ez.SelectedBg, Ez.SuccessBg, Ez.DangerBg)[state], tween(250), label = "obg")
                val circle by animateColorAsState(listOf(Ez.PageBg, Ez.Primary, Ez.Success, Ez.Danger)[state], tween(250), label = "oc")
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp).reveal(i, step = 50, baseDelay = 120)
                        .clip(RoundedCornerShape(14.dp)).background(bg).border(BorderStroke(1.5.dp, border), RoundedCornerShape(14.dp))
                        .pressable(enabled = !revealed, pressedScale = 0.98f) { pendingAnswer[q.id] = opt.key }
                        .pop(state).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(circle), contentAlignment = Alignment.Center) {
                        Text(opt.key, style = ezText(13.sp, FontWeight.Bold, if (state == 0) Ez.TextSecondary else Color.White))
                    }
                    HGap(12.dp)
                    Text(richText(displayOption(opt)), style = ezText(14.sp, color = Ez.TextBody, lineHeight = 20.sp), modifier = Modifier.weight(1f))
                    if (state >= 2) Text(if (state == 2) "✓" else "✗", style = ezText(16.sp, FontWeight.Bold, if (state == 2) Ez.Success else Ez.Danger))
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Ez.PurpleBg).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text("⌨️ Type In The Answer (TITA)", style = ezText(11.sp, FontWeight.SemiBold, Ez.Purple))
                }
                HGap(8.dp)
                Text("No negative marking", style = ezText(11.sp, color = Ez.TextSecondary))
            }
            Gap(10.dp)
            val border by animateColorAsState(
                when { revealed && correct -> Ez.Success; revealed -> Ez.Danger; pending.isNotBlank() -> Ez.Primary; else -> Ez.Border }, tween(250), label = "tb",
            )
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ez.PageBg).border(1.5.dp, border, RoundedCornerShape(14.dp)).padding(16.dp)) {
                EzTextField(
                    pending, { if (!revealed) pendingAnswer[q.id] = it }, "Type your answer here (e.g. 380)...",
                    style = ezText(16.sp, FontWeight.SemiBold, Ez.TextBody), enabled = !revealed,
                )
            }
        }

        AnimatedVisibility(revealed, enter = expandVertically(tween(350)) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Box(
                Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (correct) Ez.SuccessBg else Ez.DangerBg).padding(12.dp)
            ) {
                Text(
                    if (correct) "✓ Correct!" else "✗ Incorrect — correct answer is ${if (q.isTITA) q.rawCorrectAnswer else q.correctKey.ifBlank { q.rawCorrectAnswer }}",
                    style = ezText(14.sp, FontWeight.Bold, if (correct) Ez.Success else Ez.Danger),
                )
            }
        }
        AnimatedVisibility(hintShownFor == q.id && (q.hint ?: q.explanation) != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).background(Ez.WarningBg).padding(12.dp)) {
                Text(richText("💡 " + (q.hint ?: q.explanation.orEmpty())), style = ezText(13.sp, color = Ez.TextBody, lineHeight = 19.sp))
            }
        }
        AnimatedVisibility(notice != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).background(Ez.PurpleBg).padding(12.dp)) {
                Text(notice.orEmpty(), style = ezText(13.sp, FontWeight.SemiBold, Ez.Purple))
            }
        }
    }
}

@Composable
private fun ActionButton(icon: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).pressable(onClick = onClick).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Emoji(icon, 18)
        Gap(4.dp)
        Text(label, style = ezText(11.sp, FontWeight.SemiBold, Ez.TextSecondary))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaletteContent(
    title: String, count: Int, current: Int,
    answered: (Int) -> Boolean, bookmarked: (Int) -> Boolean = { false },
    onPick: (Int) -> Unit, onClose: () -> Unit,
) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = ezText(17.sp, FontWeight.Bold, Ez.Primary), modifier = Modifier.weight(1f))
            CloseCircle(onClose)
        }
        Gap(8.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Ez.Success)); HGap(4.dp)
            Text("Answered", style = ezText(11.sp, color = Ez.TextSecondary)); HGap(12.dp)
            Box(Modifier.size(10.dp).clip(CircleShape).background(Ez.Primary)); HGap(4.dp)
            Text("Current", style = ezText(11.sp, color = Ez.TextSecondary))
        }
        Gap(14.dp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(count) { i ->
                val isCur = i == current
                val ans = answered(i)
                Box(
                    Modifier.size(48.dp).reveal(i, step = 18).clip(RoundedCornerShape(12.dp))
                        .background(when { isCur -> Ez.Primary; ans -> Ez.SuccessBg; else -> Ez.PageBg })
                        .border(1.5.dp, when { isCur -> Ez.Primary; ans -> Ez.Success; else -> Ez.Border }, RoundedCornerShape(12.dp))
                        .pressable { onPick(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${i + 1}${if (bookmarked(i)) "🔖" else ""}", textAlign = TextAlign.Center,
                        style = ezText(14.sp, FontWeight.Bold, when { isCur -> Color.White; ans -> Ez.Success; else -> Ez.TextBody }),
                    )
                }
            }
        }
        Gap(18.dp)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ez.PageBg).pressable(onClick = onClose).padding(14.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Close Drawer", style = ezText(14.sp, FontWeight.SemiBold, Ez.TextSecondary)) }
    }
}

/**
 * Some bank options repeat their own label ("A 42", "(B) 41", "C. 7:3"); drop it for display only.
 * A bare "A " is only stripped before a number, so wording like "A man…" stays intact.
 */
fun displayOption(opt: com.ninetyninevca.ezcat.data.QuestionOption): String {
    val k = Regex.escape(opt.key)
    val withDelimiter = Regex("^\\(?$k[).:]\\s*", RegexOption.IGNORE_CASE)
    val beforeNumber = Regex("^$k\\s+(?=[-−+₹$\\d(])", RegexOption.IGNORE_CASE)
    return opt.text.replace(withDelimiter, "").replace(beforeNumber, "").ifBlank { opt.text }
}
