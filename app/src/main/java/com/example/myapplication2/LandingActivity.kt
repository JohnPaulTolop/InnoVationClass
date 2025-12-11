package com.example.myapplication2

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

class LandingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Make status bar completely transparent
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            LandingScreen(
                onNavigateLogin = { isSignUp, role ->
                    val intent = if (role == "student") {
                        if (isSignUp) Intent(this, SignUpActivity::class.java) else Intent(this, LoginActivity::class.java)
                    } else {
                        if (isSignUp) Intent(this, AdminSignUpActivity::class.java) else Intent(this, AdminLoginActivity::class.java)
                    }
                    startActivity(intent)
                }
            )
        }
    }
}

@Composable
fun LandingScreen(onNavigateLogin: (Boolean, String) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    var isSignUpAction by remember { mutableStateOf(false) }

    // Root Container: Box to layer Image -> Gradient -> Content
    Box(modifier = Modifier.fillMaxSize()) {

        // 1. Background Image
        Image(
            painter = painterResource(id = R.drawable.landing_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Black Gradient Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.8f),
                            Color.Black.copy(alpha = 0.99f)
                        ),
                        startY = 300f
                    )
                )
        )

        // 3. Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.weight(1f))

            // Logo Area with "Glass" Effect
            Box(contentAlignment = Alignment.Center) {
                // Frosty background circle (Simulated Glass)
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(DWhite.copy(alpha = 0.1f)) // Semi-transparent white
                        .border(1.dp, DWhite.copy(alpha = 0.1f), CircleShape) // Subtle white border adds "glass" edge
                )
                // Icon - Now BLUE
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = DWhite.copy(alpha = 0.9f),
                    modifier = Modifier.size(90.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Title - Now BLUE
            Text(
                text = "InnoClassroom",
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                color = DWhite.copy(alpha = 0.8f),
                letterSpacing = (-1).sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Description - White with transparency
            Text(
                text = "The free, fun, and effective way to learn together.",
                fontSize = 18.sp,
                color = DWhite.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
                lineHeight = 26.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Buttons
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(bottom = 32.dp)
            ) {
                // Button 1: Solid Blue
                DuoButton(
                    text = "GET STARTED",
                    backgroundColor = DBlue,
                    shadowColor = DBlueShadow,
                    textColor = DWhite,
                    onClick = { isSignUpAction = true; showDialog = true }
                )

                // Button 2: Transparent Background, White Outline, White Text
                DuoButton(
                    text = "I ALREADY HAVE AN ACCOUNT",
                    backgroundColor = Color.Transparent, // Transparent Face
                    shadowColor = Color.Transparent,     // No Shadow Block
                    textColor = DWhite,
                    borderColor = DWhite.copy(alpha = 0.5f), // Semi-transparent white border
                    onClick = { isSignUpAction = false; showDialog = true }
                )
            }
        }
    }

    if (showDialog) {
        UserTypeDialog(
            onDismiss = { showDialog = false },
            onSelect = { role ->
                showDialog = false
                onNavigateLogin(isSignUpAction, role)
            }
        )
    }
}

@Composable
fun UserTypeDialog(onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Who are you?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = DText)
                Spacer(modifier = Modifier.height(24.dp))
                DuoButton(text = "STUDENT", backgroundColor = DBlue, shadowColor = DBlueShadow, textColor = DWhite, onClick = { onSelect("student") })
                Spacer(modifier = Modifier.height(16.dp))
                DuoButton(text = "INSTRUCTOR", backgroundColor = DWhite, shadowColor = DGrayShadow, textColor = DText, borderColor = DGray, onClick = { onSelect("admin") })
                Spacer(modifier = Modifier.height(24.dp))
                Text(text = "CLOSE", color = Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onDismiss() })
            }
        }
    }
}

