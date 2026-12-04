package com.ninetyninevca.ezcat.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.R
import com.ninetyninevca.ezcat.data.Section

/** EZCAT design tokens (from src/constants/colors.ts). */
object Ez {
    val Primary = Color(0xFF0B2C74)
    val Background = Color.White
    val TextMuted = Color(0xFF9AA1AF)
    val TextDark = Color(0xFF0B2C74)
    val TextBody = Color(0xFF1A1A2E)
    val Border = Color(0xFFE8EBF2)
    val Placeholder = Color(0xFF9AA1AF)
    val PageBg = Color(0xFFF3F5FA)
    val AccentBlue = Color(0xFF2E6BFF)
    val TextSecondary = Color(0xFF6B7280)
    val Track = Color(0xFFE5E9F2)
    val Success = Color(0xFF1CA05C)
    val SuccessBg = Color(0xFFE7F6EC)
    val Danger = Color(0xFFE1483C)
    val DangerBg = Color(0xFFFDECEA)
    val Warning = Color(0xFFE97C1F)
    val WarningBg = Color(0xFFFDEEE1)
    val Purple = Color(0xFF7C4DFF)
    val PurpleBg = Color(0xFFEFEAFE)
    val Varc = Color(0xFF2563EB)
    val VarcBg = Color(0xFFEAF1FE)
    val Qa = Color(0xFFE97C1F)
    val QaBg = Color(0xFFFDEEE1)
    val Dilr = Color(0xFF1CA05C)
    val DilrBg = Color(0xFFE7F6EC)
    val SelectedBg = Color(0xFFEFF2FA)

    fun sectionColor(s: Section) = when (s) { Section.VARC -> Varc; Section.QA -> Qa; Section.DILR -> Dilr }
    fun sectionBg(s: Section) = when (s) { Section.VARC -> VarcBg; Section.QA -> QaBg; Section.DILR -> DilrBg }
    fun tint(name: String): Pair<Color, Color> = when (name) {
        "varc" -> Varc to VarcBg; "qa" -> Qa to QaBg; "dilr" -> Dilr to DilrBg; "purple" -> Purple to PurpleBg
        else -> Primary to SelectedBg
    }
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

fun ezText(
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Ez.TextBody,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
) = TextStyle(fontFamily = Inter, fontSize = size, fontWeight = weight, color = color, lineHeight = lineHeight, letterSpacing = letterSpacing)

@Composable
fun EzcatTheme(content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ez.Primary, onPrimary = Color.White, background = Ez.Background,
            surface = Ez.Background, onSurface = Ez.TextBody, secondary = Ez.AccentBlue,
        ),
        typography = base.copy(
            bodyLarge = base.bodyLarge.copy(fontFamily = Inter),
            bodyMedium = base.bodyMedium.copy(fontFamily = Inter),
            bodySmall = base.bodySmall.copy(fontFamily = Inter),
            labelLarge = base.labelLarge.copy(fontFamily = Inter),
            titleMedium = base.titleMedium.copy(fontFamily = Inter),
        ),
        content = content,
    )
}

