package com.example.pld_parkolohaz

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class ReceiptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val plate = intent.getStringExtra("plate") ?: ""
        val arrival = intent.getLongExtra("arrival", 0L)
        val departure = intent.getLongExtra("departure", 0L)
        val fee = intent.getIntExtra("fee", 0)

        setContent {
            MaterialTheme {
                Scaffold(Modifier.fillMaxSize()) { padding ->
                    Receipt(Modifier.padding(padding), plate, arrival, departure, fee)
                }
            }
        }
    }
}

@Composable
fun Receipt(modifier: Modifier, plate: String, arrival: Long, departure: Long, fee: Int) {
    val context = LocalContext.current
    val minutes = ((departure - arrival) / 60_000L).coerceAtLeast(0)
    val duration = "${minutes / 60} óra ${minutes % 60} perc"

    Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Fizetési bizonylat", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Rendszám: $plate")
                Text("Érkezés: ${formatDateTime(arrival)}")
                Text("Távozás: ${formatDateTime(departure)}")
                Text("Parkolási idő: $duration")
                Text("Fizetendő összeg: $fee Ft", fontWeight = FontWeight.Bold)
            }
        }
        Button(
            onClick = {
                context.startActivity(
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                )
                (context as? ComponentActivity)?.finish()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Vissza a parkolóhoz") }
    }
}
