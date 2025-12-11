package com.example.myapplication2

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Task
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication2.DuoGenericCard
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.layout.ContentScale
import android.net.Uri
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.TextFields
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
class ActivityClassroom : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))

        val subjectCode = intent.getStringExtra("subjectCode") ?: ""
        val subjectId = intent.getStringExtra("subjectId") ?: ""
        val adminId = intent.getStringExtra("adminId") ?: ""
        val subjectColorHex = intent.getStringExtra("subjectColor") ?: "#1CB0F6"
        val subjectDescription = intent.getStringExtra("subjectDescription") ?: "Course View"

        setContent {
            DuoStudentClassroom(
                subjectCode,
                subjectId,
                adminId,
                subjectColorHex,
                subjectDescription,
                onBack = { finish() }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DuoStudentClassroom(
    subjectCode: String,
    subjectId: String,
    adminId: String,
    colorHex: String,
    description: String,
    onBack: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val tabs = listOf("Announce", "Work", "Files", "Chat")
    val context = LocalContext.current
    var showUnenrollDialog by remember { mutableStateOf(false) }
    var instructorName by remember { mutableStateOf("") }

    val subjectColor = try { Color(android.graphics.Color.parseColor(colorHex)) } catch(e: Exception) { DBlue }

    // Fetch Instructor Name
    LaunchedEffect(adminId) {
        if (adminId.isNotEmpty()) {
            FirebaseDatabase.getInstance().getReference("admins").child(adminId).child("fullName").get()
                .addOnSuccessListener { snapshot ->
                    instructorName = snapshot.value?.toString() ?: "Instructor"
                }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(DWhite)) {

        // --- Header ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(subjectColor)
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            ) {
                // Top Row (Back & Unenroll)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.Black.copy(0.1f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.ArrowBack, null, tint = DWhite)
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Unenroll Button
                    IconButton(
                        onClick = { showUnenrollDialog = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Outlined.Delete, "Unenroll", tint = DWhite)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Subject Info & Instructor Name Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Side: Subject Details
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subjectCode,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = DWhite
                        )
                        Text(
                            text = description.uppercase(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = DWhite.copy(alpha = 0.8f),
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Right Side: Instructor Name
                    if (instructorName.isNotEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                text = "INSTRUCTOR",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = DWhite.copy(alpha = 0.7f),
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = instructorName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = DWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // --- Tabs ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val selected = pagerState.currentPage == index
                val bgColor = if (selected) subjectColor else DWhite
                val textColor = if (selected) DWhite else DText
                val border = if (selected) subjectColor else DGray

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .border(2.dp, border, RoundedCornerShape(12.dp))
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = title, fontWeight = FontWeight.Bold, color = textColor, fontSize = 12.sp)
                }
            }
        }

        // --- Pager Content ---
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Top
        ) { page ->
            when (page) {
                0 -> StudentAnnouncementTab(subjectCode, adminId, subjectColor)
                1 -> StudentClassworkTab(subjectCode, adminId, subjectColor)
                2 -> StudentFilesTab(subjectCode, adminId, subjectColor)
                3 -> QATab(subjectCode, subjectColor)
            }
        }
    }

    // --- Unenroll Dialog ---
    if (showUnenrollDialog) {
        AlertDialog(
            onDismissRequest = { showUnenrollDialog = false },
            title = { Text("Unenroll Course?", fontWeight = FontWeight.Black, color = DText) },
            text = { Text("Are you sure you want to remove $subjectCode from your list? You will lose access to materials.", color = Color.Gray) },
            confirmButton = {
                Button(
                    onClick = {
                        val userId = FirebaseAuth.getInstance().currentUser?.uid
                        if (userId != null && subjectId.isNotEmpty()) {
                            FirebaseDatabase.getInstance().getReference("Users")
                                .child(userId)
                                .child("enrolledSubjects")
                                .child(subjectId)
                                .removeValue()
                                .addOnSuccessListener {
                                    Toast.makeText(context, "Unenrolled successfully", Toast.LENGTH_SHORT).show()
                                    showUnenrollDialog = false
                                    onBack()
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("UNENROLL", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnenrollDialog = false }) {
                    Text("CANCEL", color = Color.Gray, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = DWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

// ... (Announcement Tab) ...
@Composable
fun StudentAnnouncementTab(subjectCode: String, adminId: String, themeColor: Color) {
    var announcements by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    LaunchedEffect(Unit) {
        if (adminId.isNotEmpty()) {
            val db = FirebaseDatabase.getInstance().getReference("Announcements").child(adminId).child(subjectCode)
            db.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<Pair<String, String>>()
                    for (snap in snapshot.children) {
                        val title = snap.child("title").value.toString(); val body = snap.child("body").value.toString()
                        list.add(title to body)
                    }
                    announcements = list.reversed()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (announcements.isEmpty()) {
            item {
                Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.NotificationsOff, null, tint = DGray, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No announcements yet", color = Color.Gray, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        else { items(announcements) { (title, body) -> DuoGenericCard(title = title, subtitle = body, icon = Icons.Default.Campaign, iconTint = themeColor) } }
    }
}

/// --- UPDATED STUDENT CLASSWORK TAB ---
@Composable
fun StudentClassworkTab(subjectCode: String, adminId: String, themeColor: Color) {
    var selectedWork by remember { mutableStateOf<ClassworkItem?>(null) }
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

    BackHandler(enabled = selectedWork != null) { selectedWork = null }

    if (selectedWork == null) {
        // --- LIST VIEW ---
        var classworks by remember { mutableStateOf(listOf<ClassworkItem>()) }
        var submittedWorkIds by remember { mutableStateOf(setOf<String>()) }

        LaunchedEffect(subjectCode) {
            val db = FirebaseDatabase.getInstance()

            // 1. Fetch Classworks
            db.getReference("Classworks").child(subjectCode).addValueEventListener(object : ValueEventListener {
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

            // 2. Fetch Student's Submissions (Path: subjectCode -> userId)
            // This ensures we know which items to show a checkmark for
            db.getReference("Submissions").child(subjectCode).child(userId)
                .addValueEventListener(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val ids = mutableSetOf<String>()
                        for (snap in snapshot.children) {
                            // snapshot.key is the workId
                            snap.key?.let { ids.add(it) }
                        }
                        submittedWorkIds = ids
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Text("ASSIGNED WORK", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp) }
            if (classworks.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.Task, null, tint = DGray, modifier = Modifier.size(64.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("No classwork assigned.", color = Color.Gray, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                items(classworks) { work ->
                    val isDone = submittedWorkIds.contains(work.id)
                    // If due date is 0 (not set), treat as never late. Otherwise check time.
                    val isLate = if(work.dueDate > 0) System.currentTimeMillis() > work.dueDate else false

                    // Status Icons
                    val statusIcon = if (isDone) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.Assignment
                    val iconColor = if (isDone) DGreen else themeColor

                    // Format Subtitle
                    val datePart = if(work.dueDate > 0) SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(work.dueDate)) else "No Due Date"
                    val subText = if(isDone) "Submitted" else "Due $datePart"

                    DuoGenericCard(
                        title = work.title,
                        subtitle = "${work.category} • $subText",
                        icon = statusIcon,
                        iconTint = iconColor,
                        onClick = { selectedWork = work }
                    )
                }
            }
        }
    } else {
        // --- DETAILS VIEW ---
        StudentClassworkDetails(
            subjectCode = subjectCode,
            work = selectedWork!!,
            themeColor = themeColor,
            onBack = { selectedWork = null }
        )
    }
}

@Composable
fun StudentClassworkDetails(subjectCode: String, work: ClassworkItem, themeColor: Color, onBack: () -> Unit) {
    val context = LocalContext.current
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val scope = rememberCoroutineScope()

    var showSubmitDialog by remember { mutableStateOf(false) }
    var existingSubmission by remember { mutableStateOf<SubmissionModel?>(null) }
    var studentName by remember { mutableStateOf("Student") }

    // 1. Fetch Name
    LaunchedEffect(userId) {
        FirebaseDatabase.getInstance().getReference("Users").child(userId).child("fullName").get().addOnSuccessListener {
            studentName = it.value?.toString() ?: "Student"
        }
    }

    // 2. CHECK SUBMISSION (Fixed Path: Subject -> Work -> User)
    LaunchedEffect(work.id) {
        val db = FirebaseDatabase.getInstance().getReference("Submissions")
            .child(subjectCode).child(work.id).child(userId) // <--- FIXED PATH
        db.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                existingSubmission = snapshot.getValue(SubmissionModel::class.java)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    val isLate = if (work.dueDate > 0) System.currentTimeMillis() > work.dueDate else false
    val isSubmitted = existingSubmission != null

    Column(modifier = Modifier.fillMaxSize().background(DFieldBg)) {
        // Header
        Surface(shadowElevation = 4.dp, color = DWhite) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = DText) }
                Column {
                    Text(work.title, fontWeight = FontWeight.Bold, color = DText, fontSize = 18.sp)
                    Text(work.category, color = themeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(modifier = Modifier.weight(1f).padding(16.dp)) {
            Text("INSTRUCTIONS", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(work.description, color = DText, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(12.dp))

            if(work.dueDate > 0) {
                val fullDate = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault()).format(Date(work.dueDate))
                Text("Due: $fullDate", color = if (isLate && !isSubmitted) Color.Red else Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.weight(1f))

            // --- SUBMISSION STATUS ---
            if (isSubmitted) {
                // CONTAINER DISPLAYING SUBMITTED WORK
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DGreen.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .border(1.dp, DGreen, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = DGreen, modifier = Modifier.size(48.dp))
                    Text("Work Submitted", color = DGreen, fontWeight = FontWeight.Bold)

                    if (existingSubmission?.type == "file") {
                        Text("File: ${existingSubmission?.fileName}", fontSize = 12.sp, color = DText, maxLines = 1)
                    } else {
                        Text("Text response sent.", fontSize = 12.sp, color = DText)
                    }

                    if (!isLate) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showSubmitDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DGreen),
                            border = BorderStroke(1.dp, DGreen), // Ensure BorderStroke import exists
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("EDIT / RESUBMIT", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // NOT SUBMITTED BUTTONS
                if (work.allowSubmissions) {
                    if (isLate) {
                        DuoButton("DUE DATE PASSED", Color.Gray, DGrayShadow, DWhite, onClick = { Toast.makeText(context, "Closed", Toast.LENGTH_SHORT).show() })
                    } else {
                        DuoButton("ADD WORK", themeColor, themeColor.copy(alpha = 0.7f), DWhite, onClick = { showSubmitDialog = true })
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No submission required", color = Color.Gray, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        StudentSubmitDialog(
            themeColor = themeColor,
            onDismiss = { showSubmitDialog = false },
            onSubmit = { type, content, fileName ->
                scope.launch {
                    // SAVE PATH: Subject -> Work -> User (Matches Read Path)
                    val db = FirebaseDatabase.getInstance().getReference("Submissions")
                        .child(subjectCode).child(work.id).child(userId)

                    val submission = SubmissionModel(userId, studentName, type, content, fileName, System.currentTimeMillis())
                    db.setValue(submission)
                    showSubmitDialog = false
                    Toast.makeText(context, "Work Submitted!", Toast.LENGTH_SHORT).show()
                }
            },
            onUploadFile = { uri, name ->
                scope.launch(Dispatchers.IO) {
                    try {
                        val inputStream = context.contentResolver.openInputStream(uri)
                        val bytes = inputStream?.readBytes()
                        inputStream?.close()

                        if (bytes != null) {
                            val uniqueName = "${System.currentTimeMillis()}_$name"
                            val url = uploadFileToSupabase(bytes, uniqueName) // Helper from Utils

                            val db = FirebaseDatabase.getInstance().getReference("Submissions")
                                .child(subjectCode).child(work.id).child(userId)

                            val smartMime = getSmartMimeType(context, uri) // Helper from Utils
                            val submission = SubmissionModel(userId, studentName, "file", url, name, System.currentTimeMillis(), smartMime)
                            db.setValue(submission)

                            withContext(Dispatchers.Main) {
                                showSubmitDialog = false
                                Toast.makeText(context, "File Submitted!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) { Toast.makeText(context, "Upload Failed", Toast.LENGTH_SHORT).show() }
                    }
                }
            }
        )
    }
}

// --- SUBMISSION DIALOG ---
@Composable
fun StudentSubmitDialog(
    themeColor: Color,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit,
    onUploadFile: (Uri, String) -> Unit
) {
    var mode by remember { mutableStateOf("select") }
    var textResponse by remember { mutableStateOf("") }
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            // Get simplified filename (optional: use a helper to get real name)
            onUploadFile(uri, "Attached File")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Work", fontWeight = FontWeight.Bold, color = DText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (mode == "select") {
                    OutlinedButton(
                        onClick = { launcher.launch("*/*") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AttachFile, null, tint = DText)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload File", color = DText)
                    }
                    OutlinedButton(
                        onClick = { mode = "text" },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.TextFields, null, tint = DText)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Write Response", color = DText)
                    }
                } else if (mode == "text") {
                    DuoTextFieldAutoExpand(
                        value = textResponse,
                        onValueChange = { textResponse = it },
                        placeholder = "Type your answer here...",
                        modifier = Modifier.fillMaxWidth().height(150.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (mode == "text") {
                Button(
                    onClick = { if(textResponse.isNotBlank()) onSubmit("text", textResponse, "Text Response") },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("SUBMIT", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Color.Gray) } },
        containerColor = DWhite,
        shape = RoundedCornerShape(20.dp)
    )
}
//end of student classworktab//
@Composable
fun StudentFilesTab(subjectCode: String, adminId: String, themeColor: Color) {
    val context = LocalContext.current

    // State for navigation (Folder -> Files)
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    // Data lists
    var filesInFolder by remember { mutableStateOf(listOf<FilesModel>()) }
    var customFolders by remember { mutableStateOf(listOf<String>()) }

    // 1. Fetch Folder Names (Created by Admin)
    LaunchedEffect(subjectCode, adminId) {
        if (adminId.isNotEmpty()) {
            val db = FirebaseDatabase.getInstance().getReference("FolderNames").child(adminId).child(subjectCode)
            db.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<String>()
                    for (snap in snapshot.children) { snap.key?.let { list.add(it) } }
                    customFolders = list
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }
    }

    // 2. Fetch Files inside a selected folder
    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null && adminId.isNotEmpty()) {
            val db = FirebaseDatabase.getInstance().getReference("Files")
                .child(adminId).child(subjectCode).child(selectedCategory!!)

            db.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<FilesModel>()
                    for (snap in snapshot.children) {
                        val file = snap.getValue(FilesModel::class.java)
                        if (file != null) list.add(file)
                    }
                    filesInFolder = list.reversed()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (selectedCategory == null) {
            // --- VIEW 1: FOLDER LIST ---
            val defaultCats = listOf("Learning Packets", "Submitted Files", "Media", "Links")
            val allCats = defaultCats + customFolders

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text("COURSE MATERIALS", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(top=16.dp))
                }
                items(allCats) { cat ->
                    DuoGenericCard(
                        title = cat,
                        subtitle = if (customFolders.contains(cat)) "Custom Folder" else "Tap to view",
                        // FIXED: Explicitly use Icons.Filled.Folder
                        icon = Icons.Filled.Folder,
                        iconTint = themeColor,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
        } else {
            // --- VIEW 2: FILE LIST ---
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                // Back Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 16.dp).clickable { selectedCategory = null }
                ) {
                    Icon(Icons.Default.ArrowBack, null, tint = DGray)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(selectedCategory!!, fontWeight = FontWeight.Black, fontSize = 20.sp, color = DText)
                }

                if (filesInFolder.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No files in this folder.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filesInFolder) { file ->
                            val isImage = file.type.startsWith("image/")

                            // Open File Logic
                            val openFile = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW)
                                    intent.setDataAndType(Uri.parse(file.link), file.type)
                                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot open file", Toast.LENGTH_SHORT).show()
                                }
                            }

                            if (isImage) {
                                // Image Card
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(DFieldBg)
                                        .border(2.dp, DFieldBorder, RoundedCornerShape(16.dp))
                                        .clickable { openFile() }
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(file.link).crossfade(true).build(),
                                        contentDescription = "Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(200.dp).background(Color.LightGray)
                                    )
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        // FIXED: Explicitly use Icons.Filled.Image
                                        Icon(Icons.Filled.Image, null, tint = themeColor)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(file.title, fontWeight = FontWeight.Bold, color = DText, maxLines = 1)
                                    }
                                }
                            } else {
                                // Standard File Card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DFieldBg, RoundedCornerShape(12.dp))
                                        .border(1.dp, DFieldBorder, RoundedCornerShape(12.dp))
                                        .clickable { openFile() }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // FIXED: Use local helper function to avoid conflicts
                                    Icon(getStudentFileIcon(file.type), null, tint = themeColor)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(file.title, fontWeight = FontWeight.Bold, color = DText)
                                        Text(file.type.substringAfterLast("/").uppercase(), fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- LOCAL HELPER FUNCTION FOR STUDENT VIEW ---
// Add this at the bottom of ActivityClassroom.kt so it doesn't conflict with Admin view
@Composable
fun getStudentFileIcon(mimeType: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when {
        mimeType.contains("pdf") -> Icons.Filled.PictureAsPdf
        mimeType.contains("image") -> Icons.Filled.Image
        mimeType.contains("video") -> Icons.Filled.VideoFile
        mimeType.contains("audio") -> Icons.Filled.AudioFile
        mimeType.contains("text") || mimeType.contains("doc") -> Icons.Filled.Description
        else -> Icons.Filled.InsertDriveFile
    }
}

// --- UPDATED CHAT TAB (Path Changed to CHANNELS) ---
@Composable
fun QATab(subjectCode: String, primaryColor: Color) {
    val user = FirebaseAuth.getInstance().currentUser ?: return
    var messages by remember { mutableStateOf(listOf<MessageModel>()) }
    var inputText by remember { mutableStateOf("") }

    // Path: CHANNELS -> SubjectCode -> StudentID
    val dbRef = FirebaseDatabase.getInstance().getReference("CHANNELS").child(subjectCode).child(user.uid)

    LaunchedEffect(subjectCode) {
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<MessageModel>()
                for (snap in snapshot.children) {
                    val msg = snap.getValue(MessageModel::class.java)
                    if (msg != null) {
                        list.add(msg)
                        // MARK AS SEEN: If I didn't send it, and it's not seen yet, mark it.
                        if (msg.senderId != user.uid && !msg.seen) {
                            snap.ref.child("seen").setValue(true)
                        }
                    }
                }
                messages = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    Column(modifier = Modifier.fillMaxSize().background(DFieldBg)) {
        LazyColumn(
            modifier = Modifier.weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp) // Slightly more space for timestamps
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Message your instructor directly.", color = Color.Gray, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(messages) { msg ->
                val isMe = msg.senderId == user.uid
                val timeString = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(msg.timestamp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                ) {
                    // Message Bubble
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isMe) primaryColor else DWhite,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = msg.message,
                            color = if (isMe) DWhite else DText,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Metadata Row (Time + Seen Status)
                    Row(
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = timeString,
                            fontSize = 10.sp,
                            color = Color.Gray
                        )

                        if (isMe) {
                            Spacer(modifier = Modifier.width(4.dp))
                            // Seen Indicator
                            if (msg.seen) {
                                Text("Seen", fontSize = 10.sp, color = primaryColor, fontWeight = FontWeight.Bold)
                            } else {
                                Text("Sent", fontSize = 10.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }

        // Input Area
        Surface(color = DWhite, shadowElevation = 8.dp) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f).background(DFieldBg, RoundedCornerShape(20.dp)),
                    placeholder = { Text("Type a message...") },
                    shape = RoundedCornerShape(20.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = primaryColor
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            val key = dbRef.push().key ?: return@IconButton
                            // Set seen = false initially
                            val msg = MessageModel(key, user.uid, inputText, System.currentTimeMillis(), false)
                            dbRef.child(key).setValue(msg)
                            inputText = ""
                        }
                    },
                    modifier = Modifier.background(primaryColor, CircleShape)
                ) {
                    Icon(Icons.Default.Send, "Send", tint = DWhite)
                }
            }
        }
    }
}
