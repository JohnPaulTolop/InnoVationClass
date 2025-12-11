package com.example.myapplication2

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.app.DatePickerDialog
import java.util.Calendar
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Event
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.TextFields


class ActivityAdminClassroom : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))

        val subjectCode = intent.getStringExtra("subjectCode") ?: ""
        val subjectColorHex = intent.getStringExtra("subjectColor") ?: "#1CB0F6"

        setContent {
            DuoAdminClassroomScreen(
                subjectCode = subjectCode,
                colorHex = subjectColorHex,
                onBack = { finish() }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DuoAdminClassroomScreen(subjectCode: String, colorHex: String, onBack: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 5 })
    val scope = rememberCoroutineScope()
    val tabs = listOf("Home", "Work", "Files", "Chat", "People")
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    val subjectColor = try { Color(android.graphics.Color.parseColor(colorHex)) } catch(e: Exception) { DBlue }

    Column(modifier = Modifier.fillMaxSize().background(DWhite)) {
        Box(modifier = Modifier.fillMaxWidth().background(subjectColor).padding(bottom = 16.dp)) {
            Column(modifier = Modifier.statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp).background(Color.Black.copy(0.1f), RoundedCornerShape(12.dp))) {
                        Icon(Icons.Default.ArrowBack, null, tint = DWhite)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Outlined.Delete, "Delete Course", tint = DWhite.copy(0.9f))
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(text = subjectCode, fontSize = 32.sp, fontWeight = FontWeight.Black, color = DWhite)
                Text(text = "INSTRUCTOR VIEW", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DWhite.copy(alpha = 0.8f), letterSpacing = 1.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEachIndexed { index, title ->
                val selected = pagerState.currentPage == index
                val bgColor = if (selected) subjectColor else DWhite
                val textColor = if (selected) DWhite else DText
                val border = if (selected) subjectColor else DGray
                Box(modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(bgColor).border(2.dp, border, RoundedCornerShape(12.dp)).clickable { scope.launch { pagerState.animateScrollToPage(index) } }, contentAlignment = Alignment.Center) {
                    Text(text = title, fontWeight = FontWeight.Bold, color = textColor, fontSize = 10.sp)
                }
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) { page ->
            when (page) {
                0 -> AdminAnnouncementTab(subjectCode, subjectColor)
                1 -> AdminClassworkTab(subjectCode, subjectColor)
                2 -> AdminFilesTab(subjectCode, subjectColor)
                3 -> AdminChatTab(subjectCode, subjectColor)
                4 -> AdminPeopleTab(subjectCode, subjectColor)
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Course?", fontWeight = FontWeight.Black, color = DText) },
            confirmButton = { Button(onClick = { deleteCourse(context, subjectCode) { showDeleteDialog = false; onBack() } }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("DELETE", fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("CANCEL", color = Color.Gray) } },
            containerColor = DWhite, shape = RoundedCornerShape(20.dp)
        )
    }
}

fun deleteCourse(context: Context, subjectCode: String, onSuccess: () -> Unit) {
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val db = FirebaseDatabase.getInstance()
    db.getReference("admins").child(userId).child("subjects").orderByChild("code").equalTo(subjectCode)
        .addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for(child in snapshot.children) {
                    val subjectId = child.key ?: continue
                    db.getReference("Announcements").child(userId).child(subjectCode).removeValue()
                    db.getReference("Classworks").child(userId).child(subjectCode).removeValue()
                    db.getReference("Files").child(userId).child(subjectCode).removeValue()
                    db.getReference("FolderNames").child(userId).child(subjectCode).removeValue()
                    db.getReference("CHANNELS").child(subjectCode).removeValue()
                    db.getReference("SubjectEnrollees").child(userId).child(subjectCode).addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(s: DataSnapshot) {
                            for(enrollee in s.children) { db.getReference("Users").child(enrollee.key!!).child("enrolledSubjects").child(subjectId).removeValue() }
                            s.ref.removeValue()
                        }
                        override fun onCancelled(e: DatabaseError) {}
                    })
                    child.ref.removeValue().addOnSuccessListener { onSuccess() }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
}

// --- Tab 1: Announcements ---
@Composable
fun AdminAnnouncementTab(subjectCode: String, themeColor: Color) {
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
    var announcements by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var showDialog by remember { mutableStateOf(false) }
    LaunchedEffect(subjectCode) {
        val db = FirebaseDatabase.getInstance().getReference("Announcements").child(userId).child(subjectCode)
        db.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Pair<String, String>>()
                for (snap in snapshot.children) { list.add(snap.child("title").value.toString() to snap.child("body").value.toString()) }
                announcements = list.reversed()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (announcements.isEmpty()) item { Text("No announcements yet", color = Color.Gray, fontWeight = FontWeight.Bold) }
            items(announcements) { (title, body) -> DuoGenericCard(title = title, subtitle = body, icon = Icons.Default.Campaign, iconTint = themeColor) }
        }
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)) { CustomColoredFAB(color = themeColor, onClick = { showDialog = true }) }
    }

    // --- UPDATED POST DIALOG FOR ANNOUNCEMENTS ---
    if (showDialog) {
        DuoPostDialog(
            title = "New Announcement",
            themeColor = themeColor,
            onDismiss = { showDialog = false },
            onPost = { title, body, _ ->
                FirebaseDatabase.getInstance().getReference("Announcements").child(userId).child(subjectCode).push().setValue(mapOf("title" to title, "body" to body))

                // NOTIFICATION TRIGGER
                notifyEnrollees(userId, subjectCode, "New Announcement", title, "announcement")

                showDialog = false
            }
        )
    }
}

// --- Tab 2: Classwork ---
@Composable
fun AdminClassworkTab(subjectCode: String, themeColor: Color) {
    var selectedClasswork by remember { mutableStateOf<ClassworkItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedClasswork != null) { selectedClasswork = null }

    if (selectedClasswork == null) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        var classworks by remember { mutableStateOf(listOf<ClassworkItem>()) }

        // Fetch Data
        LaunchedEffect(subjectCode) {
            val db = FirebaseDatabase.getInstance().getReference("Classworks").child(subjectCode)
            db.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<ClassworkItem>()
                    for (snap in snapshot.children) {
                        val item = snap.getValue(ClassworkItem::class.java)
                        if (item != null) list.add(item)
                    }
                    classworks = list.reversed()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item { Text("POSTED WORK", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp) }

                if (classworks.isEmpty()) {
                    item { Text("No classwork created yet.", color = Color.Gray) }
                } else {
                    items(classworks) { work ->
                        val statusPart = if(work.allowSubmissions) "Submissions On" else "View Only"
                        val datePart = if (work.dueDate > 0) {
                            SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(work.dueDate))
                        } else {
                            "No Date"
                        }

                        val finalSubtitle = "${work.category} • $statusPart / Due $datePart"

                        DuoGenericCard(
                            title = work.title,
                            subtitle = finalSubtitle,
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            iconTint = themeColor,
                            onClick = { selectedClasswork = work }
                        )
                    }
                }
            }
            Box(modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)) {
                CustomColoredFAB(color = themeColor, onClick = { showAddDialog = true })
            }
        }

        // --- UPDATED ADD CLASSWORK DIALOG ---
        if (showAddDialog) {
            AdminAddClassworkDialog(
                themeColor = themeColor,
                onDismiss = { showAddDialog = false },
                onPost = { title, desc, cat, allow, dueDate ->
                    val db = FirebaseDatabase.getInstance().getReference("Classworks").child(subjectCode)
                    val key = db.push().key ?: return@AdminAddClassworkDialog

                    val item = ClassworkItem(
                        id = key,
                        title = title,
                        description = desc,
                        category = cat,
                        allowSubmissions = allow,
                        dueDate = dueDate,
                        timestamp = System.currentTimeMillis()
                    )
                    db.child(key).setValue(item)

                    // NOTIFICATION TRIGGER
                    notifyEnrollees(userId, subjectCode, "Assignment Due", "New work posted: $title", "work")

                    showAddDialog = false
                }
            )
        }
    } else {
        // --- DETAILS VIEW ---
        AdminClassworkDetails(
            subjectCode = subjectCode,
            work = selectedClasswork!!,
            themeColor = themeColor,
            onBack = { selectedClasswork = null }
        )
    }
}

// --- 2. Details View ---
@Composable
fun AdminClassworkDetails(subjectCode: String, work: ClassworkItem, themeColor: Color, onBack: () -> Unit) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // FETCH SUBMISSIONS
    var submissions by remember { mutableStateOf(listOf<SubmissionModel>()) }

    LaunchedEffect(work.id) {
        val db = FirebaseDatabase.getInstance().getReference("Submissions")
            .child(subjectCode).child(work.id)

        db.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<SubmissionModel>()
                for (snap in snapshot.children) {
                    val sub = snap.getValue(SubmissionModel::class.java)
                    if (sub != null) list.add(sub)
                }
                submissions = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    Column(modifier = Modifier.fillMaxSize().background(DFieldBg)) {
        Surface(shadowElevation = 4.dp, color = DWhite) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = DText) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(work.title, fontWeight = FontWeight.Bold, color = DText, fontSize = 18.sp, maxLines = 1)
                    Text(work.category, color = themeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Outlined.Delete, "Delete", tint = Color.Red)
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            item {
                Text("INSTRUCTIONS", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(work.description, color = DText, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))

                val fullDate = if(work.dueDate > 0) SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(work.dueDate)) else "No Date"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DateRange, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Due: $fullDate", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (work.allowSubmissions) {
                item {
                    Text("STUDENT SUBMISSIONS (${submissions.size})", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (submissions.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().background(DWhite, RoundedCornerShape(12.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No submissions yet.", color = Color.Gray)
                        }
                    }
                } else {
                    items(submissions) { sub ->
                        val timeStr = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(sub.timestamp))

                        val openSub = {
                            if (sub.type == "file") {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW)
                                    intent.setDataAndType(Uri.parse(sub.content), sub.mimeType)
                                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(sub.content))
                                    context.startActivity(browserIntent)
                                }
                            } else {
                                Toast.makeText(context, "Answer: ${sub.content}", Toast.LENGTH_LONG).show()
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .background(DWhite, RoundedCornerShape(12.dp))
                                .border(1.dp, DGray, RoundedCornerShape(12.dp))
                                .clickable { openSub() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Person, null, tint = DGray)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.studentName, fontWeight = FontWeight.Bold, color = DText)
                                Text("Submitted $timeStr", fontSize = 10.sp, color = Color.Gray)
                            }
                            if (sub.type == "file") {
                                Icon(Icons.Default.AttachFile, null, tint = themeColor)
                            } else {
                                Icon(Icons.Default.TextFields, null, tint = themeColor)
                            }
                        }
                    }
                }
            } else {
                item { Text("Submissions disabled.", color = Color.Gray, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic) }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Classwork?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure? This deletes all student submissions for this item.") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = Color.Red), onClick = {
                    val db = FirebaseDatabase.getInstance()
                    db.getReference("Classworks").child(subjectCode).child(work.id).removeValue()
                    db.getReference("Submissions").child(subjectCode).child(work.id).removeValue()

                    showDeleteConfirm = false
                    onBack()
                    Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                }) { Text("DELETE") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("CANCEL") } }
        )
    }
}

// --- 3. The Dialog (Must accept 5 args) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAddClassworkDialog(
    themeColor: Color,
    onDismiss: () -> Unit,
    onPost: (String, String, String, Boolean, Long) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Assignment") }
    var allowSubmissions by remember { mutableStateOf(true) }

    var dueDate by remember { mutableStateOf(System.currentTimeMillis()) }
    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, day ->
            calendar.set(year, month, day)
            dueDate = calendar.timeInMillis
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    var expanded by remember { mutableStateOf(false) }
    val categories = listOf("Assignment", "Project", "Quiz", "Material", "Exam", "Activity")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Classwork", fontWeight = FontWeight.Black, color = DText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DuoTextField(value = title, onValueChange = { title = it }, placeholder = "Title")
                DuoTextFieldAutoExpand(value = desc, onValueChange = { desc = it }, placeholder = "Instructions", modifier = Modifier.fillMaxWidth().height(100.dp))

                Text("Category", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        modifier = Modifier.fillMaxWidth().menuAnchor().background(DFieldBg, RoundedCornerShape(16.dp)).border(2.dp, DFieldBorder, RoundedCornerShape(16.dp)),
                        placeholder = { Text("Select or type category", color = Color.Gray, fontWeight = FontWeight.Bold) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                        shape = RoundedCornerShape(16.dp),
                        readOnly = true
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(DWhite)
                    ) {
                        categories.forEach { selectionOption ->
                            DropdownMenuItem(text = { Text(selectionOption, color = DText, fontWeight = FontWeight.Medium) }, onClick = { category = selectionOption; expanded = false })
                        }
                    }
                }

                Divider()
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { datePickerDialog.show() }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Due Date", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text(
                            text = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(dueDate)),
                            fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DText
                        )
                    }
                    Icon(Icons.Default.DateRange, null, tint = themeColor)
                }
                Divider()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowSubmissions, onCheckedChange = { allowSubmissions = it }, colors = CheckboxDefaults.colors(checkedColor = themeColor))
                    Text("Accept Submissions", fontSize = 14.sp, color = DText)
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (title.isNotEmpty()) onPost(title, desc, category, allowSubmissions, dueDate) }, colors = ButtonDefaults.buttonColors(containerColor = themeColor)) {
                Text("POST", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Color.Gray) } },
        containerColor = DWhite,
        shape = RoundedCornerShape(20.dp)
    )
}

// --- HELPER: ROBUST MIME TYPE DETECTION ---
fun getSmartMimeType(context: Context, uri: Uri): String {
    try {
        val mimeType = context.contentResolver.getType(uri)
        if (mimeType != null) return mimeType
        val extension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
        if (extension != null) {
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase())
                ?: "application/octet-stream"
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return "application/octet-stream"
}

@Composable
fun getFileIcon(mimeType: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when {
        mimeType.contains("pdf") -> Icons.Default.PictureAsPdf
        mimeType.contains("image") -> Icons.Default.Image
        mimeType.contains("video") -> Icons.Default.VideoFile
        mimeType.contains("audio") -> Icons.Default.AudioFile
        mimeType.contains("text") || mimeType.contains("doc") -> Icons.Default.Description
        else -> Icons.Default.InsertDriveFile
    }
}

// --- Tab 3: Files (UPDATED with Images & Uploads & FIXES) ---
@Composable
fun AdminFilesTab(subjectCode: String, themeColor: Color) {
    val context = LocalContext.current
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val scope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showUploadDialog by remember { mutableStateOf(false) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var folderToDelete by remember { mutableStateOf<String?>(null) }

    var filesInFolder by remember { mutableStateOf(listOf<FilesModel>()) }
    var customFolders by remember { mutableStateOf(listOf<String>()) }

    LaunchedEffect(subjectCode) {
        val db = FirebaseDatabase.getInstance().getReference("FolderNames").child(userId).child(subjectCode)
        db.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<String>()
                for (snap in snapshot.children) snap.key?.let { list.add(it) }
                customFolders = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null) {
            val db = FirebaseDatabase.getInstance().getReference("Files").child(userId).child(subjectCode).child(selectedCategory!!)
            db.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<FilesModel>()
                    for (snap in snapshot.children) { val file = snap.getValue(FilesModel::class.java); if (file != null) list.add(file) }
                    filesInFolder = list.reversed()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (selectedCategory == null) {
            val defaultCats = listOf("Learning Packets", "Submitted Files", "Media", "Links")
            val allCats = defaultCats + customFolders
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    item { Text("MANAGE RESOURCES", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp) }
                    items(allCats) { cat ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            DuoGenericCard(title = cat, subtitle = if(customFolders.contains(cat)) "Custom Folder" else "Tap to view", icon = Icons.Default.Folder, iconTint = themeColor, onClick = { selectedCategory = cat })
                            if (customFolders.contains(cat)) { IconButton(onClick = { folderToDelete = cat }, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)) { Icon(Icons.Outlined.Delete, "Delete", tint = Color.Red.copy(0.7f)) } }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
                Box(modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)) { CustomColoredFAB(color = themeColor, onClick = { showAddFolderDialog = true }) }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp).clickable { selectedCategory = null }) {
                    Icon(Icons.Default.ArrowBack, null, tint = DGrayShadow); Spacer(modifier = Modifier.width(8.dp)); Text(selectedCategory!!, fontWeight = FontWeight.Black, fontSize = 20.sp, color = DText)
                }

                if (filesInFolder.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No files yet.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filesInFolder) { file ->
                            val isImage = file.type.startsWith("image/")

                            val openFile = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW)
                                    intent.setDataAndType(Uri.parse(file.link), file.type)
                                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                } catch (e: ActivityNotFoundException) {
                                    try {
                                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(file.link))
                                        browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(browserIntent)
                                    } catch (e2: Exception) {
                                        Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot open file", Toast.LENGTH_SHORT).show()
                                }
                            }

                            if (isImage) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(DFieldBg)
                                        .border(2.dp, DFieldBorder, RoundedCornerShape(16.dp))
                                        .clickable { openFile() }
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(file.link)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Image Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .background(Color.LightGray)
                                    )
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Image, null, tint = themeColor)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(file.title, fontWeight = FontWeight.Bold, color = DText, maxLines = 1)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DFieldBg, RoundedCornerShape(12.dp))
                                        .border(1.dp, DFieldBorder, RoundedCornerShape(12.dp))
                                        .clickable { openFile() }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(getFileIcon(file.type), null, tint = themeColor)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(file.title, fontWeight = FontWeight.Bold, color = DText)
                                        Text(
                                            text = file.type.substringAfterLast("/").uppercase(),
                                            fontSize = 10.sp,
                                            color = Color.Gray,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)) { CustomColoredFAB(color = themeColor, onClick = { showUploadDialog = true }) }
        }
    }

    // --- UPDATED UPLOAD DIALOG WITH NOTIFICATIONS ---
    if (showUploadDialog && selectedCategory != null) {
        AdminAddFileDialog(
            themeColor = themeColor,
            forcedCategory = selectedCategory!!,
            onDismiss = { showUploadDialog = false },
            onUpload = { title, category, uri ->
                showUploadDialog = false
                Toast.makeText(context, "Uploading...", Toast.LENGTH_SHORT).show()

                scope.launch(Dispatchers.IO) {
                    try {
                        val inputStream = context.contentResolver.openInputStream(uri)
                        val bytes = inputStream?.readBytes()
                        inputStream?.close()

                        if (bytes != null) {
                            val safeTitle = title.replace(Regex("[^a-zA-Z0-9.-]"), "_")
                            val fileName = "${System.currentTimeMillis()}_$safeTitle"

                            val downloadUrl = uploadFileToSupabase(bytes, fileName)
                            val smartMimeType = getSmartMimeType(context, uri)

                            val db = FirebaseDatabase.getInstance().getReference("Files")
                                .child(userId).child(subjectCode).child(category)
                            val key = db.push().key

                            if (key != null) {
                                val file = FilesModel(key, title, downloadUrl, smartMimeType, System.currentTimeMillis())
                                db.child(key).setValue(file)

                                // NOTIFICATION TRIGGER
                                notifyEnrollees(userId, subjectCode, "New Resource", "File uploaded: $title", "file")

                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Uploaded!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
    }

    if (showAddFolderDialog) {
        AdminAddFolderDialog(themeColor = themeColor, onDismiss = { showAddFolderDialog = false }, onCreate = { folderName ->
            FirebaseDatabase.getInstance().getReference("FolderNames").child(userId).child(subjectCode).child(folderName).setValue(true)
            showAddFolderDialog = false
        })
    }

    if (folderToDelete != null) {
        AlertDialog(onDismissRequest = { folderToDelete = null }, title = { Text("Delete Folder?", fontWeight = FontWeight.Black, color = DText) }, text = { Text("Permanently delete '${folderToDelete}' and all files inside it?", color = Color.Gray) }, confirmButton = { Button(onClick = { val folderName = folderToDelete!!; val db = FirebaseDatabase.getInstance(); db.getReference("FolderNames").child(userId).child(subjectCode).child(folderName).removeValue(); db.getReference("Files").child(userId).child(subjectCode).child(folderName).removeValue(); folderToDelete = null; Toast.makeText(context, "Folder deleted", Toast.LENGTH_SHORT).show() }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red), shape = RoundedCornerShape(12.dp)) { Text("DELETE", fontWeight = FontWeight.Bold) } }, dismissButton = { TextButton(onClick = { folderToDelete = null }) { Text("CANCEL", color = Color.Gray) } }, containerColor = DWhite, shape = RoundedCornerShape(20.dp))
    }
}

// Updated UI for Add File Dialog
@Composable
fun AdminAddFileDialog(
    themeColor: Color,
    forcedCategory: String,
    onDismiss: () -> Unit,
    onUpload: (String, String, Uri) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    val launcher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? -> selectedUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Upload to $forcedCategory", fontWeight = FontWeight.Black, color = DText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DuoTextField(value = title, onValueChange = { title = it }, placeholder = "File Title")
                DuoButton(
                    text = if (selectedUri == null) "CHOOSE FILE" else "FILE SELECTED",
                    backgroundColor = if (selectedUri == null) DGray else DGreen,
                    shadowColor = if (selectedUri == null) DGrayShadow else Color(0xFF46A302),
                    textColor = if (selectedUri == null) DText else DWhite,
                    onClick = { launcher.launch("*/*") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotEmpty() && selectedUri != null) onUpload(title, forcedCategory, selectedUri!!) },
                colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                shape = RoundedCornerShape(12.dp)
            ) { Text("UPLOAD", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Color.Gray) } },
        containerColor = DWhite,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun AdminAddFolderDialog(themeColor: Color, onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("New Folder", fontWeight = FontWeight.Black, color = DText) },
        text = { DuoTextField(value = name, onValueChange = { name = it }, placeholder = "Folder Name") },
        confirmButton = { Button(onClick = { if (name.isNotBlank()) onCreate(name) }, colors = ButtonDefaults.buttonColors(containerColor = themeColor), shape = RoundedCornerShape(12.dp)) { Text("CREATE", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Color.Gray) } }, containerColor = DWhite, shape = RoundedCornerShape(20.dp)
    )
}

// --- Tab 4: Chat ---
@Composable
fun AdminChatTab(subjectCode: String, primaryColor: Color) {
    var selectedStudentId by remember { mutableStateOf<String?>(null) }
    var selectedStudentName by remember { mutableStateOf("") }
    BackHandler(enabled = selectedStudentId != null) { selectedStudentId = null }
    if (selectedStudentId == null) {
        AdminChatInbox(subjectCode, primaryColor) { sid, sname -> selectedStudentId = sid; selectedStudentName = sname }
    } else {
        AdminChatConversation(subjectCode, selectedStudentId!!, selectedStudentName, primaryColor) { selectedStudentId = null }
    }
}

data class ChatInboxItem(val studentId: String, val studentName: String, val lastMessage: String, val timestamp: Long)

@Composable
fun AdminChatInbox(subjectCode: String, primaryColor: Color, onSelectStudent: (String, String) -> Unit) {
    val adminId = FirebaseAuth.getInstance().currentUser?.uid ?: return
    var inboxItems by remember { mutableStateOf(listOf<ChatInboxItem>()) }
    LaunchedEffect(subjectCode) {
        val db = FirebaseDatabase.getInstance()
        val convoRef = db.getReference("CHANNELS").child(subjectCode)
        val rosterRef = db.getReference("SubjectEnrollees").child(adminId).child(subjectCode)
        convoRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = mutableListOf<ChatInboxItem>()
                val totalChats = snapshot.childrenCount.toInt()
                var processed = 0
                if (totalChats == 0) inboxItems = emptyList()
                for (studentSnap in snapshot.children) {
                    val studentId = studentSnap.key ?: continue
                    val lastMsgQuery = studentSnap.ref.orderByKey().limitToLast(1)
                    lastMsgQuery.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(msgSnap: DataSnapshot) {
                            var lastMsgText = "No messages"; var time = 0L
                            for (m in msgSnap.children) { val msgModel = m.getValue(MessageModel::class.java); lastMsgText = msgModel?.message ?: "Message"; time = msgModel?.timestamp ?: 0L }
                            rosterRef.child(studentId).child("fullName").get().addOnSuccessListener { nameSnap ->
                                val name = nameSnap.value?.toString() ?: "Unknown Student"
                                items.add(ChatInboxItem(studentId, name, lastMsgText, time))
                                processed++
                                if (processed >= totalChats) inboxItems = items.sortedByDescending { it.timestamp }
                            }
                        }
                        override fun onCancelled(error: DatabaseError) {}
                    })
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("MESSAGES", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp) }
        if (inboxItems.isEmpty()) item { Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { Text("No messages yet.", color = Color.Gray) } }
        else { items(inboxItems) { item -> DuoGenericCard(title = item.studentName, subtitle = item.lastMessage, icon = Icons.Default.Person, iconTint = primaryColor, onClick = { onSelectStudent(item.studentId, item.studentName) }) } }
    }
}

// --- UPDATED CHAT CONVERSATION WITH NOTIFICATIONS ---
@Composable
fun AdminChatConversation(subjectCode: String, studentId: String, studentName: String, primaryColor: Color, onBack: () -> Unit) {
    val user = FirebaseAuth.getInstance().currentUser
    var messages by remember { mutableStateOf(listOf<MessageModel>()) }
    var inputText by remember { mutableStateOf("") }
    val dbRef = FirebaseDatabase.getInstance().getReference("CHANNELS").child(subjectCode).child(studentId)

    LaunchedEffect(studentId) {
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<MessageModel>()
                for (snap in snapshot.children) { val msg = snap.getValue(MessageModel::class.java); if (msg != null) { list.add(msg); if (msg.senderId != user?.uid && !msg.seen) snap.ref.child("seen").setValue(true) } }
                messages = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    Column(modifier = Modifier.fillMaxSize().background(DFieldBg)) {
        Surface(shadowElevation = 4.dp, color = DWhite) { Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = DText) }; Column { Text(studentName, fontWeight = FontWeight.Bold, color = DText, fontSize = 16.sp); Text("Private Conversation", color = Color.Gray, fontSize = 12.sp) } } }
        LazyColumn(modifier = Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(messages) { msg ->
                val isMe = msg.senderId == user?.uid
                val timeString = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(msg.timestamp))
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = if (isMe) Alignment.End else Alignment.Start) {
                    Box(modifier = Modifier.background(color = if (isMe) primaryColor else DWhite, shape = RoundedCornerShape(12.dp)).padding(12.dp)) { Text(text = msg.message, color = if (isMe) DWhite else DText) }
                    Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(timeString, fontSize = 10.sp, color = Color.Gray); if (isMe) { Spacer(modifier = Modifier.width(4.dp)); Text(if (msg.seen) "Seen" else "Sent", fontSize = 10.sp, color = if(msg.seen) primaryColor else Color.Gray, fontWeight = FontWeight.Bold) } }
                }
            }
        }
        Surface(color = DWhite, shadowElevation = 16.dp) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f).background(DFieldBg, RoundedCornerShape(20.dp)),
                    placeholder = { Text("Reply...") },
                    shape = RoundedCornerShape(20.dp),
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = primaryColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = {
                    if (inputText.isNotBlank() && user != null) {
                        val key = dbRef.push().key ?: return@IconButton
                        val msg = MessageModel(key, user.uid, inputText, System.currentTimeMillis(), false)
                        dbRef.child(key).setValue(msg)

                        // NOTIFICATION TRIGGER
                        notifyStudent(studentId, subjectCode, "New Message", "Instructor sent you a message.")

                        inputText = ""
                    }
                }, modifier = Modifier.background(primaryColor, CircleShape)) { Icon(Icons.Default.Send, null, tint = DWhite) }
            }
        }
    }
}

// --- Tab 5: People ---
@Composable
fun AdminPeopleTab(subjectCode: String, themeColor: Color) {
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val context = LocalContext.current
    var students by remember { mutableStateOf(listOf<StudentItem>()) }
    var studentToUnenroll by remember { mutableStateOf<StudentItem?>(null) }
    LaunchedEffect(subjectCode) {
        val db = FirebaseDatabase.getInstance().getReference("SubjectEnrollees").child(userId).child(subjectCode)
        db.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<StudentItem>()
                for (snap in snapshot.children) { val uid = snap.key ?: continue; val name = snap.child("fullName").value?.toString() ?: "Student"; val email = snap.child("email").value?.toString() ?: "No Email"; list.add(StudentItem(uid, name, email)) }
                students = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { Text("CLASS ROSTER", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp) }
            if (students.isEmpty()) { item { Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Text("No students enrolled yet.", color = Color.Gray, fontWeight = FontWeight.Bold) } } }
            else { items(students) { student -> StudentCard(student, themeColor) { studentToUnenroll = student } } }
        }
    }
    if (studentToUnenroll != null) { AlertDialog(onDismissRequest = { studentToUnenroll = null }, title = { Text("Unenroll Student?", fontWeight = FontWeight.Black, color = DText) }, text = { Text("Are you sure you want to remove ${studentToUnenroll!!.name}?", color = Color.Gray) }, confirmButton = { Button(onClick = { unenrollStudent(context, userId, subjectCode, studentToUnenroll!!.uid) { studentToUnenroll = null } }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("REMOVE", fontWeight = FontWeight.Bold) } }, dismissButton = { TextButton(onClick = { studentToUnenroll = null }) { Text("CANCEL", color = Color.Gray) } }, containerColor = DWhite, shape = RoundedCornerShape(20.dp)) }
}

@Composable fun StudentCard(student: StudentItem, themeColor: Color, onUnenroll: () -> Unit) { Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.TopCenter) { Surface(modifier = Modifier.fillMaxSize().padding(top = 4.dp), color = DGrayShadow, shape = RoundedCornerShape(16.dp)) {}; Surface(modifier = Modifier.fillMaxWidth().height(96.dp).border(2.dp, DGray, RoundedCornerShape(16.dp)), color = DWhite, shape = RoundedCornerShape(16.dp)) { Row(modifier = Modifier.padding(horizontal = 20.dp).fillMaxSize(), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Person, null, tint = themeColor, modifier = Modifier.size(32.dp)); Spacer(modifier = Modifier.width(16.dp)); Column(modifier = Modifier.weight(1f)) { Text(student.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DText); Text(student.email, fontSize = 12.sp, color = Color.Gray) }; IconButton(onClick = onUnenroll) { Icon(Icons.Outlined.Delete, "Unenroll", tint = Color.Red.copy(alpha = 0.6f)) } } } } }
fun unenrollStudent(context: Context, adminId: String, subjectCode: String, studentId: String, onComplete: () -> Unit) { val db = FirebaseDatabase.getInstance(); db.getReference("admins").child(adminId).child("subjects").orderByChild("code").equalTo(subjectCode).addListenerForSingleValueEvent(object : ValueEventListener { override fun onDataChange(snapshot: DataSnapshot) { for (child in snapshot.children) { val subjectId = child.key ?: continue; db.getReference("Users").child(studentId).child("enrolledSubjects").child(subjectId).removeValue() }; db.getReference("SubjectEnrollees").child(adminId).child(subjectCode).child(studentId).removeValue(); db.getReference("CHANNELS").child(subjectCode).child(studentId).removeValue(); Toast.makeText(context, "Student removed", Toast.LENGTH_SHORT).show(); onComplete() }; override fun onCancelled(error: DatabaseError) { onComplete() } }) }
@Composable fun CustomColoredFAB(color: Color, onClick: () -> Unit) { val interactionSource = remember { MutableInteractionSource() }; val isPressed by interactionSource.collectIsPressedAsState(); val offset = if (isPressed) 4.dp else 0.dp; Box(modifier = Modifier.size(64.dp).clickable(interactionSource = interactionSource, indication = null, onClick = onClick), contentAlignment = Alignment.TopCenter) { Surface(modifier = Modifier.fillMaxSize().padding(top = 6.dp), color = color.copy(alpha = 0.6f), shape = CircleShape) {}; Surface(modifier = Modifier.fillMaxSize().padding(bottom = 6.dp).offset(y = offset), color = color, shape = CircleShape) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, null, tint = DWhite, modifier = Modifier.size(32.dp)) } } } }
@Composable fun DuoPostDialog(title: String, themeColor: Color, showExtraField: Boolean = false, extraPlaceholder: String = "", onDismiss: () -> Unit, onPost: (String, String, String) -> Unit) { var t by remember { mutableStateOf("") }; var b by remember { mutableStateOf("") }; var extra by remember { mutableStateOf("") }; AlertDialog(onDismissRequest = onDismiss, title = { Text(title, fontWeight = FontWeight.Black, color = DText) }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { DuoTextField(value = t, onValueChange = { t = it }, placeholder = "Title"); DuoTextFieldAutoExpand(value = b, onValueChange = { b = it }, placeholder = "Details / Link", modifier = Modifier.fillMaxWidth().height(100.dp)); if (showExtraField) DuoTextField(value = extra, onValueChange = { extra = it }, placeholder = extraPlaceholder) } }, confirmButton = { Button(onClick = { if(t.isNotEmpty()) onPost(t, b, extra) }, colors = ButtonDefaults.buttonColors(containerColor = themeColor)) { Text("POST") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Color.Gray) } }, containerColor = DWhite, shape = RoundedCornerShape(20.dp)) }

// --- NOTIFICATION HELPER FUNCTIONS ---

fun notifyEnrollees(adminId: String, subjectCode: String, title: String, body: String, type: String) {
    val db = FirebaseDatabase.getInstance()
    val enrolleesRef = db.getReference("SubjectEnrollees").child(adminId).child(subjectCode)

    enrolleesRef.addListenerForSingleValueEvent(object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            // 1. Loop through all students enrolled in this subject
            for (studentSnap in snapshot.children) {
                val studentId = studentSnap.key ?: continue

                // 2. Push a notification to THIS student's personal node
                val notifRef = db.getReference("UserNotifications").child(studentId).push()
                val notif = NotificationModel(
                    id = notifRef.key ?: "",
                    title = title,
                    body = body,
                    type = type,
                    timestamp = System.currentTimeMillis(),
                    subjectCode = subjectCode
                )
                notifRef.setValue(notif)
            }
        }
        override fun onCancelled(error: DatabaseError) {}
    })
}

// Special helper for 1-on-1 Chat notifications
fun notifyStudent(studentId: String, subjectCode: String, title: String, body: String) {
    val db = FirebaseDatabase.getInstance()
    val notifRef = db.getReference("UserNotifications").child(studentId).push()
    val notif = NotificationModel(
        id = notifRef.key ?: "",
        title = title,
        body = body,
        type = "chat",
        timestamp = System.currentTimeMillis(),
        subjectCode = subjectCode
    )
    notifRef.setValue(notif)
}