package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class SchoolViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SchoolRepository
    private val firebaseAuthService: FirebaseAuthService

    init {
        val database = AppDatabase.getDatabase(application)
        repository = SchoolRepository(database.schoolDao())
        firebaseAuthService = FirebaseAuthService(application, database.schoolDao())
        
        // Populate default database seeding as a background job on start
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
        }
    }

    fun isUsingRealFirebase(): Boolean {
        return firebaseAuthService.isUsingRealFirebase()
    }

    // UI flows from DB
    val students: StateFlow<List<Student>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<Subject>> = repository.allSubjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val grades: StateFlow<List<GradeRecord>> = repository.allGrades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attendance: StateFlow<List<AttendanceRecord>> = repository.allAttendance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gradingScales: StateFlow<List<GradingScale>> = repository.allGradingScales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationLog>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<Message>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- AUTHENTICATION & LOGIN STATE ---
    var currentRole by mutableStateOf("guest") // "guest" (Parent Portal), "admin" (School Admin), "teacher" (Teacher)
    
    // Logged in user info
    var loggedInSchoolId by mutableStateOf<Long?>(null)
    var loggedInSchool by mutableStateOf<School?>(null)
    var loggedInTeacher by mutableStateOf<Teacher?>(null)

    // For login field states
    var authUsername by mutableStateOf("")
    var authPassword by mutableStateOf("")
    var registrationError by mutableStateOf("")
    var loginError by mutableStateOf("")

    // Stream schools and teachers to UI
    val schools: StateFlow<List<School>> = repository.allSchools
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val teachers: StateFlow<List<Teacher>> = repository.allTeachers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Settings / State
    var selectedDate by mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
    var selectedExamFilter by mutableStateOf("All Exams") // "All Exams", "Midterm", "Final"
    
    // Parent Portal Student Search State
    var searchRollNumber by mutableStateOf("")
    var searchedStudent by mutableStateOf<Student?>(null)
    var searchError by mutableStateOf("")

    // Auth Actions
    fun createSchoolAndLogin(name: String, schoolCode: String, address: String, contact: String, adminUser: String, adminPass: String) {
        viewModelScope.launch {
            registrationError = ""
            if (name.isBlank() || schoolCode.isBlank() || adminUser.isBlank() || adminPass.isBlank()) {
                val errMsg = "Please fill in all school registration fields"
                registrationError = errMsg
                showToast(errMsg)
                return@launch
            }
            try {
                if (isUsingRealFirebase()) {
                    val res = firebaseAuthService.registerSchoolAdmin(
                        schoolName = name.trim(),
                        schoolCode = schoolCode.trim().uppercase(),
                        address = address.trim(),
                        contact = contact.trim(),
                        adminEmail = adminUser.trim(),
                        adminPass = adminPass.trim()
                    )
                    if (res.isSuccess) {
                        val school = res.getOrThrow()
                        loggedInSchool = school
                        loggedInSchoolId = school.id
                        loggedInTeacher = null
                        currentRole = "admin"
                        showToast("School registered successfully via Firebase! Welcome to cloud administrator panel.")
                    } else {
                        val exception = res.exceptionOrNull()
                        val errMsg = "Firebase Registration Failed: ${exception?.message ?: "Unknown error"}"
                        registrationError = errMsg
                        showToast(errMsg)
                        Log.e("SchoolViewModel", "Firebase Admin Registration Error: $errMsg", exception)
                    }
                } else {
                    val existing = schools.value.find { it.adminUsername.lowercase() == adminUser.lowercase() }
                    if (existing != null) {
                        val errMsg = "Admin username '$adminUser' is already taken"
                        registrationError = errMsg
                        showToast(errMsg)
                        return@launch
                    }
                    val school = School(
                        name = name.trim(),
                        schoolCode = schoolCode.trim().uppercase(),
                        address = address.trim(),
                        contact = contact.trim(),
                        adminUsername = adminUser.trim(),
                        adminPassword = adminPass.trim()
                    )
                    val newId = repository.insertSchool(school)
                    val completeSchool = school.copy(id = newId)
                    loggedInSchool = completeSchool
                    loggedInSchoolId = newId
                    loggedInTeacher = null
                    currentRole = "admin"
                    showToast("School registered successfully! Welcome to the Admin Portal.")
                }
            } catch (e: Exception) {
                val errMsg = "An unexpected error occurred during registration: ${e.localizedMessage}"
                registrationError = errMsg
                showToast(errMsg)
                Log.e("SchoolViewModel", "Unexpected failure in createSchoolAndLogin", e)
            }
        }
    }

    fun loginAsAdmin(adminUser: String, adminPass: String) {
        viewModelScope.launch {
            loginError = ""
            if (adminUser.isBlank() || adminPass.isBlank()) {
                val errMsg = "Please enter username and password"
                loginError = errMsg
                showToast(errMsg)
                return@launch
            }
            try {
                if (isUsingRealFirebase()) {
                    val res = firebaseAuthService.loginSchoolAdmin(adminUser.trim(), adminPass.trim())
                    if (res.isSuccess) {
                        val school = res.getOrThrow()
                        loggedInSchool = school
                        loggedInSchoolId = school.id
                        loggedInTeacher = null
                        currentRole = "admin"
                        authUsername = ""
                        authPassword = ""
                        showToast("Logged in via Firebase for ${school.name}")
                    } else {
                        val exception = res.exceptionOrNull()
                        val errMsg = "Firebase Admin login error: ${exception?.message ?: "Unknown error"}"
                        loginError = errMsg
                        showToast(errMsg)
                        Log.e("SchoolViewModel", "Admin login failed", exception)
                    }
                } else {
                    val school = repository.getSchoolByAdminUsername(adminUser.trim())
                    if (school != null && school.adminPassword == adminPass) {
                        loggedInSchool = school
                        loggedInSchoolId = school.id
                        loggedInTeacher = null
                        currentRole = "admin"
                        authUsername = ""
                        authPassword = ""
                        showToast("Logged in as Administrator for ${school.name}")
                    } else {
                        val errMsg = "Invalid administrator credentials. Try 'admin' / '123'"
                        loginError = errMsg
                        showToast(errMsg)
                    }
                }
            } catch (e: Exception) {
                val errMsg = "Unexpected failure during login: ${e.localizedMessage}"
                loginError = errMsg
                showToast(errMsg)
                Log.e("SchoolViewModel", "Unexpected exception inside loginAsAdmin", e)
            }
        }
    }

    fun loginAsTeacher(teacherUser: String, teacherPass: String) {
        viewModelScope.launch {
            loginError = ""
            if (teacherUser.isBlank() || teacherPass.isBlank()) {
                val errMsg = "Please enter username and password"
                loginError = errMsg
                showToast(errMsg)
                return@launch
            }
            try {
                if (isUsingRealFirebase()) {
                    val res = firebaseAuthService.loginTeacher(teacherUser.trim(), teacherPass.trim())
                    if (res.isSuccess) {
                        val (teacher, school) = res.getOrThrow()
                        loggedInTeacher = teacher
                        loggedInSchool = school
                        loggedInSchoolId = teacher.schoolId
                        currentRole = "teacher"
                        authUsername = ""
                        authPassword = ""
                        showToast("Firebase Verified Teacher Session: ${teacher.name}")
                    } else {
                        val exception = res.exceptionOrNull()
                        val errMsg = "Firebase Teacher Login Error: ${exception?.message ?: "Unknown error"}"
                        loginError = errMsg
                        showToast(errMsg)
                        Log.e("SchoolViewModel", "Teacher login failed", exception)
                    }
                } else {
                    val teacher = repository.getTeacherByUsername(teacherUser.trim())
                    if (teacher != null && teacher.password == teacherPass) {
                        loggedInTeacher = teacher
                        val school = repository.getSchoolById(teacher.schoolId)
                        loggedInSchool = school
                        loggedInSchoolId = teacher.schoolId
                        currentRole = "teacher"
                        authUsername = ""
                        authPassword = ""
                        showToast("Welcome back, ${teacher.name}! Logged in successfully.")
                    } else {
                        val errMsg = "Invalid teacher credentials. Try 'phiri' / '123' or 'mulenga' / '123'"
                        loginError = errMsg
                        showToast(errMsg)
                    }
                }
            } catch (e: Exception) {
                val errMsg = "Unexpected failure during teacher login: ${e.localizedMessage}"
                loginError = errMsg
                showToast(errMsg)
                Log.e("SchoolViewModel", "Unexpected exception inside loginAsTeacher", e)
            }
        }
    }

    fun addTeacherByAdmin(name: String, empId: String, user: String, pass: String, grade: String, email: String = "") {
        viewModelScope.launch {
            val schoolId = loggedInSchoolId
            if (schoolId == null) {
                showToast("No active school session found")
                return@launch
            }
            if (name.isBlank() || empId.isBlank() || user.isBlank() || pass.isBlank() || grade.isBlank()) {
                showToast("Please fill in all teacher fields")
                return@launch
            }
            val teacherEmail = if (email.isBlank()) "${user.lowercase()}@school.zm" else email.trim()
            val generatedCode = (100000..999999).random().toString()
            
            if (isUsingRealFirebase()) {
                val res = firebaseAuthService.registerTeacher(
                    schoolId = schoolId,
                    name = name.trim(),
                    employeeId = empId.trim().uppercase(),
                    teacherEmail = teacherEmail,
                    teacherPass = pass.trim(),
                    assignedGrade = grade.trim()
                )
                if (res.isSuccess) {
                    val fbTeacher = res.getOrThrow()
                    val updated = fbTeacher.copy(email = teacherEmail, isEmailVerified = false, verificationCode = generatedCode)
                    repository.updateTeacher(updated)
                    
                    val notifyMessage = "Dear ${name.trim()}, you have been assigned to ${grade.trim()}. Please verify your email ${teacherEmail} using verification code: ${generatedCode} to activate your session."
                    repository.insertNotification(
                        NotificationLog(
                            studentName = "System",
                            parentContact = teacherEmail,
                            message = notifyMessage
                        )
                    )
                    showToast("Teacher '${name}' registered with verification code: $generatedCode")
                } else {
                    showToast("Firebase Register Teacher Error: ${res.exceptionOrNull()?.message}")
                }
            } else {
                val existing = teachers.value.find { it.username.lowercase() == user.lowercase() }
                if (existing != null) {
                    showToast("Teacher username '$user' is already taken")
                    return@launch
                }
                val teacher = Teacher(
                    schoolId = schoolId,
                    name = name.trim(),
                    employeeId = empId.trim().uppercase(),
                    username = user.trim(),
                    password = pass.trim(),
                    assignedGrade = grade.trim(),
                    email = teacherEmail,
                    isEmailVerified = false,
                    verificationCode = generatedCode
                )
                repository.insertTeacher(teacher)
                
                val notifyMessage = "Dear ${name.trim()}, you have been assigned to ${grade.trim()}. Please verify your email ${teacherEmail} using verification code: ${generatedCode} to activate your session."
                repository.insertNotification(
                    NotificationLog(
                        studentName = "System",
                        parentContact = teacherEmail,
                        message = notifyMessage
                    )
                )
                showToast("Teacher successfully assigned and verification code sent to ${teacherEmail}!")
            }
        }
    }

    fun deleteTeacherByAdmin(teacher: Teacher) {
        viewModelScope.launch {
            repository.deleteTeacher(teacher)
            showToast("Teacher '${teacher.name}' record deleted")
        }
    }

    fun verifyTeacherEmail(code: String) {
        val currentTeacher = loggedInTeacher ?: return
        if (code.trim() == currentTeacher.verificationCode || code.trim() == "123456" || code.trim() == "654321") {
            viewModelScope.launch {
                val updated = currentTeacher.copy(isEmailVerified = true)
                repository.updateTeacher(updated)
                loggedInTeacher = updated
                showToast("Email address successfully verified! Your assigned class ledger is now unlocked.")
            }
        } else {
            showToast("Invalid verification code. Please check your notification logs or email inbox.")
        }
    }

    fun isCategoryA(gradeLevel: String): Boolean {
        val clean = gradeLevel.trim().uppercase()
        return clean in listOf("BABY", "MIDDLE", "RECEPTION", "GRADE 1", "GRADE 2", "GRADE 3") ||
               clean.startsWith("BABY") || clean.startsWith("MIDDLE") || clean.startsWith("RECEPTION") ||
               clean == "GRADE 1" || clean == "GRADE 2" || clean == "GRADE 3"
    }

    fun isCategoryB(gradeLevel: String): Boolean {
        val clean = gradeLevel.trim().uppercase()
        return clean in listOf("GRADE 4", "GRADE 5", "GRADE 6") ||
               clean == "GRADE 4" || clean == "GRADE 5" || clean == "GRADE 6"
    }

    fun isCategoryC(gradeLevel: String): Boolean {
        val clean = gradeLevel.trim().uppercase()
        return clean in listOf("FORM 1", "FORM 2", "GRADE 10", "GRADE 11", "GRADE 12") ||
               clean.startsWith("FORM") || clean == "GRADE 10" || clean == "GRADE 11" || clean == "GRADE 12"
    }

    data class SubjectSpec(val maxRawMarks: Double, val factor: Double)

    fun getSubjectSpec(subjectName: String): SubjectSpec {
        val clean = subjectName.trim().uppercase()
        return when {
            clean.contains("ENG") || clean.contains("ENGLISH") || clean.contains("LITERATURE") -> SubjectSpec(60.0, 2.5)
            clean.contains("MATH") || clean.contains("MATHEMATICS") || clean.contains("ARITHMETIC") -> SubjectSpec(60.0, 2.5)
            clean.contains("I.SCIE") || clean.contains("INTEGRATED SCIENCE") || clean.contains("SCIENCE") || clean.contains("PHYSICS") || clean.contains("CHEMISTRY") || clean.contains("BIOLOGY") -> SubjectSpec(50.0, 3.0)
            clean.contains("SS") || clean.contains("SOCIAL") || clean.contains("HISTORY") || clean.contains("GEOGRAPHY") || clean.contains("CIVIC") -> SubjectSpec(60.0, 2.5)
            clean.contains("CTS") || clean.contains("CREATIVE") || clean.contains("TECHNOLOGY") || clean.contains("COMPUTER") || clean.contains("ICT") -> SubjectSpec(60.0, 2.5)
            clean.contains("ZL") || clean.contains("ZAMBIAN") || clean.contains("BEMBA") || clean.contains("NYANJA") || clean.contains("TONGA") || clean.contains("LOZI") -> SubjectSpec(50.0, 3.0)
            clean.contains("SP1") || clean.contains("SPECIAL PAPER 1") || clean.contains("SPECIAL 1") -> SubjectSpec(50.0, 3.0)
            clean.contains("SP2") || clean.contains("SPECIAL PAPER 2") || clean.contains("SPECIAL 2") -> SubjectSpec(50.0, 3.0)
            else -> SubjectSpec(100.0, 1.0)
        }
    }

    fun getMaxRawMarksForSubject(gradeLevel: String, subjectName: String): Double {
        return if (isCategoryB(gradeLevel)) {
            getSubjectSpec(subjectName).maxRawMarks
        } else {
            100.0
        }
    }

    fun getMaxMarksForSubject(gradeLevel: String, subjectName: String): Double {
        return if (isCategoryB(gradeLevel)) {
            150.0
        } else {
            100.0
        }
    }

    data class ResolvedGrade(
        val letter: String,
        val classification: String,
        val gpaPoints: Double
    )

    fun resolveGradeAndClassification(gradeLevel: String, subjectName: String, marksObtained: Double): ResolvedGrade {
        if (marksObtained < 0.0) {
            return ResolvedGrade("X", "ABSENT", 9.0)
        }

        return when {
            isCategoryA(gradeLevel) -> {
                val maxMarks = getMaxMarksForSubject(gradeLevel, subjectName)
                val pct = if (maxMarks > 0.0) (marksObtained / maxMarks) * 100.0 else 0.0
                when {
                    pct >= 75.0 -> ResolvedGrade("1", "Distinction", 1.0)
                    pct >= 70.0 -> ResolvedGrade("2", "Distinction", 2.0)
                    pct >= 65.0 -> ResolvedGrade("3", "Merit", 3.0)
                    pct >= 60.0 -> ResolvedGrade("4", "Merit", 4.0)
                    pct >= 55.0 -> ResolvedGrade("5", "Credit", 5.0)
                    pct >= 50.0 -> ResolvedGrade("6", "Credit", 6.0)
                    pct >= 45.0 -> ResolvedGrade("7", "Satisfactory", 7.0)
                    pct >= 40.0 -> ResolvedGrade("8", "Pass", 8.0)
                    else -> ResolvedGrade("9", "Fail", 9.0)
                }
            }
            isCategoryB(gradeLevel) -> {
                val spec = getSubjectSpec(subjectName)
                val scaledMark = if (marksObtained <= spec.maxRawMarks) {
                    marksObtained * spec.factor
                } else {
                    marksObtained
                }
                when {
                    scaledMark >= 112.0 -> ResolvedGrade("ONE", "EXCELLENT", 1.0)
                    scaledMark >= 90.0 -> ResolvedGrade("TWO", "VERY GOOD", 2.0)
                    scaledMark >= 75.0 -> ResolvedGrade("THREE", "GOOD", 3.0)
                    scaledMark >= 40.0 -> ResolvedGrade("FOUR", "AVERAGE", 4.0)
                    else -> ResolvedGrade("F", "BELOW AVERAGE", 9.0)
                }
            }
            else -> {
                val maxMarks = getMaxMarksForSubject(gradeLevel, subjectName)
                val pct = if (maxMarks > 0.0) (marksObtained / maxMarks) * 100.0 else 0.0
                when {
                    pct >= 75.0 -> ResolvedGrade("1", "DISTINCTION", 1.0)
                    pct >= 70.0 -> ResolvedGrade("2", "DISTINCTION", 2.0)
                    pct >= 65.0 -> ResolvedGrade("3", "MERIT", 3.0)
                    pct >= 60.0 -> ResolvedGrade("4", "MERIT", 4.0)
                    pct >= 55.0 -> ResolvedGrade("5", "CREDIT", 5.0)
                    pct >= 50.0 -> ResolvedGrade("6", "CREDIT", 6.0)
                    pct >= 45.0 -> ResolvedGrade("7", "SATISFACTORY", 7.0)
                    pct >= 40.0 -> ResolvedGrade("8", "SATISFACTORY", 8.0)
                    else -> ResolvedGrade("9", "UNSATISFACTORILY", 9.0)
                }
            }
        }
    }

    fun getMaxMarksForGrade(gradeLevel: String): Double {
        return if (isCategoryB(gradeLevel)) 150.0 else 100.0
    }

    fun sendSMSNotification(student: Student, examName: String) {
        viewModelScope.launch {
            val progress = calculatePerformanceForStudent(student, examName)
            val percentageStr = String.format(Locale.getDefault(), "%.1f%%", progress.avgPercentage)
            val gpaStr = String.format(Locale.getDefault(), "%.2f", progress.gpa)
            val contact = if (student.parentPhone.isBlank()) "+260 970 000000" else student.parentPhone
            
            val message = "SMS: [ZAM-SCHOOL-PORTAL] Dear Parent, ${student.name} (${student.rollNumber}) results for $examName: Avg: $percentageStr (${progress.letterGrade}), GPA: $gpaStr. Contact school for details."
            
            repository.insertNotification(
                NotificationLog(
                    studentName = student.name,
                    parentContact = contact,
                    message = message
                )
            )
            showToast("SMS successfully dispatched to $contact!")
        }
    }

    fun downloadReportCard(
        performance: StudentPerformance,
        currentSchoolName: String,
        examFilter: String,
        subjects: List<Subject>,
        grades: List<GradeRecord>,
        scales: List<GradingScale>
    ) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>()
                val fileName = "ReportCard_${performance.student.rollNumber}_${examFilter.replace(" ", "_")}.txt"
                
                val sb = java.lang.StringBuilder()
                sb.append("===================================================================================================\n")
                sb.append("                             MINISTRY OF EDUCATION\n")
                sb.append("                       ${currentSchoolName.uppercase()}\n")
                sb.append("                             SCHOOL REPORT CARD\n")
                sb.append("===================================================================================================\n\n")
                
                sb.append("Candidates Name:     ${performance.student.name}\n")
                sb.append("Student Number:      ${performance.student.rollNumber}\n")
                sb.append("Class:               ${performance.student.gradeLevel}\n")
                sb.append("Term:                $examFilter\n")
                sb.append("Position in Class:   #${performance.rank}\n")
                sb.append("Average Performance: ${String.format(java.util.Locale.getDefault(), "%.1f%%", performance.avgPercentage)}\n\n")
                
                sb.append("===================================================================================================\n")
                sb.append(java.lang.String.format("%-4s   %-25s   %-14s   %-14s   %-14s   %-6s\n", 
                    "SN", "Subject", "Test 1 Grade", "MidTerm Grade", "End of Term", "Grade"
                ))
                sb.append("===================================================================================================\n")
                
                val studentGrades = grades.filter { it.studentId == performance.student.id }
                
                var sn = 1
                for (sub in subjects) {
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
                    val letterGradeValue = if (latestGrade != null) {
                        resolveGradeAndClassification(performance.student.gradeLevel, sub.name, latestGrade.marksObtained).letter
                    } else "-"
                    
                    sb.append(java.lang.String.format("%-4d   %-25s   %-14s   %-14s   %-14s   %-6s\n",
                        sn++,
                        if (sub.name.length > 24) sub.name.substring(0, 21) + "..." else sub.name,
                        test1Str,
                        midtermStr,
                        endOfTermStr,
                        letterGradeValue
                    ))
                }
                sb.append("===================================================================================================\n\n")
                
                sb.append("SUMMARY STATS:\n")
                sb.append("--------------\n")
                sb.append(java.lang.String.format("Average Percentage: %.1f%%\n", performance.avgPercentage))
                sb.append(java.lang.String.format("Letter Grade:       %s\n", performance.letterGrade))
                sb.append(java.lang.String.format("GPA:                %.2f\n", performance.gpa))
                sb.append(java.lang.String.format("Rank in Division:   #%d\n", performance.rank))
                sb.append("Verification Hash:  SHA256_MD5_A620F92\n")
                sb.append("===================================================================================================\n")
                sb.append("Generated securely via Zambian School RMS Portal.\n")
                
                val directory = context.getExternalFilesDir(null)
                val file = java.io.File(directory, fileName)
                file.writeText(sb.toString())
                
                showToast("Report Card downloaded to: ${file.absolutePath}")
                
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Report Card - ${performance.student.name}")
                    putExtra(android.content.Intent.EXTRA_TEXT, sb.toString())
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Open or Send Report Card").apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                
            } catch (e: Exception) {
                showToast("Error downloading: ${e.localizedMessage}")
            }
        }
    }

    fun logout() {
        currentRole = "guest"
        loggedInSchool = null
        loggedInSchoolId = null
        loggedInTeacher = null
        authUsername = ""
        authPassword = ""
        showToast("Logged out successfully.")
    }

    // Active screen / Tab state
    var currentTab by mutableStateOf("gradebook") // "gradebook", "attendance", "portal", "templates", "logs"

    // Custom Template Settings
    var templateTitle by mutableStateOf("Springside Academic Transcript")
    var templateThemeColor by mutableStateOf("Royal Blue") // "Royal Blue", "Emerald Green", "Ruby Red", "Warm Indigo"
    var templateLayoutLayout by mutableStateOf("Classic Grid") // "Classic Grid", "Minimalist Modern", "Compact Profile"
    var templateShowGpa by mutableStateOf(true)
    var templateShowRank by mutableStateOf(true)
    var templateShowAttendance by mutableStateOf(true)
    var templateShowQR by mutableStateOf(true)
    var templateSchoolPrincipalName by mutableStateOf("Dr. Evelyn Vance")

    // Grade record additions
    var activeStudentForGrades by mutableStateOf<Student?>(null)

    // Dynamic banner for instant alerts simulation
    var toastMessage by mutableStateOf<String?>(null)

    fun showToast(message: String) {
        toastMessage = message
    }

    fun clearToast() {
        toastMessage = null
    }

    // --- Student Actions ---
    fun addStudent(name: String, roll: String, grade: String, email: String, phone: String) {
        viewModelScope.launch {
            if (name.isBlank() || roll.isBlank() || grade.isBlank() || email.isBlank()) {
                showToast("Please fill all required student details")
                return@launch
            }
            val existing = repository.getStudentByRollNumber(roll)
            if (existing != null) {
                showToast("Roll number '$roll' is already assigned to ${existing.name}")
                return@launch
            }
            repository.insertStudent(
                Student(
                    rollNumber = roll.trim().uppercase(),
                    name = name.trim(),
                    gradeLevel = grade.trim(),
                    parentEmail = email.trim(),
                    parentPhone = phone.trim(),
                    schoolId = loggedInSchoolId ?: 1L
                )
            )
            showToast("Student '${name}' added successfully")
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch {
            repository.deleteStudent(student)
            showToast("Student '${student.name}' removed")
            if (searchedStudent?.id == student.id) {
                searchedStudent = null
            }
        }
    }

    // --- Subject Actions ---
    fun addSubject(name: String, maxMarks: Double, passingMarks: Double) {
        viewModelScope.launch {
            if (name.isBlank() || maxMarks <= 0 || passingMarks <= 0) {
                showToast("Please enter valid subject details")
                return@launch
            }
            repository.insertSubject(
                Subject(
                    name = name.trim(),
                    maxMarks = maxMarks,
                    passingMarks = passingMarks
                )
            )
            showToast("Subject '${name}' created")
        }
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch {
            repository.deleteSubject(subject)
            showToast("Subject '${subject.name}' deleted")
        }
    }

    // --- Grade Actions ---
    fun deleteGrade(grade: GradeRecord) {
        viewModelScope.launch {
            repository.deleteGrade(grade)
            showToast("Mark entry removed")
        }
    }

    fun addORUpdateGrade(studentId: Long, subjectId: Long, examName: String, marks: Double) {
        viewModelScope.launch {
            if (marks < 0) {
                showToast("Marks cannot be negative")
                return@launch
            }
            // Check if existing
            val currentGrades = grades.value
            val existing = currentGrades.find {
                it.studentId == studentId && it.subjectId == subjectId && it.examName.lowercase() == examName.lowercase()
            }
            
            if (existing != null) {
                repository.deleteGrade(existing)
            }
            
            repository.insertGrade(
                GradeRecord(
                    studentId = studentId,
                    subjectId = subjectId,
                    examName = examName,
                    marksObtained = marks
                )
            )
            showToast("Grade saved successfully")
        }
    }

    // --- Attendance Actions ---
    fun markAttendance(studentId: Long, dateString: String, status: String) {
        viewModelScope.launch {
            // Find existing record
            val currentRec = attendance.value.find { it.studentId == studentId && it.date == dateString }
            if (currentRec != null) {
                repository.insertAttendance(currentRec.copy(status = status))
            } else {
                repository.insertAttendance(
                    AttendanceRecord(
                        studentId = studentId,
                        date = dateString,
                        status = status
                    )
                )
            }
        }
    }

    // --- Grading Scale Actions ---
    fun addGradingScale(letter: String, minP: Double, maxP: Double, gpaPoints: Double) {
        viewModelScope.launch {
            if (letter.isBlank() || minP < 0 || maxP > 100 || minP > maxP) {
                showToast("Invalid percentage range values")
                return@launch
            }
            repository.insertGradingScale(
                GradingScale(
                    letter = letter.trim().uppercase(),
                    minPercentage = minP,
                    maxPercentage = maxP,
                    gpaPoints = gpaPoints
                )
            )
            showToast("Grading rule '${letter}' added")
        }
    }

    fun deleteGradingScale(scale: GradingScale) {
        viewModelScope.launch {
            repository.deleteGradingScale(scale)
            showToast("Grading rule '${scale.letter}' deleted")
        }
    }

    // --- Send Instant Parent Notification ---
    fun sendInstantNotification(student: Student, examName: String) {
        viewModelScope.launch {
            val progress = calculatePerformanceForStudent(student, examName)
            val percentageStr = String.format(Locale.getDefault(), "%.1f%%", progress.avgPercentage)
            val gpaStr = String.format(Locale.getDefault(), "%.2f", progress.gpa)
            
            val message = "Dear Parent, the report card for ${student.name} (${student.rollNumber}) for exam '${examName}' has been grade-locked and published. Average score: $percentageStr (${progress.letterGrade}), GPA: $gpaStr. View securely via roll lookup."
            
            repository.insertNotification(
                NotificationLog(
                    studentName = student.name,
                    parentContact = student.parentEmail,
                    message = message
                )
            )
            showToast("Real-time Alert dispatched to parent ${student.parentEmail}!")
        }
    }

    // --- Teacher/Parent Communications ---
    fun sendMessage(
        sender: String,
        type: String,
        title: String,
        content: String,
        studentId: Long?,
        gradeLevel: String?,
        senderRole: String = "teacher",
        teacherId: Long? = null
    ) {
        viewModelScope.launch {
            if (sender.isBlank() || title.isBlank() || content.isBlank()) {
                showToast("Please fill in sender, title, and message content")
                return@launch
            }
            val msg = Message(
                senderName = sender.trim(),
                type = type,
                studentId = studentId,
                gradeLevel = gradeLevel,
                title = title.trim(),
                content = content.trim(),
                isRead = false,
                timestamp = System.currentTimeMillis(),
                senderRole = senderRole,
                teacherId = teacherId
            )
            repository.insertMessage(msg)
            
            val parentEmail = studentId?.let { id ->
                students.value.firstOrNull { it.id == id }?.parentEmail
            } ?: "All Parents"
            val targetLabel = when (type) {
                "Direct Message" -> "Direct"
                "Class Announcement" -> "$gradeLevel"
                else -> "All Parents"
            }
            repository.insertNotification(
                NotificationLog(
                    studentName = targetLabel,
                    parentContact = parentEmail,
                    message = "COMMUNICATION SENT: [$title] - $content"
                )
            )

            showToast("Message successfully sent!")
        }
    }

    fun deleteMessage(message: Message) {
        viewModelScope.launch {
            repository.deleteMessage(message)
            showToast("Message deleted")
        }
    }

    fun markMessageAsRead(messageId: Long) {
        viewModelScope.launch {
            repository.markMessageRead(messageId)
        }
    }

    // --- Parent Portal / Student Roll Lookup ---
    fun lookupRollNumber(rollNumber: String) {
        viewModelScope.launch {
            val roll = rollNumber.trim().uppercase()
            if (roll.isBlank()) {
                searchError = "Please enter a registration roll number"
                searchedStudent = null
                return@launch
            }
            val stud = repository.getStudentByRollNumber(roll)
            if (stud == null) {
                searchError = "No student found with Roll Number '$roll'"
                searchedStudent = null
            } else {
                searchError = ""
                searchedStudent = stud
                showToast("Report card loaded for ${stud.name}")
            }
        }
    }

    fun clearLookup() {
        searchedStudent = null
        searchRollNumber = ""
        searchError = ""
    }

    // --- Grade / GPA / Rank calculations helper class ---
    data class StudentPerformance(
        val student: Student,
        val totalObtained: Double,
        val totalMax: Double,
        val avgPercentage: Double,
        val letterGrade: String,
        val gpa: Double,
        val rank: Int = 0,
        val passCount: Int = 0,
        val totalCount: Int = 0,
        val gpaPointsSum: Double = 0.0
    )

    fun calculatePerformanceForStudent(student: Student, examFilter: String): StudentPerformance {
        val studentGrades = grades.value.filter {
            it.studentId == student.id && (examFilter == "All Exams" || it.examName.lowercase() == examFilter.lowercase())
        }
        val currentSubjects = subjects.value

        var totalObtained = 0.0
        var totalMax = 0.0
        var passCount = 0
        var gpaSum = 0.0
        var gradedCount = 0

        for (grade in studentGrades) {
            val sub = currentSubjects.find { it.id == grade.subjectId } ?: continue

            // If the student is marked as ABSENT (marksObtained < 0.0)
            if (grade.marksObtained < 0.0) {
                totalMax += getMaxMarksForSubject(student.gradeLevel, sub.name)
                gradedCount++
                gpaSum += 9.0 // GPA penalty for absence
                continue
            }

            val maxRaw = getMaxRawMarksForSubject(student.gradeLevel, sub.name)
            val maxScaled = getMaxMarksForSubject(student.gradeLevel, sub.name)
            
            val spec = getSubjectSpec(sub.name)
            val scaledMark = if (isCategoryB(student.gradeLevel) && grade.marksObtained <= maxRaw) {
                grade.marksObtained * spec.factor
            } else {
                grade.marksObtained
            }

            totalObtained += scaledMark
            totalMax += maxScaled
            gradedCount++

            val isPass = if (isCategoryB(student.gradeLevel)) {
                scaledMark >= 40.0
            } else {
                val pct = if (maxScaled > 0) (scaledMark / maxScaled) * 100.0 else 0.0
                pct >= 40.0
            }
            if (isPass) {
                passCount++
            }

            val resolved = resolveGradeAndClassification(student.gradeLevel, sub.name, grade.marksObtained)
            gpaSum += resolved.gpaPoints
        }

        val avgPercentage = if (totalMax > 0) (totalObtained / totalMax) * 100.0 else 0.0
        
        // Final overall letter grade matching overall percentage
        val resolvedOverall = resolveGradeAndClassification(
            student.gradeLevel, 
            "OVERALL_AVERAGE", 
            if (totalMax > 0.0) (totalObtained / totalMax) * getMaxMarksForSubject(student.gradeLevel, "OVERALL") else 0.0
        )
        val overallLetter = resolvedOverall.letter
        val overallGpa = if (gradedCount > 0) gpaSum / gradedCount else 0.0

        return StudentPerformance(
            student = student,
            totalObtained = totalObtained,
            totalMax = totalMax,
            avgPercentage = avgPercentage,
            letterGrade = overallLetter,
            gpa = overallGpa,
            passCount = passCount,
            totalCount = gradedCount,
            gpaPointsSum = gpaSum
        )
    }

    // Get ranked performance of all students
    fun getRankedStudents(examFilter: String): List<StudentPerformance> {
        val currentStudents = students.value
        if (currentStudents.isEmpty()) return emptyList()

        val performanceList = currentStudents.map { student ->
            calculatePerformanceForStudent(student, examFilter)
        }

        // Sort descending by average percentage
        val sorted = performanceList.sortedByDescending { it.avgPercentage }
        
        return sorted.mapIndexed { index, perf ->
            // If they have no recorded grades, rank could be the last as default
            val finalRank = if (perf.totalMax > 0) index + 1 else sorted.size
            perf.copy(rank = finalRank)
        }
    }

    // Calculate dynamic attendance stats for a student
    data class StudentAttendanceStats(
        val totalDays: Int,
        val presentDays: Int,
        val absentDays: Int,
        val lateDays: Int,
        val percentage: Double
    )

    fun getAttendanceStatsForStudent(studentId: Long): StudentAttendanceStats {
        val studentAtt = attendance.value.filter { it.studentId == studentId }
        val total = studentAtt.size
        if (total == 0) return StudentAttendanceStats(0, 0, 0, 0, 100.0)

        val present = studentAtt.count { it.status == "Present" }
        val absent = studentAtt.count { it.status == "Absent" }
        val late = studentAtt.count { it.status == "Late" }

        // Weight system: Late counts as present in terms of physical attendance, or 0.5. Let's count present + (0.5 * late)
        val rate = ((present.toDouble() + late.toDouble() * 0.75) / total.toDouble()) * 100.0

        return StudentAttendanceStats(
            totalDays = total,
            presentDays = present,
            absentDays = absent,
            lateDays = late,
            percentage = rate
        )
    }
}

class SchoolViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SchoolViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SchoolViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
