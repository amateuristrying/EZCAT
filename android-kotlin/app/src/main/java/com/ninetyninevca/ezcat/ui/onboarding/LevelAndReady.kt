package com.ninetyninevca.ezcat.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.data.DEFAULT_DAILY_COUNTS
import com.ninetyninevca.ezcat.data.Level
import com.ninetyninevca.ezcat.data.Section
import com.ninetyninevca.ezcat.data.catYearLabel
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.ui.components.ConfettiHost
import com.ninetyninevca.ezcat.ui.components.DividerLine
import com.ninetyninevca.ezcat.ui.components.Emoji
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.HGap
import com.ninetyninevca.ezcat.ui.components.Pill
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText

// ─── Screen 05: Level ────────────────────────────────────────────────────────

@Composable
fun LevelScreen(vm: AppViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    var levels by remember { mutableStateOf(vm.levels) }
    OnboardingPage(
        heading = "How would you rate your current level in each section?",
        subheading = "This helps us personalize your practice.",
        ctaLabel = "Continue",
        onBack = onBack,
        onCta = { vm.saveLevels(levels); onContinue() },
    ) {
        Section.entries.forEachIndexed { i, s ->
            SectionLevelCard(s, levels[s], Modifier.reveal(i, step = 90, baseDelay = 200)) { levels = levels + (s to it) }
        }
    }
}

@Composable
private fun SectionLevelCard(section: Section, selected: Level?, modifier: Modifier, onSelect: (Level) -> Unit) {
    Column(
        modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(18.dp), spotColor = Ez.Primary.copy(alpha = 0.2f))
            .clip(RoundedCornerShape(18.dp)).background(Ez.Background).border(1.2.dp, Ez.Border, RoundedCornerShape(18.dp)).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Ez.sectionColor(section)))
            HGap(8.dp)
            Text(section.label, style = ezText(16.sp, FontWeight.Bold, Ez.Primary), modifier = Modifier.weight(1f))
            Box(Modifier.size(18.dp).clip(CircleShape).border(1.2.dp, Ez.TextMuted, CircleShape), contentAlignment = Alignment.Center) {
                Text("i", style = ezText(11.sp, FontWeight.Bold, Ez.TextMuted))
            }
        }
        Gap(12.dp)
        // Segmented control with a sliding highlight
        BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(14.dp)).background(Ez.PageBg)) {
            val cell = maxWidth / Level.entries.size
            val index = selected?.ordinal ?: -1
            val x by animateDpAsState(cell * index.coerceAtLeast(0), spring(0.7f, 380f), label = "seg")
            if (index >= 0) {
                Box(
                    Modifier.offset(x = x).width(cell).fillMaxHeight().padding(4.dp)
                        .shadow(4.dp, RoundedCornerShape(11.dp)).clip(RoundedCornerShape(11.dp)).background(Ez.Background)
                        .border(1.5.dp, Ez.Primary, RoundedCornerShape(11.dp))
                )
            }
            Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                Level.entries.forEach { lvl ->
                    val on = lvl == selected
                    val c by animateColorAsState(if (on) Ez.Primary else Ez.TextMuted, tween(220), label = "lc")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressable { onSelect(lvl) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            listOf(5, 8, 11).forEachIndexed { b, h ->
                                Box(Modifier.width(4.dp).height(h.dp).clip(RoundedCornerShape(1.dp)).background(if (b <= lvl.ordinal) c else c.copy(alpha = 0.3f)))
                            }
                        }
                        Gap(5.dp)
                        Text(lvl.label, style = ezText(12.sp, if (on) FontWeight.Bold else FontWeight.Medium, c), maxLines = 1)
                    }
                }
            }
        }
    }
}

// ─── Screen 06: Ready ────────────────────────────────────────────────────────

@Composable
fun ReadyScreen(vm: AppViewModel, onStart: () -> Unit) {
    var burst by remember { mutableIntStateOf(1) }
    val college = vm.colleges.firstOrNull()?.let { id -> vm.allColleges.firstOrNull { it.id == id }?.label } ?: "Not selected yet"
    val counts = DEFAULT_DAILY_COUNTS
    Box {
        OnboardingPage(
            heading = "Your plan is set",
            subheading = "Here's what we've built for you.",
            ctaLabel = "Start Practicing",
            onCta = onStart,
        ) {
            Box(Modifier.fillMaxWidth().reveal(0, baseDelay = 250, offsetY = 50.dp, fromScale = 0.9f)) {
                Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                    // Blue clipboard body with white paper
                    Box(
                        Modifier.fillMaxWidth().shadow(14.dp, RoundedCornerShape(26.dp), spotColor = Ez.AccentBlue)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF2E86FF), Ez.Primary))).padding(12.dp)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Ez.Background).padding(horizontal = 18.dp, vertical = 22.dp)
                        ) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("You're Ready!", style = ezText(24.sp, FontWeight.ExtraBold, Ez.Primary), textAlign = TextAlign.Center)
                                Box(Modifier.padding(top = 4.dp).width(60.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Ez.AccentBlue))
                            }
                            Gap(14.dp)
                            SummaryRow(1, "🎯", "Target") {
                                Text(college, style = ezText(15.sp, FontWeight.Bold, Ez.TextBody))
                                Text(catYearLabel(vm.targetYear), style = ezText(12.sp, color = Ez.TextSecondary))
                            }
                            SummaryRow(2, "🏆", "Target Percentile") { Text(vm.percentile, style = ezText(15.sp, FontWeight.Bold, Ez.TextBody)) }
                            SummaryRow(3, "🕐", "Daily Practice") { Text("20 Minutes", style = ezText(15.sp, FontWeight.Bold, Ez.TextBody)) }
                            SummaryRow(4, "📋", "Today's Questions", divider = false) {
                                Gap(4.dp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Pill("VARC × ${counts.varc}", Ez.Varc, Ez.VarcBg)
                                    Pill("QA × ${counts.qa}", Ez.Qa, Ez.QaBg)
                                    Pill("DILR × ${counts.dilr}", Ez.Dilr, Ez.DilrBg)
                                }
                            }
                        }
                    }
                }
                // Metal clip on top of the board
                Box(
                    Modifier.align(Alignment.TopCenter).size(96.dp, 30.dp).shadow(6.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp)).background(Brush.verticalGradient(listOf(Color(0xFFD9DEE8), Color(0xFF9AA5B8)))),
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(26.dp, 8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF6B7588))) }
            }
            Text(
                "Tap the board for a little celebration 🎉", style = ezText(12.sp, color = Ez.TextMuted), textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().reveal(6, baseDelay = 400).pressable { burst++ },
            )
        }
        ConfettiHost(burst, delayMs = 700)
    }
}

@Composable
private fun SummaryRow(i: Int, icon: String, label: String, divider: Boolean = true, content: @Composable () -> Unit) {
    Column(Modifier.reveal(i, step = 110, baseDelay = 500)) {
        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Ez.SelectedBg), contentAlignment = Alignment.Center) { Emoji(icon, 18) }
            HGap(12.dp)
            Column {
                Text(label, style = ezText(12.sp, FontWeight.Medium, Ez.TextMuted))
                content()
            }
        }
        if (divider) DividerLine()
    }
}
