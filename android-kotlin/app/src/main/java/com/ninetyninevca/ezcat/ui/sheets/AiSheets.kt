package com.ninetyninevca.ezcat.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.data.ByokConfig
import com.ninetyninevca.ezcat.data.Provider
import com.ninetyninevca.ezcat.data.QUICK_PROMPTS
import com.ninetyninevca.ezcat.data.Question
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.ui.components.ChipToggle
import com.ninetyninevca.ezcat.ui.components.CloseCircle
import com.ninetyninevca.ezcat.ui.components.Emoji
import com.ninetyninevca.ezcat.ui.components.EzSheet
import com.ninetyninevca.ezcat.ui.components.EzTextField
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.HGap
import com.ninetyninevca.ezcat.ui.components.PrimaryButton
import com.ninetyninevca.ezcat.ui.components.richText
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText
import kotlinx.coroutines.launch

private data class ChatMsg(val id: Long, val fromUser: Boolean, val text: String, val offline: Boolean = false)

// ─── Ask AI problem coach ────────────────────────────────────────────────────

@Composable
fun AskAiSheet(vm: AppViewModel, q: Question, onDismiss: () -> Unit) {
    val greeting = "### 🤖 Hello! I'm your AI Problem Coach\n\nI'm ready to help you crack this **${q.section.label}** CAT problem.\n\nTap a quick prompt below or type your question:"
    var messages by remember(q.id) { mutableStateOf(listOf(ChatMsg(0, false, greeting))) }
    var input by remember { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    var contextOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()

    LaunchedEffect(messages.size, thinking) { list.animateScrollToItem((messages.size + if (thinking) 1 else 0).coerceAtLeast(1) - 1) }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || thinking) return
        messages = messages + ChatMsg(System.nanoTime(), true, t)
        input = ""
        thinking = true
        scope.launch {
            val (reply, offline) = vm.askCoach(q, t)
            messages = messages + ChatMsg(System.nanoTime(), false, reply, offline)
            thinking = false
        }
    }

    EzSheet(onDismiss) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Ez.Purple, Ez.AccentBlue))), contentAlignment = Alignment.Center) { Emoji("🤖", 20) }
            HGap(12.dp)
            Column(Modifier.weight(1f)) {
                Text("AI Problem Coach", style = ezText(18.sp, FontWeight.Bold, Ez.Primary))
                Text(if (vm.hasKey) "Live · ${vm.byok.model}" else "Offline coach · add an API key in AI Coach for live answers", style = ezText(11.sp, color = Ez.TextSecondary))
            }
            Text("Clear", style = ezText(12.sp, FontWeight.SemiBold, Ez.TextSecondary), modifier = Modifier.pressable { messages = listOf(ChatMsg(0, false, greeting)) }.padding(8.dp))
            CloseCircle(onDismiss)
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).clip(RoundedCornerShape(14.dp)).background(Ez.PageBg)
                .pressable(pressedScale = 0.99f, haptic = false) { contextOpen = !contextOpen }.animateContentSize().padding(12.dp)
        ) {
            Text("${if (contextOpen) "▾" else "▸"} Question context", style = ezText(12.sp, FontWeight.Bold, Ez.TextSecondary))
            if (contextOpen) Text(richText(q.prompt.take(1200)), style = ezText(12.sp, color = Ez.TextBody, lineHeight = 17.sp), modifier = Modifier.padding(top = 6.dp))
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 420.dp).padding(horizontal = 16.dp), state = list) {
            items(messages, key = { it.id }) { m -> Bubble(m) }
            if (thinking) item { TypingDots() }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QUICK_PROMPTS.forEach { p -> ChipToggle(p, false) { send(p) } }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Ez.PageBg).border(1.dp, Ez.Border, RoundedCornerShape(16.dp)).padding(14.dp)) {
                EzTextField(input, { input = it }, "Ask AI Coach a question...", onDone = { send(input) })
            }
            HGap(8.dp)
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(if (input.isBlank() || thinking) Ez.TextMuted else Ez.Primary)
                    .pressable(enabled = input.isNotBlank() && !thinking) { send(input) },
                contentAlignment = Alignment.Center,
            ) { Text("↑", style = ezText(20.sp, FontWeight.Bold, Color.White)) }
        }
    }
}

@Composable
private fun Bubble(m: ChatMsg) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).reveal(0, offsetY = 12.dp, duration = 380), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 300.dp)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (m.fromUser) 18.dp else 4.dp, bottomEnd = if (m.fromUser) 4.dp else 18.dp))
                .background(if (m.fromUser) Ez.Primary else Ez.PageBg).padding(12.dp)
        ) {
            Text(richText(m.text), style = ezText(13.sp, color = if (m.fromUser) Color.White else Ez.TextBody, lineHeight = 19.sp))
            if (m.offline) Text("Offline coach", style = ezText(10.sp, FontWeight.SemiBold, Ez.TextMuted), modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun TypingDots() {
    val t = rememberInfiniteTransition(label = "typing")
    Row(Modifier.padding(vertical = 8.dp).clip(RoundedCornerShape(16.dp)).background(Ez.PageBg).padding(horizontal = 14.dp, vertical = 12.dp)) {
        repeat(3) { i ->
            val y by t.animateFloat(0f, -6f, infiniteRepeatable(tween(350, delayMillis = i * 120), RepeatMode.Reverse), label = "d$i")
            Box(Modifier.padding(horizontal = 3.dp).graphicsLayer { translationY = y * density }.size(8.dp).clip(CircleShape).background(Ez.TextMuted))
        }
    }
}

// ─── BYOK configuration ──────────────────────────────────────────────────────

@Composable
fun ByokSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    var provider by remember { mutableStateOf(vm.byok.provider) }
    var key by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf(vm.byok.baseUrl) }
    var model by remember { mutableStateOf(vm.byok.model) }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val stored = remember { vm.storedKeyMasked() }
    val scope = rememberCoroutineScope()

    EzSheet(onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Configure API Key (BYOK)", style = ezText(18.sp, FontWeight.Bold, Ez.Primary))
                    Text("Bring Your Own Key for Enhanced Generative AI", style = ezText(12.sp, color = Ez.TextSecondary))
                }
                CloseCircle(onDismiss)
            }
            Gap(12.dp)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ez.SuccessBg).padding(12.dp)) {
                Emoji("🔒", 14); HGap(8.dp)
                Text("Your key is encrypted with the Android Keystore on this device and only ever sent to the provider you choose.", style = ezText(11.sp, color = Color(0xFF065F46), lineHeight = 15.sp))
            }
            Label("1. Select AI Provider")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Provider.entries.forEach { p -> ChipToggle(p.label, p == provider) { provider = p; baseUrl = p.baseUrl; result = null } }
            }
            Label("2. API Key (${provider.hint})")
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ez.PageBg).border(1.dp, Ez.Border, RoundedCornerShape(12.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { EzTextField(key, { key = it; result = null }, stored?.let { "Saved: $it (leave blank to keep)" } ?: "sk-...", password = !showKey) }
                Text(if (showKey) "🙈" else "👁️", modifier = Modifier.pressable { showKey = !showKey })
            }
            Label("3. Endpoint Base URL")
            Field(baseUrl, "https://api.openai.com/v1") { baseUrl = it }
            Label("4. Model Name")
            Field(model, "gpt-4o-mini") { model = it }
            AnimatedVisibility(result != null) {
                result?.let { (ok, msg) ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (ok) Ez.SuccessBg else Ez.DangerBg).padding(12.dp)
                    ) {
                        Emoji(if (ok) "✅" else "⚠️", 14); HGap(8.dp)
                        Text(msg, style = ezText(12.sp, FontWeight.SemiBold, if (ok) Color(0xFF065F46) else Color(0xFF991B1B)))
                    }
                }
            }
            Gap(16.dp)
            Box(
                Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(Ez.PageBg).border(1.dp, Ez.Border, RoundedCornerShape(14.dp))
                    .pressable(enabled = !testing) {
                        testing = true
                        scope.launch {
                            result = vm.testConnection(key, ByokConfig(provider, baseUrl.trim(), model.trim(), true))
                            testing = false
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Text(if (testing) "Testing…" else "⚡ Test Connection", style = ezText(14.sp, FontWeight.Bold, Ez.Primary)) }
            Gap(10.dp)
            PrimaryButton("Save & Enable", height = 54.dp, enabled = key.isNotBlank() || stored != null) {
                vm.saveByok(key, ByokConfig(provider, baseUrl.trim(), model.trim(), true))
                onDismiss()
            }
            if (stored != null) {
                Gap(10.dp)
                Text(
                    "Remove saved key", style = ezText(13.sp, FontWeight.SemiBold, Ez.Danger),
                    modifier = Modifier.align(Alignment.CenterHorizontally).pressable { vm.clearByok(); onDismiss() }.padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun Label(t: String) = Text(t, style = ezText(13.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))

@Composable
private fun Field(v: String, ph: String, onChange: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ez.PageBg).border(1.dp, Ez.Border, RoundedCornerShape(12.dp)).padding(14.dp)) {
        EzTextField(v, onChange, ph)
    }
}
