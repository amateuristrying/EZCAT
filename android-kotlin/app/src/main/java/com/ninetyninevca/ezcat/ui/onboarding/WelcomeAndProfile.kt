package com.ninetyninevca.ezcat.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.data.Profile
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.ui.components.EzLogo
import com.ninetyninevca.ezcat.ui.components.EzSheet
import com.ninetyninevca.ezcat.ui.components.Footer
import com.ninetyninevca.ezcat.ui.components.FormInputCard
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.PrimaryButton
import com.ninetyninevca.ezcat.ui.motion.floating
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.nav.sharedBetweenRoutes
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText
import java.time.Year

// ─── Screen 01: Welcome ──────────────────────────────────────────────────────

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Ez.Background)) {
        AmbientBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val size = min(maxWidth * 0.72f, 280.dp)
                EzLogo(
                    size,
                    Modifier
                        .sharedBetweenRoutes("logo")
                        .reveal(0, offsetY = 30.dp, duration = 900, fromScale = 0.85f)
                        .floating(amplitude = 5.dp),
                )
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Authentic CAT papers · daily practice · real mocks",
                    style = ezText(13.sp, FontWeight.Medium, Ez.TextSecondary), textAlign = TextAlign.Center,
                    modifier = Modifier.reveal(0, baseDelay = 450),
                )
                Gap(18.dp)
                PrimaryButton("Get started", Modifier.reveal(1, baseDelay = 450, offsetY = 40.dp), onClick = onGetStarted)
                Gap(16.dp)
                Footer(Modifier.reveal(2, baseDelay = 450))
            }
        }
    }
}

// ─── Screen 02: Profile ──────────────────────────────────────────────────────

private val GRAD_YEARS: List<String> = Year.now().value.let { y -> (y - 6 until y + 6).map { it.toString() }.reversed() }

@Composable
fun ProfileScreen(vm: AppViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    var name by remember { mutableStateOf(vm.profile.name) }
    var age by remember { mutableStateOf(vm.profile.age) }
    var grad by remember { mutableStateOf(vm.profile.gradYear) }
    var pickerOpen by remember { mutableStateOf(false) }

    OnboardingPage(
        heading = "Tell us about yourself",
        subheading = "Let's personalize your CAT prep journey.",
        ctaLabel = "Continue",
        onBack = onBack,
        onCta = { vm.saveProfile(Profile(name.trim(), age, grad)); onContinue() },
    ) {
        FormInputCard("Name", name, "Enter your full name", Modifier.reveal(0, baseDelay = 200), onValueChange = { name = it })
        FormInputCard(
            "Age", age, "Enter your age", Modifier.reveal(1, baseDelay = 200),
            onValueChange = { t -> age = t.filter(Char::isDigit).take(2) }, keyboardType = KeyboardType.Number,
        )
        FormInputCard(
            "Graduation Year", grad, "Enter your graduation year", Modifier.reveal(2, baseDelay = 200),
            isDropdown = true, onDropdown = { pickerOpen = true },
        )
    }

    if (pickerOpen) {
        EzSheet(onDismiss = { pickerOpen = false }) {
            Text(
                "Select Graduation Year", style = ezText(16.sp, FontWeight.SemiBold, Ez.TextDark),
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            LazyColumn(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                items(GRAD_YEARS) { y ->
                    val sel = y == grad
                    Box(
                        Modifier.fillMaxWidth().padding(bottom = 4.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (sel) Ez.SelectedBg else Ez.Background)
                            .pressable(pressedScale = 0.98f) { grad = y; pickerOpen = false }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(y, style = ezText(16.sp, if (sel) FontWeight.SemiBold else FontWeight.Normal, if (sel) Ez.Primary else Ez.TextBody))
                    }
                }
            }
        }
    }
}
