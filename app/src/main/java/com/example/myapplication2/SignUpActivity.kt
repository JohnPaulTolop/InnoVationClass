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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import com.google.firebase.database.FirebaseDatabase

class SignUpActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ensure status bar is transparent with dark icons
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        setContent {
            // Pass logic to navigate back to Login
            SignUpScreen(
                isAdmin = false,
                onBack = { finish() },
                onNavigateLogin = {
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
            )
        }
    }
}

@Composable
fun SignUpScreen(isAdmin: Boolean, onBack: () -> Unit, onNavigateLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var idNumber by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val scrollState = rememberScrollState() // Allow scrolling for small screens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DWhite)
            .statusBarsPadding() // Avoid status bar overlap
    ) {
        // --- Top Bar (Back Button) ---
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = DGrayShadow, modifier = Modifier.size(32.dp))
            }
        }

        // --- Scrollable Content ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // --- Header Icon & Text ---
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(DBlue.copy(alpha = 0.1f))
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = DBlue,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Create Profile",
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = DText,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Join InnoClassroom today!",
                fontSize = 16.sp,
                color = Color.Gray,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // --- Form Fields ---
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                DuoTextField(value = fullName, onValueChange = { fullName = it }, placeholder = "Full Name")

                DuoTextField(value = email, onValueChange = { email = it }, placeholder = "Email Address", keyboardType = KeyboardType.Email)

                DuoTextField(value = mobile, onValueChange = { mobile = it }, placeholder = "Mobile Number", keyboardType = KeyboardType.Phone)

                if (!isAdmin) {
                    DuoTextField(value = idNumber, onValueChange = { idNumber = it }, placeholder = "Student ID Number", keyboardType = KeyboardType.Number)
                    DuoTextField(value = section, onValueChange = { section = it }, placeholder = "Section / Block")
                }

                DuoTextField(value = password, onValueChange = { password = it }, placeholder = "Password", isPassword = true)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // --- Sign Up Button ---
            DuoButton(
                text = "CREATE ACCOUNT",
                backgroundColor = DBlue,
                shadowColor = DBlueShadow,
                textColor = DWhite,
                onClick = {
                    if (email.isNotEmpty() && password.isNotEmpty() && fullName.isNotEmpty()) {
                        auth.createUserWithEmailAndPassword(email, password)
                            .addOnSuccessListener { res ->
                                val uid = res.user!!.uid
                                val dbRef = if (isAdmin) {
                                    FirebaseDatabase.getInstance().getReference("admins").child(uid)
                                } else {
                                    FirebaseDatabase.getInstance().getReference("users").child(uid)
                                }

                                val userData = if (isAdmin) {
                                    mapOf("fullName" to fullName, "email" to email, "mobile" to mobile, "role" to "admin")
                                } else {
                                    mapOf("fullName" to fullName, "email" to email, "mobile" to mobile, "idNumber" to idNumber, "section" to section, "role" to "student", "password" to password)
                                }

                                dbRef.setValue(userData).addOnSuccessListener {
                                    Toast.makeText(context, "Account Created!", Toast.LENGTH_SHORT).show()
                                    onBack() // Go back to Landing or Login
                                }
                            }
                            .addOnFailureListener {
                                Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                    } else {
                        Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        // --- Footer Link ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ALREADY HAVE AN ACCOUNT?",
                fontWeight = FontWeight.Bold,
                color = DText,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "LOG IN",
                fontWeight = FontWeight.ExtraBold,
                color = DBlue,
                fontSize = 13.sp,
                modifier = Modifier.clickable { onNavigateLogin() }
            )
        }
    }
}