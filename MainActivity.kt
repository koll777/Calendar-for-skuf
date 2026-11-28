package ru.workshift.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Bg = Color(0xFF10131B)
private val Panel = Color(0xFF1B2130)
private val MainText = Color(0xFFF4F6FA)
private val Muted = Color(0xFFAAB3C2)
private val DayColor = Color(0xFF55D6A4)
private val NightColor = Color(0xFFB2A0FF)
private val OffColor = Color(0xFF667085)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ScheduleApp() }
    }
}

@Composable
fun ScheduleApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("my_work_schedule", 0) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var update by remember { mutableIntStateOf(0) }

    fun shift(date: LocalDate): String = prefs.getString(date.toString(), "") ?: ""
    fun saveShift(date: LocalDate, value: String) {
        prefs.edit().putString(date.toString(), value).apply()
        update++
    }

    val calendarDays = remember(month, update) {
        val startOffset = (month.atDay(1).dayOfWeek.value + 6) % 7
        List(startOffset) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    }
    val workDays = (1..month.lengthOfMonth()).count {
        shift(month.atDay(it)) == "Дневная смена" || shift(month.atDay(it)) == "Ночная смена"
    }
    val nightDays = (1..month.lengthOfMonth()).count { shift(month.atDay(it)) == "Ночная смена" }
    val hours = (1..month.lengthOfMonth()).sumOf {
        when (shift(month.atDay(it))) {
            "Дневная смена" -> 8
            "Ночная смена" -> 12
            else -> 0
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = DayColor,
        onBackground = MainText, onSurface = MainText
    )) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text("МОЁ РАСПИСАНИЕ", color = DayColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                Spacer(Modifier.height(5.dp))
                Text("Когда я работаю?", color = MainText, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Нажми на нужный день и выбери смену", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru")).withLocale(Locale("ru")))
                        .replaceFirstChar { it.uppercase() }, color = MainText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MonthArrow("‹") { month = month.minusMonths(1) }
                        MonthArrow("›") { month = month.plusMonths(1) }
                    }
                }
                Spacer(Modifier.height(10.dp))

                Row(Modifier.fillMaxWidth()) {
                    listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС").forEach {
                        Text(it, color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(7.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.weight(1f),
                    userScrollEnabled = false
                ) {
                    items(calendarDays) { date ->
                        if (date == null) {
                            Box(Modifier.aspectRatio(0.9f))
                        } else {
                            val value = shift(date)
                            val bg = when (value) {
                                "Дневная смена" -> DayColor
                                "Ночная смена" -> NightColor
                                "Выходной" -> OffColor
                                else -> Panel
                            }
                            Column(
                                Modifier.padding(3.dp).aspectRatio(0.9f)
                                    .background(bg, RoundedCornerShape(13.dp))
                                    .clickable { selectedDate = date }
                                    .padding(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("${date.dayOfMonth}", color = if (value.isEmpty()) MainText else Bg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(when (value) {
                                    "Дневная смена" -> "РАБОТА"
                                    "Ночная смена" -> "НОЧЬ"
                                    "Выходной" -> "ОТДЫХ"
                                    else -> "＋"
                                }, color = if (value.isEmpty()) Muted else Bg, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("МОЙ МЕСЯЦ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Summary("Рабочих дней", "$workDays", Modifier.weight(1f))
                    Summary("Ночных", "$nightDays", Modifier.weight(1f))
                    Summary("Часов", "$hours", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { selectedDate = LocalDate.now().withDayOfMonth(1).let { if (month == YearMonth.now()) LocalDate.now() else month.atDay(1) } },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DayColor)
                ) {
                    Text("＋  Добавить смену", color = Bg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text("День — 8 часов  •  Ночь — 12 часов", color = Muted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }

    selectedDate?.let { date ->
        AlertDialog(
            onDismissRequest = { selectedDate = null },
            containerColor = Panel,
            title = {
                Column {
                    Text("Что у тебя в этот день?", color = MainText, fontSize = 19.sp)
                    Text(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ru"))), color = Muted, fontSize = 13.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    ShiftChoice("☀  Дневная смена", DayColor) {
                        saveShift(date, "Дневная смена"); selectedDate = null
                    }
                    ShiftChoice("☾  Ночная смена", NightColor) {
                        saveShift(date, "Ночная смена"); selectedDate = null
                    }
                    ShiftChoice("♡  Выходной", OffColor) {
                        saveShift(date, "Выходной"); selectedDate = null
                    }
                    TextButton(
                        onClick = { saveShift(date, ""); selectedDate = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Убрать отметку", color = Muted) }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDate = null }) { Text("Закрыть", color = Muted) }
            }
        )
    }
}

@Composable
fun MonthArrow(symbol: String, onClick: () -> Unit) {
    Box(
        Modifier.padding(start = 4.dp).size(38.dp)
            .background(Panel, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = MainText, fontSize = 26.sp)
    }
}

@Composable
fun Summary(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(14.dp)).padding(11.dp)) {
        Text(value, color = MainText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 10.sp)
    }
}

@Composable
fun ShiftChoice(label: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(51.dp),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Text(label, color = Bg, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
