package com.example.youtianyi.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.youtianyi.MainViewModel
import com.example.youtianyi.data.Entry
import com.example.youtianyi.domain.Anniv
import com.example.youtianyi.domain.AnniversaryText
import com.example.youtianyi.domain.Dates
import com.example.youtianyi.domain.Holidays
import com.example.youtianyi.domain.WorkItem
import com.example.youtianyi.domain.Works
import kotlinx.coroutines.delay
import java.time.LocalDate

private val RestRed = Color(0xFFC0392B)
private val MoodColors = mapOf(
    "平静" to Color(0xFF7F9AA6), "开心" to Color(0xFFCF9A34), "低落" to Color(0xFF6B83A8),
    "疲惫" to Color(0xFF9A9388), "兴奋" to Color(0xFFC4664A), "焦虑" to Color(0xFF8B72A6)
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DiaryApp(vm: MainViewModel) {
    var tab by remember { mutableStateOf("today") }
    var showGuide by remember { mutableStateOf(false) }
    val entries by vm.entries.collectAsState()
    val selected by vm.selectedDate.collectAsState()
    val span by vm.span.collectAsState()
    val annivs by vm.annivs.collectAsState()
    val msg by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(msg) {
        if (msg != null) {
            snackbar.showSnackbar(msg!!)
            vm.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("又一天", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        Text(Dates.label(selected), fontSize = 12.sp,
                            color = if (Holidays.dayType(selected) == "rest") RestRed else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            val items = listOf("今天" to "今", "日历" to "历", "回顾" to "搜", "书影音" to "库", "设置" to "设")
            NavigationBar {
                items.forEach { (name, symbol) ->
                    NavigationBarItem(
                        selected = tab == name,
                        onClick = { tab = name },
                        icon = { Text(symbol) },
                        label = { Text(name) }
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                "今天" -> TodayScreen(vm, entries, selected, span, annivs)
                "日历" -> CalendarScreen(entries, selected) { vm.selectDate(it); tab = "今天" }
                "回顾" -> ReviewScreen(entries) { vm.selectDate(it); tab = "今天" }
                "书影音" -> LibraryScreen(entries)
                "设置" -> SettingsScreen(vm, span, annivs, onGuide = { showGuide = true })
            }
        }
    }

    if (showGuide) GuideDialog { showGuide = false }
}

@Composable
private fun SpanSelector(span: Int, onChange: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Button(onClick = { expanded = true }) { Text("$span 年") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(3, 5, 10, 20).forEach {
                DropdownMenuItem(text = { Text("$it 年") }, onClick = { onChange(it); expanded = false })
            }
        }
    }
}

@Composable
private fun MiniField(label: String, value: String, onChange: (String) -> Unit, placeholder: String, feeling: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        modifier = Modifier.fillMaxWidth(),
        minLines = if (feeling) 1 else 2,
        maxLines = if (feeling) 1 else 6
    )
}

@Composable
fun TodayScreen(
    vm: MainViewModel,
    entries: List<Entry>,
    selected: String,
    span: Int,
    annivs: Map<String, Anniv>
) {
    val years = Dates.yearsFor(selected, span)
    val byDate = entries.associateBy { it.date }
    var expanded by remember(selected) { mutableStateOf<Int?>(null) }
    var draft by remember(selected) { mutableStateOf<Entry?>(null) }
    var inherited by remember(selected) { mutableStateOf("") }
    var pendingAnniv by remember { mutableStateOf<Anniv?>(null) }

    LaunchedEffect(draft) {
        draft?.let {
            delay(450)
            vm.save(it)
        }
    }

    fun openYear(y: Int) {
        val date = Dates.rowDate(y, Dates.month(selected), Dates.day(selected))
        var e = byDate[date] ?: Entry(date)
        val prev = byDate[Dates.shift(date, -1)]
        var note = ""
        if (e.watching.isBlank() && !prev?.watching.isNullOrBlank()) {
            e = e.copy(watching = prev!!.watching)
            note = "在看已沿用上一日，可修改"
        }
        if (e.playing.isBlank() && !prev?.playing.isNullOrBlank()) {
            e = e.copy(playing = prev!!.playing)
            note = if (note.isBlank()) "在玩已沿用上一日，可修改" else "在看 / 在玩已沿用上一日，可修改"
        }
        draft = e
        inherited = note
        expanded = y
    }

    fun finish() {
        val d = draft ?: return
        val text = listOf(d.content, d.doing, d.watching, d.playing, d.chatting, d.lucky).joinToString("\n")
        val name = AnniversaryText.detect(text)
        val m = Dates.month(d.date)
        val day = Dates.day(d.date)
        val key = "%02d-%02d".format(m, day)
        if (name != null && !annivs.containsKey(key)) {
            pendingAnniv = Anniv(name, m, day, Dates.year(d.date))
        } else {
            vm.launch { vm.save(d) }
            expanded = null
            draft = null
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("同一天，${years.size} 个年份", fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            SpanSelector(span) { vm.setSpan(it) }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { vm.selectDate(Dates.shift(selected, -1)) }) { Text("‹") }
            Text(Dates.label(selected), modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                color = if (Holidays.dayType(selected) == "rest") RestRed else MaterialTheme.colorScheme.onSurface)
            TextButton(onClick = { vm.selectDate(Dates.shift(selected, 1)) }) { Text("›") }
            TextButton(onClick = { vm.selectDate(Dates.today()) }) { Text("今天") }
        }
        Spacer(Modifier.height(4.dp))
        if (years.isEmpty()) {
            Text("日记从 ${Dates.START_YEAR} 年开始", color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }
        years.forEach { y ->
            val valid = Dates.validDate(y, Dates.month(selected), Dates.day(selected))
            val date = Dates.rowDate(y, Dates.month(selected), Dates.day(selected))
            val e = byDate[date]
            val isCur = y == Dates.year(selected)
            val msgs = AnniversaryText.messagesFor(date, annivs)
            val rest = valid && Holidays.dayType(date) == "rest"
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { if (expanded != y) openYear(y) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isCur) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$y", fontWeight = FontWeight.Medium, fontSize = 16.sp,
                            color = if (rest) RestRed else MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isCur) "今年 · 点击写下" else relLabel(y - Dates.year(selected)),
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (msgs.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Text("◆ 纪念日", fontSize = 11.sp, color = RestRed)
                        }
                    }
                    if (!valid) Text("这一年没有这一天", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else if (e?.content?.isNotBlank() == true) Text(e.content)
                    else Text("还没有记录，点这里写下这一年…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (expanded == y && draft != null) {
                        Spacer(Modifier.height(10.dp))
                        Text("今天的日记", fontWeight = FontWeight.Medium)
                        OutlinedTextField(value = draft!!.content, onValueChange = { draft = draft!!.copy(content = it) },
                            placeholder = { Text("写点什么…") }, modifier = Modifier.fillMaxWidth(), minLines = 4, maxLines = 10)
                        Spacer(Modifier.height(6.dp))
                        Text("心情", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.horizontalScroll(rememberScrollState())) {
                            listOf("平静", "开心", "低落", "疲惫", "兴奋", "焦虑").forEach { m ->
                                FilterChip(
                                    selected = draft!!.mood == m,
                                    onClick = { draft = draft!!.copy(mood = if (draft!!.mood == m) "" else m) },
                                    label = { Text(m) },
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        MiniField("今日小确幸", draft!!.lucky, { draft = draft!!.copy(lucky = it) }, "今天的一件小事…")
                        MiniField("今天在做", draft!!.doing, { draft = draft!!.copy(doing = it) }, "在忙的事…")
                        OutlinedTextField(value = draft!!.doingFeeling, onValueChange = { draft = draft!!.copy(doingFeeling = it) },
                            placeholder = { Text("感受（选填）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        MiniField("今天在看", draft!!.watching, { draft = draft!!.copy(watching = it) }, "书、电影、剧名，用《》包起来")
                        OutlinedTextField(value = draft!!.watchingFeeling, onValueChange = { draft = draft!!.copy(watchingFeeling = it) },
                            placeholder = { Text("感受（选填）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        MiniField("今天在玩", draft!!.playing, { draft = draft!!.copy(playing = it) }, "游戏名，用《》包起来")
                        OutlinedTextField(value = draft!!.playingFeeling, onValueChange = { draft = draft!!.copy(playingFeeling = it) },
                            placeholder = { Text("感受（选填）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        MiniField("今天在聊", draft!!.chatting, { draft = draft!!.copy(chatting = it) }, "和谁聊了什么…")
                        OutlinedTextField(value = draft!!.chattingFeeling, onValueChange = { draft = draft!!.copy(chattingFeeling = it) },
                            placeholder = { Text("感受（选填）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        if (inherited.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(inherited, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) { Text("完成") }
                    }
                }
            }
        }
    }

    pendingAnniv?.let { a ->
        AlertDialog(
            onDismissRequest = { pendingAnniv = null },
            title = { Text("标记为纪念日？") },
            text = { Text("检测到「${a.name}纪念日」，以后每年这天和前三天会提示。") },
            confirmButton = {
                TextButton(onClick = {
                    vm.addAnniv(a.name, a.month, a.day, a.year)
                    pendingAnniv = null
                    expanded = null
                    draft = null
                }) { Text("是") }
            },
            dismissButton = { TextButton(onClick = { pendingAnniv = null }) { Text("否") } }
        )
    }
}

private fun relLabel(n: Int): String = when {
    n == 0 -> "今年"
    n > 0 -> "$n 年后"
    else -> "${-n} 年前"
}

@Composable
fun CalendarScreen(entries: List<Entry>, selected: String, onOpen: (String) -> Unit) {
    var calY by remember(selected) { mutableStateOf(Dates.year(selected)) }
    var calM by remember(selected) { mutableStateOf(Dates.month(selected)) }
    val byDate = entries.associateBy { it.date }
    val first = LocalDate.of(calY, calM, 1).dayOfWeek.value - 1
    val total = Dates.daysIn(calY, calM)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = {
                if (calM == 1) {
                    if (calY > Dates.START_YEAR) { calY -= 1; calM = 12 }
                } else calM -= 1
            }) { Text("‹") }
            Text("$calY 年 $calM 月", modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                fontSize = 16.sp, fontWeight = FontWeight.Medium)
            IconButton(onClick = {
                if (calM == 12) { calM = 1; calY += 1 } else calM += 1
            }) { Text("›") }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { i, w ->
                Text(w, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp,
                    color = if (i >= 5) RestRed else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(4.dp))
        Column {
            repeat((first + total + 6) / 7) { week ->
                Row(Modifier.fillMaxWidth()) {
                    for (i in 0..6) {
                        val index = week * 7 + i
                        val day = index - first + 1
                        if (day < 1 || day > total) {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val key = Dates.make(calY, calM, day)
                            val type = Holidays.dayType(key)
                            val e = byDate[key]
                            val isSel = key == selected
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).padding(2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { onOpen(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$day", fontSize = 12.sp,
                                        color = when {
                                            isSel -> Color.White
                                            type == "rest" -> RestRed
                                            else -> MaterialTheme.colorScheme.onSurface
                                        })
                                    if (type.isNotBlank()) {
                                        Text(if (type == "rest") "休" else "班", fontSize = 8.sp,
                                            color = if (isSel) Color.White else if (type == "rest") RestRed else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (e?.mood != null && MoodColors.containsKey(e.mood)) {
                                        Spacer(Modifier.height(1.dp))
                                        Box(Modifier.size(5.dp).clip(RoundedCornerShape(50)).background(MoodColors[e.mood]!!))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("红色 = 法定节假日 / 休息日；灰色「班」= 调休上班。圆点颜色代表心情。",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(if (Holidays.hasTable(calY)) "$calY 年节假日按公开放假安排显示。" else "$calY 年暂按周末标红，联网更新后自动生效。",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ReviewScreen(entries: List<Entry>, onOpen: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    val list = entries.filter { e ->
        if (!e.hasAny()) return@filter false
        if (q.isBlank()) return@filter true
        listOf(e.content, e.lucky, e.doing, e.watching, e.playing, e.chatting, e.mood)
            .any { it.contains(q, ignoreCase = true) }
    }.sortedByDescending { it.date }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(value = q, onValueChange = { q = it }, placeholder = { Text("搜索日记、小确幸、在看、在玩、在聊…") },
            modifier = Modifier.fillMaxWidth().padding(14.dp), singleLine = true)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
            items(list, key = { it.date }) { e ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onOpen(e.date) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(Dates.label(e.date), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (e.content.isNotBlank()) Text(e.content, modifier = Modifier.padding(top = 4.dp))
                        val extras = listOf(
                            "小确幸" to e.lucky, "在做" to e.doing, "在看" to e.watching,
                            "在玩" to e.playing, "在聊" to e.chatting
                        ).filter { it.second.isNotBlank() }
                        if (extras.isNotEmpty()) {
                            Text(extras.joinToString(" · ") { "${it.first}：${it.second.take(20)}" },
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(entries: List<Entry>) {
    val all = remember(entries) { Works.buildLibrary(entries) }
    var filter by remember { mutableStateOf("全部") }
    var mode by remember { mutableStateOf("作品") }
    val types = listOf("全部", "书", "电影", "剧集", "游戏", "其他")
    val groups = all.filter { filter == "全部" || it.type == filter }
        .groupBy { it.title }
        .map { (title, items) -> title to items }
        .sortedByDescending { it.second.maxOf { w -> w.date } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(14.dp)) {
            listOf("作品", "时间线").forEach {
                Button(onClick = { mode = it }, modifier = Modifier.padding(end = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mode == it) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (mode == it) Color.White else MaterialTheme.colorScheme.onSurface
                    )) { Text(it) }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            types.forEach {
                FilterChip(selected = filter == it, onClick = { filter = it }, label = { Text(it) },
                    modifier = Modifier.padding(end = 4.dp))
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
            if (mode == "作品") {
                items(groups, key = { it.first }) { (title, items) ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("$title · ${items.first().type} · ${items.first().source}", fontWeight = FontWeight.Medium)
                            Text("记录 ${items.size} 次：${items.map { it.date }.distinct().joinToString("、")}",
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            items.filter { it.feeling.isNotBlank() }.takeLast(2).forEach {
                                Text("${it.date}：${it.feeling}", fontSize = 11.sp)
                            }
                        }
                    }
                }
            } else {
                val lines = all.filter { filter == "全部" || it.type == filter }.sortedByDescending { it.date }
                items(lines, key = { "${it.date}-${it.title}" }) { w: WorkItem ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${w.date} · ${w.title} · ${w.type} · ${w.source}")
                            if (w.feeling.isNotBlank()) Text(w.feeling, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    span: Int,
    annivs: Map<String, Anniv>,
    onGuide: () -> Unit
) {
    val ctx = LocalContext.current
    var pendingRaw by remember { mutableStateOf<String?>(null) }
    var showClear by remember { mutableStateOf(false) }
    var holidayUrl by remember { mutableStateOf("") }

    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { writeText(ctx, it, vm.exportJsonText()) }
    }
    val mdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        uri?.let { writeText(ctx, it, vm.exportMarkdownText()) }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            pendingRaw = ctx.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("设置", fontSize = 18.sp, fontWeight = FontWeight.Medium)
        SettingRow("年份跨度", "打开某天时对照的年份数") { SpanSelector(span) { vm.setSpan(it) } }
        SettingRow("起始年份", "日记从 2026 年开始") { Text("2026") }
        SettingRow("纪念日", "从日记中识别，可删除") { Text("${annivs.size} 个") }
        annivs.values.forEach { a ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${a.month}月${a.day}日 · ${a.name}", modifier = Modifier.weight(1f), fontSize = 12.sp)
                TextButton(onClick = { vm.removeAnniv(a.key) }) { Text("删除") }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 10.dp))
        SettingRow("导出 JSON", "完整备份，换机靠它") { Button(onClick = { jsonLauncher.launch("又一天备份-${Dates.today()}.json") }) { Text("导出") } }
        SettingRow("导出 Markdown", "纯文字兜底") { Button(onClick = { mdLauncher.launch("又一天-${Dates.today()}.md") }) { Text("导出") } }
        SettingRow("导入 JSON", "合并或覆盖") { Button(onClick = { openLauncher.launch("*/*") }) { Text("选择文件") } }
        HorizontalDivider(Modifier.padding(vertical = 10.dp))
        SettingRow("节假日数据", vm.holidayStatus()) { Text("") }
        OutlinedTextField(value = holidayUrl, onValueChange = { holidayUrl = it },
            label = { Text("节假日数据地址（可选）") }, placeholder = { Text("https://.../holidays.json") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(onClick = {
            if (holidayUrl.isBlank()) vm.notify("请先填写数据地址")
            else vm.launch {
                try {
                    val n = vm.refreshHolidays(holidayUrl)
                    vm.notify(if (n > 0) "节假日数据已更新，共 $n 年" else "数据格式不正确")
                } catch (e: Exception) {
                    vm.notify("更新失败：${e.message ?: "网络错误"}")
                }
            }
        }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) { Text("检查节假日更新") }
        HorizontalDivider(Modifier.padding(vertical = 10.dp))
        SettingRow("填充示例数据", "快速体验各功能") { Button(onClick = { vm.launch { vm.seed() } }) { Text("填充") } }
        SettingRow("清空全部记录", "不可恢复，请先导出备份") {
            Button(onClick = { showClear = true }, colors = ButtonDefaults.buttonColors(containerColor = RestRed)) { Text("清空") }
        }
        SettingRow("使用说明", "备份换机与常见问题") { Button(onClick = onGuide) { Text("查看") } }
        Spacer(Modifier.height(20.dp))
        Text("日记只存在这台设备里，不上传、不同步。正式版仅在联网时获取公开的法定节假日数据，不含日记内容。",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    pendingRaw?.let { raw ->
        val preview = try {
            val r = com.example.youtianyi.data.Backup.parseJson(raw)
            "记录 ${r.entries.size} 条 · 纪念日 ${r.annivs.size} 个 · schemaVersion ${r.schemaVersion}" +
                (r.exportedAt?.let { "\n导出时间：$it" } ?: "") +
                (if (r.newer) "\n注意：备份版本高于当前 App" else "")
        } catch (e: Exception) { "文件格式不正确" }
        AlertDialog(
            onDismissRequest = { pendingRaw = null },
            title = { Text("导入备份") },
            text = { Text(preview) },
            confirmButton = {
                TextButton(onClick = {
                    vm.launch { vm.importText(raw, true) }
                    pendingRaw = null
                }) { Text("覆盖") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        vm.launch { vm.importText(raw, false) }
                        pendingRaw = null
                    }) { Text("合并") }
                    TextButton(onClick = { pendingRaw = null }) { Text("取消") }
                }
            }
        )
    }

    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            title = { Text("清空全部记录？") },
            text = { Text("这会删除所有日记、纪念日和示例数据，不可恢复。请先导出备份。") },
            confirmButton = {
                TextButton(onClick = { vm.launch { vm.clearAll() }; showClear = false }) { Text("确认清空") }
            },
            dismissButton = { TextButton(onClick = { showClear = false }) { Text("取消") } }
        )
    }
}

private fun writeText(context: Context, uri: android.net.Uri, text: String) {
    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
}

@Composable
fun GuideDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val text = remember {
        try {
            ctx.assets.open("使用说明.md").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            "使用说明加载失败：${e.message}"
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("使用说明") },
        text = {
            Text(text, fontSize = 12.sp, lineHeight = 18.sp,
                modifier = Modifier.height(420.dp).verticalScroll(rememberScrollState()))
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}
