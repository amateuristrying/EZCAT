package com.ninetyninevca.ezcat.ui.components

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.R
import com.ninetyninevca.ezcat.ui.motion.animatedFraction
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText

// ─── Brand ───────────────────────────────────────────────────────────────────

@Composable
fun EzLogo(width: Dp, modifier: Modifier = Modifier) {
    Column(
        modifier.width(width).semantics(mergeDescendants = true) { contentDescription = "EZCAT logo. Practice Smart. Crack CAT." },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.ez_mark),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth(0.78f).aspectRatio(57.6f / 32.7f),
        )
        Spacer(Modifier.height(width * 0.07f))
        Text(
            "Practice Smart. Crack CAT.",
            style = ezText((width.value * 0.075f).coerceIn(12f, 20f).sp, FontWeight.SemiBold, Ez.TextSecondary, letterSpacing = (-0.1).sp),
            maxLines = 1,
        )
    }
}

@Composable
fun Footer(modifier: Modifier = Modifier) {
    Text("Developed by 99VCA", style = ezText(13.sp, color = Ez.TextMuted, letterSpacing = 0.1.sp), modifier = modifier)
}

@Composable
fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    showArrow: Boolean = false,
    enabled: Boolean = true,
    color: Color = Ez.Primary,
    height: Dp = 64.dp,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .shadow(if (enabled) 14.dp else 0.dp, RoundedCornerShape(22.dp), ambientColor = color, spotColor = color)
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (enabled) Brush.horizontalGradient(listOf(color, lerpColor(color, Ez.AccentBlue, 0.35f)))
                else SolidColor(Ez.TextMuted.copy(alpha = 0.55f))
            )
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showArrow) Spacer(Modifier.width(32.dp))
        Text(label, style = ezText(18.sp, FontWeight.SemiBold, Color.White, letterSpacing = 0.2.sp), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        if (showArrow) {
            ArrowNudge(Modifier.width(32.dp))
        }
    }
}

@Composable
private fun ArrowNudge(modifier: Modifier) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "arrow")
    val x = t.animateFloat(
        0f, 5f,
        androidx.compose.animation.core.infiniteRepeatable(tween(700), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "x",
    )
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        Text(
            "→", style = ezText(20.sp, color = Color.White),
            modifier = Modifier.graphicsLayer { translationX = x.value * density - 5f * density },
        )
    }
}

fun lerpColor(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha,
)

@Composable
fun BackBar(onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(Ez.PageBg).pressable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Text("←", style = ezText(22.sp, FontWeight.SemiBold, Ez.Primary)) }
    }
}

// ─── Surfaces ────────────────────────────────────────────────────────────────

@Composable
fun EzCard(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    radius: Dp = 20.dp,
    color: Color = Ez.Background,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .shadow(6.dp, RoundedCornerShape(radius), ambientColor = Ez.Primary.copy(alpha = 0.25f), spotColor = Ez.Primary.copy(alpha = 0.18f))
            .clip(RoundedCornerShape(radius))
            .background(color)
            .padding(padding),
        content = content,
    )
}

@Composable
fun IconBadge(bg: Color, size: Dp = 44.dp, radius: Dp = size / 2.6f, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg), contentAlignment = Alignment.Center, content = content)
}

@Composable
fun Emoji(e: String, size: Int = 18) = Text(e, style = TextStyle(fontSize = size.sp))

@Composable
fun Delta(value: String, up: Boolean = true, good: Boolean = true) {
    Text("${if (up) "↑" else "↓"} $value", style = ezText(12.sp, FontWeight.SemiBold, if (good) Ez.Success else Ez.Danger))
}

@Composable
fun Pill(text: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, style = ezText(11.sp, FontWeight.SemiBold, fg))
    }
}

@Composable
fun DividerLine(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Ez.Border))
}

// ─── Inputs ──────────────────────────────────────────────────────────────────

@Composable
fun FormInputCard(
    label: String,
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit = {},
    keyboardType: KeyboardType = KeyboardType.Text,
    isDropdown: Boolean = false,
    onDropdown: () -> Unit = {},
) {
    val inner: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(16.dp), ambientColor = Ez.Primary.copy(alpha = 0.2f), spotColor = Ez.Primary.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(16.dp))
                .background(Ez.Background)
                .border(1.2.dp, Ez.Border, RoundedCornerShape(16.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = ezText(14.sp, FontWeight.SemiBold, Ez.Primary))
                Spacer(Modifier.height(3.dp))
                if (isDropdown) {
                    Text(value.ifEmpty { placeholder }, style = ezText(14.sp, color = if (value.isEmpty()) Ez.Placeholder else Ez.TextBody), maxLines = 1)
                } else {
                    EzTextField(value, onValueChange, placeholder, keyboardType = keyboardType)
                }
            }
            if (isDropdown) Text("›", style = ezText(24.sp, color = Ez.TextMuted), modifier = Modifier.rotate(90f))
        }
    }
    if (isDropdown) Box(modifier.pressable(pressedScale = 0.98f, onClick = onDropdown)) { inner() } else Box(modifier) { inner() }
}

@Composable
fun EzTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    style: TextStyle = ezText(14.sp, color = Ez.TextBody),
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    password: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = singleLine,
        textStyle = style,
        cursorBrush = SolidColor(Ez.AccentBlue),
        visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = if (onDone != null) androidx.compose.ui.text.input.ImeAction.Send else androidx.compose.ui.text.input.ImeAction.Done),
        keyboardActions = KeyboardActions(onSend = { onDone?.invoke() }),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = Ez.Placeholder))
                inner()
            }
        },
    )
}

@Composable
fun SearchBox(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ez.PageBg)
            .border(1.dp, Ez.Border, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔍", style = TextStyle(fontSize = 14.sp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) { EzTextField(value, onChange, placeholder) }
        if (value.isNotEmpty()) Text("✕", style = ezText(14.sp, color = Ez.TextMuted), modifier = Modifier.pressable { onChange("") })
    }
}

// ─── Progress / charts ───────────────────────────────────────────────────────

@Composable
fun AnimatedBar(fraction: Float, modifier: Modifier = Modifier, color: Color = Ez.AccentBlue, track: Color = Ez.Track, height: Dp = 8.dp, delayMs: Int = 250) {
    val f = animatedFraction(fraction, delayMs = delayMs)
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(track)) {
        Box(
            Modifier.fillMaxWidth(f).height(height).clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color, lerpColor(color, Color.White, 0.25f))))
        )
    }
}

@Composable
fun SemiGauge(progress: Float, size: Dp, stroke: Dp = 11.dp, color: Color = Ez.AccentBlue, content: @Composable BoxScope.() -> Unit) {
    val p = animatedFraction(progress, durationMs = 1400, delayMs = 300)
    Box(Modifier.size(size, size / 2 + stroke / 2), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val d = this.size.width - sw
            val tl = Offset(sw / 2, sw / 2)
            drawArc(Ez.Track, 180f, 180f, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
            drawArc(
                Brush.sweepGradient(listOf(color.copy(alpha = 0.6f), color, color)),
                180f, 180f * p, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
        Box(Modifier.padding(bottom = 0.dp), content = content)
    }
}

@Composable
fun ProgressRing(progress: Float, size: Dp, stroke: Dp = 7.dp, color: Color = Ez.Success, content: @Composable BoxScope.() -> Unit) {
    val p = animatedFraction(progress, durationMs = 1400, delayMs = 300)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val d = this.size.width - sw
            drawArc(Ez.Track, 0f, 360f, false, Offset(sw / 2, sw / 2), Size(d, d), style = Stroke(sw))
            drawArc(color, -90f, 360f * p, false, Offset(sw / 2, sw / 2), Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun Sparkline(data: List<Float>, modifier: Modifier = Modifier, color: Color = Ez.AccentBlue) {
    val reveal = animatedFraction(1f, durationMs = 1300, delayMs = 350)
    Canvas(modifier) {
        if (data.size < 2) return@Canvas
        val pad = 4.dp.toPx()
        val max = data.max(); val min = data.min(); val range = (max - min).takeIf { it > 0 } ?: 1f
        val stepX = (size.width - pad * 2) / (data.size - 1)
        val pts = data.mapIndexed { i, v -> Offset(pad + i * stepX, pad + (1 - (v - min) / range) * (size.height - pad * 2)) }
        val clipW = size.width * reveal
        clipRect(right = clipW) {
            val area = Path().apply {
                moveTo(pts.first().x, size.height); pts.forEach { lineTo(it.x, it.y) }; lineTo(pts.last().x, size.height); close()
            }
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0f))))
            val line = Path().apply { moveTo(pts.first().x, pts.first().y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
            drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            pts.forEach { drawCircle(color, 2.6.dp.toPx(), it) }
        }
    }
}

// ─── Rich text (bold / headings from AI + question bank markdown) ───────────

fun richText(src: String, base: SpanStyle = SpanStyle()): AnnotatedString = buildAnnotatedString {
    val cleaned = MathText.pretty(src)
    val lines = cleaned.split("\n")
    lines.forEachIndexed { li, rawLine ->
        var line = rawLine
        val heading = line.trimStart().startsWith("#")
        if (heading) line = line.trimStart().trimStart('#').trim()
        if (line.trimStart().startsWith("- ")) line = "•  " + line.trimStart().removePrefix("- ")
        val parts = line.split("**")
        parts.forEachIndexed { i, part ->
            val bold = i % 2 == 1 || heading
            if (bold) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (heading) Ez.Primary else Color.Unspecified)) { append(part) }
            else append(part)
        }
        if (li < lines.lastIndex) append("\n")
    }
}

// ─── Overlays ────────────────────────────────────────────────────────────────

/** Bottom sheet with drag handle, matching the RN slide-up modals. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EzSheet(onDismiss: () -> Unit, skipPartial: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartial),
        containerColor = Ez.Background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 8.dp).size(40.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Ez.Border))
        },
    ) {
        Column(Modifier.navigationBarsPadding().imePadding(), content = content)
    }
}

/**
 * Full-screen page that slides up from the bottom (mock session, analysis, selectors).
 * Hosted in its own window so it covers the tab bar; stays mounted until the exit animation ends.
 */
@Composable
fun FullScreenOverlay(visible: Boolean, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = androidx.compose.runtime.remember { androidx.compose.animation.core.MutableTransitionState(false) }
    state.targetState = visible
    if (!state.currentState && !state.targetState) return
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onBack,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { w ->
                w.setDimAmount(0.25f)
                androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true
                }
            }
        }
        AnimatedVisibility(
            visibleState = state,
            enter = slideInVertically(tween(520, easing = com.ninetyninevca.ezcat.ui.motion.Ease.ExpoOut)) { it } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(380)) { it } + fadeOut(tween(300)),
        ) {
            Column(
                Modifier.fillMaxSize().background(Ez.PageBg).statusBarsPadding().navigationBarsPadding().imePadding(),
                content = content,
            )
        }
    }
}

@Composable
fun OverlayHeader(title: String, onClose: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().background(Ez.Background).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = ezText(18.sp, FontWeight.Bold, Ez.Primary), modifier = Modifier.weight(1f), maxLines = 1)
        trailing?.invoke()
        Box(
            Modifier.clip(RoundedCornerShape(12.dp)).background(Ez.PageBg).pressable(onClick = onClose).padding(horizontal = 12.dp, vertical = 8.dp)
        ) { Text("✕ Close", style = ezText(13.sp, FontWeight.SemiBold, Ez.TextSecondary)) }
    }
}

@Composable
fun SheetHeader(icon: String, iconBg: Color, title: String, subtitle: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(iconBg, 42.dp, 14.dp) { Emoji(icon, 20) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = ezText(18.sp, FontWeight.Bold, Ez.Primary))
            Text(subtitle, style = ezText(12.sp, color = Ez.TextSecondary))
        }
        CloseCircle(onClose)
    }
}

@Composable
fun CloseCircle(onClose: () -> Unit) {
    Box(Modifier.size(34.dp).clip(CircleShape).background(Ez.PageBg).pressable(onClick = onClose), contentAlignment = Alignment.Center) {
        Text("✕", style = ezText(14.sp, FontWeight.SemiBold, Ez.TextSecondary))
    }
}

@Composable
fun ChipToggle(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg = androidx.compose.animation.animateColorAsState(if (selected) Ez.Primary else Ez.PageBg, tween(250), label = "chipbg").value
    val fg = androidx.compose.animation.animateColorAsState(if (selected) Color.White else Ez.TextSecondary, tween(250), label = "chipfg").value
    Box(
        modifier.clip(RoundedCornerShape(50)).background(bg)
            .border(BorderStroke(1.dp, if (selected) Ez.Primary else Ez.Border), RoundedCornerShape(50))
            .pressable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp)
    ) { Text(text, style = ezText(13.sp, FontWeight.SemiBold, fg)) }
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun HGap(w: Dp) = Spacer(Modifier.width(w))

val SpaceBetween = Arrangement.SpaceBetween

/** Non-interactive confetti layer; fires each time [trigger] changes (after [delayMs]). */
@Composable
fun ConfettiHost(trigger: Int, delayMs: Int = 0) {
    var shown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(trigger) {
        if (trigger != 0) { kotlinx.coroutines.delay(delayMs.toLong()); shown = trigger }
    }
    com.ninetyninevca.ezcat.ui.motion.ConfettiBurst(shown)
}
