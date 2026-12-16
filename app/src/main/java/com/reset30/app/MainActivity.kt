package com.reset30.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Screen(val title: String) {
    Dashboard("داشبورد"),
    Planner("برنامه روزانه"),
    Habits("عادت‌ها"),
    Trading("معامله‌گری طلا"),
    Anger("کنترل خشم"),
    Reports("گزارش عملکرد"),
    Coach("مربی شخصی"),
    Settings("تنظیمات")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDb.get(this)
        val prefs = Prefs(this)
        setContent {
            ResetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    App(db, prefs)
                }
            }
        }
    }
}

@Composable
fun App(db: AppDb, prefs: Prefs) {
    val dao = db.dao()
    var idx by rememberSaveable { mutableIntStateOf(0) }
    val screen = Screen.values()[idx]
    var startKey by remember { mutableStateOf(prefs.startKey) }
    var goal by remember { mutableStateOf(prefs.goal) }

    val tasks by dao.tasks().collectAsState(initial = emptyList<TaskE>())
    val habits by dao.habits().collectAsState(initial = emptyList<HabitE>())
    val logs by dao.habitLogs().collectAsState(initial = emptyList<HabitLogE>())
    val trades by dao.trades().collectAsState(initial = emptyList<TradeE>())
    val moods by dao.moods().collectAsState(initial = emptyList<MoodE>())

    val today = LocalDate.now()
    val start = LocalDate.parse(startKey)
    val dayNo = (ChronoUnit.DAYS.between(start, today).toInt() + 1).coerceAtLeast(1)
    val stats = dayStats(today, tasks, habits, logs, moods)

    BackHandler(enabled = idx != 0) { idx = 0 }

    Column(Modifier.fillMaxSize()) {
        TopBar(title = screen.title, showBack = idx != 0, onBack = { idx = 0 })
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (screen) {
                Screen.Dashboard -> DashboardScreen(today, dayNo, stats, goal, trades, moods) { s -> idx = s.ordinal }
                Screen.Planner -> PlannerScreen(dao, tasks, today)
                Screen.Habits -> HabitsScreen(dao, habits, logs, today, startKey, dayNo)
                Screen.Trading -> TradingScreen(dao, trades, today)
                Screen.Anger -> AngerScreen(dao, moods, today)
                Screen.Reports -> ReportsScreen(start, today, tasks, habits, logs, moods, trades)
                Screen.Coach -> CoachScreen(today, dayNo, goal, startKey, tasks, habits, logs, moods)
                Screen.Settings -> SettingsScreen(
                    db = db,
                    goal = goal,
                    startKey = startKey,
                    onGoalSave = { g ->
                        prefs.goal = g
                        goal = g
                    },
                    onRestart = {
                        val t = LocalDate.now().toString()
                        prefs.startKey = t
                        startKey = t
                    }
                )
            }
        }
    }
}
