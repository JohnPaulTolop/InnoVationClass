package com.example.myapplication2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE))
        setContent { DuoNotificationScreen(onBack = { finish() }) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuoNotificationScreen(onBack: () -> Unit) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    var notifications by remember { mutableStateOf(listOf<NotificationModel>()) }

    // FETCH NOTIFICATIONS FROM FIREBASE
    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            val db = FirebaseDatabase.getInstance().getReference("UserNotifications").child(currentUser.uid)
            // Limit to last 50 to keep it clean
            val query = db.orderByChild("timestamp").limitToLast(50)

            query.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<NotificationModel>()
                    for (snap in snapshot.children) {
                        val item = snap.getValue(NotificationModel::class.java)
                        if (item != null) list.add(item)
                    }
                    // Reverse to show newest first
                    notifications = list.reversed()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }
    }

    Scaffold(
        containerColor = DWhite,
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Updates", fontWeight = FontWeight.Black, fontSize = 24.sp, color = DText) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = DGrayShadow, modifier = Modifier.size(32.dp)) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = DWhite)
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            if (notifications.isEmpty()) {
                item {
                    Text("No new notifications", color = Color.Gray, modifier = Modifier.padding(16.dp))
                }
            } else {
                items(notifications) { item ->
                    DuoNotificationCardReal(item)
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun DuoNotificationCardReal(item: NotificationModel) {
    // Determine Color and Icon based on Type
    val (color, icon) = when (item.type) {
        "work" -> DRed to Icons.Default.Warning // Red for Assignments
        "announcement" -> DBlue to Icons.Default.Notifications // Blue for Announcements
        "file" -> DGreen to Icons.Default.Folder // Green for Files
        "chat" -> DYellow to Icons.Default.Chat // Yellow for Messages
        else -> DGray to Icons.Default.Info
    }

    val timeString = try {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(item.timestamp))
    } catch (e: Exception) { "" }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offset = if (isPressed) 2.dp else 0.dp

    Box(modifier = Modifier.fillMaxWidth().height(100.dp).clickable(interactionSource = interactionSource, indication = null) {}, contentAlignment = Alignment.TopCenter) {
        Surface(modifier = Modifier.fillMaxSize().padding(top = 4.dp), color = DGrayShadow, shape = RoundedCornerShape(20.dp)) {}
        Surface(modifier = Modifier.fillMaxWidth().height(96.dp).offset(y = offset).border(2.dp, DGray, RoundedCornerShape(20.dp)), color = DWhite, shape = RoundedCornerShape(20.dp)) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(color.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = color, modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DText)
                    Text(text = item.body, fontSize = 13.sp, color = Color.Gray, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(text = "${item.subjectCode} • $timeString", fontSize = 11.sp, color = DBlue.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}