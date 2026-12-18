package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BotProfile
import com.example.data.model.MadarBotEngine
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotsAndMiniAppsSheet(
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val bots = remember {
        mutableStateListOf<BotProfile>().apply { addAll(MadarBotEngine.builtInBots) }
    }
    var selectedBot by remember { mutableStateOf(bots.first()) }
    var commandInput by remember { mutableStateOf("") }
    val transcript = remember {
        mutableStateListOf(
            "🤖 @${selectedBot.handle}: مرحباً بك! اختر أمراً سريعاً بالأسفل أو اكتب أمرك مثل /help."
        )
    }
    var showCreateBot by remember { mutableStateOf(false) }
    var newBotName by remember { mutableStateOf("") }
    var newBotHandle by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp)
                .verticalScroll(rememberScrollState())
                .testTag("bots_miniapps_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("الروبوتات والتطبيقات المصغرة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("الروبوتات (${bots.size})") },
                    icon = { Icon(Icons.Filled.SmartToy, contentDescription = null) },
                    modifier = Modifier.testTag("tab_bots")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("تطبيقات مصغرة (5)") },
                    icon = { Icon(Icons.Filled.Apps, contentDescription = null) },
                    modifier = Modifier.testTag("tab_mini_apps")
                )
            }

            if (activeTab == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bots.forEach { bot ->
                        FilterChip(
                            selected = selectedBot.handle == bot.handle,
                            onClick = {
                                selectedBot = bot
                                transcript.add("🤖 تم التبديل إلى ${bot.emoji} ${bot.name} (@${bot.handle})")
                            },
                            label = { Text("${bot.emoji} ${bot.name}") },
                            modifier = Modifier.testTag("bot_chip_${bot.handle}")
                        )
                    }
                    AssistChip(
                        onClick = { showCreateBot = !showCreateBot },
                        label = { Text("إنشاء بوت") },
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("toggle_create_bot_chip")
                    )
                }

                if (showCreateBot) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("إنشاء بوت خدمي جديد 🤖", fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = newBotName,
                                onValueChange = { newBotName = it },
                                label = { Text("اسم البوت") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newBotHandle,
                                onValueChange = { newBotHandle = it.lowercase().replace(" ", "_") },
                                label = { Text("معرّف البوت (مثال: my_helper_bot)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (newBotName.isNotBlank()) {
                                        val handle = newBotHandle.ifBlank { "custom_${bots.size + 1}_bot" }
                                        val created = BotProfile(
                                            handle = handle,
                                            name = newBotName.trim(),
                                            description = "بوت مخصص لإدارة المهام والاختصارات",
                                            emoji = "⚙️",
                                            sampleCommands = listOf("/help", "/todo", "/summary")
                                        )
                                        bots.add(created)
                                        selectedBot = created
                                        showCreateBot = false
                                        newBotName = ""
                                        newBotHandle = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("تفعيل البوت") }
                        }
                    }
                }

                Text(selectedBot.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedBot.sampleCommands.forEachIndexed { idx, cmd ->
                        AssistChip(
                            onClick = {
                                transcript.add("أنت: $cmd")
                                transcript.add(MadarBotEngine.reply(selectedBot.handle, cmd))
                            },
                            label = { Text(cmd) },
                            modifier = Modifier.testTag("bot_sample_cmd_$idx")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 210.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        transcript.takeLast(12).forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (line.startsWith("أنت:")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commandInput,
                        onValueChange = { commandInput = it },
                        placeholder = { Text("اكتب أمراً للبوت (مثال: /calc 15*4)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bot_command_input")
                    )
                    IconButton(
                        onClick = {
                            if (commandInput.isNotBlank()) {
                                val cmd = commandInput.trim()
                                transcript.add("أنت: $cmd")
                                transcript.add(MadarBotEngine.reply(selectedBot.handle, cmd))
                                commandInput = ""
                            }
                        },
                        modifier = Modifier.testTag("bot_send_command_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال للبوت")
                    }
                }
            } else {
                MiniAppsInteractiveHub()
            }
        }
    }
}

@Composable
private fun MiniAppsInteractiveHub() {
    var selectedApp by remember { mutableIntStateOf(0) }
    val appTitles = listOf(
        "سباق الكلمات" to Icons.Filled.Spellcheck,
        "لغز اليوم" to Icons.Filled.Psychology,
        "تقسيم المصاريف" to Icons.Filled.Payments,
        "مفكرة وحاسبة" to Icons.Filled.Calculate,
        "عدّاد المناسبات" to Icons.Filled.EventAvailable
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        appTitles.forEachIndexed { idx, (label, icon) ->
            FilterChip(
                selected = selectedApp == idx,
                onClick = { selectedApp = idx },
                label = { Text(label) },
                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("mini_app_chip_$idx")
            )
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (selectedApp) {
                0 -> {
                    var wordGuess by remember { mutableStateOf("") }
                    var score by remember { mutableIntStateOf(0) }
                    var feedback by remember { mutableStateOf("كوّن كلمة من أحرف «م - د - ا - ر - ن»") }
                    Text("🔤 سباق الكلمات — النقاط: $score", fontWeight = FontWeight.Bold)
                    Text(feedback, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = wordGuess,
                            onValueChange = { wordGuess = it },
                            label = { Text("الكلمة المقترحة") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val w = wordGuess.trim()
                            if (w.length >= 2) {
                                score += w.length * 10
                                feedback = "ممتاز! تم احتساب «$w» (+${w.length * 10} نقطة)"
                                wordGuess = ""
                            }
                        }) { Text("تثبيت") }
                    }
                }
                1 -> {
                    var showHint by remember { mutableStateOf(false) }
                    var showAnswer by remember { mutableStateOf(false) }
                    Text("🧩 لغز اليوم الذكي", fontWeight = FontWeight.Bold)
                    Text("أنا شيء يمتلك مفاتيح كثيرة ولا يفتح أي باب، فما أنا؟")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showHint = true }) { Text("تلميح") }
                        Button(onClick = { showAnswer = true }) { Text("كشف الإجابة") }
                    }
                    if (showHint) Text("💡 التلميح: تجده في الموسيقى أو أمام الحاسوب.", color = MaterialTheme.colorScheme.primary)
                    if (showAnswer) Text("✨ الإجابة: البيانو / لوحة المفاتيح!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                2 -> {
                    var totalAmount by remember { mutableStateOf("120") }
                    var peopleCount by remember { mutableStateOf("4") }
                    val total = totalAmount.toDoubleOrNull() ?: 0.0
                    val count = (peopleCount.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val perPerson = String.format(Locale.US, "%.2f", total / count)
                    Text("💸 تقسيم مصاريف المجموعة", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = totalAmount,
                            onValueChange = { totalAmount = it },
                            label = { Text("المبلغ الكلي") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("split_total_input")
                        )
                        OutlinedTextField(
                            value = peopleCount,
                            onValueChange = { peopleCount = it },
                            label = { Text("عدد الأصدقاء") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("split_people_input")
                        )
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            text = "حصة كل فرد: $perPerson",
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).testTag("split_result_text")
                        )
                    }
                }
                3 -> {
                    var expr by remember { mutableStateOf("250*4") }
                    var note by remember { mutableStateOf("") }
                    var result by remember { mutableStateOf("") }
                    Text("🧮 مفكرة وحاسبة سريعة", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = expr,
                            onValueChange = { expr = it },
                            label = { Text("عملية حسابية") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { result = MadarBotEngine.reply("madar_helper_bot", "/calc $expr") }) {
                            Text("احسب")
                        }
                    }
                    if (result.isNotBlank()) Text(result, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider()
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ملاحظة الجلسة السريعة") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    var eventName by remember { mutableStateOf("حفل تخرج الأصدقاء 🎓") }
                    var daysLeft by remember { mutableIntStateOf(14) }
                    Text("🗓️ عدّاد المناسبات", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = eventName,
                        onValueChange = { eventName = it },
                        label = { Text("اسم المناسبة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("متبقي $daysLeft يوم على «$eventName»", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { if (daysLeft > 1) daysLeft -= 1 }) { Text("-1") }
                            Button(onClick = { daysLeft += 1 }) { Text("+1") }
                        }
                    }
                }
            }
        }
    }
}
