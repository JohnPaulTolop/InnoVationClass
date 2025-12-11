package com.example.myapplication2

import android.os.Bundle
import android.widget.CalendarView
import android.widget.Toast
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.Calendar
import java.util.Locale

class CalendarActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE))
        setContent { DuoCalendarScreen(onBack = { finish() }) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuoCalendarScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedDate by remember { mutableStateOf(getTodayDateString()) }
    var notes by remember { mutableStateOf(listOf<String>()) }
    var showDialog by remember { mutableStateOf(false) }
    val user = FirebaseAuth.getInstance().currentUser

    fun fetchNotes(date: String) {
        if (user == null) return
        val db = FirebaseDatabase.getInstance().getReference("CalendarNotes").child(user.uid).child(date)
        db.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<String>()
                for (snap in snapshot.children) { val n = snap.getValue(String::class.java); if (!n.isNullOrBlank()) list.add(n) }
                notes = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    LaunchedEffect(Unit) { fetchNotes(selectedDate) }

    Scaffold(
        containerColor = DWhite,
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Schedule", fontWeight = FontWeight.Black, fontSize = 24.sp, color = DText) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DGrayShadow, modifier = Modifier.size(32.dp)) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = DWhite)
            )
        },
        floatingActionButton = { DuoFAB(onClick = { showDialog = true }) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp)) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).border(2.dp, DGray, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(DWhite)) {
                AndroidView(modifier = Modifier.fillMaxWidth().padding(8.dp), factory = { ctx ->
                    CalendarView(ctx).apply { setOnDateChangeListener { _, year, month, day -> selectedDate = String.format(Locale.US, "%d-%d-%d", year, month + 1, day); fetchNotes(selectedDate) } }
                })
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "TASKS FOR $selectedDate", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.Gray, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                if (notes.isEmpty()) { item { Column(modifier = Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Event, null, tint = DGray, modifier = Modifier.size(48.dp)); Spacer(modifier = Modifier.height(8.dp)); Text("No events yet", color = Color.Gray, fontWeight = FontWeight.Bold) } } }
                items(notes) { note -> DuoEventCard(note) }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (showDialog) {
        DuoAddEventDialog(selectedDate, { showDialog = false }, { noteText ->
            if (noteText.isNotBlank() && user != null) {
                val db = FirebaseDatabase.getInstance().getReference("CalendarNotes").child(user.uid).child(selectedDate)
                val key = db.push().key
                if (key != null) { db.child(key).setValue(noteText).addOnSuccessListener { Toast.makeText(context, "Saved!", Toast.LENGTH_SHORT).show(); fetchNotes(selectedDate) } }
                showDialog = false
            }
        })
    }
}

@Composable
fun DuoEventCard(note: String) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offset = if (isPressed) 2.dp else 0.dp
    Box(modifier = Modifier.fillMaxWidth().height(74.dp).clickable(interactionSource = interactionSource, indication = null) {}, contentAlignment = Alignment.TopCenter) {
        Surface(modifier = Modifier.fillMaxSize().padding(top = 4.dp), color = DGrayShadow, shape = RoundedCornerShape(16.dp)) {}
        Surface(modifier = Modifier.fillMaxWidth().height(70.dp).offset(y = offset).border(2.dp, DGray, RoundedCornerShape(16.dp)), color = DWhite, shape = RoundedCornerShape(16.dp)) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = DGreen, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Text(text = note, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DText)
            }
        }
    }
}

@Composable
fun DuoAddEventDialog(date: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("New Event", fontWeight = FontWeight.Black, color = DText) },
        text = { Column { Text("Add a note for $date", color = Color.Gray, fontWeight = FontWeight.Medium); Spacer(modifier = Modifier.height(16.dp)); DuoTextField(value = text, onValueChange = { text = it }, placeholder = "Event details...") } },
        confirmButton = {
            DuoButton(
                onClick = { onSave(text) },
                text = "SAVE",
                backgroundColor = DBlue,
                shadowColor = DBlueShadow,
                textColor = DWhite,

                )
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("CANCEL", fontWeight = FontWeight.Bold, color = Color.Gray) } }, containerColor = DWhite, shape = RoundedCornerShape(20.dp))
}

fun getTodayDateString(): String {
    val cal = Calendar.getInstance()
    val y = cal.get(Calendar.YEAR); val m = cal.get(Calendar.MONTH) + 1; val d = cal.get(Calendar.DAY_OF_MONTH)
    return String.format(Locale.US, "%d-%d-%d", y, m, d)
}