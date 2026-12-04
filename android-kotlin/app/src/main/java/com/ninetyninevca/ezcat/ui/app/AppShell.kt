package com.ninetyninevca.ezcat.ui.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.state.Tab
import com.ninetyninevca.ezcat.ui.motion.Ease
import com.ninetyninevca.ezcat.ui.motion.pop
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText

/** Post-onboarding app: four tabs with directional slide transitions and a floating tab bar. */
@Composable
fun AppShell(vm: AppViewModel, onSignedOut: () -> Unit) {
    BackHandler(enabled = vm.activeTab != Tab.HOME) { vm.activeTab = Tab.HOME }
    Column(Modifier.fillMaxSize().background(Ez.PageBg).statusBarsPadding()) {
        AnimatedContent(
            targetState = vm.activeTab,
            transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(480, easing = Ease.ExpoOut)) { dir * it / 5 } + fadeIn(tween(320, 60))) togetherWith
                    (slideOutHorizontally(tween(480, easing = Ease.ExpoOut)) { -dir * it / 6 } + fadeOut(tween(200)))
            },
            modifier = Modifier.weight(1f),
            label = "tabs",
        ) { tab ->
            when (tab) {
                Tab.HOME -> HomeScreen(vm, onSignedOut)
                Tab.QUESTIONS -> QuestionsScreen(vm)
                Tab.MOCKS -> MocksScreen(vm)
                Tab.COACH -> CoachScreen(vm)
            }
        }
        TabBar(vm.activeTab) { vm.activeTab = it }
    }
}

@Composable
private fun TabBar(active: Tab, onChange: (Tab) -> Unit) {
    Box(Modifier.fillMaxWidth().background(Ez.Background).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(66.dp).shadow(10.dp, RoundedCornerShape(28.dp), spotColor = Ez.Primary.copy(alpha = 0.35f))
                .clip(RoundedCornerShape(28.dp)).background(Ez.Background).border(1.dp, Ez.Border, RoundedCornerShape(28.dp))
        ) {
            val cell = maxWidth / Tab.entries.size
            val x by animateDpAsState(cell * active.ordinal, spring(dampingRatio = 0.68f, stiffness = 420f), label = "pill")
            // Sliding highlight pill behind the active tab
            Box(Modifier.offset(x = x).width(cell).fillMaxHeight().padding(horizontal = 8.dp, vertical = 7.dp).clip(RoundedCornerShape(20.dp)).background(Ez.SelectedBg))
            Row(Modifier.fillMaxSize()) {
                Tab.entries.forEach { tab ->
                    val on = tab == active
                    val color by animateColorAsState(if (on) Ez.Primary else Ez.TextMuted, tween(250), label = "tc")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressable(pressedScale = 0.9f) { onChange(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Canvas(Modifier.size(24.dp).pop(on, 1.25f)) { drawTabIcon(tab, color) }
                        Text(tab.label, style = ezText(11.sp, if (on) FontWeight.SemiBold else FontWeight.Medium, color), modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
    }
}

/** Vector tab icons, ported from the react-native-svg paths in AppTabBar.tsx (24×24 grid). */
private fun DrawScope.drawTabIcon(tab: Tab, color: Color) {
    val s = size.width / 24f
    val st = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(block: Path.() -> Unit) = drawPath(Path().apply(block), color, style = st)
    when (tab) {
        Tab.HOME -> {
            p { moveTo(3 * s, 10.5f * s); lineTo(12 * s, 3.5f * s); lineTo(21 * s, 10.5f * s) }
            p { moveTo(5 * s, 9.5f * s); lineTo(5 * s, 20 * s); lineTo(19 * s, 20 * s); lineTo(19 * s, 9.5f * s) }
        }
        Tab.QUESTIONS -> {
            p { moveTo(12 * s, 6.5f * s); cubicTo(12 * s, 6.5f * s, 9.5f * s, 4.8f * s, 4.5f * s, 4.8f * s); lineTo(4.5f * s, 18 * s); cubicTo(9.5f * s, 18 * s, 12 * s, 19.8f * s, 12 * s, 19.8f * s) }
            p { moveTo(12 * s, 6.5f * s); cubicTo(12 * s, 6.5f * s, 14.5f * s, 4.8f * s, 19.5f * s, 4.8f * s); lineTo(19.5f * s, 18 * s); cubicTo(14.5f * s, 18 * s, 12 * s, 19.8f * s, 12 * s, 19.8f * s) }
            p { moveTo(12 * s, 6.5f * s); lineTo(12 * s, 19.8f * s) }
        }
        Tab.MOCKS -> {
            drawRoundRect(color, Offset(5 * s, 4.5f * s), Size(14 * s, 16.5f * s), CornerRadius(2.5f * s), style = st)
            p { moveTo(9 * s, 4.5f * s); lineTo(9 * s, 3.5f * s); lineTo(15 * s, 3.5f * s); lineTo(15 * s, 4.5f * s) }
            p { moveTo(8.5f * s, 12.5f * s); lineTo(10.7f * s, 14.7f * s); lineTo(15 * s, 10.5f * s) }
        }
        Tab.COACH -> {
            drawRoundRect(color, Offset(4.5f * s, 8 * s), Size(15 * s, 11 * s), CornerRadius(3 * s), style = st)
            p { moveTo(12 * s, 4 * s); lineTo(12 * s, 8 * s) }
            drawCircle(color, 1.2f * s, Offset(12 * s, 3.5f * s))
            drawCircle(color, 1.3f * s, Offset(9.5f * s, 13.5f * s))
            drawCircle(color, 1.3f * s, Offset(14.5f * s, 13.5f * s))
        }
    }
}
