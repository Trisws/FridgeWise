package com.example.fridgewise

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.fridgewise.ui.screens.FridgeWiseNavHost
import com.example.fridgewise.ui.theme.FridgeWiseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FridgeWiseTheme { FridgeWiseNavHost() }
        }
    }
}
