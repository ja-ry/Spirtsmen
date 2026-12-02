package com.spirtsmen.app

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val bg = Color(0xFF111315)
private val panel = Color(0xFF1D2226)
private val muted = Color(0xFF9AA3AA)
private val accent = Color(0xFFB7F36B)
private val red = Color(0xFF542B30)
private val yellow = Color(0xFF574A27)
private val green = Color(0xFF294B36)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent { App() }
    }
}

@Composable
private fun App() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    var uid by remember { mutableStateOf(auth.currentUser?.uid) }
    var records by remember { mutableStateOf<Map<String, Map<String, Any>>>(emptyMap()) }
    var tab by remember { mutableStateOf(0) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var notice by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) auth.signInAnonymously()
            .addOnSuccessListener { uid = it.user?.uid }
            .addOnFailureListener { notice = "Firebase: ${it.localizedMessage}" }
        else uid = auth.currentUser?.uid
    }
    LaunchedEffect(uid) {
        val user = uid ?: return@LaunchedEffect
        db.collection("users").document(user).collection("days")
            .addSnapshotListener { snap, err ->
                if (err != null) notice = err.localizedMessage ?: "Ошибка синхронизации"
                else if (snap != null) records = snap.documents.associate { it.id to (it.data ?: emptyMap()) }
            }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = bg, surface = panel, primary = accent, onBackground = Color.White, onSurface = Color.White)) {
        Column(Modifier.fillMaxSize().background(bg).padding(16.dp)) {
            Text("SPIRTSMEN", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Дневник питания", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("65 → 75 кг", color = accent, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Targets()
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).padding(4.dp)) {
                listOf("Дневник", "Календарь").forEachIndexed { i, label ->
                    Box(Modifier.weight(1f).background(if (tab == i) Color(0xFF30383E) else Color.Transparent, RoundedCornerShape(9.dp))
                        .clickable { tab = i }.padding(11.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = if (tab == i) accent else muted, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (tab == 0) {
                Diary(date, records[date.toString()], onDate = { date = it }, onSave = { values ->
                    val user = uid
                    if (user == null) notice = "Подключаем Firebase…"
                    else db.collection("users").document(user).collection("days").document(date.toString())
                        .set(values + mapOf("date" to date.toString()))
                        .addOnSuccessListener { notice = "Сохранено и синхронизировано" }
                        .addOnFailureListener { notice = "Ошибка: ${it.localizedMessage}" }
                })
            } else {
                Calendar(month, records, date, onMonth = { month = it }, onPick = { date = it; tab = 0 })
            }
            if (notice.isNotBlank()) Text(notice, color = accent, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun Targets() {
    Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(14.dp)).padding(14.dp)) {
        Text("ЦЕЛИ НА ДЕНЬ", color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Target("КАЛОРИИ", "2750–2950 ккал"); Target("БЕЛКИ", "135–155 г")
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Target("ЖИРЫ", "75–85 г"); Target("УГЛЕВОДЫ", "385–405 г")
        }
    }
}
@Composable private fun Target(a: String, b: String) {
    Column { Text(a, color = muted, fontSize = 9.sp); Text(b, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
}

@Composable
private fun Diary(date: LocalDate, old: Map<String, Any>?, onDate: (LocalDate) -> Unit, onSave: (Map<String, Any>) -> Unit) {
    val keys = listOf("calories", "protein", "fat", "carbs")
    val labels = listOf("Калории · ккал", "Белки · г", "Жиры · г", "Углеводы · г")
    val initial = keys.map { old?.get(it)?.toString()?.removeSuffix(".0") ?: "" }
    var vals by remember(date, old) { mutableStateOf(initial) }
    var notes by remember(date, old) { mutableStateOf(old?.get("notes")?.toString() ?: "") }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Запись за день", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onDate(date.minusDays(1)) }) { Text("‹", color = accent) }
                Text(date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), color = accent, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onDate(date.plusDays(1)) }) { Text("›", color = accent) }
            }
        }
        vals.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEachIndexed { col, value ->
                    val index = row * 2 + col
                    OutlinedTextField(value, { v -> if (v.all { it.isDigit() || it == '.' || it == ',' }) vals = vals.toMutableList().also { it[index] = v.replace(',', '.') } },
                        label = { Text(labels[index], fontSize = 11.sp) }, modifier = Modifier.weight(1f), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = accent, unfocusedBorderColor = panel, focusedLabelColor = accent, unfocusedLabelColor = muted))
                }
            }
            Spacer(Modifier.height(7.dp))
        }
        OutlinedTextField(notes, { notes = it }, label = { Text("Заметка") }, modifier = Modifier.fillMaxWidth(), minLines = 2,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = accent, unfocusedBorderColor = panel))
        Spacer(Modifier.height(10.dp))
        val mins = listOf(2750.0,135.0,75.0,385.0); val maxs = listOf(2950.0,155.0,85.0,405.0)
        val entered = vals.mapIndexedNotNull { i, v -> v.toDoubleOrNull()?.let { i to it } }
        val hasLow = entered.any { it.second < mins[it.first] }
        val hasHigh = entered.any { it.second > maxs[it.first] }
        val statusColor = when { entered.isEmpty() -> panel; hasLow -> red; hasHigh -> green; entered.size == 4 -> yellow; else -> panel }
        val status = when { entered.isEmpty() -> "Введи показатели"; hasLow -> "Есть недобор"; hasHigh -> "Есть превышение"; entered.size == 4 -> "Все показатели в диапазоне"; else -> "Заполнено частично" }
        Column(Modifier.fillMaxWidth().background(statusColor, RoundedCornerShape(12.dp)).padding(12.dp)) {
            Text(status, color = Color.White, fontWeight = FontWeight.Bold)
            entered.forEach { (i, n) ->
                val state = when { n < mins[i] -> "недобор"; n > maxs[i] -> "выше нормы"; else -> "в диапазоне" }
                Text("${labels[i].substringBefore(" · ")}: ${vals[i]} — $state", color = Color.White, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(onClick = {
            val data = mutableMapOf<String, Any>("notes" to notes)
            keys.forEachIndexed { i, k -> data[k] = vals[i].toDoubleOrNull() ?: 0.0 }
            onSave(data)
        }, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = bg)) {
            Text("СОХРАНИТЬ ДЕНЬ", fontWeight = FontWeight.Bold)
        }
        Text("Данные сохраняются в Firebase Firestore.", color = muted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Calendar(month: YearMonth, records: Map<String, Map<String, Any>>, selected: LocalDate, onMonth: (YearMonth) -> Unit, onPick: (LocalDate) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { onMonth(month.minusMonths(1)) }) { Text("‹", color = accent) }
            Text(month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))).replaceFirstChar { it.uppercase() }, color = Color.White, fontWeight = FontWeight.Bold)
            TextButton(onClick = { onMonth(month.plusMonths(1)) }) { Text("›", color = accent) }
        }
        Row(Modifier.fillMaxWidth()) { listOf("Пн","Вт","Ср","Чт","Пт","Сб","Вс").forEach { Text(it, color = muted, modifier = Modifier.weight(1f), fontSize = 11.sp) } }
        val offset = month.atDay(1).dayOfWeek.value - 1
        val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
        val cells: List<LocalDate?> = List(offset) { null } + days
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                week.forEach { d ->
                    if (d == null) Spacer(Modifier.weight(1f).height(48.dp))
                    else {
                        val rec = records[d.toString()]
                        val state = rec?.let { recordState(it) } ?: ""
                        val c = when(state) { "red" -> red; "yellow" -> yellow; "green" -> green; else -> panel }
                        Box(Modifier.weight(1f).height(48.dp).background(c, RoundedCornerShape(9.dp))
                            .clickable { onPick(d) }, contentAlignment = Alignment.Center) {
                            Text(d.dayOfMonth.toString(), color = if (d == selected) accent else Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                repeat(7-week.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(5.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("Красный — недобор · Жёлтый — в диапазоне · Зелёный — превышение", color = muted, fontSize = 11.sp)
        Text("Нажми на дату, чтобы открыть дневник.", color = muted, fontSize = 11.sp)
    }
}
private fun recordState(r: Map<String, Any>): String {
    val limits = listOf("calories" to (2750.0 to 2950.0), "protein" to (135.0 to 155.0), "fat" to (75.0 to 85.0), "carbs" to (385.0 to 405.0))
    val values = limits.mapNotNull { (k, range) -> (r[k] as? Number)?.toDouble()?.let { it to range } }
    if (values.isEmpty()) return ""
    if (values.any { it.first < it.second.first }) return "red"
    if (values.any { it.first > it.second.second }) return "green"
    return if (values.size == 4) "yellow" else ""
}
