package com.example.myapplication2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.* // Imports all filled icons including PictureAsPdf, Image, Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// --- GLOBAL SHARED DATA MODELS ---

data class SubjectItem(val code: String, val subjectId: String, val adminId: String, val colorHex: String, val description: String)

data class AdminSubject(val code: String, val id: String, val adminId: String, val colorHex: String, val description: String, val accessCode: String = "")

data class MessageModel(
    val id: String = "",
    val senderId: String = "",
    val message: String = "",
    val timestamp: Long = 0,
    val seen: Boolean = false
) {
    constructor() : this("", "", "", 0, false)
}

data class ClassworkItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val allowSubmissions: Boolean = false,
    val dueDate: Long = 0L,
    val timestamp: Long = 0L
)


data class StudentItem(
    val uid: String,
    val name: String,
    val email: String
)
data class SubmissionModel(
    val studentId: String = "",
    val studentName: String = "",
    val type: String = "",
    val content: String = "",
    val fileName: String = "",
    val timestamp: Long = 0,
    val mimeType: String = ""
)

data class NotificationModel(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "", // "work", "announcement", "file", "chat"
    val timestamp: Long = 0,
    val subjectCode: String = "",
    val read: Boolean = false
) {
    // Empty constructor for Firebase
    constructor() : this("", "", "", "", 0, "", false)
}

data class NotificationItem(val title: String, val body: String, val color: Color, val icon: ImageVector)

// --- GLOBAL COLORS ---
val DBlue = Color(0xFF2196F3)
val DBlueShadow = Color(0xFF1976D2)
val DGreen = Color(0xFF58CC02)
val DWhite = Color.White
val DText = Color(0xFF4B4B4B)
val DGray = Color(0xFFE5E5E5)
val DGrayShadow = Color(0xFFCECECE)
val DFieldBg = Color(0xFFF7F7F7)
val DFieldBorder = Color(0xFFE5E5E5)
val DYellow = Color(0xFFFFC800)
val DRed = Color(0xFFFF4B4B)

// --- HELPER FUNCTIONS ---

// MOVED HERE: Validates file type and returns appropriate icon


// --- SHARED COMPONENTS ---

@Composable
fun DuoButton(text: String, backgroundColor: Color, shadowColor: Color, textColor: Color, borderColor: Color? = null, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val faceOffset = if (isPressed) 4.dp else 0.dp
    Box(modifier = Modifier.fillMaxWidth().height(54.dp).clickable(interactionSource = interactionSource, indication = null, onClick = onClick), contentAlignment = Alignment.TopCenter) {
        Surface(modifier = Modifier.fillMaxSize().padding(top = 4.dp), color = shadowColor, shape = RoundedCornerShape(16.dp)) {}
        Surface(modifier = Modifier.fillMaxWidth().height(50.dp).offset(y = faceOffset).let { if (borderColor != null) it.border(2.dp, borderColor, RoundedCornerShape(16.dp)) else it }, color = backgroundColor, shape = RoundedCornerShape(16.dp)) {
            Box(contentAlignment = Alignment.Center) { Text(text = text, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
        }
    }
}

@Composable
fun DuoFAB(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val faceOffset = if (isPressed) 6.dp else 0.dp
    Box(modifier = Modifier.size(64.dp).clickable(interactionSource = interactionSource, indication = null, onClick = onClick), contentAlignment = Alignment.TopCenter) {
        Surface(modifier = Modifier.fillMaxSize().padding(top = 6.dp), color = DBlueShadow, shape = CircleShape) {}
        Surface(modifier = Modifier.size(64.dp).padding(bottom = 6.dp).offset(y = faceOffset), color = DBlue, shape = CircleShape) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, null, tint = DWhite, modifier = Modifier.size(32.dp)) }
        }
    }
}

@Composable
fun DuoGenericCard(title: String, subtitle: String, icon: ImageVector?, iconTint: Color = DBlue, onClick: (() -> Unit)? = null) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val faceOffset = if (isPressed) 4.dp else 0.dp
    Box(modifier = Modifier.fillMaxWidth().height(100.dp).let { if (onClick != null) it.clickable(interactionSource = interactionSource, indication = null, onClick = onClick) else it }, contentAlignment = Alignment.TopCenter) {
        Surface(modifier = Modifier.fillMaxSize().padding(top = 4.dp), color = DGrayShadow, shape = RoundedCornerShape(16.dp)) {}
        Surface(modifier = Modifier.fillMaxWidth().height(96.dp).offset(y = faceOffset).border(2.dp, DGray, RoundedCornerShape(16.dp)), color = DWhite, shape = RoundedCornerShape(16.dp)) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { Icon(icon, null, tint = iconTint, modifier = Modifier.size(32.dp)); Spacer(modifier = Modifier.width(16.dp)) }
                Column { Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = DText); Text(subtitle, fontSize = 13.sp, color = Color.Gray) }
            }
        }
    }
}

@Composable
fun DuoTextField(value: String, onValueChange: (String) -> Unit, placeholder: String, keyboardType: KeyboardType = KeyboardType.Text, isPassword: Boolean = false, modifier: Modifier = Modifier.fillMaxWidth().height(60.dp)) {
    var passwordVisible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Color.Gray, fontWeight = FontWeight.Bold) },
        modifier = modifier.background(DFieldBg, RoundedCornerShape(16.dp)).border(2.dp, DFieldBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(focusedContainerColor = DFieldBg, unfocusedContainerColor = DFieldBg, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = DBlue, focusedTextColor = DText, unfocusedTextColor = DText),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
        trailingIcon = { if (isPassword) { IconButton(onClick = { passwordVisible = !passwordVisible }) { Icon(if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, if (passwordVisible) "Hide" else "Show", tint = Color.Gray) } } }
    )
}

@Composable
fun DuoTextFieldAutoExpand(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 80.dp) // minimum height, expands naturally
) {
    var passwordVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                placeholder,
                color = Color.Gray,
                fontWeight = FontWeight.Bold
            )
        },
        modifier = modifier
            .background(DFieldBg, RoundedCornerShape(16.dp))
            .border(2.dp, DFieldBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = DFieldBg,
            unfocusedContainerColor = DFieldBg,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = DBlue,
            focusedTextColor = DText,
            unfocusedTextColor = DText
        ),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation =
            if (isPassword && !passwordVisible) PasswordVisualTransformation()
            else VisualTransformation.None,
        singleLine = false,
        maxLines = Int.MAX_VALUE, // auto-expand
        textStyle = androidx.compose.ui.text.TextStyle(
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        ),
        trailingIcon = {
            if (isPassword) {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        if (passwordVisible) "Hide" else "Show",
                        tint = Color.Gray
                    )
                }
            }
        }
    )
}
