@file:OptIn(ExperimentalMaterial3Api::class)

package com.nabi.todo

import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

private val Ink = Color(0xFF2B2A4C)
private val Orange = Color(0xFFF4A259)
private fun prioColor(p: Int) = when { p >= 2 -> Color(0xFFD9534F); p == 1 -> Color(0xFFE8920F); else -> Color(0xFF5B84D6) }
private fun prioName(p: Int) = when { p >= 2 -> "매우 중요"; p == 1 -> "중요"; else -> "보통" }

@Composable
fun NabiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Orange,
            onPrimary = Ink,
            primaryContainer = Color(0xFFFFE3C4),
            onPrimaryContainer = Ink,
            secondary = Color(0xFF7AA7F0),
            background = Color(0xFFECEFFA),
            onBackground = Ink,
            surface = Color.White,
            onSurface = Ink,
            surfaceVariant = Color(0xFFE3E6F7),
            onSurfaceVariant = Color(0xFF5B5A80),
        ),
        content = content,
    )
}

data class EditTarget(val task: Task?, val date: LocalDate)

private val DATE_FMT = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)

private fun pickDate(ctx: Context, cur: String?, onPick: (String) -> Unit) {
    val d = try {
        if (cur != null) LocalDate.parse(cur) else LocalDate.now()
    } catch (e: Exception) {
        LocalDate.now()
    }
    DatePickerDialog(ctx, { _, y, m, day -> onPick(LocalDate.of(y, m + 1, day).toString()) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
}

private fun fmtMinutes(m: Int) = String.format(Locale.US, "%02d:%02d", m / 60, m % 60)

@Composable
fun MainScreen(vm: MainViewModel) {
    val cals by vm.cals.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val date by vm.date.collectAsStateWithLifecycle()
    val msg by vm.msg.collectAsStateWithLifecycle()
    val tabReset by vm.tabReset.collectAsStateWithLifecycle()
    val peekCid by vm.peekCid.collectAsStateWithLifecycle()
    val peekTasks by vm.peekTasks.collectAsStateWithLifecycle()
    val peekGroups by vm.peekGroups.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) } // 0 달력, 1 일, 2 나중에, 3 친구
    var groupFilter by remember { mutableStateOf<String?>(null) } // null = 전체 그룹
    var showGroups by remember { mutableStateOf(false) }
    var nudgeCid by remember { mutableStateOf<String?>(null) }
    var peekDate by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(java.time.YearMonth.from(vm.date.value)) }
    var editing by remember { mutableStateOf<EditTarget?>(null) }
    var showJoin by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var nudgeTarget by remember { mutableStateOf<Task?>(null) }
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(tabReset) { if (tabReset > 0) tab = 1 } // 위젯·알림에서 날짜로 들어오면 그날 보기
    LaunchedEffect(date) { month = java.time.YearMonth.from(date) }
    LaunchedEffect(active) { groupFilter = null }
    LaunchedEffect(tab) { if (tab != 3) vm.peek(null) }
    BackHandler(enabled = tab == 3 && peekCid != null) { vm.peek(null) }
    val shown = remember(tasks, groupFilter) { if (groupFilter == null) tasks else tasks.filter { it.groupId == groupFilter } }
    LaunchedEffect(msg) {
        val m = msg
        if (m != null) {
            snack.showSnackbar(m)
            vm.toast(null)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    if (tab == 3) {
                        Text("친구", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    } else {
                        GroupMenu(
                            groups = groups, calName = cals.find { it.cid == active }?.name,
                            selected = groupFilter,
                            onSelect = { groupFilter = it },
                            onEdit = { showGroups = true },
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "설정") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snack) },
        floatingActionButton = {
            if (active != null && tab != 3) {
                FloatingActionButton(
                    onClick = { editing = EditTarget(null, date) },
                    containerColor = Orange, contentColor = Ink,
                ) { Icon(Icons.Default.Add, "새 할 일") }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (active == null) {
                EmptyState(onJoin = { showJoin = true }, onCreate = { showCreate = true })
            } else {
                TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("달력", fontWeight = FontWeight.Bold) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("일", fontWeight = FontWeight.Bold) })
                    Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("나중에", fontWeight = FontWeight.Bold) })
                    Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("친구", fontWeight = FontWeight.Bold) })
                }
                if (status.isNotEmpty()) {
                    Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
                if (tab != 3) MoodBanner(tasks)
                if (tab == 0) {
                    MonthView(
                        tasks = shown, month = month,
                        onMonth = { month = it },
                        onPickDay = { vm.setDate(it); tab = 1 },
                    )
                } else if (tab == 1) {
                    DayView(
                        tasks = shown, groups = groups, date = date,
                        onDate = { vm.setDate(it) },
                        onToggle = { t, d -> vm.toggle(t, d) },
                        onSub = { t, d, sid -> vm.toggleSub(t, d, sid) },
                        onEdit = { t, d -> editing = EditTarget(t, d) },
                        onNudge = { t -> nudgeCid = null; nudgeTarget = t },
                    )
                } else if (tab == 2) {
                    LaterView(
                        tasks = shown, groups = groups,
                        onToggle = { t -> vm.toggle(t, LocalDate.now()) },
                        onEdit = { t -> editing = EditTarget(t, LocalDate.now()) },
                    )
                } else {
                    val pc = peekCid
                    if (pc == null) {
                        FriendsTab(
                            cals = cals, activeCid = active,
                            onPeek = { peekDate = LocalDate.now(); vm.peek(it) },
                            onOpen = { vm.select(it); tab = 0 },
                            onJoin = { showJoin = true },
                            onCreate = { showCreate = true },
                        )
                    } else {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { vm.peek(null) }) { Icon(Icons.Default.ChevronLeft, "목록으로") }
                            Text(cals.find { it.cid == pc }?.name ?: "친구 달력", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                            if (pc != active) TextButton(onClick = { vm.select(pc); tab = 0 }) { Text("이 달력으로 열기", fontWeight = FontWeight.Bold) }
                        }
                        DayView(
                            tasks = peekTasks, groups = peekGroups, date = peekDate,
                            onDate = { peekDate = it },
                            onToggle = { _, _ -> }, onSub = { _, _, _ -> }, onEdit = { _, _ -> },
                            onNudge = { t -> nudgeCid = pc; nudgeTarget = t },
                            readOnly = true,
                        )
                    }
                }
            }
        }
    }

    val e = editing
    if (e != null) {
        EditDialog(
            target = e, groups = groups,
            onSave = { vm.saveTask(e.task, it); editing = null },
            onDelete = { e.task?.let { vm.delete(it) }; editing = null },
            onSkip = { e.task?.let { vm.skipDay(it, e.date) }; editing = null },
            onDismiss = { editing = null },
            laterMode = tab == 2,
            defaultGroup = groupFilter,
        )
    }
    val nt = nudgeTarget
    if (nt != null) {
        AlertDialog(
            onDismissRequest = { nudgeTarget = null },
            title = { Text("콕 찌를까요?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("'${nt.title}' 하라고 이 달력을 쓰는 상대 폰에 알림을 보내요.\n할 일 하나당 하루에 한 번만 보낼 수 있어요.") },
            confirmButton = { TextButton(onClick = { vm.nudge(nt, nudgeCid); nudgeTarget = null }) { Text("보내기", fontWeight = FontWeight.ExtraBold) } },
            dismissButton = { TextButton(onClick = { nudgeTarget = null }) { Text("취소") } },
        )
    }
    if (showJoin) JoinDialog(onDismiss = { showJoin = false }, onJoin = { raw, done -> vm.join(raw) { ok -> done(ok); if (ok) showJoin = false } })
    if (showGroups) GroupEditDialog(groups = groups, onSave = { vm.saveGroups(it); showGroups = false }, onDismiss = { showGroups = false })
    if (showCreate) CreateDialog(onDismiss = { showCreate = false }, onCreate = { name -> vm.create(name) { showCreate = false } })
    if (showSettings) {
        SettingsDialog(
            activeCal = cals.find { it.cid == active },
            demoOn = active == DEMO_CID,
            onDemo = { vm.openDemo(); tab = 0; showSettings = false },
            onExitDemo = { vm.closeDemo(); showSettings = false },
            onLeave = { cid -> vm.leave(cid); showSettings = false },
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun GroupMenu(
    groups: List<Group>, calName: String?, selected: String?,
    onSelect: (String?) -> Unit, onEdit: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val sel = groups.find { it.id == selected }
    Box {
        Column(Modifier.clickable { open = true }.padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (sel != null) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(sel.color)))
                    Spacer(Modifier.width(8.dp))
                }
                Text(sel?.name ?: "전체 그룹", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                Icon(Icons.Default.ArrowDropDown, null)
            }
            if (!calName.isNullOrEmpty()) Text(calName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("전체 그룹", fontWeight = if (selected == null) FontWeight.Bold else FontWeight.Normal) },
                onClick = { open = false; onSelect(null) },
            )
            groups.forEach { g ->
                DropdownMenuItem(
                    leadingIcon = { Box(Modifier.size(12.dp).clip(CircleShape).background(Color(g.color))) },
                    text = { Text(g.name, fontWeight = if (g.id == selected) FontWeight.Bold else FontWeight.Normal) },
                    onClick = { open = false; onSelect(g.id) },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text("그룹 추가·이름·색 바꾸기") }, onClick = { open = false; onEdit() })
        }
    }
}

/** 참여한 달력(친구 달력) 목록: 구경하고 콕 찌르기, 코드로 추가 */
@Composable
private fun FriendsTab(
    cals: List<CalRef>, activeCid: String?,
    onPeek: (String) -> Unit, onOpen: (String) -> Unit, onJoin: () -> Unit, onCreate: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 12.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("친구 달력의 공유 코드로 참여하면 여기에 모여요. 달력을 눌러 친구의 할 일을 구경하고 '👉 콕'을 보낼 수 있어요.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(cals, key = { it.cid }) { c ->
            Card(
                onClick = { onPeek(c.cid) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.name, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        if (c.cid == activeCid) Text("지금 보고 있는 내 달력", fontSize = 12.sp, color = Orange, fontWeight = FontWeight.Bold)
                        else Text("눌러서 구경하고 콕 보내기", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (c.cid != activeCid) {
                        TextButton(onClick = { onOpen(c.cid) }) { Text("내 달력으로", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        item {
            Button(onClick = onJoin, modifier = Modifier.fillMaxWidth()) { Text("친구 달력 추가 (코드·링크)", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text("새 달력 만들기") }
        }
    }
}

private val GROUP_COLORS = listOf(
    0xFFF4A259, 0xFF7AA7F0, 0xFFF2C94C, 0xFFA98BEA, 0xFFE5707E, 0xFF5FBF8F, 0xFF4FB3C8, 0xFF9AA0B5,
)

/** 그룹 추가·이름 바꾸기·색 바꾸기·삭제 */
@Composable
private fun GroupEditDialog(groups: List<Group>, onSave: (List<Group>) -> Unit, onDismiss: () -> Unit) {
    val list = remember { mutableStateListOf<Group>().also { it.addAll(groups) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("그룹 편집", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                list.forEachIndexed { i, g ->
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = g.name, onValueChange = { list[i] = g.copy(name = it) },
                                singleLine = true, modifier = Modifier.weight(1f), placeholder = { Text("그룹 이름") },
                            )
                            IconButton(enabled = list.size > 1, onClick = { list.removeAt(i) }) { Icon(Icons.Default.Close, "그룹 삭제") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            GROUP_COLORS.forEach { c ->
                                Box(
                                    Modifier.size(26.dp).clip(CircleShape).background(Color(c))
                                        .border(if (g.color == c) 3.dp else 0.dp, Ink, CircleShape)
                                        .clickable { list[i] = g.copy(color = c) },
                                )
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { list.add(Group(newId(), "", GROUP_COLORS[list.size % GROUP_COLORS.size])) }, modifier = Modifier.fillMaxWidth()) {
                    Text("+ 그룹 추가")
                }
                Text("그룹을 지우면 그 그룹의 할 일은 첫 번째 그룹 색으로 보여요. 이 달력을 쓰는 모두에게 바뀌어요.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(list.mapIndexed { i, g -> if (g.name.isBlank()) g.copy(name = "그룹 ${i + 1}") else g.copy(name = g.name.trim()) })
            }) { Text("저장", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun EmptyState(onJoin: () -> Unit, onCreate: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(R.drawable.nabi_cat),
            contentDescription = "나비",
            modifier = Modifier.width(220.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text("웹에서 쓰던 달력에 참여하거나\n새 달력을 만들어 보세요", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onJoin, modifier = Modifier.fillMaxWidth()) { Text("공유 코드·링크로 참여", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text("새 달력 만들기") }
    }
}

/** 월간 달력: 다 끝낸 날은 색이 칠해지고 고양이가 나타나며, 남은 일이 있으면 숫자가 보입니다 */
@Composable
private fun MonthView(tasks: List<Task>, month: java.time.YearMonth, onMonth: (java.time.YearMonth) -> Unit, onPickDay: (LocalDate) -> Unit) {
    val today = LocalDate.now()
    val first = month.atDay(1)
    val lead = first.dayOfWeek.value % 7 // 일요일 시작
    val start = first.minusDays(lead.toLong())
    val weeks = (lead + month.lengthOfMonth() + 6) / 7
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonth(month.minusMonths(1)) }) { Icon(Icons.Default.ChevronLeft, "이전 달") }
            Text("${month.year}년 ${month.monthValue}월", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Ink,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { onMonth(month.plusMonths(1)) }) { Icon(Icons.Default.ChevronRight, "다음 달") }
            if (month != java.time.YearMonth.from(today)) TextButton(onClick = { onMonth(java.time.YearMonth.from(today)) }) { Text("오늘", fontWeight = FontWeight.Bold) }
        }
        Row(Modifier.fillMaxWidth()) {
            "일월화수목금토".forEachIndexed { i, ch ->
                Text(ch.toString(), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    color = when (i) { 0 -> Color(0xFFD9534F); 6 -> Color(0xFF5B84D6); else -> MaterialTheme.colorScheme.onSurfaceVariant })
            }
        }
        Spacer(Modifier.height(4.dp))
        for (w in 0 until weeks) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val d = start.plusDays((w * 7 + c).toLong())
                    val inMonth = d.monthValue == month.monthValue
                    val onDay = tasks.filter { it.occursOn(d) }
                    val undone = onDay.count { !it.isDone(d) }
                    val allDone = onDay.isNotEmpty() && undone == 0
                    val shape = RoundedCornerShape(12.dp)
                    Box(
                        Modifier.weight(1f).aspectRatio(0.78f).padding(2.dp).clip(shape)
                            .background(if (allDone) Color(0xFFDDF3E8) else MaterialTheme.colorScheme.surface)
                            .then(if (d == today) Modifier.border(2.dp, Orange, shape) else Modifier)
                            .clickable { onPickDay(d) },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                d.dayOfMonth.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                modifier = Modifier.padding(top = 4.dp),
                                color = when {
                                    !inMonth -> Color(0xFFB5B7CC)
                                    c == 0 -> Color(0xFFD9534F)
                                    c == 6 -> Color(0xFF5B84D6)
                                    else -> Ink
                                },
                            )
                            Spacer(Modifier.height(3.dp))
                            if (allDone) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.nabi_cat),
                                    contentDescription = "다 했어요",
                                    modifier = Modifier.fillMaxWidth(0.82f),
                                )
                            } else if (undone > 0) {
                                Box(Modifier.size(22.dp).clip(CircleShape).background(Orange), contentAlignment = Alignment.Center) {
                                    Text(if (undone > 9) "9+" else undone.toString(), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Ink)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("날짜를 누르면 그날 할 일이 열려요.  🟠 숫자 = 남은 할 일  ·  고양이 = 모두 끝!", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayView(
    tasks: List<Task>, groups: List<Group>, date: LocalDate,
    onDate: (LocalDate) -> Unit,
    onToggle: (Task, LocalDate) -> Unit,
    onSub: (Task, LocalDate, String) -> Unit,
    onEdit: (Task, LocalDate) -> Unit,
    onNudge: (Task) -> Unit,
    readOnly: Boolean = false,
) {
    val ctx = LocalContext.current
    val today = LocalDate.now()
    val dayTasks = tasksOnDay(tasks, date)
    val overdue = if (date == today) tasks.filter { it.isOverdue(today) }.sortedBy { it.date } else emptyList()
    val done = dayTasks.count { it.isDone(date) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onDate(date.minusDays(1)) }) { Icon(Icons.Default.ChevronLeft, "전날") }
                TextButton(onClick = { pickDate(ctx, date.toString()) { onDate(LocalDate.parse(it)) } }, modifier = Modifier.weight(1f)) {
                    Text(date.format(DATE_FMT), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Ink)
                }
                IconButton(onClick = { onDate(date.plusDays(1)) }) { Icon(Icons.Default.ChevronRight, "다음날") }
                if (date != today) TextButton(onClick = { onDate(today) }) { Text("오늘", fontWeight = FontWeight.Bold) }
            }
        }
        item {
            Column {
                Text(if (dayTasks.isEmpty()) "비어 있어요" else "$done / ${dayTasks.size} 완료", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { if (dayTasks.isEmpty()) 0f else done.toFloat() / dayTasks.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                )
            }
        }
        if (overdue.isNotEmpty()) {
            item { Text("기한 지난 일", fontWeight = FontWeight.ExtraBold, color = Color(0xFFD9534F), modifier = Modifier.padding(top = 8.dp)) }
            items(overdue, key = { "o:" + it.id }) { t ->
                val d = LocalDate.parse(t.date!!)
                TaskRow(t, d, groups, showDate = true, onToggle = { onToggle(t, d) }, onSub = { sid -> onSub(t, d, sid) }, onClick = { onEdit(t, d) },
                    nudgeable = true, onNudge = { onNudge(t) }, readOnly = readOnly)
            }
            item { Text("오늘", fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp)) }
        }
        items(dayTasks, key = { "d:" + it.id }) { t ->
            TaskRow(t, date, groups, showDate = false, onToggle = { onToggle(t, date) }, onSub = { sid -> onSub(t, date, sid) }, onClick = { onEdit(t, date) },
                nudgeable = date == today, onNudge = { onNudge(t) }, readOnly = readOnly)
        }
    }
}

@Composable
private fun LaterView(tasks: List<Task>, groups: List<Group>, onToggle: (Task) -> Unit, onEdit: (Task) -> Unit) {
    val later = tasks.filter { it.date == null }.sortedBy { it.order }
    val d = LocalDate.now()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("나중에 할 일 ${later.count { !it.isDone(d) }}개 남음", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) }
        if (later.isEmpty()) item { Text("날짜를 정하지 않은 할 일이 여기 모여요.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(later, key = { it.id }) { t ->
            TaskRow(t, d, groups, showDate = false, onToggle = { onToggle(t) }, onSub = { }, onClick = { onEdit(t) })
        }
    }
}

@Composable
private fun TaskRow(
    t: Task, d: LocalDate, groups: List<Group>, showDate: Boolean,
    onToggle: () -> Unit, onSub: (String) -> Unit, onClick: () -> Unit,
    nudgeable: Boolean = false, onNudge: () -> Unit = {}, readOnly: Boolean = false,
) {
    val done = t.isDone(d)
    val nudgedToday = t.nudges.containsKey(LocalDate.now().toString())
    val g = groups.find { it.id == t.groupId } ?: groups.firstOrNull()
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
            Box(Modifier.width(8.dp).fillMaxHeight().background((if (g != null) Color(g.color) else Orange).copy(alpha = if (done) 0.35f else 1f)))
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.Top) {
            Checkbox(checked = done, onCheckedChange = { onToggle() }, enabled = !readOnly)
            Column(Modifier.weight(1f).padding(top = 10.dp, end = 4.dp)) {
                Text(
                    t.title,
                    fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else Ink,
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Text(prioName(t.priority), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (done) Color(0xFF9A9BB0) else prioColor(t.priority))
                    Spacer(Modifier.width(10.dp))
                    if (showDate && t.date != null) {
                        Text(LocalDate.parse(t.date).format(DATE_FMT), fontSize = 12.sp, color = Color(0xFFD9534F))
                        Spacer(Modifier.width(10.dp))
                    }
                    if (t.time.isNotEmpty()) {
                        Text(fmtTimeKo(t.time) + if (t.remind >= 0) " 🔔" else "", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                    }
                    if (!t.isRep() && t.endDate.isNotEmpty() && t.endDate > (t.date ?: "")) {
                        Text("~ " + LocalDate.parse(t.endDate).format(DATE_FMT), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                    }
                    if (t.isRep()) Text("↻ " + (REPEAT_LABELS.find { it.first == t.repeat }?.second ?: ""), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (nudgeable && !done) {
                TextButton(
                    onClick = onNudge,
                    enabled = !nudgedToday,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                ) { Text(if (nudgedToday) "보냄 ✓" else "👉 콕", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
            }
        }
    }
}

@Composable
private fun <T> Picker(label: String, value: T, options: List<Pair<T, String>>, onChange: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Text(options.find { it.first == value }?.second ?: "", modifier = Modifier.weight(1f), color = Ink)
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { (v, name) ->
                    DropdownMenuItem(text = { Text(name) }, onClick = { open = false; onChange(v) })
                }
            }
        }
    }
}

@Composable
private fun EditDialog(
    target: EditTarget, groups: List<Group>,
    onSave: (Draft) -> Unit, onDelete: () -> Unit, onSkip: () -> Unit, onDismiss: () -> Unit,
    laterMode: Boolean,
    defaultGroup: String? = null,
) {
    val ctx = LocalContext.current
    val orig = target.task
    var title by remember { mutableStateOf(orig?.title ?: "") }
    var note by remember { mutableStateOf(orig?.note ?: "") }
    var date by remember { mutableStateOf(if (orig != null) orig.date else if (laterMode) null else target.date.toString()) }
    var time by remember { mutableStateOf(orig?.time ?: "") }
    var groupId by remember { mutableStateOf(orig?.groupId ?: defaultGroup ?: groups.firstOrNull()?.id ?: "g1") }
    var priority by remember { mutableIntStateOf(orig?.priority ?: 0) }
    var repeat by remember { mutableStateOf(orig?.repeat ?: "none") }
    var remind by remember { mutableIntStateOf(orig?.remind ?: 10) }
    var endDate by remember { mutableStateOf(orig?.endDate ?: "") }
    var timeManual by remember { mutableStateOf(false) }
    var dateManual by remember { mutableStateOf(false) }
    var autoNote by remember { mutableStateOf<String?>(null) }
    var showTime by remember { mutableStateOf(false) }
    var showRemindCustom by remember { mutableStateOf(false) }
    var confirmDel by remember { mutableStateOf(false) }

    fun onTitle(v: String) {
        title = v
        autoNote = null
        if (orig != null && orig.time.isNotEmpty()) return
        val pw = parseKoTime(v) ?: return
        if (!timeManual && pw.hhmm != null) {
            time = pw.hhmm
            autoNote = "제목에서 시간을 읽었어요: " + fmtTimeKo(pw.hhmm)
        }
        if (!dateManual && !laterMode && orig == null && pw.dayOffset != null) {
            date = LocalDate.now().plusDays(pw.dayOffset.toLong()).toString()
            autoNote = (autoNote ?: "제목에서 날짜를 읽었어요") + ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (orig == null) "새 할 일" else "할 일 수정", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { onTitle(it) }, label = { Text("할 일") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        pickDate(ctx, date) { date = it; dateManual = true; if (endDate.isNotEmpty() && endDate <= it) endDate = "" }
                    }, modifier = Modifier.weight(1f)) {
                        Text((date?.let { "시작  " + LocalDate.parse(it).format(DATE_FMT) } ?: "날짜 없음 (나중에)"), color = Ink)
                    }
                    if (date != null) IconButton(onClick = { date = null; endDate = ""; dateManual = true }) { Icon(Icons.Default.Close, "날짜 지우기") }
                }
                if (date != null && repeat == "none") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = {
                            pickDate(ctx, endDate.ifEmpty { date }) { p -> endDate = if (p > date!!) p else "" }
                        }, modifier = Modifier.weight(1f)) {
                            Text(if (endDate.isEmpty()) "종료  하루만 (종료 날짜 없음)" else "종료  " + LocalDate.parse(endDate).format(DATE_FMT), color = Ink)
                        }
                        if (endDate.isNotEmpty()) IconButton(onClick = { endDate = "" }) { Icon(Icons.Default.Close, "종료 날짜 지우기") }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { showTime = true }, modifier = Modifier.weight(1f)) {
                        Text(if (time.isEmpty()) "시간 없음 (눌러서 오전/오후 고르기)" else fmtTimeKo(time), color = Ink)
                    }
                    if (time.isNotEmpty()) IconButton(onClick = { time = ""; timeManual = true }) { Icon(Icons.Default.Close, "시간 지우기") }
                }
                autoNote?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary) }
                Picker("그룹", groupId, groups.map { it.id to it.name }) { groupId = it }
                Picker("반복", repeat, REPEAT_LABELS) { repeat = it }
                val remindOpts = buildList {
                    add(-1 to "알림 없음"); add(10 to "10분 전"); add(0 to "정각"); add(30 to "30분 전"); add(60 to "1시간 전")
                    if (remind !in listOf(-1, 10, 0, 30, 60)) add(remind to remindLabel(remind) + " (직접)")
                    add(-2 to "직접 입력…")
                }
                Picker("알림", remind, remindOpts) { if (it == -2) showRemindCustom = true else remind = it }
                if (remind >= 0 && (time.isEmpty() || date == null)) {
                    Text("날짜와 시간을 정하면 ${remindLabel(remind)}에 알람이 울려요.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("중요도", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "보통", 1 to "중요", 2 to "매우 중요").forEach { (v, n) ->
                        FilterChip(selected = priority == v, onClick = { priority = v }, label = { Text(n, color = prioColor(v), fontWeight = FontWeight.Bold) })
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("메모") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                if (orig != null) {
                    if (orig.isRep()) {
                        OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                            Text("이 날(${target.date.format(DATE_FMT)})만 건너뛰기")
                        }
                    }
                    TextButton(onClick = { confirmDel = true }) { Text("이 할 일 삭제", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold) }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val fe = if (date != null && repeat == "none" && endDate > date!!) endDate else ""
                    onSave(Draft(title.trim(), note, date, time, groupId, priority, repeat, remind, orig?.subs ?: emptyList(), fe))
                },
            ) { Text("저장", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )

    if (showTime) TimeDialog(time, onPick = { time = it; timeManual = true; autoNote = null; showTime = false }, onDismiss = { showTime = false })
    if (showRemindCustom) RemindCustomDialog(if (remind > 0) remind else 10, onPick = { remind = it; showRemindCustom = false }, onDismiss = { showRemindCustom = false })
    if (confirmDel) {
        AlertDialog(
            onDismissRequest = { confirmDel = false },
            title = { Text("삭제할까요?") },
            text = { Text(if (orig?.isRep() == true) "반복 일정 전체가 지워지고, 웹에서도 사라져요." else "웹에서도 함께 사라져요.") },
            confirmButton = { TextButton(onClick = { confirmDel = false; onDelete() }) { Text("삭제", color = Color(0xFFD9534F)) } },
            dismissButton = { TextButton(onClick = { confirmDel = false }) { Text("취소") } },
        )
    }
}

@Composable
private fun JoinDialog(onDismiss: () -> Unit, onJoin: (String, (Boolean) -> Unit) -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("공유 달력 참여", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("웹에서 만든 공유 코드나 링크(…?cal=코드)를 붙여 넣으세요.", fontSize = 14.sp)
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth(), placeholder = { Text("코드 또는 링크") })
                TextButton(onClick = {
                    val cm = ctx.getSystemService(ClipboardManager::class.java)
                    val s = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
                    if (!s.isNullOrEmpty()) text = s
                }) { Text("클립보드에서 붙여넣기") }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && text.isNotBlank(), onClick = { busy = true; onJoin(text) { busy = false } }) { Text("참여하기", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun CreateDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("내 달력") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("새 달력 만들기", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("이름") })
                Text("만들면 공유 코드가 생기고, 설정에서 코드를 복사해 웹에서 참여할 수 있어요.", fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = { onCreate(name) }) { Text("만들기", fontWeight = FontWeight.ExtraBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun SettingsDialog(activeCal: CalRef?, demoOn: Boolean, onDemo: () -> Unit, onExitDemo: () -> Unit, onLeave: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var nagOn by remember { mutableStateOf(Store.nagEnabled(ctx)) }
    var nagMin by remember { mutableIntStateOf(Store.nagMinutes(ctx)) }
    var copied by remember { mutableStateOf(false) }
    var updMode by remember { mutableIntStateOf(Store.updateMode(ctx)) }
    var updStatus by remember { mutableStateOf<String?>(null) }
    var updBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var myName by remember { mutableStateOf(Store.myName(ctx)) }
    var lockInfo by remember { mutableStateOf(LockScreen.diagnose(ctx)) }
    var lockCard by remember { mutableStateOf(Store.lockCard(ctx)) }
    var showNagTime by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("설정", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("콕 알림에 표시할 내 이름", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = myName,
                    onValueChange = { myName = it; Store.setMyName(ctx, it.trim()) },
                    singleLine = true, placeholder = { Text("예: 찬민") }, modifier = Modifier.fillMaxWidth(),
                )
                Text("할 일 옆 '👉 콕'을 누르면 같은 달력을 쓰는 상대 폰에 알림이 가요. 할 일 하나당 하루에 한 번만 보낼 수 있어요.", fontSize = 12.sp)
                HorizontalDivider()
                Text("잠금 화면", fontWeight = FontWeight.Bold)
                Text("잠금 화면에는 '나비 오늘' 위젯으로 보여 줘요. 폰 잠금 화면을 길게 눌러 편집 → 위젯 추가에서 '나비 오늘'을 골라 주세요. 폰(제조사·버전)에 따라 잠금 화면에 서드파티 위젯을 허용하지 않을 수 있어요. 그럴 땐 아래 알림 카드를 켜 보세요.", fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = lockCard, onCheckedChange = {
                        lockCard = it; Store.setLockCard(ctx, it)
                        scope.launch(Dispatchers.IO) { LockScreen.update(ctx); lockInfo = LockScreen.diagnose(ctx) }
                    })
                    Spacer(Modifier.width(10.dp))
                    Text(if (lockCard) "알림 카드도 보기 (켜짐)" else "알림 카드도 보기 (꺼짐)")
                }
                Text(lockInfo, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                Text("홈 화면 달력 위젯", fontWeight = FontWeight.Bold)
                Text("홈 화면 빈 곳을 길게 누르기 → 위젯 → '나비 할 일 주간'(한 주의 날짜별 할 일 제목) 또는 '나비 할 일 달력'(월간)을 추가하세요. 줄을 누르면 그날 할 일이 열리고, ‹ › 로 주·달을 넘길 수 있어요.", fontSize = 12.sp)
                HorizontalDivider()
                Text("못 끝낸 일 알림", fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = nagOn, onCheckedChange = {
                        nagOn = it; Store.setNagEnabled(ctx, it); Scheduler.scheduleNag(ctx)
                    })
                    Spacer(Modifier.width(10.dp))
                    OutlinedButton(enabled = nagOn, onClick = { showNagTime = true }) { Text("매일 " + fmtTimeKo(fmtMinutes(nagMin))) }
                }
                Text("그날 끝내지 못한 일과 기한이 지난 일을 한 번 알려 줘요.", fontSize = 12.sp)
                HorizontalDivider()
                Text("알람", fontWeight = FontWeight.Bold)
                if (!Scheduler.canExact(ctx)) {
                    Text("정확한 시각에 울리려면 '알람 및 리마인더' 권한이 필요해요.", fontSize = 13.sp, color = Color(0xFFD9534F))
                    OutlinedButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            ctx.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }) { Text("권한 설정 열기") }
                }
                OutlinedButton(onClick = {
                    ctx.startActivity(Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }) { Text("알림 설정 열기") }
                OutlinedButton(onClick = { Scheduler.testIn(ctx, 5) }) { Text("5초 뒤 테스트 알람") }
                Text("알람이 안 울리면 배터리 설정에서 이 앱을 '제한 없음'으로 두세요.", fontSize = 12.sp)
                if (Updater.ENABLED) {
                HorizontalDivider()
                Text("🔄 자동 업데이트  (지금 v${Updater.currentName()})", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Updater.MODE_OFF to "끄기", Updater.MODE_WIFI to "Wi-Fi만", Updater.MODE_ANY to "Wi-Fi+데이터").forEach { (m, label) ->
                        FilterChip(
                            selected = updMode == m,
                            onClick = { updMode = m; Store.setUpdateMode(ctx, m); Updater.schedule(ctx) },
                            label = { Text(label, fontSize = 12.sp) },
                        )
                    }
                }
                if (!Updater.canInstall(ctx)) {
                    Text("스스로 업데이트하려면 '이 출처 허용'이 필요해요 (한 번만)", fontSize = 12.sp, color = Color(0xFFD9534F))
                    OutlinedButton(onClick = {
                        ctx.startActivity(
                            Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }) { Text("설치 허용하러 가기") }
                }
                OutlinedButton(
                    enabled = !updBusy,
                    onClick = {
                        updBusy = true; updStatus = "확인 중…"
                        scope.launch { updStatus = Updater.checkAndInstall(ctx); updBusy = false }
                    },
                ) { Text("지금 업데이트 확인") }
                updStatus?.let { Text(it, fontSize = 12.sp) }
                }
                HorizontalDivider()
                Text("예시 데이터로 보기", fontWeight = FontWeight.Bold)
                Text("스토어 스크린샷처럼 내 일정 대신 예시 일정을 보여 줘요. 저장·알람·동기화는 하지 않아요.", fontSize = 12.sp)
                if (demoOn) OutlinedButton(onClick = onExitDemo) { Text("예시 끝내고 내 달력으로") }
                else OutlinedButton(onClick = onDemo) { Text("예시 데이터로 보기") }
                if (activeCal != null && activeCal.cid != DEMO_CID) {
                    HorizontalDivider()
                    Text("현재 달력: ${activeCal.name}", fontWeight = FontWeight.Bold)
                    Text("공유 코드", fontSize = 12.sp)
                    Text(activeCal.cid, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = {
                        val cm = ctx.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("nabi-code", activeCal.cid))
                        copied = true
                    }) { Text(if (copied) "복사했어요" else "코드 복사") }
                    Text("웹에서는 계정 메뉴의 '공유 달력 참여'에 이 코드를 붙여 넣으면 돼요. 코드를 아는 사람은 누구나 보고 고칠 수 있어요.", fontSize = 12.sp)
                    TextButton(onClick = { onLeave(activeCal.cid) }) {
                        Text("이 기기에서 목록에서 빼기", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("닫기", fontWeight = FontWeight.ExtraBold) } },
    )
    if (showNagTime) TimeDialog(fmtMinutes(nagMin), onPick = {
        val t = LocalTime.parse(it)
        nagMin = t.hour * 60 + t.minute; Store.setNagMinutes(ctx, nagMin); Scheduler.scheduleNag(ctx); showNagTime = false
    }, onDismiss = { showNagTime = false })
}


@Composable
private fun TimeDialog(cur: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val t0 = try { LocalTime.parse(cur) } catch (e: Exception) { LocalTime.of(9, 0) }
    var pm by remember { mutableStateOf(t0.hour >= 12) }
    var hText by remember { mutableStateOf((if (t0.hour % 12 == 0) 12 else t0.hour % 12).toString()) }
    var mText by remember { mutableStateOf(String.format(Locale.US, "%02d", t0.minute)) }
    val h = hText.toIntOrNull()
    val m = mText.toIntOrNull()
    val ok = h != null && h in 1..12 && m != null && m in 0..59
    val h24 = if (ok) (h!! % 12) + (if (pm) 12 else 0) else 0
    val numKb = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("시간", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !pm, onClick = { pm = false }, label = { Text("오전", fontWeight = FontWeight.Bold) })
                    FilterChip(selected = pm, onClick = { pm = true }, label = { Text("오후", fontWeight = FontWeight.Bold) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = hText, onValueChange = { hText = it.filter { c -> c.isDigit() }.take(2) },
                        singleLine = true, keyboardOptions = numKb, modifier = Modifier.width(76.dp),
                    )
                    Text("시", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = mText, onValueChange = { mText = it.filter { c -> c.isDigit() }.take(2) },
                        singleLine = true, keyboardOptions = numKb, modifier = Modifier.width(76.dp),
                    )
                    Text("분", fontWeight = FontWeight.Bold)
                }
                Text(
                    if (ok) fmtHm(h24, m!!) else "시는 1~12, 분은 0~59로 적어 주세요",
                    fontSize = 13.sp, color = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFD9534F),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = ok, onClick = { onPick(String.format(Locale.US, "%02d:%02d", h24, m ?: 0)) }) {
                Text("확인", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun RemindCustomDialog(initial: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    var hours by remember { mutableStateOf(initial >= 60 && initial % 60 == 0) }
    var text by remember { mutableStateOf(if (initial <= 0) "" else if (hours) (initial / 60).toString() else initial.toString()) }
    val n = text.toIntOrNull()
    val minutes = if (n == null) -1 else if (hours) n * 60 else n
    val ok = n != null && n in 1..(if (hours) 72 else 4320)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("알림 시간 직접 정하기", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = text, onValueChange = { text = it.filter { c -> c.isDigit() }.take(4) },
                        singleLine = true, modifier = Modifier.width(96.dp),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    )
                    FilterChip(selected = !hours, onClick = { hours = false }, label = { Text("분") })
                    FilterChip(selected = hours, onClick = { hours = true }, label = { Text("시간") })
                    Text("전", fontWeight = FontWeight.Bold)
                }
                Text(if (ok) "일정 ${remindLabel(minutes)}에 알려요" else "분은 1~4320, 시간은 1~72로 적어 주세요", fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(enabled = ok, onClick = { onPick(minutes) }) { Text("확인", fontWeight = FontWeight.ExtraBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun MoodBanner(tasks: List<Task>) {
    val mood = remember(tasks, java.time.LocalDate.now()) { Mood.level(tasks) }
    val bg = when (mood) { 0 -> Color(0xFFEFF8F1); 1 -> Color(0xFFF5F4FB); 2 -> Color(0xFFFFF4E6); 3 -> Color(0xFFFFE6E1); else -> Color(0xFFFFD6D0) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .background(bg, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CatFaceImage(mood, 44.dp)
        Spacer(Modifier.width(12.dp))
        Text(Mood.text(mood), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Ink)
    }
}
