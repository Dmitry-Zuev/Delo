package ru.delo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.delo.data.Remote
import ru.delo.presentation.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("desk", MODE_PRIVATE)
        setContent {
            val desk = viewModel<Desk> { Desk(Remote(getString(R.string.api_url)), prefs) }
            Delo(desk)
        }
    }
}

