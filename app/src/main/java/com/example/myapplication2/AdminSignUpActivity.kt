package com.example.myapplication2

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class AdminSignUpActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ensure status bar matches the design
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            // Reusing the shared SignUpScreen
            SignUpScreen(
                isAdmin = true,
                onBack = { finish() },
                onNavigateLogin = {
                    // Navigate to the Admin Login page
                    startActivity(Intent(this, AdminLoginActivity::class.java))
                    finish()
                }
            )
        }
    }
}