package com.example.myapplication2

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.ArrowForwardIos
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        setContent {
            DuoClassroomApp()
        }
    }
}

@Composable
fun DuoClassroomApp() {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = DWhite) {
                Column(modifier = Modifier.padding(24.dp).statusBarsPadding()) {
                    Text("InnoClassroom", fontSize = 24.sp, fontWeight = FontWeight.Black, color = DBlue)
                    Spacer(modifier = Modifier.height(32.dp))

                    DrawerMenuButton("NOTES", Icons.Outlined.Edit, DText, DBlue) {
                        context.startActivity(Intent(context, NoteActivity::class.java))
                        scope.launch { drawerState.close() }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    DrawerMenuButton("CALENDAR", Icons.Outlined.CalendarMonth, DText, DBlue) {
                        context.startActivity(Intent(context, CalendarActivity::class.java))
                        scope.launch { drawerState.close() }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    DrawerMenuButton("LOGOUT", Icons.Outlined.Logout, Color.Red, Color.Red, Color.Red.copy(alpha = 0.2f)) {
                        showLogoutDialog = true; scope.launch { drawerState.close() }
                    }
                }
            }
        }
    ) {
        DuoMainScreen(
            onOpenDrawer = { scope.launch { drawerState.open() } },
            onShowAddDialog = { showAddSubjectDialog = true }
        )
    }

    if (showAddSubjectDialog) {
        DuoAddSubjectDialog(
            onDismiss = { showAddSubjectDialog = false },
            onSubjectAdded = {}
        )
    }

    if (showLogoutDialog) {
        DuoLogoutDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirmLogout = {
                context.startActivity(Intent(context, LandingActivity::class.java))
                (context as? ComponentActivity)?.finish()
            }
        )
    }
}

@Composable
fun DrawerMenuButton(text: String, icon: ImageVector, textColor: Color, iconColor: Color, borderColor: Color = DGray, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(56.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp), border = BorderStroke(2.dp, borderColor), color = Color.Transparent
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = iconColor)
            Spacer(modifier = Modifier.width(16.dp))
            Text(text, fontWeight = FontWeight.Bold, color = textColor, fontSize = 15.sp)
        }
    }
}

@Composable
fun DuoMainScreen(
    onOpenDrawer: () -> Unit,
    onShowAddDialog: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var subjectList by remember { mutableStateOf<List<SubjectItem>>(emptyList()) }

    LaunchedEffect(key1 = true) {
        loadUserSubjects { subjects -> subjectList = subjects }
    }

    Scaffold(
        containerColor = DWhite,
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            Column(modifier = Modifier.background(DWhite)) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenDrawer) { Icon(Icons.Default.Menu, null, tint = DGrayShadow, modifier = Modifier.size(32.dp)) }
                    Text("InnoClassroom", fontSize = 26.sp, fontWeight = FontWeight.Black, color = DBlue)
                    IconButton(onClick = { context.startActivity(Intent(context, NotificationActivity::class.java)) }) { Icon(Icons.Outlined.Notifications, null, tint = DGrayShadow, modifier = Modifier.size(32.dp)) }
                }
            }
        },
        floatingActionButton = { DuoFAB(onClick = onShowAddDialog) }
    ) { paddingValues ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { DuoTextField(value = searchQuery, onValueChange = { searchQuery = it }, placeholder = "Search...") }
            val filteredList = if (searchQuery.isEmpty()) subjectList else subjectList.filter { it.code.contains(searchQuery, true) }
            if (filteredList.isEmpty() && searchQuery.isNotEmpty()) item { Text("No courses found.", fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(16.dp)) }
            items(filteredList) { subject ->
                DuoUnitCard(subject) {
                    val intent = Intent(context, ActivityClassroom::class.java).apply {
                        putExtra("subjectCode", subject.code)
                        putExtra("subjectId", subject.subjectId)
                        putExtra("adminId", subject.adminId)
                        putExtra("subjectColor", subject.colorHex)
                        putExtra("subjectDescription", subject.description)
                    }
                    context.startActivity(intent)
                }
            }
            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }
}

// --- UPDATED CARD COMPONENT WITH OUTLINE ---
@Composable
fun DuoUnitCard(subject: SubjectItem, onClick: () -> Unit) {
    val cardColor = try { Color(android.graphics.Color.parseColor(subject.colorHex)) } catch(e: Exception) { DBlue }

    // 1. Shadow Color: Darker (70% brightness)
    val shadowColor = Color(
        red = (cardColor.red * 0.7f).coerceIn(0f, 1f),
        green = (cardColor.green * 0.7f).coerceIn(0f, 1f),
        blue = (cardColor.blue * 0.7f).coerceIn(0f, 1f),
        alpha = 1f
    )

    // 2. Border Color: Between Card and Shadow (85% brightness)
    val borderColor = Color(
        red = (cardColor.red * 0.85f).coerceIn(0f, 1f),
        green = (cardColor.green * 0.85f).coerceIn(0f, 1f),
        blue = (cardColor.blue * 0.85f).coerceIn(0f, 1f),
        alpha = 1f
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offset = if (isPressed) 2.dp else 0.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.TopCenter
    ) {
        // Shadow Layer (Darkest)
        Surface(
            modifier = Modifier.fillMaxSize().padding(top = 4.dp),
            color = shadowColor,
            shape = RoundedCornerShape(20.dp)
        ) {}

        // Face Layer (Card Color) with Outline (Border Color)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .offset(y = offset)
                // ADDED: Border with the intermediate color
                .border(2.dp, borderColor, RoundedCornerShape(20.dp)),
            color = cardColor,
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(modifier = Modifier.padding(horizontal = 20.dp).fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                // Icon Box
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        subject.code.take(1).uppercase(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(subject.code, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        subject.description.ifEmpty { "View Course" },
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Medium
                    )
                }

                Icon(
                    Icons.Rounded.ArrowForwardIos,
                    "Go",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun DuoAddSubjectDialog(onDismiss: () -> Unit, onSubjectAdded: () -> Unit) {
    var accessCode by remember { mutableStateOf("") }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join Course", fontWeight = FontWeight.Black, color = DText) },
        text = {
            DuoTextField(value = accessCode, onValueChange = { accessCode = it }, placeholder = "Enter Access Code")
        },
        confirmButton = {
            DuoButton("JOIN", DBlue, DBlueShadow, DWhite) {
                val trimmedCode = accessCode.trim()
                if (trimmedCode.isEmpty()) Toast.makeText(context, "Please enter an access code", Toast.LENGTH_SHORT).show()
                else validateAndAddSubject(context, trimmedCode) { success -> if (success) { onSubjectAdded(); onDismiss() } }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("CANCEL", fontWeight = FontWeight.Bold, color = Color.Gray) } },
        containerColor = DWhite, shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun DuoLogoutDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log out?", fontWeight = FontWeight.Black, color = DText) },
        confirmButton = { DuoButton("CONFIRM", DBlue, DBlueShadow, DWhite, onClick = onConfirmLogout) },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("CANCEL", fontWeight = FontWeight.Bold, color = Color.Gray) } },
        containerColor = DWhite, shape = RoundedCornerShape(20.dp)
    )
}

fun loadUserSubjects(onResult: (List<SubjectItem>) -> Unit) {
    val user = FirebaseAuth.getInstance().currentUser ?: return
    val dbUsers = FirebaseDatabase.getInstance().getReference("Users").child(user.uid).child("enrolledSubjects")
    dbUsers.addValueEventListener(object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            val list = mutableListOf<SubjectItem>()
            for (child in snapshot.children) {
                val code = child.child("code").value.toString()
                val subjectId = child.child("subjectId").value.toString()
                val adminId = child.child("adminId").value.toString()
                val color = child.child("color").value?.toString() ?: "#1CB0F6"
                val desc = child.child("description").value?.toString() ?: "No description"
                list.add(SubjectItem(code, subjectId, adminId, color, desc))
            }
            onResult(list)
        }
        override fun onCancelled(error: DatabaseError) {}
    })
}

fun validateAndAddSubject(context: android.content.Context, inputCode: String, onComplete: (Boolean) -> Unit) {
    val db = FirebaseDatabase.getInstance().getReference("admins")
    db.addListenerForSingleValueEvent(object : ValueEventListener {
        override fun onDataChange(adminsSnapshot: DataSnapshot) {
            var foundSubjectId: String? = null
            var foundAdminId: String? = null
            var foundColor: String? = null
            var foundDesc: String? = null
            var foundCourseCode: String? = null

            for (admin in adminsSnapshot.children) {
                for (subject in admin.child("subjects").children) {
                    val accessCode = subject.child("accessCode").value?.toString() ?: ""
                    val courseCode = subject.child("code").value?.toString() ?: ""

                    if (accessCode.equals(inputCode, ignoreCase = true)) {
                        foundSubjectId = subject.key
                        foundAdminId = admin.key
                        foundColor = subject.child("color").value?.toString() ?: "#1CB0F6"
                        foundDesc = subject.child("description").value?.toString() ?: "No description"
                        foundCourseCode = courseCode
                        break
                    }
                }
                if (foundSubjectId != null) break
            }

            if (foundSubjectId == null) {
                Toast.makeText(context, "Invalid Access Code", Toast.LENGTH_SHORT).show()
                onComplete(false)
                return
            }

            val currentUser = FirebaseAuth.getInstance().currentUser ?: return
            val studentId = currentUser.uid
            val userRef = FirebaseDatabase.getInstance().getReference("Users").child(studentId)

            userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(userSnapshot: DataSnapshot) {
                    val studentName = userSnapshot.child("fullName").value?.toString() ?: "Student"
                    val studentEmail = userSnapshot.child("email").value?.toString() ?: "No Email"

                    FirebaseDatabase.getInstance().getReference("SubjectEnrollees")
                        .child(foundAdminId!!)
                        .child(foundCourseCode!!)
                        .child(studentId)
                        .setValue(mapOf("uid" to studentId, "fullName" to studentName, "email" to studentEmail))

                    val subjectData = mapOf(
                        "adminId" to foundAdminId,
                        "subjectId" to foundSubjectId,
                        "code" to foundCourseCode,
                        "color" to foundColor,
                        "description" to foundDesc
                    )
                    userRef.child("enrolledSubjects").child(foundSubjectId!!)
                        .setValue(subjectData)
                        .addOnSuccessListener {
                            Toast.makeText(context, "Enrolled Successfully!", Toast.LENGTH_SHORT).show()
                            onComplete(true)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                            onComplete(false)
                        }
                }
                override fun onCancelled(error: DatabaseError) { onComplete(false) }
            })
        }
        override fun onCancelled(error: DatabaseError) { onComplete(false) }
    })
}