package com.example.pld_parkolohaz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.example.pld_parkolohaz.ui.theme.PLD_ParkoloHazTheme
import kotlin.jvm.java

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("parkolo_reszletek",MODE_PRIVATE)
        setContent {

            var oraDij by remember {
                mutableStateOf(prefs.getInt("oraDij",600) ?: 600)
            }

            MaterialTheme() {
                parkoloHaz(
                    oraDij = oraDij
                    onOraDijChange = {
                        newDij ->
                        oraDij = newDij
                        prefs.edit().putInt("oraDij",newDij).apply()
                    }
                )
            }
        }
    }
}


@Composable
fun parkoloHaz(
    oraDij: Int, onOraDijChange: (Int) -> Unit,
){
    val context = LocalContext.current

    val db = remember {
        Parkolohaz_data(context.applicationContext)
    }

    var cars by remember {
        mutableStateOf(db.getAllParked())
    }

    var plate by remember {
        mutableStateOf("")
    }

    var arrival_time by remember {
        mutableStateOf("")
    }

    var departure_time by remember {
        mutableStateOf("")
    }

    var editingId by remember {
        mutableStateOf<Int?>(null)
    }

    
}