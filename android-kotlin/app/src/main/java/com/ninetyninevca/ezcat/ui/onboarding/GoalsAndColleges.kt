package com.ninetyninevca.ezcat.ui.onboarding

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.data.DEFAULT_PERCENTILE_INDEX
import com.ninetyninevca.ezcat.data.PERCENTILE_STEPS
import com.ninetyninevca.ezcat.data.YEAR_OPTIONS
import com.ninetyninevca.ezcat.data.collegeMeta
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.ui.components.DividerLine
import com.ninetyninevca.ezcat.ui.components.Emoji
import com.ninetyninevca.ezcat.ui.components.EzSheet
import com.ninetyninevca.ezcat.ui.components.EzTextField
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.HGap
import com.ninetyninevca.ezcat.ui.components.PrimaryButton
import com.ninetyninevca.ezcat.ui.components.SearchBox
import com.ninetyninevca.ezcat.ui.motion.pop
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText
import kotlin.math.roundToInt

// ─── Screen 03: Goals ────────────────────────────────────────────────────────

@Composable
fun GoalsScreen(vm: AppViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    var year by remember { mutableStateOf(vm.targetYear) }
    var idx by remember { mutableIntStateOf(PERCENTILE_STEPS.indexOf(vm.percentile).takeIf { it >= 0 } ?: DEFAULT_PERCENTILE_INDEX) }

    OnboardingPage(
        heading = "What's your CAT goal?",
        subheading = "Let's understand your target and timeline.",
        ctaLabel = "Continue",
        onBack = onBack,
        onCta = { vm.saveTargetYear(year); vm.savePercentile(PERCENTILE_STEPS[idx]); onContinue() },
    ) {
        Text("When are you planning to appear?", style = ezText(16.sp, FontWeight.SemiBold, Ez.TextDark), modifier = Modifier.reveal(0, baseDelay = 200))
        YEAR_OPTIONS.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { col, opt ->
                    YearCard(opt.label, opt.icon, year == opt.id, Modifier.weight(1f).reveal(row * 2 + col + 1, baseDelay = 200)) { year = opt.id }
                }
            }
        }
        DividerLine(Modifier.padding(vertical = 8.dp))
        Column(Modifier.reveal(5, baseDelay = 200)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Target Percentile", style = ezText(16.sp, FontWeight.SemiBold, Ez.TextDark), modifier = Modifier.weight(1f))
                Box(Modifier.pop(idx, 1.15f).clip(RoundedCornerShape(50)).background(Ez.SelectedBg).padding(horizontal = 12.dp, vertical = 5.dp)) {
                    Text("${PERCENTILE_STEPS[idx]} %ile", style = ezText(13.sp, FontWeight.Bold, Ez.Primary))
                }
            }
            Gap(4.dp)
            Text("Select your target CAT percentile.", style = ezText(14.sp, color = Ez.TextMuted))
            Gap(18.dp)
            StepSlider(PERCENTILE_STEPS, idx) { idx = it }
        }
    }
}

@Composable
private fun YearCard(label: String, icon: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val border by animateColorAsState(if (selected) Ez.Primary else Ez.Border, tween(250), label = "b")
    val bg by animateColorAsState(if (selected) Ez.SelectedBg else Ez.Background, tween(250), label = "bg")
    Column(
        modifier.height(96.dp).shadow(if (selected) 8.dp else 2.dp, RoundedCornerShape(18.dp), spotColor = Ez.Primary.copy(alpha = 0.3f))
            .clip(RoundedCornerShape(18.dp)).background(bg)
            .border(BorderStroke(if (selected) 2.dp else 1.2.dp, border), RoundedCornerShape(18.dp))
            .pressable(onClick = onClick).pop(selected).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Emoji(icon, 22)
        Gap(6.dp)
        Text(
            label, style = ezText(14.sp, if (selected) FontWeight.Bold else FontWeight.SemiBold, if (selected) Ez.Primary else Ez.TextBody, lineHeight = 17.sp),
            textAlign = TextAlign.Center, maxLines = 2,
        )
    }
}

@Composable
private fun StepSlider(steps: List<String>, selected: Int, onChange: (Int) -> Unit) {
    val view = LocalView.current
    val pos by animateFloatAsState(
        selected.toFloat() / (steps.size - 1), spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 400f), label = "thumb",
    )
    fun emit(i: Int) {
        if (i != selected) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onChange(i) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = constraints.maxWidth.toFloat()
        val mw = maxWidth
        fun idxAt(x: Float) = ((x / w).coerceIn(0f, 1f) * (steps.size - 1)).roundToInt()
        Column {
            Box(
                Modifier.fillMaxWidth().height(32.dp)
                    .pointerInput(w) { detectTapGestures { emit(idxAt(it.x)) } }
                    .pointerInput(w, selected) { detectHorizontalDragGestures { ch, _ -> emit(idxAt(ch.position.x)) } },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Ez.Track))
                Box(
                    Modifier.fillMaxWidth(pos.coerceAtLeast(0.001f)).height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(Brush.horizontalGradient(listOf(Ez.Primary, Ez.AccentBlue)))
                )
                Box(
                    Modifier.offset(x = mw * pos - 12.dp).size(24.dp).shadow(6.dp, CircleShape)
                        .clip(CircleShape).background(Color.White).border(5.dp, Ez.Primary, CircleShape)
                )
            }
            Gap(8.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                steps.forEachIndexed { i, s ->
                    val active = i == selected
                    Text(
                        s, style = ezText(11.sp, if (active) FontWeight.Bold else FontWeight.Medium, if (active) Ez.Primary else Ez.TextMuted),
                        modifier = Modifier.pressable(haptic = false) { emit(i) }.pop(active, 1.2f),
                    )
                }
            }
        }
    }
}

// ─── Screen 04: Colleges ─────────────────────────────────────────────────────

@Composable
fun CollegesScreen(vm: AppViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    var selected by remember { mutableStateOf(vm.colleges.ifEmpty { listOf("iim_ahmedabad") }) }
    var query by remember { mutableStateOf("") }
    var customOpen by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    val all = vm.allColleges
    val filtered = all.filter { it.label.lowercase().contains(query.lowercase().trim()) }

    OnboardingPage(
        heading = "Which colleges are you aiming for?",
        subheading = "Select all that apply. We'll tailor your journey to your goals.",
        ctaLabel = "Continue",
        onBack = onBack,
        onCta = { vm.saveColleges(selected); onContinue() },
    ) {
        SearchBox(query, { query = it }, "Search colleges", Modifier.reveal(0, baseDelay = 200))
        filtered.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { c ->
                    val on = c.id in selected
                    CollegeCard(c.part1, c.part2, collegeMeta(c).initials, Color(collegeMeta(c).color), on, Modifier.weight(1f).reveal(row + 1, step = 45, baseDelay = 200)) {
                        selected = if (on) selected - c.id else selected + c.id
                    }
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ez.PageBg)
                .border(BorderStroke(1.5.dp, Ez.Border), RoundedCornerShape(16.dp))
                .pressable(pressedScale = 0.98f) { customOpen = true }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).border(1.5.dp, Ez.AccentBlue, CircleShape), contentAlignment = Alignment.Center) {
                Text("+", style = ezText(20.sp, FontWeight.Bold, Ez.AccentBlue))
            }
            HGap(12.dp)
            Column(Modifier.weight(1f)) {
                Text("My college isn't listed here", style = ezText(14.sp, FontWeight.SemiBold, Ez.Primary))
                Text("Let us know the college name", style = ezText(12.sp, color = Ez.TextMuted))
            }
            Text("›", style = ezText(22.sp, color = Ez.TextMuted))
        }
    }

    if (customOpen) {
        EzSheet(onDismiss = { customOpen = false }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Text("Add Custom College", style = ezText(18.sp, FontWeight.Bold, Ez.Primary))
                Gap(14.dp)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.2.dp, Ez.Border, RoundedCornerShape(14.dp)).padding(16.dp)) {
                    EzTextField(customName, { customName = it }, "e.g. FMS BHU, IIT Delhi DMS")
                }
                Gap(16.dp)
                PrimaryButton("Add College", height = 56.dp, enabled = customName.isNotBlank()) {
                    val c = vm.addCustomCollege(customName)
                    selected = selected + c.id
                    customName = ""; customOpen = false
                }
            }
        }
    }
}

@Composable
private fun CollegeCard(part1: String, part2: String, initials: String, color: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val border by animateColorAsState(if (selected) Ez.Primary else Ez.Border, tween(220), label = "cb")
    val bg by animateColorAsState(if (selected) Ez.SelectedBg else Ez.Background, tween(220), label = "cbg")
    Box(
        modifier.height(72.dp).shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(16.dp), spotColor = Ez.Primary.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(16.dp)).background(bg)
            .border(BorderStroke(if (selected) 1.8.dp else 1.2.dp, border), RoundedCornerShape(16.dp))
            .pressable(onClick = onClick).pop(selected)
    ) {
        Row(Modifier.padding(horizontal = 12.dp).height(72.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).border(1.5.dp, color, CircleShape).padding(3.dp)) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                    Text(initials, style = ezText(if (initials.length > 1) 9.sp else 13.sp, FontWeight.ExtraBold, color), maxLines = 1)
                }
            }
            HGap(10.dp)
            Column(Modifier.weight(1f)) {
                Text(part1, style = ezText(13.sp, FontWeight.Bold, if (selected) Ez.Primary else Ez.TextBody), maxLines = 1)
                Text(part2, style = ezText(12.sp, FontWeight.Medium, if (selected) Ez.Primary else Ez.TextSecondary), maxLines = 1)
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp).clip(CircleShape)
                .background(if (selected) Ez.Primary else Color.White).border(1.5.dp, if (selected) Ez.Primary else Ez.Border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(selected, enter = scaleIn(spring(0.4f, 600f)), exit = scaleOut(tween(120))) {
                Text("✓", style = ezText(11.sp, FontWeight.Bold, Color.White))
            }
        }
    }
}

