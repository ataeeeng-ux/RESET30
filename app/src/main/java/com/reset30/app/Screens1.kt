package com.reset30.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

// ======================= Dashboard =======================

@Composable
fun DashboardScreen(
    today: LocalDate,
    dayNo: Int,
    st: DayStats,
    goal: String,
    trades: List<TradeE>,
    moods: List<MoodE>,
    onGo: (Screen) -> Unit
) {
    val k = today.toString()
    val tt = trades.filter { it.dateKey == k }
    val mt = moods.filter { it.dateKey == k }
    var net = 0.0
    for (t in tt) net += t.resultUsd

    Page {
        Panel {
            Text(dateText(today), color = TextDim, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                if (dayNo <= 30) fa("روز " + dayNo + " از 30") else "دوره ۳۰ روزه به پایان رسید",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Green
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { minOf(dayNo, 30) / 30f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = Green,
                trackColor = Surface2
            )
            if (goal.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Dim("هدف: " + goal)
            }
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { st.score / 100f },
                        modifier = Modifier.size(100.dp),
                        color = Green,
                        strokeWidth = 9.dp,
                        trackColor = Surface2
                    )
                    Text(fa(st.score.toString() + "٪"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    H("امتیاز عملکرد امروز")
                    Dim(fa("وظایف: " + st.tasksDone + " از " + st.tasksTotal))
                    Dim(fa("عادت‌ها: " + st.habitsDone + " از " + st.habitsTotal))
                    Dim(if (st.moodLogged) "ثبت احساسات: انجام شد" else "ثبت احساسات: انجام نشده")
                }
            }
        }

        Panel {
            H("امروز در یک نگاه")
            Spacer(Modifier.height(6.dp))
            if (tt.isEmpty()) {
                Dim("معامله‌ای ثبت نشده")
            } else {
                Dim(fa("معاملات: " + tt.size + "  |  نتیجه: " + money(net)))
            }
            if (mt.isEmpty()) {
                Dim("وضعیت روحی امروز ثبت نشده")
            } else {
                Dim(fa("ثبت احساسات امروز: " + mt.size + " مورد"))
            }
        }

        H("دسترسی سریع")
        val items = listOf(
            Screen.Planner, Screen.Habits, Screen.Trading,
            Screen.Anger, Screen.Reports, Screen.Coach, Screen.Settings
        )
        items.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { s ->
                    Button(
                        onClick = { onGo(s) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Surface1, contentColor = Green)
                    ) {
                        Text(s.title)
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// ======================= Planner =======================

@Composable
fun TaskDialog(initial: TaskE?, dateKey: String, onSave: (TaskE) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var pr by remember { mutableIntStateOf(initial?.priority ?: 1) }
    Dlg(
        title = if (initial == null) "وظیفه جدید" else "ویرایش وظیفه",
        onConfirm = {
            if (title.isNotBlank()) {
                val base = initial ?: TaskE(title = "", dateKey = dateKey)
                onSave(base.copy(title = title.trim(), note = note.trim(), priority = pr))
            }
        },
        onDismiss = onDismiss
    ) {
        Field(title, { title = it }, "عنوان")
        Field(note, { note = it }, "توضیحات (اختیاری)", lines = 2)
        Text("اولویت")
        Pills(listOf("کم", "متوسط", "زیاد"), pr) { pr = it }
    }
}

@Composable
fun PlannerScreen(dao: AppDao, tasks: List<TaskE>, today: LocalDate) {
    val scope = rememberCoroutineScope()
    var sel by rememberSaveable { mutableStateOf(today.toString()) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TaskE?>(null) }
    var deleting by remember { mutableStateOf<TaskE?>(null) }

    val date = LocalDate.parse(sel)
    val list = tasks.filter { it.dateKey == sel }
    val done = list.count { it.done }
    val prNames = listOf("کم", "متوسط", "زیاد")
    val prColors = listOf(Green, Amber, Red)

    Page {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = { sel = date.minusDays(1).toString() }) { Text("روز قبل") }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(dateText(date), fontWeight = FontWeight.Bold)
                if (sel == today.toString()) Dim("امروز")
            }
            TextButton(onClick = { sel = date.plusDays(1).toString() }) { Text("روز بعد") }
        }

        Panel {
            Text(fa(done.toString() + " از " + list.size + " وظیفه انجام شد"))
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (list.isEmpty()) 0f else done.toFloat() / list.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = Green,
                trackColor = Surface2
            )
        }

        Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("افزودن وظیفه")
        }

        if (list.isEmpty()) {
            Dim("وظیفه‌ای برای این روز ثبت نشده است.")
        }

        list.forEach { t ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = t.done,
                        onCheckedChange = { c -> scope.launch { dao.updateTask(t.copy(done = c)) } },
                        colors = CheckboxDefaults.colors(checkedColor = Green, checkmarkColor = Color.Black)
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { editing = t }
                    ) {
                        Text(
                            t.title,
                            color = if (t.done) TextDim else TextMain,
                            textDecoration = if (t.done) TextDecoration.LineThrough else null
                        )
                        if (t.note.isNotBlank()) Dim(t.note)
                        Text(
                            "اولویت: " + prNames[t.priority.coerceIn(0, 2)],
                            color = prColors[t.priority.coerceIn(0, 2)],
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = { deleting = t }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = TextDim)
                    }
                }
            }
        }
    }

    if (adding) {
        TaskDialog(
            initial = null,
            dateKey = sel,
            onSave = { nt ->
                scope.launch { dao.insertTask(nt) }
                adding = false
            },
            onDismiss = { adding = false }
        )
    }
    val e = editing
    if (e != null) {
        TaskDialog(
            initial = e,
            dateKey = sel,
            onSave = { nt ->
                scope.launch { dao.updateTask(nt) }
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
    val d = deleting
    if (d != null) {
        ConfirmDialog(
            text = "این وظیفه حذف شود؟",
            onYes = {
                scope.launch { dao.deleteTask(d) }
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

// ======================= Habits =======================

@Composable
fun HabitDialog(initial: HabitE?, onSave: (HabitE) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    Dlg(
        title = if (initial == null) "عادت جدید" else "ویرایش عادت",
        onConfirm = {
            if (name.isNotBlank()) {
                val base = initial ?: HabitE(name = "")
                onSave(base.copy(name = name.trim(), note = note.trim()))
            }
        },
        onDismiss = onDismiss
    ) {
        Field(name, { name = it }, "نام عادت")
        Field(note, { note = it }, "توضیح (اختیاری)", lines = 2)
    }
}

@Composable
fun HabitsScreen(
    dao: AppDao,
    habits: List<HabitE>,
    logs: List<HabitLogE>,
    today: LocalDate,
    startKey: String,
    dayNo: Int
) {
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<HabitE?>(null) }
    var deleting by remember { mutableStateOf<HabitE?>(null) }
    val tk = today.toString()
    val days = minOf(dayNo, 30).coerceAtLeast(1)

    Page {
        Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("افزودن عادت")
        }

        if (habits.isEmpty()) {
            Panel {
                Text("هنوز عادتی تعریف نکرده‌ای.")
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = {
                    scope.launch {
                        listOf("ورزش", "مطالعه", "نوشیدن آب کافی", "خواب به‌موقع").forEach { n ->
                            dao.insertHabit(HabitE(name = n))
                        }
                    }
                }) {
                    Text("افزودن عادت‌های پیشنهادی")
                }
            }
        }

        habits.forEach { h ->
            val doneToday = logs.any { it.habitId == h.id && it.dateKey == tk && it.done }
            val sk = streak(h.id, logs, today)
            val cnt = logs.count { it.habitId == h.id && it.done && it.dateKey >= startKey && it.dateKey <= tk }
            val pct = (100.0 * cnt / days).roundToInt().coerceAtMost(100)
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = doneToday,
                        onCheckedChange = { c -> scope.launch { dao.setLog(HabitLogE(h.id, tk, c)) } },
                        colors = CheckboxDefaults.colors(checkedColor = Green, checkmarkColor = Color.Black)
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { editing = h }
                    ) {
                        Text(h.name, fontWeight = FontWeight.Bold)
                        if (h.note.isNotBlank()) Dim(h.note)
                    }
                    IconButton(onClick = { deleting = h }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = TextDim)
                    }
                }
                Dim(fa("زنجیره: " + sk + " روز   |   پایبندی: " + pct + "٪"))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (i in 13 downTo 0) {
                        val key = today.minusDays(i.toLong()).toString()
                        val ok = logs.any { it.habitId == h.id && it.dateKey == key && it.done }
                        Box(
                            Modifier
                                .weight(1f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (ok) Green else Surface2)
                        )
                    }
                }
                Dim("تقویم ۱۴ روز اخیر", Modifier.padding(top = 4.dp))
            }
        }
    }

    if (adding) {
        HabitDialog(
            initial = null,
            onSave = { nh ->
                scope.launch { dao.insertHabit(nh) }
                adding = false
            },
            onDismiss = { adding = false }
        )
    }
    val e = editing
    if (e != null) {
        HabitDialog(
            initial = e,
            onSave = { nh ->
                scope.launch { dao.updateHabit(nh) }
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
    val d = deleting
    if (d != null) {
        ConfirmDialog(
            text = "این عادت و سوابقش حذف شود؟",
            onYes = {
                scope.launch {
                    dao.deleteHabitLogs(d.id)
                    dao.deleteHabit(d)
                }
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}
