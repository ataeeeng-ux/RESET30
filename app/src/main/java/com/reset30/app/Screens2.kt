package com.reset30.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

// ======================= Gold Trading =======================

@Composable
fun TradingScreen(dao: AppDao, trades: List<TradeE>, today: LocalDate) {
    val scope = rememberCoroutineScope()
    var form by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<TradeE?>(null) }
    var type by remember { mutableIntStateOf(0) }
    var outcome by remember { mutableIntStateOf(0) }
    var amount by remember { mutableStateOf("") }
    var entry by remember { mutableStateOf("") }
    var exitP by remember { mutableStateOf("") }
    var sl by remember { mutableStateOf("10") }
    var tp by remember { mutableStateOf("30") }
    var lot by remember { mutableStateOf("0.01") }
    var reason by remember { mutableStateOf("") }
    var emotion by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }

    val lotV = parseNum(lot)
    val slV = parseNum(sl)
    val tpV = parseNum(tp)
    val problems = ArrayList<String>()
    if (lotV == null || lotV > 0.01 + 1e-9) problems.add("حجم معامله بیشتر از ۰٫۰۱ لات است")
    if (slV == null || slV <= 0.0) {
        problems.add("حد ضرر تعیین نشده است")
    } else if (slV > 10.0) {
        problems.add("حد ضرر بیشتر از ۱۰ دلار است")
    }
    if (tpV == null || tpV <= 0.0) problems.add("حد سود تعیین نشده است")

    val wins = trades.count { it.resultUsd > 0 }
    val losses = trades.count { it.resultUsd < 0 }
    var net = 0.0
    for (t in trades) net += t.resultUsd
    val okPct = if (trades.isEmpty()) 0 else (100.0 * trades.count { it.rulesOk } / trades.size).roundToInt()

    Page {
        Panel {
            H("قوانین معاملاتی من")
            Spacer(Modifier.height(4.dp))
            Dim("بازار: طلا (MT5)  |  حجم: ۰٫۰۱ لات")
            Dim("حد ضرر: ۱۰ دلار  |  حد سود: ۳۰ دلار")
            Dim("هدف: معامله روزانه و رعایت نظم. در حال عصبانیت معامله نکن.")
        }

        Panel {
            H("خلاصه عملکرد")
            Spacer(Modifier.height(4.dp))
            Dim(fa("تعداد معاملات: " + trades.size + "   |   برد: " + wins + "   |   باخت: " + losses))
            Text(
                "نتیجه کل: " + money(net),
                color = if (net > 0) Green else if (net < 0) Red else TextMain,
                fontWeight = FontWeight.Bold
            )
            Dim(fa("رعایت قوانین: " + okPct + "٪"))
        }

        if (!form) {
            Button(onClick = { form = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("ثبت معامله جدید")
            }
        } else {
            Panel {
                H("ثبت معامله")
                Spacer(Modifier.height(8.dp))
                Text("نوع معامله")
                Spacer(Modifier.height(4.dp))
                Pills(listOf("Buy", "Sell"), type) { type = it }
                Spacer(Modifier.height(8.dp))
                Text("نتیجه")
                Spacer(Modifier.height(4.dp))
                Pills(listOf("سود", "ضرر"), outcome) { outcome = it }
                Spacer(Modifier.height(8.dp))
                Field(amount, { amount = it }, "مبلغ نتیجه (دلار)", number = true)
                Spacer(Modifier.height(8.dp))
                Field(entry, { entry = it }, "قیمت ورود (اختیاری)", number = true)
                Spacer(Modifier.height(8.dp))
                Field(exitP, { exitP = it }, "قیمت خروج (اختیاری)", number = true)
                Spacer(Modifier.height(8.dp))
                Field(sl, { sl = it }, "حد ضرر (دلار)", number = true)
                Spacer(Modifier.height(8.dp))
                Field(tp, { tp = it }, "حد سود (دلار)", number = true)
                Spacer(Modifier.height(8.dp))
                Field(lot, { lot = it }, "حجم (لات)", number = true)
                Spacer(Modifier.height(8.dp))
                Field(reason, { reason = it }, "دلیل ورود و خروج", lines = 2)
                Spacer(Modifier.height(8.dp))
                Field(emotion, { emotion = it }, "احساس هنگام معامله")
                Spacer(Modifier.height(8.dp))
                if (problems.isNotEmpty()) {
                    Text("هشدار: این معامله با قوانین نمی‌خواند", color = Red, fontWeight = FontWeight.Bold)
                    problems.forEach { p -> Text("• " + p, color = Red, fontSize = 13.sp) }
                } else {
                    Text("مطابق قوانین معاملاتی", color = Green)
                }
                if (err.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(err, color = Red)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val a = parseNum(amount)
                            if (a == null || a < 0.0) {
                                err = "مبلغ نتیجه را به‌صورت عدد مثبت وارد کنید (سود یا ضرر را بالا انتخاب کنید)"
                            } else {
                                val signed = if (outcome == 0) a else -a
                                val trade = TradeE(
                                    dateKey = today.toString(),
                                    time = nowTime(),
                                    type = if (type == 0) "Buy" else "Sell",
                                    entryPrice = parseNum(entry),
                                    exitPrice = parseNum(exitP),
                                    slUsd = slV ?: 0.0,
                                    tpUsd = tpV ?: 0.0,
                                    lot = lotV ?: 0.0,
                                    resultUsd = signed,
                                    reason = reason.trim(),
                                    emotion = emotion.trim(),
                                    rulesOk = problems.isEmpty()
                                )
                                scope.launch { dao.insertTrade(trade) }
                                amount = ""
                                entry = ""
                                exitP = ""
                                sl = "10"
                                tp = "30"
                                lot = "0.01"
                                reason = ""
                                emotion = ""
                                err = ""
                                form = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("ذخیره") }
                    OutlinedButton(
                        onClick = {
                            form = false
                            err = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("انصراف") }
                }
            }
        }

        if (trades.isEmpty()) Dim("هنوز معامله‌ای ثبت نشده است.")

        trades.forEach { t ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            t.type + "  |  " + shortDate(t.dateKey) + "  " + fa(t.time),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            money(t.resultUsd),
                            color = if (t.resultUsd > 0) Green else if (t.resultUsd < 0) Red else TextMain
                        )
                    }
                    IconButton(onClick = { deleting = t }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = TextDim)
                    }
                }
                Dim(fa("حجم: " + t.lot + " لات   |   حد ضرر: " + t.slUsd + "   |   حد سود: " + t.tpUsd))
                if (t.reason.isNotBlank()) Dim("دلیل: " + t.reason)
                if (t.emotion.isNotBlank()) Dim("احساس: " + t.emotion)
                Text(
                    if (t.rulesOk) "قوانین رعایت شد" else "قوانین رعایت نشد",
                    color = if (t.rulesOk) Green else Red,
                    fontSize = 12.sp
                )
            }
        }
    }

    val d = deleting
    if (d != null) {
        ConfirmDialog(
            text = "این معامله حذف شود؟",
            onYes = {
                scope.launch { dao.deleteTrade(d) }
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

// ======================= Anger / Emotions =======================

@Composable
fun BreathingDialog(onDismiss: () -> Unit) {
    var phase by remember { mutableStateOf("آماده شو...") }
    var sec by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            phase = "دم عمیق از بینی"
            for (i in 4 downTo 1) {
                sec = i
                delay(1000)
            }
            phase = "نفس را نگه دار"
            for (i in 4 downTo 1) {
                sec = i
                delay(1000)
            }
            phase = "بازدم آرام از دهان"
            for (i in 6 downTo 1) {
                sec = i
                delay(1000)
            }
        }
    }
    Dlg(
        title = "کمک فوری: آرام شو",
        confirm = "آرام‌تر شدم",
        showCancel = false,
        onConfirm = onDismiss,
        onDismiss = onDismiss
    ) {
        Text("الان تصمیم نگیر و جواب نده. فقط همراه تنفس باش.")
        Text(phase, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Green)
        Text(fa(sec.toString()), fontSize = 40.sp, fontWeight = FontWeight.Bold)
        Dim("۱. چند ثانیه مکث کن.")
        Dim("۲. اگر می‌شود، از آن محیط فاصله بگیر و آب بخور.")
        Dim("۳. به خودت بگو: این حس می‌گذرد، من تصمیم می‌گیرم چه واکنشی نشان بدهم.")
        Dim("۴. در حال عصبانیت معامله نکن.")
    }
}

@Composable
fun AngerScreen(dao: AppDao, moods: List<MoodE>, today: LocalDate) {
    val scope = rememberCoroutineScope()
    var form by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<MoodE?>(null) }
    var level by remember { mutableIntStateOf(1) }
    var success by remember { mutableIntStateOf(2) }
    var cause by remember { mutableStateOf("") }
    var reaction by remember { mutableStateOf("") }
    var better by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val tk = today.toString()
    val todayCount = moods.count { it.dateKey == tk }
    val numbers = listOf("1", "2", "3", "4", "5").map { fa(it) }

    Page {
        Button(
            onClick = { help = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Red, contentColor = Color.White)
        ) {
            Text("کمک فوری: الان عصبانی‌ام")
        }

        Panel {
            Dim(fa("ثبت‌های امروز: " + todayCount))
            Dim("ثبت احساسات اختیاری است و می‌توانی در یک روز چند مورد ثبت کنی.")
        }

        if (!form) {
            Button(onClick = { form = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("ثبت وضعیت روحی")
            }
        } else {
            Panel {
                H("ثبت وضعیت روحی")
                Spacer(Modifier.height(8.dp))
                Text("شدت خشم یا ناراحتی (۱ کم تا ۵ شدید)")
                Spacer(Modifier.height(4.dp))
                Pills(numbers, level) { level = it }
                Spacer(Modifier.height(8.dp))
                Field(cause, { cause = it }, "چه چیزی تحریکم کرد؟", lines = 2)
                Spacer(Modifier.height(8.dp))
                Field(reaction, { reaction = it }, "چه واکنشی نشان دادم؟", lines = 2)
                Spacer(Modifier.height(8.dp))
                Field(better, { better = it }, "واکنش بهتر چه بود؟", lines = 2)
                Spacer(Modifier.height(8.dp))
                Text("موفقیت در کنترل خشم (۱ کم تا ۵ زیاد)")
                Spacer(Modifier.height(4.dp))
                Pills(numbers, success) { success = it }
                Spacer(Modifier.height(8.dp))
                Field(note, { note = it }, "یادداشت آزاد", lines = 2)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val m = MoodE(
                                dateKey = tk,
                                time = nowTime(),
                                level = level + 1,
                                cause = cause.trim(),
                                reaction = reaction.trim(),
                                better = better.trim(),
                                success = success + 1,
                                note = note.trim()
                            )
                            scope.launch { dao.insertMood(m) }
                            level = 1
                            success = 2
                            cause = ""
                            reaction = ""
                            better = ""
                            note = ""
                            form = false
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("ذخیره") }
                    OutlinedButton(
                        onClick = { form = false },
                        modifier = Modifier.weight(1f)
                    ) { Text("انصراف") }
                }
            }
        }

        if (moods.isEmpty()) Dim("هنوز موردی ثبت نشده است.")

        moods.take(30).forEach { m ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(shortDate(m.dateKey) + "  " + fa(m.time), fontWeight = FontWeight.Bold)
                        Dim(fa("شدت: " + m.level + " از 5   |   کنترل: " + m.success + " از 5"))
                    }
                    IconButton(onClick = { deleting = m }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = TextDim)
                    }
                }
                if (m.cause.isNotBlank()) Dim("محرک: " + m.cause)
                if (m.reaction.isNotBlank()) Dim("واکنش: " + m.reaction)
                if (m.better.isNotBlank()) Dim("واکنش بهتر: " + m.better)
                if (m.note.isNotBlank()) Dim("یادداشت: " + m.note)
            }
        }
    }

    if (help) BreathingDialog(onDismiss = { help = false })
    val d = deleting
    if (d != null) {
        ConfirmDialog(
            text = "این مورد حذف شود؟",
            onYes = {
                scope.launch { dao.deleteMood(d) }
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

// ======================= Reports =======================

@Composable
fun ReportsScreen(
    start: LocalDate,
    today: LocalDate,
    tasks: List<TaskE>,
    habits: List<HabitE>,
    logs: List<HabitLogE>,
    moods: List<MoodE>,
    trades: List<TradeE>
) {
    val sk = start.toString()
    val tk = today.toString()
    val scores = ArrayList<Int?>()
    for (i in 0 until 30) {
        val d = start.plusDays(i.toLong())
        if (d.isAfter(today)) {
            scores.add(null)
        } else {
            scores.add(dayStats(d, tasks, habits, logs, moods).score)
        }
    }
    val played = scores.filterNotNull()
    val avg = if (played.isEmpty()) 0 else played.average().roundToInt()
    val good = played.count { it >= 70 }

    val rangeTasks = tasks.filter { it.dateKey >= sk && it.dateKey <= tk }
    val taskPct = if (rangeTasks.isEmpty()) 0 else (100.0 * rangeTasks.count { it.done } / rangeTasks.size).roundToInt()

    val habitIds = habits.map { it.id }.toSet()
    val habitDone = logs.count { it.done && it.dateKey >= sk && it.dateKey <= tk && habitIds.contains(it.habitId) }
    val habitPct = if (habits.isEmpty() || played.isEmpty()) 0
    else (100.0 * habitDone / (habits.size * played.size)).roundToInt().coerceAtMost(100)

    val rangeMoods = moods.filter { it.dateKey >= sk && it.dateKey <= tk }
    val avgLevel = if (rangeMoods.isEmpty()) "-" else "%.1f".format(Locale.US, rangeMoods.map { it.level }.average())
    val avgSuccess = if (rangeMoods.isEmpty()) "-" else "%.1f".format(Locale.US, rangeMoods.map { it.success }.average())

    val rangeTrades = trades.filter { it.dateKey >= sk && it.dateKey <= tk }
    val wins = rangeTrades.count { it.resultUsd > 0 }
    val losses = rangeTrades.count { it.resultUsd < 0 }
    var net = 0.0
    for (t in rangeTrades) net += t.resultUsd
    val rulesPct = if (rangeTrades.isEmpty()) 0
    else (100.0 * rangeTrades.count { it.rulesOk } / rangeTrades.size).roundToInt()

    val scoreBars = scores.map { if (it == null) 0f else it / 100f }
    val angerBars = ArrayList<Float>()
    for (i in 0 until 30) {
        val key = start.plusDays(i.toLong()).toString()
        val ms = moods.filter { it.dateKey == key }
        angerBars.add(if (ms.isEmpty()) 0f else (ms.map { it.level }.average() / 5.0).toFloat())
    }

    Page {
        Panel {
            H("خلاصه دوره ۳۰ روزه")
            Spacer(Modifier.height(4.dp))
            Dim(fa("روزهای گذشته: " + played.size + " از 30"))
            Dim(fa("میانگین امتیاز روزانه: " + avg + "٪"))
            Dim(fa("روزهای موفق (امتیاز ۷۰ به بالا): " + good))
        }

        Panel {
            H("وظایف و عادت‌ها")
            Spacer(Modifier.height(4.dp))
            Dim(fa("درصد انجام وظایف: " + taskPct + "٪"))
            Dim(fa("درصد پایبندی به عادت‌ها: " + habitPct + "٪"))
        }

        Panel {
            H("روند امتیاز روزانه")
            Spacer(Modifier.height(8.dp))
            BarChart(scoreBars, Green)
            Dim("روز اول تا روز سی‌ام (از راست به چپ)")
        }

        Panel {
            H("گزارش هفتگی")
            Spacer(Modifier.height(4.dp))
            for (w in 0 until 5) {
                val seg = scores.subList(w * 7, minOf(w * 7 + 7, 30)).filterNotNull()
                if (seg.isNotEmpty()) {
                    Dim(fa("هفته " + (w + 1) + ": میانگین " + seg.average().roundToInt() + "٪"))
                }
            }
            if (played.isEmpty()) Dim("هنوز داده‌ای نیست.")
        }

        Panel {
            H("کنترل خشم و احساسات")
            Spacer(Modifier.height(4.dp))
            Dim(fa("تعداد ثبت‌ها: " + rangeMoods.size))
            Dim(fa("میانگین شدت خشم: " + avgLevel + " از 5"))
            Dim(fa("میانگین موفقیت در کنترل: " + avgSuccess + " از 5"))
            Spacer(Modifier.height(8.dp))
            BarChart(angerBars, Red)
            Dim("روند شدت خشم روزانه")
        }

        Panel {
            H("معاملات طلا")
            Spacer(Modifier.height(4.dp))
            Dim(fa("تعداد: " + rangeTrades.size + "   |   برد: " + wins + "   |   باخت: " + losses))
            Text(
                "نتیجه کل: " + money(net),
                color = if (net > 0) Green else if (net < 0) Red else TextMain
            )
            Dim(fa("رعایت قوانین: " + rulesPct + "٪"))
        }
    }
}

// ======================= Coach =======================

@Composable
fun CoachScreen(
    today: LocalDate,
    dayNo: Int,
    goal: String,
    startKey: String,
    tasks: List<TaskE>,
    habits: List<HabitE>,
    logs: List<HabitLogE>,
    moods: List<MoodE>
) {
    val st = dayStats(today, tasks, habits, logs, moods)

    var sum = 0
    var n = 0
    for (i in 0 until 7) {
        val d = today.minusDays(i.toLong())
        if (d.toString() < startKey) continue
        sum += dayStats(d, tasks, habits, logs, moods).score
        n++
    }
    val weekAvg = if (n == 0) 0 else sum / n

    val high = listOf(
        "عالی عمل کردی! همین نظم کوچک روزانه است که تو را می‌سازد.",
        "امروز روز خوبی بود. به خودت افتخار کن و فردا هم همین مسیر را ادامه بده.",
        "این‌طور ادامه بده. استمرار مهم‌تر از کمال است."
    )
    val mid = listOf(
        "امروز نسبتاً خوب بود. یک قدم کوچک دیگر کافی است تا امتیاز بالاتری بگیری.",
        "پیشرفتت را ببین. حتی روزهای متوسط هم بخشی از مسیرند.",
        "نصف راه را رفته‌ای. فردا کامل‌تر شروع کن."
    )
    val low = listOf(
        "امروز سخت بود؟ اشکالی ندارد. همین حالا فقط یک کار کوچک را انجام بده.",
        "یک روز کم‌امتیاز پایان مسیر نیست. فردا دوباره و کوچک شروع کن.",
        "مهم این است که برگردی. امروز یک عادت را انجام بده و بقیه را رها کن."
    )
    val pool = if (st.score >= 80) high else if (st.score >= 50) mid else low
    val message = pool[dayNo % pool.size]

    val candidates = ArrayList<Pair<Double, String>>()
    if (st.tasksTotal > 0) {
        candidates.add(Pair(st.tasksDone.toDouble() / st.tasksTotal, "فردا روی انجام کامل وظایف برنامه‌ات تمرکز کن."))
    }
    if (st.habitsTotal > 0) {
        candidates.add(Pair(st.habitsDone.toDouble() / st.habitsTotal, "فردا روی انجام همه عادت‌هایت تمرکز کن."))
    }
    candidates.add(Pair(if (st.moodLogged) 1.0 else 0.0, "فردا ثبت احساسات و کنترل خشم را فراموش نکن."))
    var worst = candidates[0]
    for (c in candidates) if (c.first < worst.first) worst = c
    val focus = if (worst.first >= 1.0) "فردا هم همین نظم را حفظ کن." else worst.second

    Page {
        if (goal.isNotBlank()) {
            Panel {
                H("هدف اصلی من")
                Spacer(Modifier.height(4.dp))
                Text(goal, color = Green)
            }
        }
        Panel {
            H("پیام مربی برای امروز")
            Spacer(Modifier.height(4.dp))
            Text(message)
            Spacer(Modifier.height(4.dp))
            Dim(fa("امتیاز امروز: " + st.score + "٪"))
        }
        Panel {
            H("تمرکز روز بعد")
            Spacer(Modifier.height(4.dp))
            Text(focus)
        }
        Panel {
            H("جمع‌بندی هفتگی")
            Spacer(Modifier.height(4.dp))
            Text(fa("میانگین امتیاز ۷ روز اخیر: " + weekAvg + "٪"))
        }
        Panel {
            H("یادآوری نظم معاملاتی")
            Spacer(Modifier.height(4.dp))
            Text("قبل از هر معامله قوانینت را مرور کن: حجم ۰٫۰۱ لات، حد ضرر ۱۰ دلار، حد سود ۳۰ دلار. اگر عصبانی هستی، اول آرام شو و بعد تصمیم بگیر.")
        }
    }
}

// ======================= Settings =======================

@Composable
fun SettingsScreen(
    db: AppDb,
    goal: String,
    startKey: String,
    onGoalSave: (String) -> Unit,
    onRestart: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var g by remember { mutableStateOf(goal) }
    var askRestart by remember { mutableStateOf(false) }
    var askWipe by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    Page {
        Panel {
            H("هدف اصلی")
            Spacer(Modifier.height(8.dp))
            Field(g, { g = it; saved = false }, "هدف اصلی من در این ۳۰ روز", lines = 2)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                onGoalSave(g.trim())
                saved = true
            }) { Text("ذخیره هدف") }
            if (saved) Text("ذخیره شد", color = Green)
        }

        Panel {
            H("شروع دوره")
            Spacer(Modifier.height(4.dp))
            Dim("تاریخ شروع فعلی: " + shortDate(startKey))
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { askRestart = true }) { Text("شروع دوره از امروز") }
        }

        Panel {
            H("داده‌ها")
            Spacer(Modifier.height(4.dp))
            Dim("همه اطلاعات فقط روی همین گوشی ذخیره می‌شود.")
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { askWipe = true },
                colors = ButtonDefaults.buttonColors(containerColor = Red, contentColor = Color.White)
            ) { Text("پاک‌کردن کامل اطلاعات") }
        }

        Dim("RESET 30 - نسخه ۱٫۰")
    }

    if (askRestart) {
        ConfirmDialog(
            text = "دوره از امروز دوباره شروع شود؟ اطلاعات ثبت‌شده حذف نمی‌شود.",
            onYes = {
                onRestart()
                askRestart = false
            },
            onDismiss = { askRestart = false }
        )
    }
    if (askWipe) {
        ConfirmDialog(
            text = "همه وظایف، عادت‌ها، معاملات و ثبت‌های احساسی برای همیشه پاک شوند؟",
            onYes = {
                scope.launch(Dispatchers.IO) { db.clearAllTables() }
                askWipe = false
            },
            onDismiss = { askWipe = false }
        )
    }
}
