package com.ninetyninevca.ezcat.ui.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.ui.components.BackBar
import com.ninetyninevca.ezcat.ui.components.EzLogo
import com.ninetyninevca.ezcat.ui.components.Footer
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.PrimaryButton
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.nav.sharedBetweenRoutes
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText

/** Slow-drifting brand-tinted blobs behind the onboarding pages. */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "ambient")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9000), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(12000), RepeatMode.Reverse), label = "b")
    Canvas(modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawCircle(
            Brush.radialGradient(listOf(Ez.AccentBlue.copy(alpha = 0.10f), Ez.AccentBlue.copy(alpha = 0f)), center = Offset(w * (0.15f + 0.2f * a), h * (0.12f + 0.08f * b)), radius = w * 0.6f),
            radius = w * 0.6f, center = Offset(w * (0.15f + 0.2f * a), h * (0.12f + 0.08f * b)),
        )
        drawCircle(
            Brush.radialGradient(listOf(Ez.Purple.copy(alpha = 0.08f), Ez.Purple.copy(alpha = 0f)), center = Offset(w * (0.9f - 0.25f * b), h * (0.7f + 0.1f * a)), radius = w * 0.55f),
            radius = w * 0.55f, center = Offset(w * (0.9f - 0.25f * b), h * (0.7f + 0.1f * a)),
        )
    }
}

/**
 * Shared page frame for onboarding: optional back arrow, scrolling body with the
 * shared-element logo and heading, and a pinned CTA + footer.
 */
@Composable
fun OnboardingPage(
    heading: String,
    subheading: String,
    ctaLabel: String,
    onCta: () -> Unit,
    onBack: (() -> Unit)? = null,
    ctaEnabled: Boolean = true,
    body: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Ez.Background)) {
        AmbientBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            if (onBack != null) BackBar(onBack) else Gap(12.dp)
            BoxWithConstraints(Modifier.weight(1f)) {
                val logo = min(maxWidth * 0.52f, 210.dp)
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EzLogo(logo, Modifier.sharedBetweenRoutes("logo"))
                    Gap(16.dp)
                    Text(
                        heading, style = ezText(22.sp, FontWeight.Bold, Ez.TextDark, letterSpacing = (-0.3).sp),
                        textAlign = TextAlign.Center, modifier = Modifier.reveal(0, baseDelay = 120),
                    )
                    Gap(6.dp)
                    Text(
                        subheading, style = ezText(16.sp, color = Ez.TextMuted, lineHeight = 22.sp),
                        textAlign = TextAlign.Center, modifier = Modifier.reveal(1, baseDelay = 120),
                    )
                    Gap(24.dp)
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp), content = body)
                    Gap(32.dp)
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PrimaryButton(ctaLabel, Modifier.reveal(0, baseDelay = 300, offsetY = 40.dp), showArrow = true, enabled = ctaEnabled, onClick = onCta)
                Gap(14.dp)
                Footer()
            }
        }
    }
}
