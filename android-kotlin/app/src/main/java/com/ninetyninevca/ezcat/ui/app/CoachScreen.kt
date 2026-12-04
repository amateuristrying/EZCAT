package com.ninetyninevca.ezcat.ui.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.data.Analytics
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.state.Tab
import com.ninetyninevca.ezcat.ui.components.AnimatedBar
import com.ninetyninevca.ezcat.ui.components.DividerLine
import com.ninetyninevca.ezcat.ui.components.Emoji
import com.ninetyninevca.ezcat.ui.components.EzCard
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.HGap
import com.ninetyninevca.ezcat.ui.components.IconBadge
import com.ninetyninevca.ezcat.ui.components.Pill
import com.ninetyninevca.ezcat.ui.components.ProgressRing
import com.ninetyninevca.ezcat.ui.components.Sparkline
import com.ninetyninevca.ezcat.ui.motion.CountUp
import com.ninetyninevca.ezcat.ui.motion.floating
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.sheets.ByokSheet
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText

private data class Rec(val icon: String, val bg: Color, val fg: Color, val title: String, val sub: String, val priority: String, val tab: Tab)

@Composable
fun CoachScreen(vm: AppViewModel) {
    var byokOpen by remember { mutableStateOf(false) }
    val attempts = vm.progress.attempts
    val count = attempts.size
    val firstName = vm.profile.name.trim().split(" ").firstOrNull()?.ifBlank { null } ?: "Aspirant"
    val acc = Analytics.sectionalAccuracy(attempts)
    val topics = Analytics.topicDiagnostics(attempts)
    val readiness = Analytics.readinessScore(attempts, vm.levels)
    val predicted = Analytics.predictedPercentile(attempts, vm.percentile)
    val weekly = Analytics.weeklyConsistency(attempts, vm.progress.dailyProgress)
    val lowest = topics.weak.firstOrNull()?.topic ?: "DILR Sets & Caselets"
    val second = topics.weak.getOrNull(1)?.topic ?: topics.strong.firstOrNull()?.topic ?: "Geometry Concepts"

    LaunchedEffect(vm.hasKey, count) {
        if (vm.hasKey && count > 0 && vm.insights == null && !vm.insightsLoading) vm.fetchInsights()
    }

    val recs = listOf(
        Rec("☰", Ez.DilrBg, Ez.Dilr, if (count > 0) "Solve 2 additional $lowest sets" else "Solve 2 additional DILR sets",
            if (count > 0) "Current accuracy in $lowest needs attention" else "Focus on Arrangements & Caselets", "High Priority", Tab.QUESTIONS),
        Rec("📐", Ez.QaBg, Ez.Qa, if (count > 0) "Review $second mistakes" else "Review Geometry & Quant mistakes",
            "Focus on accuracy improvement in recent practice", "Medium Priority", Tab.QUESTIONS),
        Rec("📊", Ez.VarcBg, Ez.Varc, "Attempt a Mini Mock", "Track your speed & percentile under exam conditions", "Low Priority", Tab.MOCKS),
    )
    val insights = listOf(
        listOf("🎯", "Focus On", lowest, "Next 3 practice sets"),
        listOf("⏭️", "Skip For Now", "Advanced QA", "Hard speed traps"),
        listOf("🔄", "Revise", second, "Formula rules"),
        listOf("📈", "Improve", "VARC ${acc[com.ninetyninevca.ezcat.data.Section.VARC]?.accuracyPct ?: 0}%", "Target +5% gain"),
    )
    val insightBgs = listOf(Ez.DilrBg, Ez.QaBg, Ez.PurpleBg, Ez.VarcBg)
    val streak = vm.progress.currentStreak.coerceAtLeast(1)
    val spark = if (count > 0) (8 downTo 0 step 2).map { (readiness - it).toFloat() } else listOf(40f, 44f, 48f, 50f, 52f)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().reveal(0), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("AI Coach", style = ezText(26.sp, FontWeight.ExtraBold, Ez.TextDark))
                Text("Your personal CAT mentor, guiding you every day.", style = ezText(13.sp, color = Ez.TextSecondary))
            }
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Ez.Background).border(1.dp, Ez.Border, RoundedCornerShape(12.dp))
                    .pressable { vm.activeTab = Tab.QUESTIONS }.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { Emoji("🕐", 12); HGap(4.dp); Text("Practice History", style = ezText(11.sp, FontWeight.SemiBold, Ez.Primary)) }
        }
        Gap(14.dp)

        // Coach hero
        Row(
            Modifier.fillMaxWidth().reveal(1).shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Ez.Purple)
                .clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF3A2D9C), Ez.Primary))).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(52.dp).floating(4.dp, 2600).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) { Emoji("🤖", 26) }
            HGap(12.dp)
            Column(Modifier.weight(1f)) {
                Text("${greeting()}, $firstName! 👋", style = ezText(15.sp, FontWeight.Bold, Color.White))
                Text(
                    if (count > 0) "I've analyzed your $count practice attempts and calculated your prep plan."
                    else "Complete your first practice set to unlock personalized topic analytics.",
                    style = ezText(12.sp, color = Color.White.copy(alpha = 0.8f), lineHeight = 16.sp),
                )
            }
            HGap(8.dp)
            ProgressRing(readiness / 100f, 66.dp, 7.dp, Color(0xFF7CF0B0)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CountUp(readiness.toDouble(), ezText(14.sp, FontWeight.ExtraBold, Color.White), suffix = "%")
                    Text("Prep", style = ezText(8.sp, color = Color.White.copy(alpha = 0.75f)))
                }
            }
        }
        Gap(12.dp)

        EzCard(Modifier.fillMaxWidth().reveal(2)) {
            Text("✦ Today's Recommendation", style = ezText(15.sp, FontWeight.Bold, Ez.Purple))
            recs.forEachIndexed { i, r ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).reveal(i, step = 90, baseDelay = 250).pressable(pressedScale = 0.98f) { vm.activeTab = r.tab },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBadge(r.bg, 40.dp, 12.dp) { Text(r.icon, style = ezText(17.sp, FontWeight.Bold, r.fg)) }
                    HGap(10.dp)
                    Column(Modifier.weight(1f)) {
                        Text(r.title, style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                        Text(r.sub, style = ezText(11.sp, color = Ez.TextSecondary))
                    }
                    HGap(6.dp)
                    Pill(r.priority.substringBefore(" "), r.fg, r.bg)
                }
            }
            Gap(14.dp)
            Text("View Full Practice Plan ›", style = ezText(12.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { vm.activeTab = Tab.QUESTIONS })
        }
        Gap(12.dp)

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).reveal(3), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TopicCard("↘ Weak Topics", Ez.Danger, Ez.DangerBg, count, topics.weak.take(4),
                "Complete 5 practice questions to generate topic diagnostics.", "Great job! No weak topics (<70% accuracy) detected.",
                "Focus Weak Topics ›", showStart = true, vm = vm, modifier = Modifier.weight(1f))
            TopicCard("↗ Strengths", Ez.Success, Ez.SuccessBg, count, topics.strong.take(4),
                "Strengths will appear here as your accuracy improves.", "Keep practicing to turn topics into strengths (>=70%).",
                "Maintain Strengths ›", showStart = false, vm = vm, modifier = Modifier.weight(1f))
        }
        Gap(12.dp)

        EzCard(Modifier.fillMaxWidth().reveal(4)) {
            Text("✦ Free Algorithmic Insights", style = ezText(15.sp, FontWeight.Bold, Ez.Purple))
            Gap(12.dp)
            Row(Modifier.fillMaxWidth()) {
                insights.forEachIndexed { i, it ->
                    Column(Modifier.weight(1f).reveal(i, step = 70, baseDelay = 300), horizontalAlignment = Alignment.CenterHorizontally) {
                        IconBadge(insightBgs[i], 40.dp, 20.dp) { Emoji(it[0], 16) }
                        Gap(6.dp)
                        Text(it[1], style = ezText(11.sp, FontWeight.Bold, Ez.TextDark), maxLines = 1)
                        Text(it[2], style = ezText(10.sp, FontWeight.SemiBold, Ez.AccentBlue), maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Text(it[3], style = ezText(9.sp, color = Ez.TextSecondary), maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
            Gap(12.dp); DividerLine(); Gap(10.dp)
            Text("View Detailed Practice Insights ›", style = ezText(12.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { vm.activeTab = Tab.QUESTIONS })
        }
        Gap(12.dp)

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).reveal(5), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EzCard(Modifier.weight(1f).fillMaxSize()) {
                Text("📈 Percentile Projection", style = ezText(12.sp, FontWeight.Bold, Ez.TextDark))
                Gap(8.dp)
                Row(verticalAlignment = Alignment.Bottom) {
                    CountUp(predicted.percentile, ezText(22.sp, FontWeight.ExtraBold, Ez.Primary), decimals = 1, suffix = "%")
                    HGap(6.dp)
                    Text(predicted.deltaStr, style = ezText(11.sp, FontWeight.Bold, if (predicted.deltaStr.startsWith("↑")) Ez.Success else Ez.Danger), modifier = Modifier.padding(bottom = 4.dp))
                }
                Gap(8.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedBar(predicted.progressRatio, Modifier.weight(1f), height = 6.dp)
                    HGap(6.dp)
                    Text("99+", style = ezText(10.sp, FontWeight.Bold, Ez.TextSecondary))
                }
                Gap(8.dp)
                Text("On track to reach your target ${vm.percentile} percentile", style = ezText(10.sp, color = Ez.TextSecondary))
            }
            EzCard(Modifier.weight(1f).fillMaxSize()) {
                Text("🛡️ Readiness Score", style = ezText(12.sp, FontWeight.Bold, Ez.TextDark))
                CountUp(readiness.toDouble(), ezText(22.sp, FontWeight.ExtraBold, Ez.Primary), suffix = "%")
                Text(if (readiness >= 70) "You're exam ready!" else "Keep building consistency!", style = ezText(10.sp, FontWeight.SemiBold, Ez.Success))
                Gap(6.dp)
                Sparkline(spark, Modifier.fillMaxWidth().height(40.dp))
                Text("Keep practicing consistently", style = ezText(10.sp, color = Ez.TextSecondary))
            }
        }
        Gap(12.dp)

        Column(
            Modifier.fillMaxWidth().reveal(6).shadow(10.dp, RoundedCornerShape(20.dp), spotColor = Ez.Warning)
                .clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFFFF9A3D), Color(0xFFE5602B)))).padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🔥 Study Streak", style = ezText(13.sp, FontWeight.Bold, Color.White))
                    Row(verticalAlignment = Alignment.Bottom) {
                        CountUp(streak.toDouble(), ezText(24.sp, FontWeight.ExtraBold, Color.White))
                        Text(if (streak == 1) " Day" else " Days", style = ezText(16.sp, FontWeight.Bold, Color.White))
                    }
                    Text("Keep the streak alive!", style = ezText(11.sp, color = Color.White.copy(alpha = 0.8f)))
                }
            }
            Gap(10.dp)
            StreakDots(weekly.bars, onDark = true)
        }
        Gap(12.dp)

        ByokCard(vm, Modifier.reveal(7)) { byokOpen = true }
        Gap(18.dp)
    }

    if (byokOpen) ByokSheet(vm) { byokOpen = false }
}

@Composable
private fun TopicCard(
    title: String, fg: Color, bg: Color, count: Int, items: List<Analytics.TopicItem>,
    lockedText: String, emptyText: String, footer: String, showStart: Boolean, vm: AppViewModel, modifier: Modifier,
) {
    EzCard(modifier.fillMaxSize()) {
        Text(title, style = ezText(13.sp, FontWeight.Bold, fg))
        Gap(10.dp)
        when {
            count < 5 -> Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ez.PageBg).padding(10.dp)) {
                Text(lockedText, style = ezText(11.sp, color = Ez.TextSecondary, lineHeight = 15.sp))
                if (showStart) {
                    Gap(8.dp)
                    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Ez.Primary).pressable { vm.activeTab = Tab.QUESTIONS }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("Start Solving", style = ezText(11.sp, FontWeight.Bold, Color.White))
                    }
                }
            }
            items.isEmpty() -> Text(emptyText, style = ezText(11.sp, color = Ez.TextSecondary))
            else -> items.forEachIndexed { i, t ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).reveal(i, step = 60, baseDelay = 300), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.topic, style = ezText(11.sp, FontWeight.Medium, Ez.TextBody), maxLines = 1, modifier = Modifier.weight(1f))
                    Pill(t.pct, fg, bg)
                }
            }
        }
        if (count >= 5) {
            Gap(6.dp)
            Text(footer, style = ezText(11.sp, FontWeight.SemiBold, fg), modifier = Modifier.pressable { vm.activeTab = Tab.QUESTIONS })
        }
    }
}

@Composable
private fun ByokCard(vm: AppViewModel, modifier: Modifier, onConfigure: () -> Unit) {
    EzCard(modifier.fillMaxWidth()) {
        if (!vm.hasKey) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Ez.WarningBg), contentAlignment = Alignment.Center) { Emoji("⚡", 22) }
                HGap(12.dp)
                Column(Modifier.weight(1f)) {
                    Text("Unlock Enhanced AI Insights (BYOK)", style = ezText(14.sp, FontWeight.Bold, Ez.TextDark))
                    Text("Bring Your Own Key • Zero Server Telemetry", style = ezText(11.sp, FontWeight.SemiBold, Ez.Warning))
                }
            }
            Gap(10.dp)
            Text("Connect your OpenAI, OpenRouter, DeepSeek, or Groq API key to unlock personalized, generative AI strategy roadmaps & live problem coaching.", style = ezText(12.sp, color = Ez.TextBody, lineHeight = 17.sp))
            Gap(8.dp)
            Text("🔒 Keys are encrypted on your device with the Android Keystore and never sent to our servers.", style = ezText(11.sp, color = Ez.TextSecondary))
            Gap(12.dp)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ez.Primary).pressable(onClick = onConfigure).padding(14.dp), contentAlignment = Alignment.Center) {
                Text("Configure API Key & Unlock 🔒", style = ezText(14.sp, FontWeight.Bold, Color.White))
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Ez.PurpleBg), contentAlignment = Alignment.Center) { Emoji("🧠", 20) }
                HGap(12.dp)
                Column(Modifier.weight(1f)) {
                    Text("Enhanced Generative AI Mentor", style = ezText(14.sp, FontWeight.Bold, Ez.TextDark))
                    Text("Model Active: ${vm.byok.model} (${vm.byok.provider.id})", style = ezText(11.sp, FontWeight.SemiBold, Ez.Success))
                }
                Box(Modifier.size(36.dp).clip(CircleShape).background(Ez.PageBg).pressable(onClick = onConfigure), contentAlignment = Alignment.Center) { Emoji("⚙️", 16) }
            }
            Gap(12.dp)
            AnimatedContent(
                when { vm.insightsLoading -> 0; vm.insightError != null -> 1; vm.insights != null -> 2; else -> 3 },
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "ai",
            ) { state ->
                when (state) {
                    0 -> Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Ez.AccentBlue, strokeWidth = 2.dp); HGap(10.dp)
                        Text("Generative AI is analyzing your CAT accuracy patterns...", style = ezText(12.sp, color = Ez.TextSecondary))
                    }
                    1 -> Column {
                        Text("⚠️ ${vm.insightError}", style = ezText(12.sp, color = Ez.Danger))
                        Gap(8.dp)
                        Text("Retry AI Analysis 🔄", style = ezText(12.sp, FontWeight.Bold, Ez.AccentBlue), modifier = Modifier.pressable { vm.fetchInsights() })
                    }
                    2 -> vm.insights?.let { ins ->
                        Column {
                            Text("🎯 Generative Study Roadmap", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                            ins.roadmap.forEachIndexed { i, r ->
                                Row(Modifier.fillMaxWidth().padding(top = 8.dp).reveal(i, step = 80), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(r.title, style = ezText(12.sp, FontWeight.Bold, Ez.TextDark))
                                        Text(r.subtitle, style = ezText(11.sp, color = Ez.TextSecondary))
                                    }
                                    val high = r.priority.startsWith("High")
                                    Pill(r.priority.substringBefore(" "), if (high) Ez.Dilr else Ez.Qa, if (high) Ez.DilrBg else Ez.QaBg)
                                }
                            }
                            Gap(12.dp)
                            Text("🧠 Cognitive Diagnostic", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                            Box(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(Ez.PageBg).padding(10.dp)) {
                                Text(ins.deepDiagnostic, style = ezText(12.sp, color = Ez.TextBody, lineHeight = 17.sp))
                            }
                            Gap(12.dp)
                            Text("⏱️ Exam Day Strategy", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                            Box(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(Ez.PageBg).padding(10.dp)) {
                                Text(ins.examStrategy, style = ezText(12.sp, color = Ez.TextBody, lineHeight = 17.sp))
                            }
                            Gap(10.dp)
                            Text("Refresh AI Strategy Insights 🔄", style = ezText(12.sp, FontWeight.Bold, Ez.AccentBlue), modifier = Modifier.pressable { vm.fetchInsights() })
                        }
                    } ?: Box(Modifier)
                    else -> Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ez.Primary).pressable { vm.fetchInsights() }.padding(14.dp), contentAlignment = Alignment.Center) {
                        Text("Generate AI Insights Now ⚡", style = ezText(14.sp, FontWeight.Bold, Color.White))
                    }
                }
            }
        }
    }
}

