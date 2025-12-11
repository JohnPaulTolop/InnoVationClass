package com.example.myapplication2

import android.speech.tts.TextToSpeech
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.Locale

// --- DATA MODEL ---
data class NoteModel(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val colorHex: String = "#FFFFFF",
    val isLocked: Boolean = false,
    val pin: String = "",
    val isArchived: Boolean = false,
    val timestamp: Long = 0L
)

class NoteActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE))

        tts = TextToSpeech(this) { status ->
            if (status != TextToSpeech.ERROR) { tts?.language = Locale.US }
        }

        setContent {
            DuoNoteApp(onBack = { finish() }, tts = tts)
        }
    }

    override fun onDestroy() {
        if (tts != null) { tts?.stop(); tts?.shutdown() }
        super.onDestroy()
    }
}

// [NEW] Main App Composable to handle Screen Switching
@Composable
fun DuoNoteApp(onBack: () -> Unit, tts: TextToSpeech?) {
    // Screen State: "home" or "archive"
    var currentScreen by remember { mutableStateOf("home") }

    if (currentScreen == "home") {
        DuoNoteScreen(
            onBack = onBack,
            onGoToArchive = { currentScreen = "archive" },
            tts = tts
        )
    } else {
        ArchiveScreen(
            onBack = { currentScreen = "home" }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuoNoteScreen(onBack: () -> Unit, onGoToArchive: () -> Unit, tts: TextToSpeech?) {
    val context = LocalContext.current
    val user = FirebaseAuth.getInstance().currentUser
    var notes by remember { mutableStateOf(listOf<NoteModel>()) }

    var showAddDialog by remember { mutableStateOf(false) }
    var expandedNote by remember { mutableStateOf<NoteModel?>(null) }

    var noteToUnlock by remember { mutableStateOf<NoteModel?>(null) }
    var showSetPinDialog by remember { mutableStateOf<NoteModel?>(null) }
    var showOptionsDialog by remember { mutableStateOf<NoteModel?>(null) } // Long Press Menu

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showResetPinDialog by remember { mutableStateOf(false) }
    var noteToReset by remember { mutableStateOf<NoteModel?>(null) }

    // --- FETCH NOTES (Filtered for Home) ---
    LaunchedEffect(Unit) {
        if (user != null) {
            val db = FirebaseDatabase.getInstance().getReference("Notes").child(user.uid)
            db.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<NoteModel>()
                    for (snap in snapshot.children) {
                        try {
                            val id = snap.key ?: ""
                            val title = snap.child("title").value?.toString() ?: ""
                            val content = snap.child("content").value?.toString() ?: ""
                            val color = snap.child("colorHex").value?.toString() ?: "#FFFFFF"
                            val locked = snap.child("isLocked").value?.toString().toBoolean()
                            val pin = snap.child("pin").value?.toString() ?: ""
                            val archived = snap.child("isArchived").value?.toString().toBoolean()
                            val time = snap.child("timestamp").value.toString().toLongOrNull() ?: 0L

                            // Only show if NOT archived
                            if (content.isNotBlank() && !archived) {
                                list.add(NoteModel(id, title, content, color, locked, pin, archived, time))
                            }
                        } catch (e: Exception) { e.printStackTrace() }
                    }
                    notes = list.sortedByDescending { it.timestamp }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = DWhite,
            modifier = Modifier.statusBarsPadding().blur(if (expandedNote != null || noteToUnlock != null || showSetPinDialog != null || showOptionsDialog != null) 16.dp else 0.dp),
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("My Notes", fontWeight = FontWeight.Black, fontSize = 24.sp, color = DText) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = DGrayShadow, modifier = Modifier.size(32.dp)) } },
                    actions = {
                        IconButton(onClick = onGoToArchive) {
                            Icon(Icons.Outlined.Archive, "Archive", tint = DGrayShadow, modifier = Modifier.size(28.dp))
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = DWhite)
                )
            },
            floatingActionButton = { DuoFAB(onClick = { showAddDialog = true }) }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp)) {
                if (notes.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No notes yet", color = Color.Gray, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 100.dp, top = 16.dp)
                    ) {
                        // [FIX 1] Added key = { it.id }. This makes UI update instantly when deleting/archiving
                        items(notes, key = { it.id }) { note ->
                            DuoNoteCard(
                                note = note,
                                onDoubleTap = { if (note.isLocked && note.pin.isNotEmpty()) noteToUnlock = note else expandedNote = note },
                                onLongPress3Sec = { showOptionsDialog = note }
                            )
                        }
                    }
                }
            }
        }

        // --- DIALOGS ---

        if (showAddDialog) {
            DuoAddNoteDialog(
                onDismiss = { showAddDialog = false },
                onSave = { content, color ->
                    if (user != null && content.isNotEmpty()) {
                        val db = FirebaseDatabase.getInstance().getReference("Notes").child(user.uid)
                        val key = db.push().key
                        if (key != null) {
                            val newNote = NoteModel(key, "", content, color, false, "", false, System.currentTimeMillis())
                            db.child(key).setValue(newNote)
                            Toast.makeText(context, "Note Saved", Toast.LENGTH_SHORT).show()
                        }
                        showAddDialog = false
                    }
                }
            )
        }

        // OPTIONS MENU
        showOptionsDialog?.let { note ->
            NoteOptionsDialog(
                onDismiss = { showOptionsDialog = null },
                onArchive = {
                    if (user != null) {
                        FirebaseDatabase.getInstance().getReference("Notes").child(user.uid).child(note.id)
                            .child("isArchived").setValue(true)
                            .addOnSuccessListener { Toast.makeText(context, "Moved to Archive", Toast.LENGTH_SHORT).show() }
                            .addOnFailureListener { e -> Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
                    }
                    showOptionsDialog = null
                },
                onDelete = {
                    if (user != null) {
                        FirebaseDatabase.getInstance().getReference("Notes").child(user.uid).child(note.id).removeValue()
                            .addOnSuccessListener { Toast.makeText(context, "Permanently Deleted", Toast.LENGTH_SHORT).show() }
                            .addOnFailureListener { e -> Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
                    }
                    showOptionsDialog = null
                }
            )
        }

        // Expanded View & PIN Dialogs
        AnimatedVisibility(visible = expandedNote != null, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.zIndex(2f).fillMaxSize()) {
            if (expandedNote != null) {
                // [FIX 2] Use key to ensure expanded view refreshes correctly if ID changes
                key(expandedNote!!.id) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)).clickable { expandedNote = null }, contentAlignment = Alignment.Center) {
                        ExpandedNoteView(note = expandedNote!!, tts = tts, onClose = { expandedNote = null }, onLockClick = { showSetPinDialog = expandedNote; expandedNote = null })
                    }
                }
            }
        }

        if (noteToUnlock != null) {
            // [FIX 3] key wrapper to clear PIN input when switching notes
            key(noteToUnlock!!.id) {
                PinDialog(title = "Enter PIN to Unlock", onDismiss = { noteToUnlock = null }, showForgot = true, onPinEntered = { pin -> if (pin == noteToUnlock!!.pin) { expandedNote = noteToUnlock; noteToUnlock = null } else { Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show() } }, onForgotClick = { noteToReset = noteToUnlock; noteToUnlock = null; showPasswordDialog = true })
            }
        }

        if (showPasswordDialog) { PasswordVerificationDialog(onDismiss = { showPasswordDialog = false; noteToReset = null }, onVerified = { showPasswordDialog = false; showResetPinDialog = true }) }

        if (showResetPinDialog && noteToReset != null) {
            key("reset_${noteToReset!!.id}") {
                PinDialog(title = "Set New PIN", onDismiss = { showResetPinDialog = false; noteToReset = null }, onPinEntered = { newPin -> if (user != null) { FirebaseDatabase.getInstance().getReference("Notes").child(user.uid).child(noteToReset!!.id).child("pin").setValue(newPin).addOnSuccessListener { Toast.makeText(context, "PIN Updated!", Toast.LENGTH_SHORT).show() } }; showResetPinDialog = false; noteToReset = null })
            }
        }

        if (showSetPinDialog != null) {
            key("set_${showSetPinDialog!!.id}") {
                PinDialog(title = "Set 4-Digit PIN", onDismiss = { showSetPinDialog = null }, onPinEntered = { pin -> if (user != null) { FirebaseDatabase.getInstance().getReference("Notes").child(user.uid).child(showSetPinDialog!!.id).updateChildren(mapOf("isLocked" to true, "pin" to pin)).addOnSuccessListener { Toast.makeText(context, "Note Locked", Toast.LENGTH_SHORT).show() } }; showSetPinDialog = null })
            }
        }
    }
}

// ==========================================
// [NEW] ARCHIVE SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val user = FirebaseAuth.getInstance().currentUser
    var archivedNotes by remember { mutableStateOf(listOf<NoteModel>()) }
    var showOptionsDialog by remember { mutableStateOf<NoteModel?>(null) }

    LaunchedEffect(Unit) {
        if (user != null) {
            val db = FirebaseDatabase.getInstance().getReference("Notes").child(user.uid)
            db.orderByChild("isArchived").equalTo(true)
                .addValueEventListener(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val list = mutableListOf<NoteModel>()
                        for (snap in snapshot.children) {
                            try {
                                val id = snap.key ?: ""
                                val title = snap.child("title").value?.toString() ?: ""
                                val content = snap.child("content").value?.toString() ?: ""
                                val color = snap.child("colorHex").value?.toString() ?: "#FFFFFF"
                                val locked = snap.child("isLocked").value?.toString().toBoolean()
                                val pin = snap.child("pin").value?.toString() ?: ""
                                val archived = snap.child("isArchived").value?.toString().toBoolean()
                                val time = snap.child("timestamp").value.toString().toLongOrNull() ?: 0L

                                if (archived) list.add(NoteModel(id, title, content, color, locked, pin, archived, time))
                            } catch (e: Exception) {}
                        }
                        archivedNotes = list.sortedByDescending { it.timestamp }
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
        }
    }

    Scaffold(
        containerColor = DWhite,
        modifier = Modifier.statusBarsPadding().blur(if (showOptionsDialog != null) 16.dp else 0.dp),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Archived Notes", fontWeight = FontWeight.Black, fontSize = 24.sp, color = DText) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = DGrayShadow, modifier = Modifier.size(32.dp)) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = DWhite)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp)) {
            if (archivedNotes.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No archived notes", color = Color.Gray, fontWeight = FontWeight.Bold)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 100.dp, top = 16.dp)
                ) {
                    // [FIX 1] Added key = { it.id } for Archive as well
                    items(archivedNotes, key = { it.id }) { note ->
                        DuoNoteCard(
                            note = note,
                            onDoubleTap = { Toast.makeText(context, "Unarchive to edit/view", Toast.LENGTH_SHORT).show() },
                            onLongPress3Sec = { showOptionsDialog = note }
                        )
                    }
                }
            }
        }

        showOptionsDialog?.let { note ->
            AlertDialog(
                onDismissRequest = { showOptionsDialog = null },
                title = { Text("Manage Archive", fontWeight = FontWeight.Bold) },
                text = { Text("Restore this note to your main list?") },
                confirmButton = {
                    Column(Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (user != null) {
                                    FirebaseDatabase.getInstance().getReference("Notes").child(user.uid).child(note.id)
                                        .child("isArchived").setValue(false)
                                        .addOnSuccessListener { Toast.makeText(context, "Note Restored", Toast.LENGTH_SHORT).show() }
                                }
                                showOptionsDialog = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Unarchive") }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (user != null) {
                                    FirebaseDatabase.getInstance().getReference("Notes").child(user.uid).child(note.id).removeValue()
                                        .addOnSuccessListener { Toast.makeText(context, "Permanently Deleted", Toast.LENGTH_SHORT).show() }
                                }
                                showOptionsDialog = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Delete Permanently") }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { showOptionsDialog = null },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Cancel", color = Color.Black) }
                    }
                },
                dismissButton = null,
                containerColor = DWhite,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

// ==========================================
// [UPDATED] OPTIONS DIALOG (Home)
// ==========================================
@Composable
fun NoteOptionsDialog(onDismiss: () -> Unit, onDelete: () -> Unit, onArchive: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Note", fontWeight = FontWeight.Bold) },
        text = { Text("Select an action for this note.") },
        confirmButton = {
            Column(Modifier.fillMaxWidth()) {
                Button(onClick = onArchive, colors = ButtonDefaults.buttonColors(containerColor = DBlue), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Archive, null); Spacer(Modifier.width(8.dp)); Text("Archive")
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onDelete, colors = ButtonDefaults.buttonColors(containerColor = Color.Red), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Delete, null); Spacer(Modifier.width(8.dp)); Text("Delete")
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray), modifier = Modifier.fillMaxWidth()) { Text("Cancel", color = Color.Black) }
            }
        },
        dismissButton = null,
        containerColor = DWhite, shape = RoundedCornerShape(16.dp)
    )
}

// ==========================================
// SHARED COMPONENTS (Unchanged)
// ==========================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DuoNoteCard(note: NoteModel, onDoubleTap: () -> Unit, onLongPress3Sec: () -> Unit) {
    val cardColor = try { Color(android.graphics.Color.parseColor(note.colorHex)) } catch (e: Exception) { DWhite }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(cardColor.toArgb()) < 0.5
    val contentColor = if (isDark) Color.White else DText

    Box(modifier = Modifier.fillMaxWidth().height(180.dp).pointerInput(Unit) { detectTapGestures(onDoubleTap = { onDoubleTap() }, onLongPress = { onLongPress3Sec() }) }, contentAlignment = Alignment.TopCenter) {
        Surface(modifier = Modifier.matchParentSize().padding(top = 4.dp), color = DGrayShadow, shape = RoundedCornerShape(16.dp)) {}
        Surface(modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(bottom = 4.dp).border(2.dp, DGray, RoundedCornerShape(16.dp)), color = cardColor, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (note.isLocked) {
                    Spacer(modifier = Modifier.weight(1f))
                    Box(modifier = Modifier.fillMaxWidth().height(60.dp).background(Color.Black.copy(0.1f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Lock, null, tint = contentColor.copy(0.5f), modifier = Modifier.size(24.dp)); Text("PIN Locked", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = contentColor.copy(0.5f)) }
                    }
                    Spacer(modifier = Modifier.weight(1f)); Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Icon(Icons.Default.Lock, "Locked", tint = contentColor.copy(alpha = 0.7f), modifier = Modifier.size(16.dp)) }
                } else {
                    if (note.title.isNotEmpty()) { Text(text = note.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis); Spacer(modifier = Modifier.height(4.dp)) }
                    Text(text = note.content, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = contentColor, lineHeight = 24.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ... (DuoAddNoteDialog, ExpandedNoteView, PinDialog, PasswordVerificationDialog remain the same as previous step) ...
@Composable
fun PasswordVerificationDialog(onDismiss: () -> Unit, onVerified: () -> Unit) {
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Verify Identity", fontWeight = FontWeight.Black, color = DText) },
        text = { Column { Text("Enter your account password to reset PIN:", color = Color.Gray, fontSize = 14.sp); Spacer(modifier = Modifier.height(16.dp)); OutlinedTextField(value = password, onValueChange = { password = it }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DBlue, unfocusedBorderColor = DGray), placeholder = { Text("Password") }) } },
        confirmButton = { Button(onClick = { if (currentUser != null && currentUser.email != null && password.isNotEmpty()) { val credential = EmailAuthProvider.getCredential(currentUser.email!!, password); currentUser.reauthenticate(credential).addOnSuccessListener { onVerified() }.addOnFailureListener { Toast.makeText(context, "Incorrect Password", Toast.LENGTH_SHORT).show() } } else { Toast.makeText(context, "Enter Password", Toast.LENGTH_SHORT).show() } }, colors = ButtonDefaults.buttonColors(containerColor = DBlue), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("VERIFY", fontWeight = FontWeight.Black) } },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("CANCEL", fontWeight = FontWeight.Bold, color = Color.Gray) } }, containerColor = DWhite, shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun PinDialog(title: String, onDismiss: () -> Unit, onPinEntered: (String) -> Unit, showForgot: Boolean = false, onForgotClick: () -> Unit = {}) {
    var pin by remember { mutableStateOf("") }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title, fontWeight = FontWeight.Black, color = DText) },
        text = { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("Enter 4-digit PIN", color = Color.Gray, fontSize = 14.sp); Spacer(modifier = Modifier.height(16.dp)); OutlinedTextField(value = pin, onValueChange = { if (it.length <= 4) pin = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DBlue, unfocusedBorderColor = DGray), textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)); if (showForgot) { Spacer(modifier = Modifier.height(8.dp)); Text("Forgot PIN?", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DBlue, modifier = Modifier.clickable { onForgotClick() }.padding(8.dp)) } } },
        confirmButton = { Button(onClick = { if (pin.length == 4) onPinEntered(pin) else Toast.makeText(context, "Complete the field", Toast.LENGTH_SHORT).show() }, colors = ButtonDefaults.buttonColors(containerColor = DBlue), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("CONFIRM", fontWeight = FontWeight.Black) } },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("CANCEL", fontWeight = FontWeight.Bold, color = Color.Gray) } }, containerColor = DWhite, shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun DuoAddNoteDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf("#FFFFFF") }
    val colors = listOf("#FFFFFF" to DWhite, "#FFCDD2" to Color(0xFFFFCDD2), "#C8E6C9" to Color(0xFFC8E6C9), "#BBDEFB" to Color(0xFFBBDEFB), "#FFF9C4" to Color(0xFFFFF9C4), "#E1BEE7" to Color(0xFFE1BEE7))
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("New Note", fontWeight = FontWeight.Black, color = DText) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { TextField(value = text, onValueChange = { text = it }, placeholder = { Text("Write something...", color = Color.Gray) }, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 400.dp), colors = TextFieldDefaults.colors(focusedContainerColor = Color(0xFFF5F5F5), unfocusedContainerColor = Color(0xFFF5F5F5), focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent), shape = RoundedCornerShape(16.dp)); Text("Pick a Color:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray); LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(colors) { (hex, color) -> Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(color).border(width = if (selectedColor == hex) 3.dp else 1.dp, color = if (selectedColor == hex) DBlue else DGray, shape = CircleShape).clickable { selectedColor = hex }) } } } },
        confirmButton = { Button(onClick = { onSave(text, selectedColor) }, colors = ButtonDefaults.buttonColors(containerColor = DBlue), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("SAVE NOTE", fontWeight = FontWeight.Black) } },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("CANCEL", fontWeight = FontWeight.Bold, color = Color.Gray) } }, containerColor = DWhite, shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun ExpandedNoteView(note: NoteModel, tts: TextToSpeech?, onClose: () -> Unit, onLockClick: () -> Unit) {
    val cardColor = try { Color(android.graphics.Color.parseColor(note.colorHex)) } catch (e: Exception) { DWhite }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(cardColor.toArgb()) < 0.5
    val contentColor = if (isDark) Color.White else DText
    Box(modifier = Modifier.fillMaxWidth(0.85f).heightIn(min = 300.dp, max = 500.dp), contentAlignment = Alignment.Center) {
        Surface(modifier = Modifier.fillMaxSize(), color = cardColor, shape = RoundedCornerShape(24.dp), shadowElevation = 12.dp) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, null, tint = contentColor) }
                        IconButton(onClick = { tts?.speak(note.content, TextToSpeech.QUEUE_FLUSH, null, "") }) { Icon(Icons.Outlined.VolumeUp, null, tint = contentColor, modifier = Modifier.size(32.dp)) }
                    }
                    Divider(color = contentColor.copy(0.2f)); Spacer(modifier = Modifier.height(16.dp))
                    if (note.title.isNotEmpty()) { Text(text = note.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = contentColor); Spacer(modifier = Modifier.height(8.dp)) }
                    Text(text = note.content, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = contentColor, lineHeight = 32.sp)
                }
                if (!note.isLocked) { IconButton(onClick = onLockClick, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).size(48.dp).background(Color.Black.copy(0.1f), CircleShape)) { Icon(Icons.Outlined.Lock, "Lock Note", tint = contentColor) } }
            }
        }
    }
}