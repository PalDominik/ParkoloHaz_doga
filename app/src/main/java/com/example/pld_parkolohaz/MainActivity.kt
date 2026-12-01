package com.example.pld_parkolohaz

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val MAX_SPOTS = 10
const val DEFAULT_RATE = 600
const val PREFS_NAME = "parking_prefs"
const val KEY_RATE = "hourly_rate"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        setContent {
            MaterialTheme {
                ParkingApp(prefs)
            }
        }
    }
}
fun calculateFee(arrival: Long, departure: Long, rate: Int): Int {
    val millis = (departure - arrival).coerceAtLeast(0)
    val hours = ((millis + 3_599_999L) / 3_600_000L).coerceAtLeast(1)
    return (hours * rate).toInt()
}

fun formatTime(ts: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))

fun formatDateTime(ts: Long): String =
    SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date(ts))

@Composable
fun ParkingApp(prefs: SharedPreferences) {
    val context = LocalContext.current
    val db = remember { ParkingDbHelper(context.applicationContext) }

    var rate by remember { mutableIntStateOf(prefs.getInt(KEY_RATE, DEFAULT_RATE)) }
    var active by remember { mutableStateOf(db.getActive()) }
    var history by remember { mutableStateOf(db.getHistory()) }
    var revenue by remember { mutableLongStateOf(db.totalRevenue()) }
    var tab by remember { mutableIntStateOf(0) }

    fun refresh() {
        active = db.getActive()
        history = db.getHistory()
        revenue = db.totalRevenue()
    }

    fun depart(car: ParkingRecord) {
        val now = System.currentTimeMillis()
        val fee = calculateFee(car.arrivalTime, now, rate) // az aktuális óradíj
        db.registerDeparture(car.id, now, fee)
        refresh()
        context.startActivity(
            Intent(context, ReceiptActivity::class.java).apply {
                putExtra("plate", car.plate)
                putExtra("arrival", car.arrivalTime)
                putExtra("departure", now)
                putExtra("fee", fee)
            }
        )
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        Column(Modifier.padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                listOf("Parkoló", "Előzmények", "Beállítások").forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
                }
            }
            when (tab) {
                0 -> ParkedScreen(
                    cars = active,
                    onArrive = { plate ->
                        val p = plate.trim().uppercase()
                        when {
                            p.isEmpty() -> "A rendszám nem lehet üres!"
                            db.countActive() >= MAX_SPOTS -> "Teltház! Nincs szabad férőhely."
                            db.isPlateActive(p) -> "Ez a rendszám már parkol!"
                            else -> {
                                db.insertArrival(p, System.currentTimeMillis())
                                refresh()
                                null
                            }
                        }
                    },
                    onDepart = ::depart
                )
                1 -> HistoryScreen(
                    items = history,
                    revenue = revenue,
                    onDelete = { db.deleteHistory(it.id); refresh() }
                )
                else -> SettingsScreen(
                    rate = rate,
                    onSave = { newRate ->
                        prefs.edit().putInt(KEY_RATE, newRate).apply()
                        rate = newRate
                    }
                )
            }
        }
    }
}

@Composable
fun ParkedScreen(
    cars: List<ParkingRecord>,
    onArrive: (String) -> String?,
    onDepart: (ParkingRecord) -> Unit
) {
    var plate by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val shown = cars.filter { it.plate.contains(search.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Jelenleg parkoló autók: ${cars.size} / $MAX_SPOTS",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = plate,
                onValueChange = { plate = it; error = null },
                label = { Text("Rendszám") },
                singleLine = true,
                isError = error != null,
                supportingText = { error?.let { Text(it) } },
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    error = onArrive(plate)
                    if (error == null) plate = ""
                },
                modifier = Modifier.padding(top = 8.dp)
            ) { Text("Behajtás") }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Keresés rendszám alapján") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (shown.isEmpty()) {
            Text("Nincs megjeleníthető autó.")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown, key = { it.id }) { car ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(car.plate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Érkezés: ${formatTime(car.arrivalTime)}")
                        }
                        Button(onClick = { onDepart(car) }) { Text("Távozás") }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    items: List<ParkingRecord>,
    revenue: Long,
    onDelete: (ParkingRecord) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Összes bevétel: $revenue Ft",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (items.isEmpty()) Text("Még nincs távozott autó.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.plate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Érkezés: ${formatDateTime(r.arrivalTime)}")
                            Text("Távozás: ${r.departureTime?.let { formatDateTime(it) } ?: "-"}")
                            Text("Fizetett: ${r.fee ?: 0} Ft")
                        }
                        OutlinedButton(onClick = { onDelete(r) }) { Text("Törlés") }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(rate: Int, onSave: (Int) -> Unit) {
    var text by remember { mutableStateOf(rate.toString()) }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Jelenlegi óradíj: $rate Ft/óra", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; message = null },
            label = { Text("Új óradíj (Ft/óra)") },
            singleLine = true,
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            val value = text.trim().toIntOrNull()
            if (value == null || value <= 0) {
                isError = true
                message = "Pozitív egész számot adj meg!"
            } else {
                isError = false
                onSave(value)
                message = "Mentve. Az új díj a következő távozástól érvényes."
            }
        }) { Text("Mentés") }
        message?.let {
            Text(it, color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
        }
    }
}