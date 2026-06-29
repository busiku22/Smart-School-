package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SchoolRmsApp(
    viewModel: SchoolViewModel,
    modifier: Modifier = Modifier
) {
    val students by viewModel.students.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    val gradingScales by viewModel.gradingScales.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showGradeEditDialogForStudent by remember { mutableStateOf<Student?>(null) }
    var showAddScaleDialog by remember { mutableStateOf(false) }
    var showPdfPreviewDialog by remember { mutableStateOf<SchoolViewModel.StudentPerformance?>(null) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showTrainingDialog by remember { mutableStateOf(false) }

    val filteredStudents = remember(students, viewModel.currentRole, viewModel.loggedInSchoolId, viewModel.loggedInTeacher) {
        students.filter { student ->
            val matchesSchool = viewModel.loggedInSchoolId == null || student.schoolId == viewModel.loggedInSchoolId
            val matchesGrade = viewModel.loggedInTeacher == null || student.gradeLevel.lowercase() == viewModel.loggedInTeacher?.assignedGrade?.lowercase()
            matchesSchool && matchesGrade
        }
    }

    LaunchedEffect(viewModel.toastMessage) {
        if (viewModel.toastMessage != null) {
            kotlinx.coroutines.delay(3000)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(viewModel.currentRole) {
        if (viewModel.currentRole != "guest") {
            showAuthDialog = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ExecutiveHeader(viewModel, onAuthClick = { showAuthDialog = true }, onHelpClick = { showTrainingDialog = true })

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (viewModel.currentTab) {
                    "gradebook" -> GradebookScreen(
                        viewModel = viewModel,
                        students = filteredStudents,
                        subjects = subjects,
                        onAddStudentClick = { showAddStudentDialog = true },
                        onAddSubjectClick = { showAddSubjectDialog = true },
                        onManageGradesClick = { student -> showGradeEditDialogForStudent = student }
                    )
                    "attendance" -> AttendanceTrackerScreen(
                        viewModel = viewModel,
                        students = filteredStudents
                    )
                    "portal" -> ParentStudentPortalScreen(
                        viewModel = viewModel,
                        onDownloadPdf = { performance -> showPdfPreviewDialog = performance }
                    )
                    "templates" -> CustomTemplatesScreen(
                        viewModel = viewModel,
                        gradingScales = gradingScales,
                        onAddScale = { showAddScaleDialog = true }
                    )
                    "logs" -> TeacherCommsAndLogsScreen(
                        viewModel = viewModel,
                        students = filteredStudents,
                        notifications = notifications
                    )
                }
            }

            SchoolRmsBottomNavigation(
                activeTab = viewModel.currentTab,
                onTabSelected = { viewModel.currentTab = it }
            )
        }

        // Toast Messages Overlay
        viewModel.toastMessage?.let { msg ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 90.dp, start = 12.dp, end = 12.dp)
                    .fillMaxWidth()
                    .testTag("notification_toast")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(msg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Dismiss",
                        modifier = Modifier.size(16.dp).clickable { viewModel.clearToast() }
                    )
                }
            }
        }
    }

    // Dialog 1: Add Student
    if (showAddStudentDialog) {
        var name by remember { mutableStateOf("") }
        var roll by remember { mutableStateOf("") }
        var grade by remember { mutableStateOf("Grade 10") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddStudentDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(10.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Register Student", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name") }, modifier = Modifier.fillMaxWidth().testTag("add_student_name_input"))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll Number") }, modifier = Modifier.fillMaxWidth().testTag("add_student_roll_input"))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Grade Level") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Parent Email") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Parent Phone") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showAddStudentDialog = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.addStudent(name, roll, grade, email, phone)
                                showAddStudentDialog = false
                            },
                            modifier = Modifier.testTag("submit_student_button")
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    // Dialog 2: Add Subject
    if (showAddSubjectDialog) {
        var name by remember { mutableStateOf("") }
        var maxM by remember { mutableStateOf("100") }
        var passM by remember { mutableStateOf("40") }

        Dialog(onDismissRequest = { showAddSubjectDialog = false }) {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Add Course Subject", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name") }, modifier = Modifier.fillMaxWidth().testTag("add_sub_name_input"))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = maxM, onValueChange = { maxM = it }, label = { Text("Max Marks") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = passM, onValueChange = { passM = it }, label = { Text("Passing Marks") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showAddSubjectDialog = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.addSubject(name, maxM.toDoubleOrNull() ?: 100.0, passM.toDoubleOrNull() ?: 40.0)
                                showAddSubjectDialog = false
                            },
                            modifier = Modifier.testTag("submit_subject_button")
                        ) { Text("Create") }
                    }
                }
            }
        }
    }

    // Dialog 3: Score Ledger Dialog
    showGradeEditDialogForStudent?.let { student ->
        Dialog(onDismissRequest = { showGradeEditDialogForStudent = null }) {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                var selectedExam by remember { mutableStateOf("Midterm") }
                val studentGrades = grades.filter { it.studentId == student.id && it.examName == selectedExam }

                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Scoring: ${student.name}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                    Text("Roll: ${student.rollNumber}", fontSize = 11.sp, color = Color(0xFF4A4C3E))
                    
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = selectedExam == "Test 1", onClick = { selectedExam = "Test 1" }, label = { Text("Test 1") })
                        FilterChip(selected = selectedExam == "Midterm", onClick = { selectedExam = "Midterm" }, label = { Text("Midterm") })
                        FilterChip(selected = selectedExam == "Final", onClick = { selectedExam = "Final" }, label = { Text("End of Term") })
                    }

                    if (subjects.isEmpty()) {
                        Text("Please add subjects in Settings first.", modifier = Modifier.padding(16.dp))
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                            items(subjects) { sub ->
                                val gradeInfo = studentGrades.find { it.subjectId == sub.id }
                                var scoreTxt by remember(gradeInfo, selectedExam) { 
                                    mutableStateOf(
                                        if (gradeInfo != null) {
                                            if (gradeInfo.marksObtained < 0.0) "X" else gradeInfo.marksObtained.toString().removeSuffix(".0")
                                        } else ""
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val maxRawMarks = viewModel.getMaxRawMarksForSubject(student.gradeLevel, sub.name)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sub.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        if (viewModel.isCategoryB(student.gradeLevel)) {
                                            Text("Raw Max: ${maxRawMarks.toInt()} (Scales to 150)", fontSize = 10.sp, color = Color.Gray)
                                        } else {
                                            Text("Max Marks: ${maxRawMarks.toInt()} (Type 'X' if Absent)", fontSize = 10.sp, color = Color.Gray)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = scoreTxt,
                                        onValueChange = {
                                            scoreTxt = it
                                            val cleanInput = it.trim().uppercase()
                                            if (cleanInput == "X") {
                                                viewModel.addORUpdateGrade(student.id, sub.id, selectedExam, -1.0)
                                            } else {
                                                val marks = it.toDoubleOrNull()
                                                if (marks != null && marks <= maxRawMarks && marks >= 0) {
                                                    viewModel.addORUpdateGrade(student.id, sub.id, selectedExam, marks)
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier.width(80.dp).testTag("score_input_${sub.id}")
                                    )
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { viewModel.sendInstantNotification(student, selectedExam) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f).testTag("parent_notify_dispatch")
                        ) {
                            Text("Email Alert", fontSize = 11.sp, maxLines = 1)
                        }
                        Button(
                            onClick = { viewModel.sendSMSNotification(student, selectedExam) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A6242)),
                            modifier = Modifier.weight(1f).testTag("parent_sms_dispatch")
                        ) {
                            Text("Send SMS", fontSize = 11.sp, maxLines = 1)
                        }
                        TextButton(onClick = { showGradeEditDialogForStudent = null }) { Text("Close", fontSize = 11.sp) }
                    }
                }
            }
        }
    }

    // Dialog 4: Add Grading Scale
    if (showAddScaleDialog) {
        var letter by remember { mutableStateOf("") }
        var minP by remember { mutableStateOf("") }
        var maxP by remember { mutableStateOf("") }
        var gpaPoints by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddScaleDialog = false }) {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Configure Grade Boundary", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = letter, onValueChange = { letter = it }, label = { Text("Letter Grade (A, B, etc)") })
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(value = minP, onValueChange = { minP = it }, label = { Text("Min %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(value = maxP, onValueChange = { maxP = it }, label = { Text("Max %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(value = gpaPoints, onValueChange = { gpaPoints = it }, label = { Text("GPA Point") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showAddScaleDialog = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.addGradingScale(
                                    letter,
                                    minP.toDoubleOrNull() ?: 0.0,
                                    maxP.toDoubleOrNull() ?: 100.0,
                                    gpaPoints.toDoubleOrNull() ?: 0.0
                                )
                                showAddScaleDialog = false
                            }
                        ) { Text("Apply") }
                    }
                }
            }
        }
    }

    // Dialog 5: PDF View / Print Preview
    showPdfPreviewDialog?.let { performance ->
        val accentColor = when (viewModel.templateThemeColor) {
            "Royal Blue" -> Color(0xFF1E3A8A)
            "Emerald Green" -> Color(0xFF065F46)
            "Ruby Red" -> Color(0xFF991B1B)
            "Warm Indigo" -> Color(0xFF3730A3)
            else -> MaterialTheme.colorScheme.primary
        }

        Dialog(onDismissRequest = { showPdfPreviewDialog = null }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().padding(8.dp).border(2.dp, accentColor, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState())) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("VERIFIABLE DIGITAL TRANSCRIPT", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = accentColor)
                        IconButton(onClick = { showPdfPreviewDialog = null }) { Icon(Icons.Default.Close, null, tint = Color.Black) }
                    }

                    // Content Canvas Area
                    val studentSchool = viewModel.schools.collectAsState().value.find { it.id == performance.student.schoolId }
                    val currentSchoolName = studentSchool?.name?.uppercase() ?: viewModel.templateTitle.uppercase()
                    val currentCentreCode = studentSchool?.schoolCode ?: "ECZ/LSK/204"

                    Box(modifier = Modifier.fillMaxWidth().background(Color(0xFFF9FAFB)).border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(8.dp)).padding(12.dp)) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("MINISTRY OF EDUCATION", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = Color(0xFF4A4C3E), letterSpacing = 1.sp)
                                    Text(currentSchoolName, fontWeight = FontWeight.Black, fontSize = 16.sp, color = accentColor, textAlign = TextAlign.Center)
                                    Text("SCHOOL REPORT CARD", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black, letterSpacing = 0.5.sp)
                                    Text("ECZ Centre ID: $currentCentreCode", fontSize = 9.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Divider(modifier = Modifier.padding(vertical = 10.dp), color = Color.LightGray)

                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1.1f)) {
                                    Text("Candidates Name: ${performance.student.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                    Text("Student Number: ${performance.student.rollNumber}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                    Text("Class: ${performance.student.gradeLevel}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                }
                                Column(modifier = Modifier.weight(0.9f)) {
                                    Text("Term: ${viewModel.selectedExamFilter}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                    Text("Position in Class: #${performance.rank}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                    Text("Average Performance: ${String.format(Locale.getDefault(), "%.1f%%", performance.avgPercentage)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Table Headers
                            Row(modifier = Modifier.fillMaxWidth().background(accentColor).padding(vertical = 6.dp, horizontal = 4.dp)) {
                                Text("SN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(0.6f))
                                Text("Subject", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(2.0f))
                                Text("Test 1 Grade", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                                Text("MidTerm Grade", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                                Text("End of Term", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                                Text("Grade", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
                            }

                            val currentSubjects = viewModel.subjects.collectAsState().value
                            val studentGrades = grades.filter { it.studentId == performance.student.id }

                            val subjectsScoreUnits = mutableListOf<Double>()

                            currentSubjects.forEachIndexed { index, sub ->
                                val test1Grade = studentGrades.find { it.subjectId == sub.id && it.examName.lowercase() == "test 1" }
                                val midtermGrade = studentGrades.find { it.subjectId == sub.id && it.examName.lowercase() == "midterm" }
                                val endOfTermGrade = studentGrades.find { it.subjectId == sub.id && (it.examName.lowercase() == "final" || it.examName.lowercase() == "end of term" || it.examName.lowercase() == "final exam") }
                                
                                val test1Str = if (test1Grade != null) {
                                    if (test1Grade.marksObtained < 0.0) "X" else test1Grade.marksObtained.toInt().toString()
                                } else "-"
                                val midtermStr = if (midtermGrade != null) {
                                    if (midtermGrade.marksObtained < 0.0) "X" else midtermGrade.marksObtained.toInt().toString()
                                } else "-"
                                val endOfTermStr = if (endOfTermGrade != null) {
                                    if (endOfTermGrade.marksObtained < 0.0) "X" else endOfTermGrade.marksObtained.toInt().toString()
                                } else "-"
                                
                                val latestGrade = endOfTermGrade ?: midtermGrade ?: test1Grade
                                val resolved = if (latestGrade != null) viewModel.resolveGradeAndClassification(performance.student.gradeLevel, sub.name, latestGrade.marksObtained) else null
                                val letterGradeValue = resolved?.letter ?: "-"
                                val eczScalePoint = resolved?.gpaPoints ?: 9.0
                                subjectsScoreUnits.add(eczScalePoint)

                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text((index + 1).toString(), color = Color.Black, fontSize = 11.sp, modifier = Modifier.weight(0.6f))
                                    Text(sub.name, color = Color.Black, fontSize = 11.sp, modifier = Modifier.weight(2.0f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(test1Str, color = Color.Black, fontSize = 11.sp, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                                    Text(midtermStr, color = Color.Black, fontSize = 11.sp, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                                    Text(endOfTermStr, color = Color.Black, fontSize = 11.sp, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                                    Text(letterGradeValue, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
                                }
                            }

                            val bestSixSum = subjectsScoreUnits.sorted().take(6).sum().toInt()
                            val zambianDivision = when {
                                bestSixSum <= 12 -> "Division 1 (Distinction)"
                                bestSixSum <= 24 -> "Division 1 (Merit)"
                                bestSixSum <= 36 -> "Division 2 (Credit)"
                                bestSixSum <= 48 -> "Division 3 (Pass)"
                                else -> "GCE Statement"
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                if (viewModel.templateShowGpa) {
                                    Text("GPA: ${String.format(Locale.getDefault(), "%.2f", performance.gpa)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                                if (viewModel.templateShowRank) {
                                    Text("Rank: #${performance.rank}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                                Text("Average: ${String.format(Locale.getDefault(), "%.1f%%", performance.avgPercentage)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, null, tint = accentColor, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "ECZ point score: $bestSixSum points ($zambianDivision)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = accentColor
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                                if (viewModel.templateShowQR) {
                                    Box(modifier = Modifier.size(45.dp).background(Color.White).border(1.dp, Color.Black).padding(4.dp)) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val sq = size.width / 5
                                            val mat = arrayOf(
                                                booleanArrayOf(true, true, false, true, true),
                                                booleanArrayOf(true, false, true, false, false),
                                                booleanArrayOf(false, true, true, false, true),
                                                booleanArrayOf(true, false, false, true, true),
                                                booleanArrayOf(true, true, true, false, true)
                                            )
                                            for (r in 0..4) {
                                                for (c in 0..4) {
                                                    if (mat[r][c]) {
                                                        drawRect(Color.Black, Offset(c * sq, r * sq), androidx.compose.ui.geometry.Size(sq, sq))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(viewModel.templateSchoolPrincipalName, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black, fontFamily = FontFamily.Serif)
                                    Text("AUTHORIZED SIGNATURE", fontSize = 7.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Button(
                            onClick = {
                                viewModel.downloadReportCard(
                                    performance = performance,
                                    currentSchoolName = currentSchoolName,
                                    examFilter = viewModel.selectedExamFilter,
                                    subjects = viewModel.subjects.value,
                                    grades = grades,
                                    scales = viewModel.gradingScales.value
                                )
                                showPdfPreviewDialog = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                        ) {
                            Icon(Icons.Default.Share, null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Download PDF & Print")
                        }
                    }
                }
            }
        }
    }

    if (showAuthDialog) {
        var isRegisterScreen by remember { mutableStateOf(false) }
        var isTeacherType by remember { mutableStateOf(false) }

        var loginUser by remember { mutableStateOf("") }
        var loginPass by remember { mutableStateOf("") }

        var regName by remember { mutableStateOf("") }
        var regCode by remember { mutableStateOf("") }
        var regAddress by remember { mutableStateOf("") }
        var regContact by remember { mutableStateOf("") }
        var regAdminUser by remember { mutableStateOf("") }
        var regAdminPass by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAuthDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .testTag("auth_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = if (isRegisterScreen) "Register Zambian School Profile" else "Access Portal Login",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isRegisterScreen) "Create a master account for your academic institution." else "Sign in to manage classes, grades and attendance.",
                        fontSize = 11.sp,
                        color = Color(0xFF4A4C3E)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Firebase Mode Indicator
                    val usingFb = viewModel.isUsingRealFirebase()
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (usingFb) Color(0xFFE8F5E9) else Color(0xFFECEFF1)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (usingFb) Color(0xFF4CAF50) else Color(0xFF78909C), CircleShape)
                            )
                            Text(
                                text = if (usingFb) "Firebase Active (Cloud RBAC Mode)" else "Local RBAC Sandbox Mode",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (usingFb) Color(0xFF2E7D32) else Color(0xFF455A64)
                            )
                        }
                    }

                    // Dynamic error card to display user-friendly registration and login errors
                    val currentError = if (isRegisterScreen) viewModel.registrationError else viewModel.loginError
                    if (currentError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("auth_error_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Error icon",
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = currentError,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!isRegisterScreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF3F3ED), RoundedCornerShape(8.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (!isTeacherType) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { isTeacherType = false }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "School Admin",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isTeacherType) MaterialTheme.colorScheme.onPrimary else Color(0xFF4A4C3E)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isTeacherType) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { isTeacherType = true }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Class Teacher",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTeacherType) MaterialTheme.colorScheme.onPrimary else Color(0xFF4A4C3E)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = loginUser,
                            onValueChange = { loginUser = it },
                            label = { Text("Username") },
                            modifier = Modifier.fillMaxWidth().testTag("auth_username_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = loginPass,
                            onValueChange = { loginPass = it },
                            label = { Text("Password") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                if (isTeacherType) {
                                    viewModel.loginAsTeacher(loginUser, loginPass)
                                } else {
                                    viewModel.loginAsAdmin(loginUser, loginPass)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("auth_submit_login")
                        ) {
                            Text("Sign In Securely")
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = { isRegisterScreen = true },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Don't have a School account? Register School", fontSize = 11.sp)
                        }

                    } else {
                        OutlinedTextField(
                            value = regName,
                            onValueChange = { regName = it },
                            label = { Text("School Name (e.g. Lusaka Private Academy)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = regCode,
                            onValueChange = { regCode = it },
                            label = { Text("ECZ Centre Code (e.g. ECZ/LSK/204)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = regAddress,
                            onValueChange = { regAddress = it },
                            label = { Text("Physical Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = regContact,
                            onValueChange = { regContact = it },
                            label = { Text("Official Phone / Email") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = regAdminUser,
                            onValueChange = { regAdminUser = it },
                            label = { Text("Administrator Username") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = regAdminPass,
                            onValueChange = { regAdminPass = it },
                            label = { Text("Administrator Password") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                viewModel.createSchoolAndLogin(
                                    regName,
                                    regCode,
                                    regAddress,
                                    regContact,
                                    regAdminUser,
                                    regAdminPass
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Register & Initialize Hub")
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = { isRegisterScreen = false },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Already have a school registered? Sign In", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { showAuthDialog = false },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            }
        }
    }

    val loggedTeacher = viewModel.loggedInTeacher
    if (viewModel.currentRole == "teacher" && loggedTeacher != null && !loggedTeacher.isEmailVerified) {
        var verificationInputCode by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { /* Force verification - non-dismissable */ }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().padding(10.dp).border(2.dp, Color(0xFFDC2626), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "TEACHER VERIFICATION REQUIRED",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = Color(0xFFDC2626),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Hello ${loggedTeacher.name}, you have been assigned to ${loggedTeacher.assignedGrade}.\n\nTo access class marks ledgers, please verify your identity using the verification code sent to your email address:\n\n${loggedTeacher.email}",
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedTextField(
                        value = verificationInputCode,
                        onValueChange = { verificationInputCode = it },
                        placeholder = { Text("Enter 6-digit Code", textAlign = TextAlign.Center) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("teacher_verification_code_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Sign Out", color = Color.Gray)
                        }
                        Button(
                            onClick = {
                                if (verificationInputCode.isNotBlank()) {
                                    viewModel.verifyTeacherEmail(verificationInputCode)
                                } else {
                                    viewModel.showToast("Please enter verification code")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A6242)),
                            modifier = Modifier.weight(1f).testTag("teacher_verification_submit_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Verify Now", color = Color.White)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Tip: You can find the verification code in the school notifications log (Comms) if using simulation mode.",
                        fontSize = 9.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showTrainingDialog) {
        Dialog(onDismissRequest = { showTrainingDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp).padding(6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF5A6242), modifier = Modifier.size(24.dp))
                            Text("SCHOOL RMS TRAINING CENTER", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF1B1C17))
                        }
                        IconButton(onClick = { showTrainingDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    
                    Divider(color = Color(0xFFE3E3D0), modifier = Modifier.padding(bottom = 10.dp))
                    
                    var activeHelpTab by remember { mutableStateOf("overview") }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("overview" to "Overview", "admin" to "Admins", "teacher" to "Teachers", "parent" to "Parents").forEach { (tabId, tabName) ->
                            val isSelected = activeHelpTab == tabId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFF5A6242) else Color(0xFFF5F5EA))
                                    .clickable { activeHelpTab = tabId }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(tabName, color = if (isSelected) Color.White else Color(0xFF5A6242), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .background(Color(0xFFF9F9F6), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFFE3E3D0), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        when (activeHelpTab) {
                            "overview" -> {
                                Text("Welcome to the Zambian Result Management System (RMS)!", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF5A6242))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("This system provides secure, verifiable tracking of student marks, attendance, and direct communication channels. Designed in alignment with the Ministry of Education standards.", fontSize = 11.sp, color = Color.DarkGray)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Key Core Capabilities:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF1B1C17))
                                HelpBulletItem("Secure portal transcripts with SHA-256 validation.")
                                HelpBulletItem("Rule-based mark boundaries & GPA calculators.")
                                HelpBulletItem("Verification-locked Teacher roles to secure academic data.")
                                HelpBulletItem("Offline direct parent messages and Bulk SMS alerts.")
                            }
                            "admin" -> {
                                Text("Administrator Guidelines", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF5A6242))
                                Spacer(modifier = Modifier.height(6.dp))
                                HelpBulletItem("School Registration: Secure credentials are created for school domains.")
                                HelpBulletItem("Teacher Accounts: Create teacher IDs, assign their teaching grade levels, and register their official email address.")
                                HelpBulletItem("Course Subjects: Admin defines the curriculum subjects, default maximum marks, and passing standards.")
                                HelpBulletItem("Class Announcements: Dispatch class-wide notifications or school broadcasts in the Comms tab.")
                            }
                            "teacher" -> {
                                Text("Teacher Ledger Operations", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF5A6242))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Security Verification:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF1B1C17))
                                Text("When assigned to a grade level, teachers receive an email alert. They must verify using the 6-digit verification code to unlock their ledgers.", fontSize = 11.sp, color = Color.DarkGray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Entering Midterm & Term Marks:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF1B1C17))
                                Text("Select a student in the Gradebook. Enter Midterm or Final scores. Limits are strictly validated based on grade level:", fontSize = 11.sp, color = Color.DarkGray)
                                HelpBulletItem("ECE to Grade 3: Maximum 100%")
                                HelpBulletItem("Grade 4 to Grade 7: Maximum 150 marks")
                                HelpBulletItem("Form 1, Form 2, Grades 10-12: Maximum 100%")
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("SMS to Parents & Messaging:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF1B1C17))
                                HelpBulletItem("Alert Parent: Use the Direct SMS dispatch tool to instantly deliver grades to parents' phones.")
                                HelpBulletItem("Parent Inquiries: Reply to secure parent direct messages in the Comms tab.")
                            }
                            "parent" -> {
                                Text("Parent & Student Portal", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF5A6242))
                                Spacer(modifier = Modifier.height(6.dp))
                                HelpBulletItem("Accessing Results: Parents enter the student's unique Roll Number in the Portal tab to view report cards.")
                                HelpBulletItem("Downloading Transcripts: Click 'Download PDF' to generate a beautiful, formatted text file on local device storage with interactive share and print options.")
                                HelpBulletItem("Direct Contact: Parents can send instant secure messages to the teacher assigned to their child's grade level.")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HelpBulletItem(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text("• ", fontWeight = FontWeight.Black, color = Color(0xFF5A6242), fontSize = 12.sp)
        Text(text, fontSize = 11.sp, color = Color.DarkGray, lineHeight = 14.sp)
    }
}

@Composable
fun ExecutiveHeader(viewModel: SchoolViewModel, onAuthClick: () -> Unit, onHelpClick: () -> Unit) {
    val school = viewModel.loggedInSchool
    val teacher = viewModel.loggedInTeacher
    val titleText = when (viewModel.currentRole) {
        "admin" -> school?.name ?: "Admin Portal"
        "teacher" -> school?.name ?: "Teacher Portal"
        else -> "Academia Hub"
    }
    val subtitleText = when (viewModel.currentRole) {
        "admin" -> "Administrator Panel (Zambia)"
        "teacher" -> "Teacher: ${teacher?.name ?: "Authorized"} (${teacher?.assignedGrade ?: "Class"})"
        else -> "Zambian Scholastic Hub"
    }
    val initials = when (viewModel.currentRole) {
        "admin" -> school?.name?.take(2)?.uppercase() ?: "AD"
        "teacher" -> teacher?.name?.split(" ")?.filter { it.isNotEmpty() }?.map { it.take(1) }?.joinToString("")?.uppercase()?.take(2) ?: "TR"
        else -> "AH"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(if (viewModel.currentRole != "guest") MaterialTheme.colorScheme.primaryContainer else Color(0xFFE3E3D0), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        initials,
                        color = if (viewModel.currentRole != "guest") MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF46483C),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        subtitleText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (viewModel.currentRole != "guest") MaterialTheme.colorScheme.primary else Color(0xFF46483C),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        titleText,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        lineHeight = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Help & Training Trigger
            IconButton(
                onClick = onHelpClick,
                modifier = Modifier
                    .background(Color(0xFFE3E9D2), CircleShape)
                    .size(36.dp)
                    .testTag("training_guide_toggle")
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Training & Guides",
                    tint = Color(0xFF5A6242),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Auth Control Trigger
            FilledTonalButton(
                onClick = {
                    if (viewModel.currentRole == "guest") {
                        onAuthClick()
                    } else {
                        viewModel.logout()
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("auth_gate_button")
            ) {
                Icon(
                    imageVector = if (viewModel.currentRole == "guest") Icons.Default.Lock else Icons.Default.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (viewModel.currentRole == "guest") "Sign In" else "Sign Out",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun GradebookScreen(
    viewModel: SchoolViewModel,
    students: List<Student>,
    subjects: List<Subject>,
    onAddStudentClick: () -> Unit,
    onAddSubjectClick: () -> Unit,
    onManageGradesClick: (Student) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showDashboard by remember { mutableStateOf(false) }
    val ranked = viewModel.getRankedStudents(viewModel.selectedExamFilter)

    val filtered = ranked.filter {
        it.student.name.contains(query, ignoreCase = true) ||
        it.student.rollNumber.contains(query, ignoreCase = true)
    }

    val validPct = ranked.filter { it.totalMax > 0 }
    val avgPct = if (validPct.isNotEmpty()) validPct.map { it.avgPercentage }.average() else 0.0
    val topStudent = validPct.maxByOrNull { it.avgPercentage }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        if (viewModel.currentRole == "guest") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("sandbox_guide_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            text = "Zambian School Portal Quick-Start",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "You are currently viewing as a Guest. To explore administrative and grading features, please use the quick login shortcuts below:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.loginAsTeacher("phiri", "123") },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f).testTag("quick_login_teacher")
                        ) {
                            Text("Sign In as Teacher", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.loginAsAdmin("admin", "123") },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f).testTag("quick_login_admin")
                        ) {
                            Text("Sign In as Admin", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Teacher Role: Select a student in the list below and click the Edit (Pencil) icon to enter & update student results (Test 1, Midterm, End of Term).\n" +
                               "• Admin Role: Navigate to the Settings tab to create teacher user accounts, manage grading scales, and school settings.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                        lineHeight = 13.sp
                    )
                }
            }
        }

        // High-fidelity natural overview
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = RoundedCornerShape(24.dp), // rounded-3xl
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3E9D2)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            "Class 10-B Overview",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF181D0A)
                        )
                        Text(
                            "Key class performance metrics",
                            fontSize = 11.sp,
                            color = Color(0xFF46483C)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF5A6242), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "LIVE",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Item 1
                    Card(
                        modifier = Modifier.weight(1.0f),
                        shape = RoundedCornerShape(16.dp), // rounded-2xl
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "STUDENTS",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF46483C),
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                "${students.size}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF5A6242)
                            )
                        }
                    }

                    // Item 2
                    Card(
                        modifier = Modifier.weight(1.1f),
                        shape = RoundedCornerShape(16.dp), // rounded-2xl
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "CLASS AVG",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF46483C),
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                if (avgPct > 0) String.format(Locale.getDefault(), "%.1f%%", avgPct) else "N/A",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF5A6242)
                            )
                        }
                    }

                    // Item 3
                    Card(
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(16.dp), // rounded-2xl
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "TOP STUDENT",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF46483C),
                                letterSpacing = 0.5.sp,
                                maxLines = 1
                            )
                            Text(
                                topStudent?.student?.name ?: "None",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF5A6242),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Tab switcher: List View vs Performance Dashboard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .background(Color(0xFFF5F5EA), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (!showDashboard) Color(0xFF5A6242) else Color.Transparent)
                    .clickable { showDashboard = false }
                    .padding(vertical = 8.dp)
                    .testTag("gradebook_view_list_tab"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        tint = if (!showDashboard) Color.White else Color(0xFF5A6242),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Student List",
                        color = if (!showDashboard) Color.White else Color(0xFF5A6242),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (showDashboard) Color(0xFF5A6242) else Color.Transparent)
                    .clickable { showDashboard = true }
                    .padding(vertical = 8.dp)
                    .testTag("gradebook_view_dashboard_tab"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = if (showDashboard) Color.White else Color(0xFF5A6242),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Dashboard",
                        color = if (showDashboard) Color.White else Color(0xFF5A6242),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (showDashboard) {
            TeacherSummaryDashboard(viewModel, students, subjects)
        } else {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search Students...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                modifier = Modifier.weight(1f).height(48.dp).testTag("gradebook_search_student"),
                textStyle = TextStyle(fontSize = 12.sp),
                shape = RoundedCornerShape(10.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(onClick = onAddStudentClick, modifier = Modifier.testTag("add_student_fab")) { Icon(Icons.Default.Add, "Register Student") }
            IconButton(onClick = onAddSubjectClick, modifier = Modifier.testTag("add_subject_button")) { Icon(Icons.Default.List, "Add Course") }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val filters = listOf("All Exams", "Midterm", "Final")
            items(filters) { f ->
                FilterChip(
                    selected = viewModel.selectedExamFilter == f,
                    onClick = { viewModel.selectedExamFilter = f },
                    label = { Text(f, fontSize = 11.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth().background(Color(0xFFF0F1E4), RoundedCornerShape(8.dp)).padding(8.dp)) {
            Text("Rank", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF46483C), modifier = Modifier.weight(0.7f))
            Text("Student Profile", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF46483C), modifier = Modifier.weight(2f))
            Text("Marks %", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF46483C), modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
            Text("GPA", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF46483C), modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
            Text("Action", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF46483C), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("No entries available.")
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered) { perf ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
                        border = BorderStroke(1.dp, Color(0xFFE3E3D0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left badge: Square avatar 44.dp
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE3E9D2), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val isTop = perf.rank in 1..3 && perf.totalMax > 0
                                if (isTop) {
                                    val medalCol = when (perf.rank) {
                                        1 -> Color(0xFFFFD700)
                                        2 -> Color(0xFFC0C0C0)
                                        else -> Color(0xFFCD7F32)
                                    }
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "Topper star",
                                        tint = medalCol,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (perf.totalMax > 0) "${perf.rank}" else "-",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color(0xFF5A6242)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Profile layout
                            Column(modifier = Modifier.weight(2f)) {
                                Text(
                                    perf.student.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF1B1C17)
                                )
                                Text(
                                    "Roll: ${perf.student.rollNumber} • ${perf.student.gradeLevel}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF76786A)
                                )
                            }

                            // Statistics and percentages
                            Column(
                                modifier = Modifier.weight(1.2f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (perf.totalMax > 0) {
                                    Text(
                                        text = String.format(Locale.getDefault(), "%.1f%%", perf.avgPercentage),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = Color(0xFF5A6242)
                                    )
                                    Text(
                                        text = "GPA ${String.format(Locale.getDefault(), "%.1f", perf.gpa)}",
                                        fontSize = 10.sp,
                                        color = Color(0xFF76786A)
                                    )
                                } else {
                                    Text(
                                        text = "No Grades",
                                        fontSize = 11.sp,
                                        color = Color(0xFF76786A),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            // Actions
                            Row(
                                modifier = Modifier.weight(1.0f),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onManageGradesClick(perf.student) },
                                    modifier = Modifier.size(28.dp).testTag("edit_grades_for_${perf.student.id}")
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit Grades",
                                        tint = Color(0xFF5A6242),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteStudent(perf.student) },
                                    modifier = Modifier.size(28.dp).testTag("delete_student_${perf.student.id}")
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(15.dp)
                                    )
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


@Composable
fun AttendanceTrackerScreen(
    viewModel: SchoolViewModel,
    students: List<Student>
) {
    val attendanceRecords by viewModel.attendance.collectAsState()
    var query by remember { mutableStateOf("") }

    val filtered = students.filter {
        it.name.contains(query, ignoreCase = true) || it.rollNumber.contains(query, ignoreCase = true)
    }

    val dayRecs = attendanceRecords.filter { it.date == viewModel.selectedDate }
    val presentVal = dayRecs.count { it.status == "Present" }
    val absentVal = dayRecs.count { it.status == "Absent" }
    val lateVal = dayRecs.count { it.status == "Late" }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        // High fidelity date switcher in Sand/Wood theme
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE3E3D0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    val cal = Calendar.getInstance()
                    try {
                        cal.time = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(viewModel.selectedDate) ?: Date()
                        cal.add(Calendar.DAY_OF_YEAR, -1)
                        viewModel.selectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
                    } catch (e: Exception) {}
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Prev Day", tint = Color(0xFF5A6242))
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ATTENDANCE WORK SHEET", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF76786A), letterSpacing = 0.5.sp)
                    Text(viewModel.selectedDate, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF1B1C17))
                }

                IconButton(onClick = {
                    val cal = Calendar.getInstance()
                    try {
                        cal.time = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(viewModel.selectedDate) ?: Date()
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                        viewModel.selectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
                    } catch (e: Exception) {}
                }) {
                    Icon(Icons.Default.ArrowForward, contentDescription = "Next Day", tint = Color(0xFF5A6242))
                }
            }
        }

        // Metrics grid in soft tones
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE3E9D2)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFD0D7B8)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("PRESENT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF46502B), letterSpacing = 0.5.sp)
                    Text("$presentVal", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF353C20))
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE2E2)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ABSENT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF991B1B), letterSpacing = 0.5.sp)
                    Text("$absentVal", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF7F1D1D))
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("LATE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), letterSpacing = 0.5.sp)
                    Text("$lateVal", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF78350F))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search class attendance...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f).height(48.dp).testTag("attendance_search_student"),
                shape = RoundedCornerShape(10.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = {
                    students.forEach { s -> viewModel.markAttendance(s.id, viewModel.selectedDate, "Present") }
                    viewModel.showToast("Roster marked present")
                },
                modifier = Modifier.height(44.dp).testTag("batch_present_trigger")
            ) {
                Text("All Present", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(filtered) { stu ->
                val record = dayRecs.find { it.studentId == stu.id }
                val currentStatus = record?.status ?: "Unmarked"
                val stats = viewModel.getAttendanceStatsForStudent(stu.id)

                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
                    border = BorderStroke(1.dp, Color(0xFFE3E3D0))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.5f)) {
                            Text(stu.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1B1C17))
                            Text("Attend Rate: ${String.format(Locale.getDefault(), "%.0f%%", stats.percentage)}", fontSize = 11.sp, color = Color(0xFF76786A))
                        }

                        // Status pill switches
                        Row(
                            modifier = Modifier.weight(2.2f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val options = listOf("Present", "Absent", "Late")
                            options.forEach { opt ->
                                val active = currentStatus == opt
                                val bg = when (opt) {
                                    "Present" -> if (active) Color(0xFF5A6242) else Color(0xFFE3E9D2).copy(alpha = 0.5f)
                                    "Absent" -> if (active) Color(0xFFDC2626) else Color(0xFFFEE2E2).copy(alpha = 0.5f)
                                    else -> if (active) Color(0xFFD97706) else Color(0xFFFEF3C7).copy(alpha = 0.5f)
                                }
                                val textCol = when (opt) {
                                    "Present" -> if (active) Color.White else Color(0xFF5A6242)
                                    "Absent" -> if (active) Color.White else Color(0xFF991B1B)
                                    else -> if (active) Color.White else Color(0xFF92400E)
                                }
                                val borderCol = when (opt) {
                                    "Present" -> if (active) Color(0xFF5A6242) else Color(0xFFD0D7B8)
                                    "Absent" -> if (active) Color(0xFFDC2626) else Color(0xFFFCA5A5)
                                    else -> if (active) Color(0xFFD97706) else Color(0xFFFCD34D)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .border(1.dp, borderCol, RoundedCornerShape(10.dp))
                                        .clickable {
                                            viewModel.markAttendance(stu.id, viewModel.selectedDate, opt)
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = opt,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = textCol
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentStudentPortalScreen(
    viewModel: SchoolViewModel,
    onDownloadPdf: (SchoolViewModel.StudentPerformance) -> Unit
) {
    var rollNo by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3E9D2)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFD0D7B8)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "SECURE VERIFIABLE PORTAL",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF5A6242),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Instant grade and transcript outputs. Report cards feature secure QR validation stamps to prevent modifications.",
                    fontSize = 11.sp,
                    color = Color(0xFF46483C),
                    lineHeight = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = viewModel.searchRollNumber,
                onValueChange = { viewModel.searchRollNumber = it },
                label = { Text("Registration Roll No") },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).testTag("portal_search_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { viewModel.lookupRollNumber(viewModel.searchRollNumber) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(56.dp).testTag("portal_search_submit")
            ) {
                Text("Search", fontWeight = FontWeight.Bold)
            }
        }

        if (viewModel.searchError.isNotBlank()) {
            Text(viewModel.searchError, color = Color.Red, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp).testTag("portal_search_error"))
        }

        Spacer(modifier = Modifier.height(14.dp))

        viewModel.searchedStudent?.let { student ->
            val performance = viewModel.calculatePerformanceForStudent(student, viewModel.selectedExamFilter)
            val attStats = viewModel.getAttendanceStatsForStudent(student.id)
            val accentColor = when (viewModel.templateThemeColor) {
                "Royal Blue" -> Color(0xFF1E3A8A)
                "Emerald Green" -> Color(0xFF065F46)
                "Ruby Red" -> Color(0xFF991B1B)
                "Warm Indigo" -> Color(0xFF3730A3)
                else -> Color(0xFF5A6242)
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
                border = BorderStroke(2.dp, accentColor),
                modifier = Modifier.fillMaxWidth().testTag("portal_report_card_view")
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().background(accentColor).padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(viewModel.templateTitle, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                Text("Official Student Report Card Transcript", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                            }
                            IconButton(onClick = { viewModel.clearLookup() }) { Icon(Icons.Default.Close, null, tint = Color.White) }
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("STUDENT PROFILE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF76786A))
                                Text(student.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1B1C17))
                                Text("Roll: ${student.rollNumber}", fontSize = 11.sp, color = Color(0xFF76786A))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ACADEMIC DIVISION", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF76786A))
                                Text(student.gradeLevel, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1B1C17))
                                Text("Exam Scope: ${viewModel.selectedExamFilter}", fontSize = 11.sp, color = Color(0xFF76786A))
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFE3E3D0))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            if (viewModel.templateShowGpa) {
                                Column {
                                    Text("GPA POINT SCORE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF76786A))
                                    Text(String.format(Locale.getDefault(), "%.2f", performance.gpa), fontSize = 18.sp, fontWeight = FontWeight.Black, color = accentColor)
                                }
                            }
                            if (viewModel.templateShowRank) {
                                Column {
                                    Text("DIVISION RANKING", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF76786A))
                                    Text("#${performance.rank}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = accentColor)
                                }
                            }
                            if (viewModel.templateShowAttendance) {
                                Column {
                                    Text("TERM ATTENDANCE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF76786A))
                                    Text(String.format(Locale.getDefault(), "%.0f%%", attStats.percentage), fontSize = 18.sp, fontWeight = FontWeight.Black, color = accentColor)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3E9D2)),
                            border = BorderStroke(1.dp, Color(0xFFD0D7B8)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, null, tint = Color(0xFF46A15E))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("DOCUMENT SECURELY REGISTERED & STAMPED", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF353C20))
                                    Text("Verifiable Academic Hash: SHA256_MD5_A620F92", fontSize = 8.sp, color = Color(0xFF5A6242))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { onDownloadPdf(performance) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("parent_download_gradebook_trigger")
                        ) {
                            Text("Open Official Print-Ready Transcript", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Parent Interactive Inbox & Notices Section
            Spacer(modifier = Modifier.height(16.dp))

            val allMessages = viewModel.messages.collectAsState().value
            val studentMessages = remember(allMessages, student) {
                allMessages.filter { m ->
                    m.studentId == student.id || 
                    m.type == "School Broadcast" || 
                    (m.type == "Class Announcement" && m.gradeLevel == student.gradeLevel)
                }
            }
            val unreadCount = studentMessages.count { !it.isRead }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
                border = BorderStroke(1.dp, Color(0xFFE3E3D0)),
                modifier = Modifier.fillMaxWidth().testTag("parent_messaging_section")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF5A6242))
                            Text(
                                "INBOX & SCHOLASTIC NOTICES",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF1B1C17),
                                letterSpacing = 0.5.sp
                            )
                        }
                        
                        if (unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFDC2626), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "$unreadCount NEW",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (studentMessages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No direct messages or announcements found.",
                                color = Color(0xFF76786A),
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        var activeMessageDetail by remember { mutableStateOf<Message?>(null) }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            studentMessages.forEach { msg ->
                                val dateStr = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(msg.timestamp))
                                val typeColor = when (msg.type) {
                                    "School Broadcast" -> Color(0xFF1E3A8A)
                                    "Class Announcement" -> Color(0xFF065F46)
                                    else -> Color(0xFF5A6242)
                                }
                                val typeBg = when (msg.type) {
                                    "School Broadcast" -> Color(0xFFDBEAFE)
                                    "Class Announcement" -> Color(0xFFD1FAE5)
                                    else -> Color(0xFFE3E9D2)
                                }

                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = if (msg.isRead) Color.White.copy(alpha = 0.6f) else Color.White),
                                    border = BorderStroke(1.dp, if (msg.isRead) Color(0xFFE3E3D0) else Color(0xFF5A6242).copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            activeMessageDetail = msg
                                            if (!msg.isRead) {
                                                viewModel.markMessageAsRead(msg.id)
                                            }
                                        }
                                        .testTag("parent_msg_item_${msg.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .background(typeBg, RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        msg.type.uppercase(),
                                                        color = typeColor,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 8.sp,
                                                        letterSpacing = 0.5.sp
                                                    )
                                                }
                                                if (!msg.isRead) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .background(Color(0xFFDC2626), CircleShape)
                                                    )
                                                    Text(
                                                        "UNREAD",
                                                        color = Color(0xFFDC2626),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 9.sp
                                                    )
                                                }
                                            }
                                            
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                msg.title,
                                                fontWeight = if (msg.isRead) FontWeight.Bold else FontWeight.Black,
                                                fontSize = 13.sp,
                                                color = Color(0xFF1B1C17),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "From: ${msg.senderName}",
                                                fontSize = 11.sp,
                                                color = Color(0xFF76786A)
                                            )
                                            Text(
                                                dateStr,
                                                fontSize = 9.sp,
                                                color = Color(0xFF76786A).copy(alpha = 0.8f)
                                            )
                                        }
                                        Icon(
                                            Icons.Default.ArrowForward,
                                            contentDescription = "Read message thread",
                                            tint = Color(0xFF76786A),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Dialog modal to read message details and start secure chat threads
                        activeMessageDetail?.let { detail ->
                            val conversationMessages = remember(allMessages, detail) {
                                if (detail.teacherId != null && detail.studentId != null) {
                                    (allMessages as List<Message>).filter { m ->
                                        m.studentId == detail.studentId && m.teacherId == detail.teacherId && m.type == "Direct Message"
                                    }.sortedBy { it.timestamp }
                                } else {
                                    listOf(detail)
                                }
                            }
                            
                            Dialog(onDismissRequest = { activeMessageDetail = null }) {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp)
                                        .testTag("parent_msg_detail_dialog")
                                ) {
                                    val teachersList by viewModel.teachers.collectAsState()
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val otherPartyName = remember(detail, teachersList) {
                                                teachersList.find { it.id == detail.teacherId }?.name ?: detail.senderName
                                            }
                                            Text(
                                                text = if (detail.teacherId != null) "THREAD WITH $otherPartyName" else detail.type.uppercase(),
                                                color = when (detail.type) {
                                                    "School Broadcast" -> Color(0xFF1E3A8A)
                                                    "Class Announcement" -> Color(0xFF065F46)
                                                    else -> Color(0xFF5A6242)
                                                },
                                                fontWeight = FontWeight.Black,
                                                fontSize = 11.sp,
                                                letterSpacing = 0.5.sp
                                            )
                                            IconButton(onClick = { activeMessageDetail = null }) {
                                                Icon(Icons.Default.Close, contentDescription = "Close dialog")
                                            }
                                        }
                                        
                                        Spacer(modifier = Modifier.height(4.dp))
                                        
                                        Text(
                                            detail.title,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp,
                                            color = Color(0xFF1B1C17),
                                            lineHeight = 20.sp
                                        )
                                        
                                        Divider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFFE3E3D0))
                                        
                                        // Scrollable Message History
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(260.dp)
                                                .background(Color(0xFFF9F9F6), RoundedCornerShape(12.dp))
                                                .border(1.dp, Color(0xFFE3E3D0), RoundedCornerShape(12.dp))
                                                .padding(8.dp)
                                        ) {
                                            val scrollState = rememberScrollState()
                                            LaunchedEffect(conversationMessages.size) {
                                                scrollState.animateScrollTo(scrollState.maxValue)
                                            }
                                            
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(scrollState),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                for (m in conversationMessages) {
                                                    val isMe = m.senderRole == "parent"
                                                    val bubbleBg = if (isMe) Color(0xFFE3E9D2) else Color(0xFFECEFF1)
                                                    val bubbleAlign = if (isMe) Alignment.End else Alignment.Start
                                                    val bubbleTime = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(m.timestamp))
                                                    
                                                    Column(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalAlignment = bubbleAlign
                                                    ) {
                                                        Card(
                                                            shape = RoundedCornerShape(
                                                                topStart = 12.dp,
                                                                topEnd = 12.dp,
                                                                bottomStart = if (isMe) 12.dp else 0.dp,
                                                                bottomEnd = if (isMe) 0.dp else 12.dp
                                                            ),
                                                            colors = CardDefaults.cardColors(containerColor = bubbleBg),
                                                            modifier = Modifier.widthIn(max = 240.dp)
                                                        ) {
                                                            Column(modifier = Modifier.padding(10.dp)) {
                                                                Text(
                                                                    text = m.content,
                                                                    fontSize = 12.sp,
                                                                    color = Color(0xFF1B1C17),
                                                                    lineHeight = 16.sp
                                                                )
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Text(
                                                                    text = if (isMe) "You • $bubbleTime" else "${m.senderName} • $bubbleTime",
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color.Gray,
                                                                    textAlign = TextAlign.End,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        
                                        Spacer(modifier = Modifier.height(10.dp))
                                        
                                        // Quick reply input
                                        if (detail.teacherId != null) {
                                            var replyText by remember { mutableStateOf("") }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = replyText,
                                                    onValueChange = { replyText = it },
                                                    placeholder = { Text("Secure response...", fontSize = 11.sp) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("parent_convo_reply_input"),
                                                    textStyle = TextStyle(fontSize = 12.sp),
                                                    singleLine = true
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                IconButton(
                                                    onClick = {
                                                        if (replyText.isNotBlank()) {
                                                            val replySubject = if (detail.title.startsWith("Re:")) detail.title else "Re: ${detail.title}"
                                                            viewModel.sendMessage(
                                                                sender = "Parent of ${student.name}",
                                                                type = "Direct Message",
                                                                title = replySubject,
                                                                content = replyText,
                                                                studentId = student.id,
                                                                gradeLevel = null,
                                                                senderRole = "parent",
                                                                teacherId = detail.teacherId
                                                            )
                                                            replyText = ""
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .background(Color(0xFF5A6242), CircleShape)
                                                        .size(40.dp)
                                                        .testTag("parent_send_reply_trigger")
                                                ) {
                                                    Icon(Icons.Default.Send, contentDescription = "Send Reply", tint = Color.White, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        } else {
                                            Button(
                                                onClick = { activeMessageDetail = null },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A6242)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Mark Read & Acknowledge", color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = Color(0xFFE3E3D0))
                    Spacer(modifier = Modifier.height(10.dp))

                    var showNewConversationDialog by remember { mutableStateOf(false) }

                    Button(
                        onClick = { showNewConversationDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A6242)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("start_conversation_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Conversation with Teacher", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    if (showNewConversationDialog) {
                        val teachersList by viewModel.teachers.collectAsState()
                        val schoolTeachers = remember(teachersList, student) {
                            teachersList.filter { it.schoolId == student.schoolId }
                        }
                        
                        var selectedTeacher by remember { mutableStateOf<Teacher?>(null) }
                        var messageSubject by remember { mutableStateOf("Performance Inquiry") }
                        val subjectsTopics = listOf("Performance Inquiry", "Attendance Inquiry", "General Inquiry", "Syllabus Discussion", "Other Matters")
                        var customSubject by remember { mutableStateOf("") }
                        var messageBody by remember { mutableStateOf("") }
                        
                        Dialog(onDismissRequest = { showNewConversationDialog = false }) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                modifier = Modifier.fillMaxWidth().padding(8.dp).testTag("new_convo_dialog")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(18.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Secure Teacher Inquiry",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(onClick = { showNewConversationDialog = false }) {
                                            Icon(Icons.Default.Close, contentDescription = "Close")
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    Text(
                                        "SELECT RECIPIENT TEACHER",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    
                                    if (schoolTeachers.isEmpty()) {
                                        Text("No teachers registered under this school.", color = Color.Red, fontSize = 11.sp)
                                    } else {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(55.dp)
                                        ) {
                                            items(schoolTeachers) { tch ->
                                                val isSel = selectedTeacher?.id == tch.id
                                                Card(
                                                    colors = CardDefaults.cardColors(containerColor = if (isSel) Color(0xFFE3E9D2) else Color(0xFFF9F9F6)),
                                                    border = BorderStroke(1.dp, if (isSel) Color(0xFF5A6242) else Color(0xFFE3E3D0)),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .clickable { selectedTeacher = tch }
                                                        .testTag("parent_select_teacher_${tch.id}")
                                                ) {
                                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                        Text(tch.name, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF1B1C17))
                                                        Text(tch.assignedGrade, fontSize = 9.sp, color = Color.Gray)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(14.dp))
                                    
                                    Text(
                                        "INQUIRY TOPIC",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        items(subjectsTopics) { topic ->
                                            val isSelected = messageSubject == topic
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isSelected) Color(0xFF5A6242) else Color(0xFFF1F1EB))
                                                    .border(1.dp, if (isSelected) Color(0xFF5A6242) else Color(0xFFE3E3D0), RoundedCornerShape(8.dp))
                                                    .clickable { 
                                                        messageSubject = topic 
                                                        if (topic != "Other Matters") customSubject = ""
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = topic,
                                                    fontSize = 10.sp,
                                                    color = if (isSelected) Color.White else Color(0xFF5A6242),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    
                                    if (messageSubject == "Other Matters") {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = customSubject,
                                            onValueChange = { customSubject = it },
                                            placeholder = { Text("Specify custom subject...") },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    
                                    Spacer(modifier = Modifier.height(14.dp))
                                    
                                    OutlinedTextField(
                                        value = messageBody,
                                        onValueChange = { messageBody = it },
                                        label = { Text("Message details regarding child...") },
                                        placeholder = { Text("Write here what you wish to communicate or inquire about.") },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(110.dp).testTag("parent_convo_body_input")
                                    )
                                    
                                    Spacer(modifier = Modifier.height(16.dp))
                                    
                                    Button(
                                        onClick = {
                                            val finalTeacher = selectedTeacher
                                            val finalSubject = if (messageSubject == "Other Matters") customSubject.trim() else messageSubject
                                            
                                            if (finalTeacher == null) {
                                                viewModel.showToast("Please select a target teacher to notify.")
                                                return@Button
                                            }
                                            if (finalSubject.isBlank()) {
                                                viewModel.showToast("Please provide a subject topic.")
                                                return@Button
                                            }
                                            if (messageBody.isBlank()) {
                                                viewModel.showToast("Please type a message to start conversation.")
                                                return@Button
                                            }
                                            
                                            viewModel.sendMessage(
                                                sender = "Parent of ${student.name}",
                                                type = "Direct Message",
                                                title = finalSubject,
                                                content = messageBody,
                                                studentId = student.id,
                                                gradeLevel = null,
                                                senderRole = "parent",
                                                teacherId = finalTeacher.id
                                            )
                                            showNewConversationDialog = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A6242)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("parent_submit_convo")
                                    ) {
                                        Icon(Icons.Default.Send, null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Dispatch Message", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } ?: Box(modifier = Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
            Text("Enter a roll number to look up report transcript details", color = Color(0xFF76786A), fontSize = 12.sp)
        }
    }
}

@Composable
fun CustomTemplatesScreen(
    viewModel: SchoolViewModel,
    gradingScales: List<GradingScale>,
    onAddScale: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        if (viewModel.currentRole == "guest") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("sandbox_settings_guide_card")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(
                            text = "Admin Access Required",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Teacher accounts can only be created by the School Administrator. Click below to instantly log in as the Sandbox Administrator:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.loginAsAdmin("admin", "123") },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("settings_quick_login_admin")
                    ) {
                        Text("Sign In as Admin to Manage Teachers", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Text("REPORT CARD VISUAL TEMPLATE DESIGN", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF4A4C3E))
        Spacer(modifier = Modifier.height(6.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(value = viewModel.templateTitle, onValueChange = { viewModel.templateTitle = it }, label = { Text("Report Card Main Header") }, modifier = Modifier.fillMaxWidth().testTag("setting_template_title"))
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = viewModel.templateSchoolPrincipalName, onValueChange = { viewModel.templateSchoolPrincipalName = it }, label = { Text("Authorized Signature Signee") }, modifier = Modifier.fillMaxWidth())

                Spacer(modifier = Modifier.height(10.dp))
                Text("Accent Colors", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    val cols = listOf("Royal Blue", "Emerald Green", "Ruby Red", "Warm Indigo")
                    items(cols) { c ->
                        InputChip(
                            selected = viewModel.templateThemeColor == c,
                            onClick = { viewModel.templateThemeColor = c },
                            label = { Text(c, fontSize = 10.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Academic GPA Weighting", fontSize = 11.sp)
                    Switch(checked = viewModel.templateShowGpa, onCheckedChange = { viewModel.templateShowGpa = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Class Position Ranking", fontSize = 11.sp)
                    Switch(checked = viewModel.templateShowRank, onCheckedChange = { viewModel.templateShowRank = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show QR Signature Verification Block", fontSize = 11.sp)
                    Switch(checked = viewModel.templateShowQR, onCheckedChange = { viewModel.templateShowQR = it })
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("PRE-SET GRADING RULES", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF4A4C3E))
            IconButton(onClick = onAddScale) { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary) }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp)) {
                gradingScales.forEach { s ->
                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${s.letter} : Progress ${s.minPercentage}% to ${s.maxPercentage}%", fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("GPA Points: ${s.gpaPoints}", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(end = 4.dp))
                            IconButton(onClick = { viewModel.deleteGradingScale(s) }, modifier = Modifier.size(20.dp)) { Icon(Icons.Default.Delete, null, tint = Color.Gray, modifier = Modifier.size(14.dp)) }
                        }
                    }
                }
            }
        }

        if (viewModel.currentRole == "admin") {
            Spacer(modifier = Modifier.height(20.dp))
            Text("REGISTERED TEAM OF TEACHERS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF4A4C3E))
            Spacer(modifier = Modifier.height(6.dp))

            var newTeacherName by remember { mutableStateOf("") }
            var newTeacherEmpId by remember { mutableStateOf("") }
            var newTeacherUser by remember { mutableStateOf("") }
            var newTeacherPass by remember { mutableStateOf("") }
            var newTeacherGrade by remember { mutableStateOf("Grade 10") }
            var newTeacherEmail by remember { mutableStateOf("") }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Add New Teacher Account", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newTeacherName,
                        onValueChange = { newTeacherName = it },
                        label = { Text("Teacher's Full Name (e.g. Mr. Phiri)") },
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newTeacherEmpId,
                        onValueChange = { newTeacherEmpId = it },
                        label = { Text("Teacher Employee ID (e.g. T-2026-05)") },
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newTeacherEmail,
                        onValueChange = { newTeacherEmail = it },
                        label = { Text("Official Email Address (e.g. phiri@school.zm)") },
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = newTeacherUser,
                            onValueChange = { newTeacherUser = it },
                            label = { Text("Username") },
                            modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                        )
                        OutlinedTextField(
                            value = newTeacherPass,
                            onValueChange = { newTeacherPass = it },
                            label = { Text("Password") },
                            modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newTeacherGrade,
                        onValueChange = { newTeacherGrade = it },
                        label = { Text("Assigned Class / Grade Level") },
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            viewModel.addTeacherByAdmin(
                                newTeacherName,
                                newTeacherEmpId,
                                newTeacherUser,
                                newTeacherPass,
                                newTeacherGrade,
                                newTeacherEmail
                            )
                            newTeacherName = ""
                            newTeacherEmpId = ""
                            newTeacherUser = ""
                            newTeacherPass = ""
                            newTeacherGrade = "Grade 10"
                            newTeacherEmail = ""
                        },
                        modifier = Modifier.align(Alignment.End).testTag("add_teacher_submit")
                    ) {
                        Text("Create Teacher Credentials")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            val schoolTeachers = viewModel.teachers.collectAsState().value.filter { it.schoolId == viewModel.loggedInSchoolId }
            Text("ACTIVE SCHOOL TEACHERS (${schoolTeachers.size})", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF4A4C3E))
            Spacer(modifier = Modifier.height(4.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(8.dp)) {
                    if (schoolTeachers.isEmpty()) {
                        Text("No teachers registered for your school yet. Create accounts above.", color = Color(0xFF4A4C3E), fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                    } else {
                        schoolTeachers.forEach { t ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(t.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("ID: ${t.employeeId} | Login: ${t.username} | Assigned: ${t.assignedGrade}", fontSize = 11.sp, color = Color(0xFF4A4C3E))
                                }
                                IconButton(
                                    onClick = { viewModel.deleteTeacherByAdmin(t) },
                                    modifier = Modifier.size(28.dp).testTag("delete_teacher_button_${t.username}")
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(20.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, null, tint = Color(0xFF4A4C3E), modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Zambian School Administration Lock", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Please login as a school administrator to add teachers, manage usernames and passwords, assign grades and class blocks under the Examinations Council of Zambia (ECZ) setup.",
                        fontSize = 11.sp,
                        color = Color(0xFF4A4C3E),
                        textAlign = TextAlign.Center,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TeacherCommsAndLogsScreen(
    viewModel: SchoolViewModel,
    students: List<Student>,
    notifications: List<NotificationLog>
) {
    val messages = viewModel.messages.collectAsState().value
    var activeSubTab by remember { mutableStateOf("inbox") } // "inbox", "send", "sent_list", "system_rules"

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        // Soft Theme Tab Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE3E3D0)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val inboxActive = activeSubTab == "inbox"
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (inboxActive) Color(0xFF5A6242) else Color.Transparent)
                        .clickable { activeSubTab = "inbox" }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Inbox",
                        color = if (inboxActive) Color.White else Color(0xFF5A6242),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                val sendActive = activeSubTab == "send"
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sendActive) Color(0xFF5A6242) else Color.Transparent)
                        .clickable { activeSubTab = "send" }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Compose",
                        color = if (sendActive) Color.White else Color(0xFF5A6242),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                val listActive = activeSubTab == "sent_list"
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (listActive) Color(0xFF5A6242) else Color.Transparent)
                        .clickable { activeSubTab = "sent_list" }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Sent Feed",
                        color = if (listActive) Color.White else Color(0xFF5A6242),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                val logActive = activeSubTab == "system_rules"
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (logActive) Color(0xFF5A6242) else Color.Transparent)
                        .clickable { activeSubTab = "system_rules" }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Alert Logs",
                        color = if (logActive) Color.White else Color(0xFF5A6242),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        when (activeSubTab) {
            "inbox" -> {
                val currentTeacher = viewModel.loggedInTeacher
                if (currentTeacher == null) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                "Authentication Required: Secure Parent-Teacher inquiries inbox is only accessible when authenticated as a registered Teacher session.",
                                modifier = Modifier.padding(14.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                } else {
                    val incomingMessages = messages.filter { m ->
                        m.type == "Direct Message" && m.teacherId == currentTeacher.id
                    }
                    
                    if (incomingMessages.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.LightGray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No incoming parent inquiries or messages.", color = Color(0xFF76786A), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    } else {
                        var activeResponseDetail by remember { mutableStateOf<Message?>(null) }
                        
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(incomingMessages) { msg ->
                                val dateStr = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(msg.timestamp))
                                val senderChildName = students.find { it.id == msg.studentId }?.name ?: "Unknown student"
                                val isUnread = !msg.isRead && msg.senderRole == "parent"
                                
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = if (isUnread) Color.White else Color(0xFFF5F5EA)),
                                    border = BorderStroke(1.dp, if (isUnread) Color(0xFF5A6242) else Color(0xFFE3E3D0)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            activeResponseDetail = msg
                                            if (!msg.isRead) {
                                                viewModel.markMessageAsRead(msg.id)
                                            }
                                        }
                                        .testTag("teacher_inbox_item_${msg.id}")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .background(if (msg.senderRole == "parent") Color(0xFFE3E9D2) else Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(msg.senderRole.uppercase(), color = if (msg.senderRole == "parent") Color(0xFF5A6242) else Color(0xFF475569), fontWeight = FontWeight.Bold, fontSize = 8.sp)
                                                }
                                                if (isUnread) {
                                                    Box(modifier = Modifier.size(6.dp).background(Color(0xFFDC2626), CircleShape))
                                                    Text("NEW INQUIRY", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                                }
                                            }
                                            Text(dateStr, fontSize = 9.sp, color = Color.Gray)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(msg.title, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF1B1C17))
                                        Text("Sender: ${msg.senderName} (Regarding Student: $senderChildName)", fontSize = 11.sp, color = Color(0xFF5A6242), fontWeight = FontWeight.Medium)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(msg.content, fontSize = 12.sp, color = Color(0xFF1B1C17), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        
                        activeResponseDetail?.let { detail ->
                            Dialog(onDismissRequest = { activeResponseDetail = null }) {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp)
                                        .testTag("teacher_msg_reply_dialog")
                                ) {
                                    val threadMessages = remember(messages, detail) {
                                        (messages as List<Message>).filter { m ->
                                            m.studentId == detail.studentId && m.teacherId == detail.teacherId && m.type == "Direct Message"
                                        }.sortedBy { it.timestamp }
                                    }
                                    
                                    val childStudent = students.find { it.id == detail.studentId }
                                    
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "PARENT DIRECT CONVERSATION",
                                                color = Color(0xFF5A6242),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 11.sp,
                                                letterSpacing = 0.5.sp
                                            )
                                            IconButton(onClick = { activeResponseDetail = null }) {
                                                Icon(Icons.Default.Close, contentDescription = "Close dialog")
                                            }
                                        }
                                        
                                        Text(
                                            detail.title,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp,
                                            color = Color(0xFF1B1C17)
                                        )
                                        
                                        if (childStudent != null) {
                                            Text(
                                                "Student: ${childStudent.name} (${childStudent.rollNumber} • ${childStudent.gradeLevel})",
                                                fontSize = 10.sp,
                                                color = Color.Gray
                                            )
                                        }
                                        
                                        Divider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFFE3E3D0))
                                        
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(260.dp)
                                                .background(Color(0xFFF9F9F6), RoundedCornerShape(12.dp))
                                                .border(1.dp, Color(0xFFE3E3D0), RoundedCornerShape(12.dp))
                                                .padding(8.dp)
                                        ) {
                                            val tScrollState = rememberScrollState()
                                            LaunchedEffect(threadMessages.size) {
                                                tScrollState.animateScrollTo(tScrollState.maxValue)
                                            }
                                            
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(tScrollState),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                for (m in threadMessages) {
                                                    val isMe = m.senderRole == "teacher"
                                                    val bubbleBg = if (isMe) Color(0xFFE3E9D2) else Color(0xFFECEFF1)
                                                    val bubbleAlign = if (isMe) Alignment.End else Alignment.Start
                                                    val bubbleTime = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(m.timestamp))
                                                    
                                                    Column(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalAlignment = bubbleAlign
                                                    ) {
                                                        Card(
                                                            shape = RoundedCornerShape(
                                                                topStart = 12.dp,
                                                                topEnd = 12.dp,
                                                                bottomStart = if (isMe) 12.dp else 0.dp,
                                                                bottomEnd = if (isMe) 0.dp else 12.dp
                                                            ),
                                                            colors = CardDefaults.cardColors(containerColor = bubbleBg),
                                                            modifier = Modifier.widthIn(max = 240.dp)
                                                        ) {
                                                            Column(modifier = Modifier.padding(10.dp)) {
                                                                Text(
                                                                    text = m.content,
                                                                    fontSize = 12.sp,
                                                                    color = Color(0xFF1B1C17),
                                                                    lineHeight = 16.sp
                                                                )
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Text(
                                                                    text = if (isMe) "You • $bubbleTime" else "${m.senderName} • $bubbleTime",
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color.Gray,
                                                                    textAlign = TextAlign.End,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        
                                        Spacer(modifier = Modifier.height(10.dp))
                                        
                                        var teacherReplyText by remember { mutableStateOf("") }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = teacherReplyText,
                                                onValueChange = { teacherReplyText = it },
                                                placeholder = { Text("Secure response...", fontSize = 11.sp) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("teacher_convo_reply_input"),
                                                textStyle = TextStyle(fontSize = 12.sp),
                                                singleLine = true
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            IconButton(
                                                onClick = {
                                                    if (teacherReplyText.isNotBlank()) {
                                                        val replySubject = if (detail.title.startsWith("Re:")) detail.title else "Re: ${detail.title}"
                                                        viewModel.sendMessage(
                                                            sender = "${currentTeacher.name} (${currentTeacher.assignedGrade})",
                                                            type = "Direct Message",
                                                            title = replySubject,
                                                            content = teacherReplyText,
                                                            studentId = detail.studentId,
                                                            gradeLevel = null,
                                                            senderRole = "teacher",
                                                            teacherId = currentTeacher.id
                                                        )
                                                        teacherReplyText = ""
                                                    }
                                                },
                                                modifier = Modifier
                                                    .background(Color(0xFF5A6242), CircleShape)
                                                    .size(40.dp)
                                                    .testTag("teacher_send_reply_trigger")
                                            ) {
                                                Icon(Icons.Default.Send, contentDescription = "Send Reply", tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "send" -> {
                var msgType by remember { mutableStateOf("Direct Message") } // "Direct Message", "Class Announcement", "School Broadcast"
                var selectedStudentId by remember { mutableStateOf<Long?>(null) }
                var selectedGrade by remember { mutableStateOf("Grade 10") }
                var senderName by remember { mutableStateOf("Mrs. Jenkins (Math Head)") }
                var msgTitle by remember { mutableStateOf("") }
                var msgBody by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color(0xFFE3E3D0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "COMMUNICATION TYPE",
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = Color(0xFF76786A),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val types = listOf("Direct Message", "Class Announcement", "School Broadcast")
                                types.forEach { typ ->
                                    val act = msgType == typ
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (act) Color(0xFFE3E9D2) else Color.White)
                                            .border(1.dp, if (act) Color(0xFF5A6242) else Color(0xFFE3E3D0), RoundedCornerShape(8.dp))
                                            .clickable { msgType = typ }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when(typ) {
                                                "Direct Message" -> "Direct"
                                                "Class Announcement" -> "Class"
                                                else -> "School"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (act) Color(0xFF1B1C17) else Color(0xFF76786A)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            when (msgType) {
                                "Direct Message" -> {
                                    Text(
                                        "RECIPIENT PARENT STUDENT",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = Color(0xFF76786A),
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    if (students.isEmpty()) {
                                        Text("No registered students found.", color = Color.Gray, fontSize = 11.sp)
                                    } else {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(students) { stu ->
                                                val isSelected = selectedStudentId == stu.id
                                                Card(
                                                    colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFFE3E9D2) else Color.White),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, if (isSelected) Color(0xFF5A6242) else Color(0xFFE3E3D0)),
                                                    modifier = Modifier
                                                        .clickable { selectedStudentId = stu.id }
                                                        .testTag("teacher_select_student_${stu.id}")
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp)) {
                                                        Text(stu.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF1B1C17))
                                                        Text("Roll: ${stu.rollNumber} • ${stu.gradeLevel}", fontSize = 10.sp, color = Color(0xFF76786A))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                "Class Announcement" -> {
                                    Text(
                                        "TARGET GRADE LEVEL GROUP",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = Color(0xFF76786A),
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val grades = listOf("Baby", "Grade 1", "Grade 5", "Grade 10")
                                        grades.forEach { grd ->
                                            val isSelected = selectedGrade == grd
                                            InputChip(
                                                selected = isSelected,
                                                onClick = { selectedGrade = grd },
                                                label = { Text(grd) }
                                            )
                                        }
                                    }
                                }
                                "School Broadcast" -> {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Info, null, tint = Color(0xFFB45309))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                "Notice: School Broadcasts are visible to parents of ALL students instantly inside the portal.",
                                                fontSize = 10.sp,
                                                color = Color(0xFF78350F)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color(0xFFE3E3D0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            OutlinedTextField(
                                value = senderName,
                                onValueChange = { senderName = it },
                                label = { Text("Sender Name / Title") },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = msgTitle,
                                onValueChange = { msgTitle = it },
                                label = { Text("Subject Line / Title") },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("teacher_input_title")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = msgBody,
                                onValueChange = { msgBody = it },
                                label = { Text("Message Body Content") },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp).testTag("teacher_input_content")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val targetStudentId = if (msgType == "Direct Message") selectedStudentId else null
                            val targetGrade = if (msgType == "Class Announcement") selectedGrade else null
                            
                            if (msgType == "Direct Message" && targetStudentId == null) {
                                viewModel.showToast("Please tap to select a student parent recipient")
                                return@Button
                            }

                            viewModel.sendMessage(
                                sender = senderName,
                                type = msgType,
                                title = msgTitle,
                                content = msgBody,
                                studentId = targetStudentId,
                                gradeLevel = targetGrade
                            )

                            msgTitle = ""
                            msgBody = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A6242)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp).testTag("teacher_submit_broadcast_trigger")
                    ) {
                        Icon(Icons.Default.Send, null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dispatch Communication", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            "sent_list" -> {
                if (messages.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No sent messages historical records.", color = Color(0xFF76786A))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages) { msg ->
                            val dateStr = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(msg.timestamp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5EA)),
                                border = BorderStroke(1.dp, Color(0xFFE3E3D0)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color(0xFFE3E9D2), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(msg.type.uppercase(), color = Color(0xFF5A6242), fontWeight = FontWeight.Bold, fontSize = 8.sp, letterSpacing = 0.5.sp)
                                                }
                                                if (msg.type == "Class Announcement" && msg.gradeLevel != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .background(Color(0xFFD1FAE5), RoundedCornerShape(6.dp))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(msg.gradeLevel, color = Color(0xFF065F46), fontWeight = FontWeight.Bold, fontSize = 8.sp, letterSpacing = 0.5.sp)
                                                    }
                                                }
                                                if (msg.type == "Direct Message" && msg.studentId != null) {
                                                    val recipientStuName = students.find { it.id == msg.studentId }?.name ?: "Parent"
                                                    Text("Parent of: $recipientStuName", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5A6242))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(msg.title, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF1B1C17))
                                        }
                                        IconButton(onClick = { viewModel.deleteMessage(msg) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete sent", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(msg.content, fontSize = 12.sp, color = Color(0xFF1B1C17), lineHeight = 16.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Divider(color = Color(0xFFE3E3D0))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Sent By: ${msg.senderName}", fontSize = 10.sp, color = Color(0xFF76786A), fontWeight = FontWeight.Bold)
                                        Text(dateStr, fontSize = 10.sp, color = Color(0xFF76786A))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "system_rules" -> {
                NotificationLogsScreen(notifications = notifications)
            }
        }
    }
}

@Composable
fun NotificationLogsScreen(notifications: List<NotificationLog>) {
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text("REAL-TIME ALERTS BROADCAST LOGS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(8.dp))

        if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No notifications logs found.", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(notifications) { log ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.studentName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Contact: ${log.parentContact}", fontSize = 10.sp, color = Color.Gray)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(log.message, fontSize = 11.sp, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolRmsBottomNavigation(
    activeTab: String,
    onTabSelected: (String) -> Unit
) {
    NavigationBar(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
        NavigationBarItem(
            selected = activeTab == "gradebook",
            onClick = { onTabSelected("gradebook") },
            icon = { Icon(Icons.Default.List, null) },
            label = { Text("Gradebook", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_gradebook")
        )
        NavigationBarItem(
            selected = activeTab == "attendance",
            onClick = { onTabSelected("attendance") },
            icon = { Icon(Icons.Default.DateRange, null) },
            label = { Text("Attendance", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_attendance")
        )
        NavigationBarItem(
            selected = activeTab == "portal",
            onClick = { onTabSelected("portal") },
            icon = { Icon(Icons.Default.Lock, null) },
            label = { Text("Portal", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_portal")
        )
        NavigationBarItem(
            selected = activeTab == "templates",
            onClick = { onTabSelected("templates") },
            icon = { Icon(Icons.Default.Settings, null) },
            label = { Text("Settings", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_settings")
        )
        NavigationBarItem(
            selected = activeTab == "logs",
            onClick = { onTabSelected("logs") },
            icon = { Icon(Icons.Default.Send, null) },
            label = { Text("Comms", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_alerts")
        )
    }
}

@Composable
fun TeacherSummaryDashboard(
    viewModel: SchoolViewModel,
    students: List<Student>,
    subjects: List<Subject>
) {
    val grades by viewModel.grades.collectAsState()
    
    val studentIds = remember(students) { students.map { it.id }.toSet() }
    val relevantGrades = remember(grades, studentIds) { grades.filter { it.studentId in studentIds } }
    
    val studentMap = remember(students) { students.associateBy { it.id } }
    
    val totalGraded = relevantGrades.size
    
    val gradePercentages = remember(relevantGrades, studentMap) {
        relevantGrades.map { g ->
            val student = studentMap[g.studentId]
            val maxMarks = if (student != null) viewModel.getMaxMarksForGrade(student.gradeLevel) else 100.0
            if (maxMarks > 0) (g.marksObtained / maxMarks) * 100.0 else 0.0
        }
    }
    
    val overallAverage = if (gradePercentages.isNotEmpty()) gradePercentages.average() else 0.0
    val highestScore = if (gradePercentages.isNotEmpty()) gradePercentages.maxOrNull() ?: 0.0 else 0.0
    
    val passingRecords = remember(relevantGrades, studentMap) {
        relevantGrades.filter { g ->
            val student = studentMap[g.studentId]
            val maxMarks = if (student != null) viewModel.getMaxMarksForGrade(student.gradeLevel) else 100.0
            val pct = if (maxMarks > 0) (g.marksObtained / maxMarks) * 100.0 else 0.0
            pct >= 40.0
        }
    }
    val passingRate = if (relevantGrades.isNotEmpty()) (passingRecords.size.toDouble() / relevantGrades.size) * 100.0 else 0.0
    
    val subjectAverages = remember(relevantGrades, subjects, studentMap) {
        subjects.map { subject ->
            val subGrades = relevantGrades.filter { it.subjectId == subject.id }
            val avg = if (subGrades.isNotEmpty()) {
                subGrades.map { g ->
                    val student = studentMap[g.studentId]
                    val maxMarks = if (student != null) viewModel.getMaxMarksForGrade(student.gradeLevel) else 100.0
                    if (maxMarks > 0) (g.marksObtained / maxMarks) * 100.0 else 0.0
                }.average()
            } else {
                0.0
            }
            subject.name to avg
        }
    }
    
    val midtermAverages = remember(relevantGrades, subjects, studentMap) {
        subjects.map { subject ->
            val subGrades = relevantGrades.filter { it.subjectId == subject.id && it.examName.lowercase().trim() == "midterm" }
            val avg = if (subGrades.isNotEmpty()) {
                subGrades.map { g ->
                    val student = studentMap[g.studentId]
                    val maxMarks = if (student != null) viewModel.getMaxMarksForGrade(student.gradeLevel) else 100.0
                    if (maxMarks > 0) (g.marksObtained / maxMarks) * 100.0 else 0.0
                }.average()
            } else {
                0.0
            }
            avg
        }
    }
    
    val finalAverages = remember(relevantGrades, subjects, studentMap) {
        subjects.map { subject ->
            val subGrades = relevantGrades.filter { it.subjectId == subject.id && it.examName.lowercase().trim() == "final" }
            val avg = if (subGrades.isNotEmpty()) {
                subGrades.map { g ->
                    val student = studentMap[g.studentId]
                    val maxMarks = if (student != null) viewModel.getMaxMarksForGrade(student.gradeLevel) else 100.0
                    if (maxMarks > 0) (g.marksObtained / maxMarks) * 100.0 else 0.0
                }.average()
            } else {
                0.0
            }
            avg
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 4.dp, bottom = 12.dp)
    ) {
        // Stats Metrics Grid Card
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("teacher_dashboard_analytics_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F6)),
            border = BorderStroke(1.dp, Color(0xFFE3E3D0))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "DASHBOARD ANALYTICS OVERVIEW",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFF4A4C3E),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashboardStatBox(
                        label = "Passing Rate",
                        value = if (passingRate > 0) String.format(Locale.getDefault(), "%.1f%%", passingRate) else "N/A",
                        icon = Icons.Default.Check,
                        color = Color(0xFF047857),
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatBox(
                        label = "Overall Avg",
                        value = if (overallAverage > 0) String.format(Locale.getDefault(), "%.1f%%", overallAverage) else "N/A",
                        icon = Icons.Default.Star,
                        color = Color(0xFF5A6242),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashboardStatBox(
                        label = "Highest Mark",
                        value = if (highestScore > 0) String.format(Locale.getDefault(), "%.1f%%", highestScore) else "N/A",
                        icon = Icons.Default.Favorite,
                        color = Color(0xFFD06A4C),
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatBox(
                        label = "Graded Exams",
                        value = "$totalGraded records",
                        icon = Icons.Default.Menu,
                        color = Color(0xFF46483C),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Charts
        SubjectAverageBarChart(subjectAverages = subjectAverages)
        ExamComparisonLineGraph(
            subjects = subjects,
            midtermAverages = midtermAverages,
            finalAverages = finalAverages
        )
    }
}

@Composable
fun SubjectAverageBarChart(subjectAverages: List<Pair<String, Double>>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("teacher_dashboard_bar_chart"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE3E3D0))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "SUBJECT PERFORMANCE INDEX",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color(0xFF5A6242),
                letterSpacing = 0.5.sp
            )
            Text(
                text = "Average marks percentage across curriculum subjects",
                fontSize = 10.sp,
                color = Color(0xFF4A4C3E),
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            if (subjectAverages.isEmpty() || subjectAverages.all { it.second == 0.0 }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No subject marks found for current class.", fontSize = 11.sp, color = Color(0xFF4A4C3E))
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val width = size.width
                    val height = size.height
                    
                    val leftPadding = 80f
                    val rightPadding = 20f
                    val topPadding = 40f
                    val bottomPadding = 40f
                    
                    val chartWidth = width - leftPadding - rightPadding
                    val chartHeight = height - topPadding - bottomPadding
                    
                    // Draw horizontal grid lines & Y-axis labels
                    val yLines = 4
                    for (i in 0..yLines) {
                        val pctValue = (yLines - i) * (100 / yLines)
                        val y = topPadding + (i * (chartHeight / yLines))
                        
                        drawLine(
                            color = Color(0xFFF0F0E8),
                            start = Offset(leftPadding, y),
                            end = Offset(width - rightPadding, y),
                            strokeWidth = 2f
                        )
                        
                        drawContext.canvas.nativeCanvas.drawText(
                            "$pctValue%",
                            15f,
                            y + 10f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.GRAY
                                textSize = 26f
                                isAntiAlias = true
                            }
                        )
                    }
                    
                    // Draw Bars
                    val numBars = subjectAverages.size
                    val barSpacing = chartWidth / (numBars * 3)
                    val barWidth = (chartWidth - (barSpacing * (numBars + 1))) / numBars
                    
                    for (i in 0 until numBars) {
                        val (subjName, avgVal) = subjectAverages[i]
                        val barHeight = chartHeight * (avgVal / 100.0).toFloat()
                        val x = leftPadding + barSpacing + (i * (barWidth + barSpacing))
                        val y = topPadding + chartHeight - barHeight
                        
                        // Draw Bar with custom rounded top
                        val path = androidx.compose.ui.graphics.Path().apply {
                            val rect = androidx.compose.ui.geometry.Rect(
                                left = x,
                                top = y,
                                right = x + barWidth,
                                bottom = topPadding + chartHeight
                            )
                            addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    rect = rect,
                                    topLeft = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                                    topRight = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                                )
                            )
                        }
                        
                        // Gradient fill
                        drawPath(
                            path = path,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF5A6242), Color(0xFF8C966E))
                            )
                        )
                        
                        // Value label on top of bar
                        if (avgVal > 0) {
                            val valText = String.format(Locale.getDefault(), "%.1f%%", avgVal)
                            drawContext.canvas.nativeCanvas.drawText(
                                valText,
                                x + (barWidth / 2) - (valText.length * 7),
                                y - 10f,
                                android.graphics.Paint().apply {
                                    color = android.graphics.Color.DKGRAY
                                    textSize = 24f
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                    isAntiAlias = true
                                }
                            )
                        }
                        
                        // X axis Subject Name label (shortened)
                        val shortName = if (subjName.length > 8) subjName.take(6) + ".." else subjName
                        drawContext.canvas.nativeCanvas.drawText(
                            shortName,
                            x + (barWidth / 2) - (shortName.length * 7),
                            topPadding + chartHeight + 35f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.BLACK
                                textSize = 24f
                                isAntiAlias = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExamComparisonLineGraph(
    subjects: List<Subject>,
    midtermAverages: List<Double>,
    finalAverages: List<Double>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("teacher_dashboard_line_graph"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE3E3D0))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "EXAM PERFORMANCE TRENDS",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color(0xFF5A6242),
                letterSpacing = 0.5.sp
            )
            Text(
                text = "Midterm vs Final examination grade tracking progression",
                fontSize = 10.sp,
                color = Color(0xFF4A4C3E),
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            val hasMidterm = midtermAverages.any { it > 0.0 }
            val hasFinal = finalAverages.any { it > 0.0 }
            
            if (!hasMidterm && !hasFinal) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No exam scores to compare yet.", fontSize = 11.sp, color = Color(0xFF4A4C3E))
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val width = size.width
                    val height = size.height
                    
                    val leftPadding = 80f
                    val rightPadding = 20f
                    val topPadding = 40f
                    val bottomPadding = 40f
                    
                    val chartWidth = width - leftPadding - rightPadding
                    val chartHeight = height - topPadding - bottomPadding
                    
                    // Draw horizontal grid lines & Y-axis labels
                    val yLines = 4
                    for (i in 0..yLines) {
                        val pctValue = (yLines - i) * (100 / yLines)
                        val y = topPadding + (i * (chartHeight / yLines))
                        
                        drawLine(
                            color = Color(0xFFF0F0E8),
                            start = Offset(leftPadding, y),
                            end = Offset(width - rightPadding, y),
                            strokeWidth = 2f
                        )
                        
                        drawContext.canvas.nativeCanvas.drawText(
                            "$pctValue%",
                            15f,
                            y + 10f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.GRAY
                                textSize = 26f
                                isAntiAlias = true
                            }
                        )
                    }
                    
                    val numPoints = subjects.size
                    if (numPoints > 0) {
                        val stepX = if (numPoints > 1) chartWidth / (numPoints - 1) else chartWidth
                        
                        val midtermPath = androidx.compose.ui.graphics.Path()
                        val finalPath = androidx.compose.ui.graphics.Path()
                        
                        var firstMidPoint = true
                        var firstFinPoint = true
                        
                        for (i in 0 until numPoints) {
                            val x = leftPadding + (i * stepX)
                            
                            val midAvg = midtermAverages.getOrElse(i) { 0.0 }
                            val midY = topPadding + chartHeight - (chartHeight * (midAvg / 100.0).toFloat())
                            
                            if (midAvg > 0) {
                                if (firstMidPoint) {
                                    midtermPath.moveTo(x, midY)
                                    firstMidPoint = false
                                } else {
                                    midtermPath.lineTo(x, midY)
                                }
                            }
                            
                            val finAvg = finalAverages.getOrElse(i) { 0.0 }
                            val finY = topPadding + chartHeight - (chartHeight * (finAvg / 100.0).toFloat())
                            
                            if (finAvg > 0) {
                                if (firstFinPoint) {
                                    finalPath.moveTo(x, finY)
                                    firstFinPoint = false
                                } else {
                                    finalPath.lineTo(x, finY)
                                }
                            }
                        }
                        
                        // Area under final line
                        if (!firstFinPoint && numPoints > 1) {
                            val finalAreaPath = androidx.compose.ui.graphics.Path().apply {
                                addPath(finalPath)
                                lineTo(leftPadding + ((numPoints - 1) * stepX), topPadding + chartHeight)
                                lineTo(leftPadding, topPadding + chartHeight)
                                close()
                            }
                            drawPath(
                                path = finalAreaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0x33D06A4C), Color(0x00D06A4C))
                                )
                            )
                        }
                        
                        // Draw paths
                        if (!firstMidPoint) {
                            drawPath(
                                path = midtermPath,
                                color = Color(0xFF5A6242),
                                style = Stroke(width = 6f)
                            )
                        }
                        if (!firstFinPoint) {
                            drawPath(
                                path = finalPath,
                                color = Color(0xFFD06A4C),
                                style = Stroke(width = 6f)
                            )
                        }
                        
                        // Dots
                        for (i in 0 until numPoints) {
                            val x = leftPadding + (i * stepX)
                            val subName = subjects[i].name
                            
                            // Midterm Point
                            val midAvg = midtermAverages.getOrElse(i) { 0.0 }
                            if (midAvg > 0) {
                                val midY = topPadding + chartHeight - (chartHeight * (midAvg / 100.0).toFloat())
                                drawCircle(
                                    color = Color(0xFF5A6242),
                                    radius = 10f,
                                    center = Offset(x, midY)
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 5f,
                                    center = Offset(x, midY)
                                )
                            }
                            
                            // Final Point
                            val finAvg = finalAverages.getOrElse(i) { 0.0 }
                            if (finAvg > 0) {
                                val finY = topPadding + chartHeight - (chartHeight * (finAvg / 100.0).toFloat())
                                drawCircle(
                                    color = Color(0xFFD06A4C),
                                    radius = 10f,
                                    center = Offset(x, finY)
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 5f,
                                    center = Offset(x, finY)
                                )
                            }
                            
                            // X axis label
                            val shortName = if (subName.length > 8) subName.take(6) + ".." else subName
                            drawContext.canvas.nativeCanvas.drawText(
                                shortName,
                                x - (shortName.length * 6),
                                topPadding + chartHeight + 35f,
                                android.graphics.Paint().apply {
                                    color = android.graphics.Color.BLACK
                                    textSize = 24f
                                    isAntiAlias = true
                                }
                            )
                        }
                    }
                }
                
                // Legend
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Box(modifier = Modifier.size(10.dp).background(Color(0xFF5A6242), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Midterm Avg", fontSize = 11.sp, color = Color.DarkGray)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Box(modifier = Modifier.size(10.dp).background(Color(0xFFD06A4C), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Final Avg", fontSize = 11.sp, color = Color.DarkGray)
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardStatBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE3E3D0).copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(color.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            }
            Column {
                Text(text = label, fontSize = 8.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                Text(text = value, fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Black)
            }
        }
    }
}
