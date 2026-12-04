package com.ninetyninevca.ezcat.ui.sheets

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninetyninevca.ezcat.data.CAT_NEWS
import com.ninetyninevca.ezcat.data.COMMUNITY_LEADERBOARD
import com.ninetyninevca.ezcat.data.DEFAULT_NOTIFICATIONS
import com.ninetyninevca.ezcat.data.LeaderEntry
import com.ninetyninevca.ezcat.data.NEWS_CATEGORIES
import com.ninetyninevca.ezcat.data.NotifType
import com.ninetyninevca.ezcat.data.PERCENTILE_STEPS
import com.ninetyninevca.ezcat.data.Profile
import com.ninetyninevca.ezcat.data.REPORT_CATEGORIES
import com.ninetyninevca.ezcat.data.YEAR_OPTIONS
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.ui.app.initialsOf
import com.ninetyninevca.ezcat.ui.components.ChipToggle
import com.ninetyninevca.ezcat.ui.components.DividerLine
import com.ninetyninevca.ezcat.ui.components.Emoji
import com.ninetyninevca.ezcat.ui.components.EzSheet
import com.ninetyninevca.ezcat.ui.components.EzTextField
import com.ninetyninevca.ezcat.ui.components.Gap
import com.ninetyninevca.ezcat.ui.components.HGap
import com.ninetyninevca.ezcat.ui.components.IconBadge
import com.ninetyninevca.ezcat.ui.components.PrimaryButton
import com.ninetyninevca.ezcat.ui.components.SearchBox
import com.ninetyninevca.ezcat.ui.components.SheetHeader
import com.ninetyninevca.ezcat.ui.motion.CountUp
import com.ninetyninevca.ezcat.ui.motion.pop
import com.ninetyninevca.ezcat.ui.motion.pressable
import com.ninetyninevca.ezcat.ui.motion.reveal
import com.ninetyninevca.ezcat.ui.theme.Ez
import com.ninetyninevca.ezcat.ui.theme.ezText

// ─── Account dropdown ────────────────────────────────────────────────────────

@Composable
fun AccountMenu(onClose: () -> Unit, onProfile: () -> Unit, onNews: () -> Unit, onLeaderboard: () -> Unit, onReset: () -> Unit, onLogout: () -> Unit) {
    Box(Modifier.fillMaxSize().pressable(haptic = false, pressedScale = 1f, onClick = onClose)) {
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = 64.dp, end = 18.dp).width(250.dp)
                .shadow(18.dp, RoundedCornerShape(20.dp), spotColor = Ez.Primary).clip(RoundedCornerShape(20.dp))
                .background(Ez.Background).padding(vertical = 8.dp)
        ) {
            MenuRow(0, "👤", "My Profile", Ez.Primary, onProfile)
            MenuRow(1, "📰", "CAT Official News", Ez.Primary, onNews)
            MenuRow(2, "🏆", "EZCAT Leaderboard", Ez.Primary, onLeaderboard)
            DividerLine(Modifier.padding(vertical = 6.dp, horizontal = 14.dp))
            MenuRow(3, "↺", "Reset All Data", Ez.Danger, onReset)
            MenuRow(4, "⇥", "Log Out", Ez.Danger, onLogout)
        }
    }
}

@Composable
private fun MenuRow(i: Int, icon: String, label: String, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().reveal(i, step = 35, offsetY = 8.dp, duration = 380).pressable(pressedScale = 0.97f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) { Text(icon, style = ezText(17.sp, FontWeight.Bold, color)) }
        HGap(10.dp)
        Text(label, style = ezText(14.sp, FontWeight.SemiBold, color), modifier = Modifier.weight(1f))
        if (color == Ez.Primary) Text("›", style = ezText(18.sp, color = Ez.TextMuted))
    }
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String, destructive: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ez.Background,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, style = ezText(18.sp, FontWeight.Bold, Ez.Primary)) },
        text = { Text(message, style = ezText(14.sp, color = Ez.TextBody, lineHeight = 20.sp)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirm, style = ezText(14.sp, FontWeight.Bold, if (destructive) Ez.Danger else Ez.Primary)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", style = ezText(14.sp, FontWeight.SemiBold, Ez.TextSecondary)) } },
    )
}

// ─── Notifications ───────────────────────────────────────────────────────────

@Composable
fun NotificationSheet(onDismiss: () -> Unit, onAction: (NotifType) -> Unit) {
    var items by remember { mutableStateOf(DEFAULT_NOTIFICATIONS) }
    val unread = items.count { !it.read }
    EzSheet(onDismiss) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Notifications", style = ezText(20.sp, FontWeight.Bold, Ez.Primary))
            AnimatedVisibility(unread > 0) {
                Box(Modifier.padding(start = 8.dp).clip(RoundedCornerShape(50)).background(Ez.Danger).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Text("$unread new", style = ezText(11.sp, FontWeight.Bold, Color.White))
                }
            }
            Box(Modifier.weight(1f))
            if (unread > 0) Text("Mark all read", style = ezText(12.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { items = items.map { it.copy(read = true) } })
        }
        Gap(8.dp)
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
            items.forEachIndexed { i, n ->
                val (_, bg) = Ez.tint(n.tint)
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).reveal(i, step = 70, baseDelay = 150).clip(RoundedCornerShape(16.dp))
                        .background(if (n.read) Ez.Background else Ez.SelectedBg)
                        .pressable(pressedScale = 0.98f) { items = items.map { if (it.id == n.id) it.copy(read = true) else it }; onAction(n.type) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    IconBadge(bg, 42.dp, 14.dp) { Emoji(n.icon, 18) }
                    HGap(12.dp)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(n.title, style = ezText(14.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.weight(1f))
                            Text(n.time, style = ezText(11.sp, color = Ez.TextMuted))
                        }
                        Text(n.body, style = ezText(12.sp, color = Ez.TextSecondary, lineHeight = 17.sp))
                    }
                    if (!n.read) Box(Modifier.padding(start = 6.dp, top = 4.dp).size(8.dp).clip(CircleShape).background(Ez.AccentBlue))
                }
            }
        }
    }
}

// ─── Profile & goals editor ──────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(vm.profile.name) }
    var age by remember { mutableStateOf(vm.profile.age) }
    var grad by remember { mutableStateOf(vm.profile.gradYear) }
    var year by remember { mutableStateOf(vm.targetYear) }
    var pct by remember { mutableStateOf(vm.percentile) }
    var cols by remember { mutableStateOf(vm.colleges) }
    var query by remember { mutableStateOf("") }
    var custom by remember { mutableStateOf("") }
    var showCustom by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }

    EzSheet(onDismiss) {
        Column(Modifier.fillMaxWidth().heightIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Ez.Primary, Ez.AccentBlue))), contentAlignment = Alignment.Center) {
                    Text(initialsOf(name), style = ezText(18.sp, FontWeight.Bold, Color.White))
                }
                HGap(12.dp)
                Column(Modifier.weight(1f)) {
                    Text("My Profile & Goals", style = ezText(18.sp, FontWeight.Bold, Ez.Primary))
                    Text("Customize your target exam and B-schools", style = ezText(12.sp, color = Ez.TextSecondary))
                }
                com.ninetyninevca.ezcat.ui.components.CloseCircle(onDismiss)
            }
            AnimatedVisibility(toast != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(Ez.SuccessBg).padding(10.dp)) {
                    Text(toast.orEmpty(), style = ezText(12.sp, FontWeight.SemiBold, Ez.Success))
                }
            }
            SectionHeading("Personal Information")
            LabeledField("Full Name", name, "Enter your name") { name = it }
            LabeledField("Age", age, "e.g. 21", KeyboardType.Number) { age = it.filter(Char::isDigit).take(2) }
            LabeledField("Graduation Year", grad, "e.g. 2026", KeyboardType.Number) { grad = it.filter(Char::isDigit).take(4) }

            SectionHeading("Target CAT Exam Year", "Select the exam cycle you are targeting.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                YEAR_OPTIONS.forEach { o -> ChipToggle("${o.icon} ${o.label.replace("\n", " ")}", year == o.id) { year = o.id } }
            }
            Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Target Percentile Goal", style = ezText(15.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.weight(1f))
                Box(Modifier.pop(pct, 1.15f).clip(RoundedCornerShape(50)).background(Ez.SelectedBg).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("$pct %ile", style = ezText(12.sp, FontWeight.Bold, Ez.Primary))
                }
            }
            Text("Select your desired CAT percentile milestone.", style = ezText(12.sp, color = Ez.TextSecondary), modifier = Modifier.padding(bottom = 10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PERCENTILE_STEPS.forEach { p -> ChipToggle(p, pct == p) { pct = p } }
            }
            Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Target B-Schools", style = ezText(15.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.weight(1f))
                Text("${cols.size} Selected", style = ezText(12.sp, FontWeight.Bold, Ez.AccentBlue))
            }
            Text("Tap to select or deselect your dream colleges.", style = ezText(12.sp, color = Ez.TextSecondary), modifier = Modifier.padding(bottom = 10.dp))
            SearchBox(query, { query = it }, "Search college (e.g. IIM, FMS, XLRI)...")
            Gap(10.dp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.animateContentSize()) {
                vm.allColleges.filter { it.label.lowercase().contains(query.lowercase().trim()) }.forEach { c ->
                    val on = c.id in cols
                    ChipToggle(if (on) "✓ ${c.label}" else c.label, on) { cols = if (on) cols - c.id else cols + c.id }
                }
            }
            Gap(10.dp)
            if (!showCustom) {
                Text("+ Add college not listed here", style = ezText(13.sp, FontWeight.SemiBold, Ez.AccentBlue), modifier = Modifier.pressable { showCustom = true })
            }
            AnimatedVisibility(showCustom) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ez.PageBg).padding(12.dp)) {
                    Text("Add Custom B-School", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
                    Gap(8.dp)
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ez.Background).border(1.dp, Ez.Border, RoundedCornerShape(12.dp)).padding(12.dp)) {
                        EzTextField(custom, { custom = it }, "e.g. FMS BHU, IIT Delhi DMS")
                    }
                    Gap(8.dp)
                    Row {
                        Text("Cancel", style = ezText(13.sp, FontWeight.SemiBold, Ez.TextSecondary), modifier = Modifier.pressable { showCustom = false; custom = "" }.padding(8.dp))
                        Box(Modifier.weight(1f))
                        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (custom.isBlank()) Ez.TextMuted else Ez.Primary)
                            .pressable(enabled = custom.isNotBlank()) {
                                val c = vm.addCustomCollege(custom.trim())
                                cols = cols + c.id; custom = ""; showCustom = false
                                toast = "Added ${c.label} to your targets"
                            }.padding(horizontal = 14.dp, vertical = 8.dp)) { Text("Add", style = ezText(13.sp, FontWeight.Bold, Color.White)) }
                    }
                }
            }
            Gap(20.dp)
            PrimaryButton("Save Changes", height = 56.dp) {
                vm.updateProfileAndGoals(Profile(name.trim().ifBlank { "Aspirant" }, age, grad), year, pct, cols)
                onDismiss()
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, sub: String? = null) {
    Text(title, style = ezText(15.sp, FontWeight.Bold, Ez.TextDark), modifier = Modifier.padding(top = 18.dp, bottom = if (sub == null) 10.dp else 2.dp))
    if (sub != null) Text(sub, style = ezText(12.sp, color = Ez.TextSecondary), modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
private fun LabeledField(label: String, value: String, placeholder: String, type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    Text(label, style = ezText(12.sp, FontWeight.SemiBold, Ez.TextSecondary), modifier = Modifier.padding(bottom = 4.dp))
    Box(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(12.dp)).background(Ez.PageBg)
            .border(1.dp, Ez.Border, RoundedCornerShape(12.dp)).padding(14.dp)
    ) { EzTextField(value, onChange, placeholder, keyboardType = type) }
}

// ─── CAT news ────────────────────────────────────────────────────────────────

@Composable
fun NewsSheet(onDismiss: () -> Unit) {
    var cat by remember { mutableStateOf("All") }
    var expanded by remember { mutableStateOf<String?>("news-1") }
    val context = LocalContext.current
    EzSheet(onDismiss) {
        SheetHeader("📰", Ez.VarcBg, "CAT Official News", "Verified updates from convening IIM authorities", onDismiss)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NEWS_CATEGORIES.forEach { c -> ChipToggle(c, c == cat) { cat = c } }
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(horizontal = 16.dp)) {
            itemsIndexed(CAT_NEWS.filter { cat == "All" || it.category == cat }, key = { _, n -> n.id }) { i, n ->
                val open = expanded == n.id
                val (fg, bg) = when (n.badgeType) { "urgent" -> Ez.Danger to Color(0xFFFEF2F2); "success" -> Ez.Dilr to Color(0xFFECFDF5); else -> Ez.AccentBlue to Color(0xFFEFF6FF) }
                val icon = when (n.category) { "Circular" -> "📜"; "Pattern" -> "📐"; "Dates" -> "📅"; "Admissions" -> "🏛️"; else -> "📰" }
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp).animateItem().reveal(i, step = 60, baseDelay = 120)
                        .clip(RoundedCornerShape(16.dp)).background(if (open) Ez.SelectedBg else Ez.Background)
                        .border(1.dp, if (open) Ez.Primary.copy(alpha = 0.3f) else Ez.Border, RoundedCornerShape(16.dp))
                        .pressable(pressedScale = 0.99f) { expanded = if (open) null else n.id }
                        .animateContentSize(spring(0.8f, 400f)).padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Emoji(icon, 11); HGap(4.dp)
                        Text(n.category, style = ezText(11.sp, FontWeight.SemiBold, Ez.TextSecondary)); HGap(8.dp)
                        Text(n.date, style = ezText(11.sp, color = Ez.TextMuted), modifier = Modifier.weight(1f))
                        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text(n.badge, style = ezText(9.sp, FontWeight.ExtraBold, fg))
                        }
                    }
                    Gap(6.dp)
                    Text(n.title, style = ezText(14.sp, FontWeight.Bold, Ez.TextDark))
                    Gap(4.dp)
                    Text(n.summary, style = ezText(12.sp, color = Ez.TextSecondary, lineHeight = 17.sp))
                    if (open) {
                        Gap(10.dp)
                        Text(n.details, style = ezText(12.sp, color = Ez.TextBody, lineHeight = 18.sp))
                        Gap(10.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Source: ${n.source}", style = ezText(11.sp, color = Ez.TextMuted), modifier = Modifier.weight(1f))
                            Text("Open official site ↗", style = ezText(12.sp, FontWeight.Bold, Ez.AccentBlue), modifier = Modifier.pressable {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(n.url))) }
                            })
                        }
                    }
                }
            }
            item { Gap(16.dp) }
        }
    }
}

// ─── Leaderboard ─────────────────────────────────────────────────────────────

@Composable
fun LeaderboardSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    val userName = vm.profile.name.trim().ifBlank { "You" }
    val initials = initialsOf(vm.profile.name, "YOU")
    val streak = vm.progress.currentStreak.coerceAtLeast(1)
    val solved = vm.progress.totalSolved
    val acc = if (solved > 0) (vm.progress.totalCorrect * 100 / solved).coerceAtMost(100) else 84
    val me = LeaderEntry("$userName (You)", initials, 0xFFEAF1FE, streak, solved, acc, "Aiming for 99+ %ile", isUser = true)
    val sorted = (COMMUNITY_LEADERBOARD + me).sortedByDescending { when (tab) { 0 -> it.streak; 1 -> it.solved; else -> it.accuracy } }
    val myRank = sorted.indexOfFirst { it.isUser } + 1
    fun metric(e: LeaderEntry) = when (tab) { 0 -> "${e.streak} days"; 1 -> "${e.solved} solved"; else -> "${e.accuracy}%" }

    EzSheet(onDismiss) {
        SheetHeader("🏆", Ez.QaBg, "EZCAT Leaderboard", "Community rankings across India", onDismiss)
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("🔥 Streaks", "🎯 Solved", "⚡ Accuracy").forEachIndexed { i, l -> ChipToggle(l, tab == i) { tab = i } }
        }
        // Your rank card
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).shadow(10.dp, RoundedCornerShape(18.dp), spotColor = Ez.Primary)
                .clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Ez.Primary, Ez.AccentBlue))).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Text(initials, style = ezText(14.sp, FontWeight.Bold, Color.White))
            }
            HGap(10.dp)
            Column(Modifier.weight(1f)) {
                Text(userName, style = ezText(14.sp, FontWeight.Bold, Color.White), maxLines = 1)
                Text(when (tab) { 0 -> "$streak Day Streak"; 1 -> "$solved Questions Solved"; else -> "$acc% Accuracy" }, style = ezText(12.sp, color = Color.White.copy(alpha = 0.8f)))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("YOUR RANK", style = ezText(9.sp, FontWeight.Bold, Color.White.copy(alpha = 0.75f)))
                CountUp(myRank.toDouble(), ezText(24.sp, FontWeight.ExtraBold, Color.White), prefix = "#", durationMs = 700, delayMs = 0)
            }
        }
        Gap(12.dp)
        // Podium
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            listOf(1, 0, 2).forEach { r ->
                sorted.getOrNull(r)?.let { e ->
                    val h = listOf(110, 90, 80)[r]
                    val medal = listOf("🥇", "🥈", "🥉")[r]
                    Column(Modifier.weight(1f).reveal(r, step = 120, baseDelay = 150, offsetY = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Emoji(medal, 22)
                        Box(Modifier.size(40.dp).clip(CircleShape).background(Color(e.avatarBg)), contentAlignment = Alignment.Center) {
                            Text(e.avatar, style = ezText(13.sp, FontWeight.Bold, Ez.Primary))
                        }
                        Text(e.name.substringBefore(" "), style = ezText(11.sp, FontWeight.Bold, Ez.TextDark), maxLines = 1)
                        Box(
                            Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                .background(if (r == 0) Ez.QaBg else Ez.PageBg).heightIn(min = h.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) { Text(metric(e), style = ezText(11.sp, FontWeight.Bold, Ez.TextSecondary), modifier = Modifier.padding(top = 10.dp)) }
                    }
                }
            }
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp).padding(horizontal = 16.dp)) {
            itemsIndexed(sorted.drop(3), key = { _, e -> e.name }) { i, e ->
                Row(
                    Modifier.fillMaxWidth().animateItem().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (e.isUser) Ez.SelectedBg else Ez.Background).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("#${i + 4}", style = ezText(13.sp, FontWeight.ExtraBold, Ez.TextMuted), modifier = Modifier.width(34.dp))
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color(e.avatarBg)), contentAlignment = Alignment.Center) {
                        Text(e.avatar, style = ezText(11.sp, FontWeight.Bold, Ez.Primary))
                    }
                    HGap(10.dp)
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = ezText(13.sp, FontWeight.Bold, Ez.TextDark), maxLines = 1)
                        Text(e.college, style = ezText(11.sp, color = Ez.TextSecondary), maxLines = 1)
                    }
                    Text(metric(e), style = ezText(12.sp, FontWeight.Bold, Ez.Primary))
                }
            }
            item { Gap(20.dp) }
        }
    }
}

// ─── Report ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportSheet(questionId: String, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var cat by remember { mutableStateOf(REPORT_CATEGORIES.first()) }
    var details by remember { mutableStateOf("") }
    EzSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Emoji("⚠️", 22); HGap(10.dp)
                Text("Report Question Issue", style = ezText(18.sp, FontWeight.Bold, Ez.Primary), modifier = Modifier.weight(1f))
                com.ninetyninevca.ezcat.ui.components.CloseCircle(onDismiss)
            }
            Text("Question ID: $questionId", style = ezText(12.sp, color = Ez.TextSecondary), modifier = Modifier.padding(top = 4.dp))
            Gap(16.dp)
            Text("Select Issue Category", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
            Gap(8.dp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                REPORT_CATEGORIES.forEach { c -> ChipToggle(c, c == cat) { cat = c } }
            }
            Gap(16.dp)
            Text("Additional Details (Optional)", style = ezText(13.sp, FontWeight.Bold, Ez.TextDark))
            Gap(8.dp)
            Box(Modifier.fillMaxWidth().heightIn(min = 100.dp).clip(RoundedCornerShape(14.dp)).background(Ez.PageBg).border(1.dp, Ez.Border, RoundedCornerShape(14.dp)).padding(14.dp)) {
                EzTextField(details, { details = it }, "Describe the issue in detail (e.g. step 2 calculation error)...", singleLine = false)
            }
            Gap(18.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Ez.PageBg).pressable(onClick = onDismiss).padding(15.dp), contentAlignment = Alignment.Center) {
                    Text("Cancel", style = ezText(14.sp, FontWeight.SemiBold, Ez.TextSecondary))
                }
                Box(Modifier.weight(1.4f).clip(RoundedCornerShape(14.dp)).background(Ez.Danger).pressable { onSubmit(cat); onDismiss() }.padding(15.dp), contentAlignment = Alignment.Center) {
                    Text("Submit Report", style = ezText(14.sp, FontWeight.Bold, Color.White))
                }
            }
        }
    }
}

