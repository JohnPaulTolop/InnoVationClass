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
import androidx.compose.material.icons.filled.School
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

class LoginActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        setContent {
            StudentLoginScreen(
                onBack = { finish() }, // Returns to Landing
                onNavigateSignUp = { startActivity(Intent(this, SignUpActivity::class.java)) },
                onLoginSuccess = {
                    startActivity(Intent(this, MainActivity::class.java))
                    finishAffinity() // Clears back stack so they can't go back to login
                }
            )
        }
    }
}

@Composable
fun StudentLoginScreen(onBack: () -> Unit, onNavigateSignUp: () -> Unit, onLoginSuccess: () -> Unit) {
    var idNumber by remember { mutableStateOf("") }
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
                Icon(Icons.Default.School, null, tint = DBlue, modifier = Modifier.size(50.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("Student Login", fontSize = 28.sp, fontWeight = FontWeight.Black, color = DText, textAlign = TextAlign.Center)
            Text("Enter your ID Number to continue.", fontSize = 16.sp, color = Color.Gray, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }

        Spacer(modifier = Modifier.height(40.dp))

        // --- Fields ---
        // Students MUST use ID Number
        DuoTextField(
            value = idNumber,
            onValueChange = { idNumber = it },
            placeholder = "Student ID Number",
            keyboardType = KeyboardType.Number
        )

        Spacer(modifier = Modifier.height(16.dp))

        DuoTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "Password",
            isPassword = true
        )

        Spacer(modifier = Modifier.height(32.dp))

        // --- Student Login Logic ---
        DuoButton(
            text = if (isLoading) "LOGGING IN..." else "LOG IN",
            backgroundColor = DBlue,
            shadowColor = DBlueShadow,
            textColor = DWhite,
            onClick = {
                if (idNumber.isNotEmpty() && password.isNotEmpty()) {
                    isLoading = true
                    // Search in "users" node for the ID Number
                    val dbRef = FirebaseDatabase.getInstance().getReference("users")
                    dbRef.orderByChild("idNumber").equalTo(idNumber)
                        .addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(snapshot: DataSnapshot) {
                                if (snapshot.exists()) {
                                    // User found, verify password
                                    for (child in snapshot.children) {
                                        val dbPass = child.child("password").value.toString()
                                        val email = child.child("email").value.toString()

                                        if (dbPass == password) {
                                            // Perform actual Firebase Auth login to set currentUser
                                            auth.signInWithEmailAndPassword(email, password)
                                                .addOnSuccessListener {
                                                    isLoading = false
                                                    Toast.makeText(context, "Welcome Student!", Toast.LENGTH_SHORT).show()
                                                    onLoginSuccess()
                                                }
                                                .addOnFailureListener {
                                                    isLoading = false
                                                    Toast.makeText(context, "Auth Error: ${it.message}", Toast.LENGTH_SHORT).show()
                                                }
                                            return
                                        }
                                    }
                                    isLoading = false
                                    Toast.makeText(context, "Incorrect Password", Toast.LENGTH_SHORT).show()
                                } else {
                                    isLoading = false
                                    Toast.makeText(context, "ID Number not found", Toast.LENGTH_SHORT).show()
                                }
                            }
                            override fun onCancelled(error: DatabaseError) {
                                isLoading = false
                                Toast.makeText(context, "DB Error", Toast.LENGTH_SHORT).show()
                            }
                        })
                } else {
                    Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                }
            }
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("NEW STUDENT?", fontWeight = FontWeight.Bold, color = DText, fontSize = 13.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text("CREATE ACCOUNT", fontWeight = FontWeight.ExtraBold, color = DBlue, fontSize = 13.sp, modifier = Modifier.clickable { onNavigateSignUp() })
        }
    }
}