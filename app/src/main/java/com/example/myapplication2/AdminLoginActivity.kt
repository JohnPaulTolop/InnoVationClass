package com.example.myapplication2

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class AdminLoginActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        setContent {
            AdminLoginScreen(
                onBack = { finish() },
                onNavigateSignUp = { startActivity(Intent(this, AdminSignUpActivity::class.java)) },
                onLoginSuccess = { adminId ->
                    val intent = Intent(this, AdminActivity::class.java)
                    intent.putExtra("adminId", adminId) // Pass ID just in case
                    startActivity(intent)
                    finishAffinity()
                }
            )
        }
    }
}

@Composable
fun AdminLoginScreen(onBack: () -> Unit, onNavigateSignUp: () -> Unit, onLoginSuccess: (String) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()

    Column(
        modifier = Modifier.fillMaxSize().background(DWhite).padding(24.dp).statusBarsPadding()
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.Default.ArrowBack, "Back", tint = DGrayShadow, modifier = Modifier.size(32.dp))
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Header
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(100.dp).clip(CircleShape).background(DBlue.copy(alpha = 0.1f))) {
                Icon(Icons.Default.Security, null, tint = DBlue, modifier = Modifier.size(50.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("Instructor Login", fontSize = 28.sp, fontWeight = FontWeight.Black, color = DText, textAlign = TextAlign.Center)
            Text("Sign in with your verified Gmail.", fontSize = 16.sp, color = Color.Gray, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }

        Spacer(modifier = Modifier.height(40.dp))

        // --- Fields ---

        DuoTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = "Email Address",
            keyboardType = KeyboardType.Email
        )

        Spacer(modifier = Modifier.height(16.dp))

        DuoTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "Password",
            isPassword = true
        )

        Spacer(modifier = Modifier.height(32.dp))

        // --- Instructor Login Logic ---
        DuoButton(
            text = if (isLoading) "VERIFYING..." else "LOG IN",
            backgroundColor = DBlue,
            shadowColor = DBlueShadow,
            textColor = DWhite,
            onClick = {
                // 1. Validate Fields
                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                    return@DuoButton
                }

                // 2. Validate Gmail Restriction
                if (!email.trim().endsWith("@gmail.com", ignoreCase = true)) {
                    Toast.makeText(context, "Access Denied: Please use a Gmail account.", Toast.LENGTH_LONG).show()
                    return@DuoButton
                }

                isLoading = true

                // 3. Perform Login
                auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener { result ->
                        val uid = result.user!!.uid

                        // 4. Double Check: Is this UID actually an Admin?
                        FirebaseDatabase.getInstance().getReference("admins").child(uid)
                            .addListenerForSingleValueEvent(object : ValueEventListener {
                                override fun onDataChange(snapshot: DataSnapshot) {
                                    isLoading = false
                                    if (snapshot.exists()) {
                                        Toast.makeText(context, "Welcome Instructor!", Toast.LENGTH_SHORT).show()
                                        onLoginSuccess(uid)
                                    } else {
                                        // User exists in Auth but is NOT in 'admins' db (e.g. might be a student trying to log in here)
                                        Toast.makeText(context, "Unauthorized: Not an Instructor account.", Toast.LENGTH_SHORT).show()
                                        auth.signOut() // Kick them out
                                    }
                                }
                                override fun onCancelled(error: DatabaseError) {
                                    isLoading = false
                                    Toast.makeText(context, "DB Verification Error", Toast.LENGTH_SHORT).show()
                                }
                            })
                    }
                    .addOnFailureListener {
                        isLoading = false
                        Toast.makeText(context, "Login Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("NEW INSTRUCTOR?", fontWeight = FontWeight.Bold, color = DText, fontSize = 13.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text("APPLY HERE", fontWeight = FontWeight.ExtraBold, color = DBlue, fontSize = 13.sp, modifier = Modifier.clickable { onNavigateSignUp() })
        }
    }
}