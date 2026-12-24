package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.configureAppCheck

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run before setContent, ViewModels, or any Firebase call to pass debug token.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            FriendsBookApp()
        }
    }
}
