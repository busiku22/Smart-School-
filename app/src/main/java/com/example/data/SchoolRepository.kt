package com.example.data

import com.example.data.SchoolDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SchoolRepository(private val dao: SchoolDao) {

    val allStudents: Flow<List<Student>> = dao.getAllStudents()
    val allSubjects: Flow<List<Subject>> = dao.getAllSubjects()
    val allGrades: Flow<List<GradeRecord>> = dao.getAllGrades()
    val allAttendance: Flow<List<AttendanceRecord>> = dao.getAllAttendance()
    val allGradingScales: Flow<List<GradingScale>> = dao.getAllGradingScales()
    val allNotifications: Flow<List<NotificationLog>> = dao.getAllNotifications()
    val allMessages: Flow<List<Message>> = dao.getAllMessages()

    fun getStudentById(id: Long): Flow<Student?> = dao.getStudentById(id)
    fun getGradesForStudent(studentId: Long): Flow<List<GradeRecord>> = dao.getGradesForStudent(studentId)
    fun getAttendanceForStudent(studentId: Long): Flow<List<AttendanceRecord>> = dao.getAttendanceForStudent(studentId)
    fun getAttendanceForDate(date: String): Flow<List<AttendanceRecord>> = dao.getAttendanceForDate(date)

    suspend fun getStudentByRollNumber(rollNumber: String): Student? = dao.getStudentByRollNumber(rollNumber)

    suspend fun insertStudent(student: Student) = dao.insertStudent(student)
    suspend fun updateStudent(student: Student) = dao.updateStudent(student)
    suspend fun deleteStudent(student: Student) = dao.deleteStudent(student)

    suspend fun insertSubject(subject: Subject) = dao.insertSubject(subject)
    suspend fun updateSubject(subject: Subject) = dao.updateSubject(subject)
    suspend fun deleteSubject(subject: Subject) = dao.deleteSubject(subject)

    suspend fun insertGrade(grade: GradeRecord) = dao.insertGrade(grade)
    suspend fun deleteGrade(grade: GradeRecord) = dao.deleteGrade(grade)

    suspend fun insertAttendance(attendance: AttendanceRecord) = dao.insertAttendance(attendance)
    suspend fun insertAttendanceList(attendanceList: List<AttendanceRecord>) = dao.insertAttendanceList(attendanceList)

    suspend fun insertGradingScale(scale: GradingScale) = dao.insertGradingScale(scale)
    suspend fun deleteGradingScale(scale: GradingScale) = dao.deleteGradingScale(scale)

    suspend fun insertNotification(notification: NotificationLog) = dao.insertNotification(notification)

    suspend fun insertMessage(message: Message) = dao.insertMessage(message)
    suspend fun updateMessage(message: Message) = dao.updateMessage(message)
    suspend fun deleteMessage(message: Message) = dao.deleteMessage(message)
    suspend fun markMessageRead(messageId: Long) = dao.markMessageRead(messageId)

    // Schools and Teachers exposed
    val allSchools: Flow<List<School>> = dao.getAllSchools()
    val allTeachers: Flow<List<Teacher>> = dao.getAllTeachers()

    fun getTeachersForSchool(schoolId: Long): Flow<List<Teacher>> = dao.getTeachersForSchool(schoolId)
    suspend fun getSchoolById(schoolId: Long): School? = dao.getSchoolById(schoolId)
    suspend fun getSchoolByAdminUsername(username: String): School? = dao.getSchoolByAdminUsername(username)
    suspend fun insertSchool(school: School): Long = dao.insertSchool(school)
    suspend fun updateSchool(school: School) = dao.updateSchool(school)
    suspend fun deleteSchool(school: School) = dao.deleteSchool(school)

    suspend fun getTeacherByUsername(username: String): Teacher? = dao.getTeacherByUsername(username)
    suspend fun insertTeacher(teacher: Teacher): Long = dao.insertTeacher(teacher)
    suspend fun updateTeacher(teacher: Teacher) = dao.updateTeacher(teacher)
    suspend fun deleteTeacher(teacher: Teacher) = dao.deleteTeacher(teacher)

    // Run prepopulate check to insert visual items if database is empty initially
    suspend fun prepopulateIfEmpty() {
        val currentStudents = allStudents.first()
        if (currentStudents.isEmpty()) {
            // 0. Seed a default Zambian school & school teachers
            val schoolId = dao.insertSchool(School(
                name = "Chalo Trust School",
                schoolCode = "ECZ/LSK/204",
                address = "Chamba Valley, Lusaka, Zambia",
                contact = "+260 211 294021",
                adminUsername = "admin",
                adminPassword = "123"
            ))

            dao.insertTeacher(Teacher(
                schoolId = schoolId,
                name = "Mr. Benson Phiri",
                employeeId = "T-2026-004",
                username = "phiri",
                password = "123",
                assignedGrade = "Grade 10",
                email = "benson.phiri@school.zm",
                isEmailVerified = true
            ))

            dao.insertTeacher(Teacher(
                schoolId = schoolId,
                name = "Mrs. Joyce Mulenga",
                employeeId = "T-2026-009",
                username = "mulenga",
                password = "123",
                assignedGrade = "Grade 5",
                email = "joyce.mulenga@school.zm",
                isEmailVerified = true
            ))

            dao.insertTeacher(Teacher(
                schoolId = schoolId,
                name = "Mrs. Mary Tembo",
                employeeId = "T-2026-012",
                username = "tembo",
                password = "123",
                assignedGrade = "Grade 1",
                email = "mary.tembo@school.zm",
                isEmailVerified = true
            ))

            // 1. Insert Students linked to seeded School
            val studentIds = mutableListOf<Long>()
            studentIds.add(dao.insertStudent(Student(rollNumber = "RMS1001", name = "Emma Watson", gradeLevel = "Grade 10", parentEmail = "emma.watson@parent.com", parentPhone = "+260 977 123456", schoolId = schoolId)))
            studentIds.add(dao.insertStudent(Student(rollNumber = "RMS1002", name = "Liam Neeson", gradeLevel = "Grade 10", parentEmail = "liam.neeson@parent.com", parentPhone = "+260 966 654321", schoolId = schoolId)))
            studentIds.add(dao.insertStudent(Student(rollNumber = "RMS1003", name = "Chipo Banda", gradeLevel = "Grade 5", parentEmail = "chipo.banda@parent.com", parentPhone = "+260 955 789012", schoolId = schoolId)))
            studentIds.add(dao.insertStudent(Student(rollNumber = "RMS1004", name = "Mwansa Kabwe", gradeLevel = "Grade 1", parentEmail = "mwansa.kabwe@parent.com", parentPhone = "+260 971 456789", schoolId = schoolId)))
            studentIds.add(dao.insertStudent(Student(rollNumber = "RMS1005", name = "Albert Einstein", gradeLevel = "Grade 12", parentEmail = "albert.einstein@parent.com", parentPhone = "+260 965 987654", schoolId = schoolId)))

            // 2. Insert standard ECZ Zambian High School Grading scales (1 is best, 9 is fail)
            val defaultScales = listOf(
                GradingScale(letter = "1 (Distinction)", minPercentage = 75.0, maxPercentage = 100.0, gpaPoints = 1.0),
                GradingScale(letter = "2 (Distinction)", minPercentage = 70.0, maxPercentage = 74.99, gpaPoints = 2.0),
                GradingScale(letter = "3 (Merit)", minPercentage = 65.0, maxPercentage = 69.99, gpaPoints = 3.0),
                GradingScale(letter = "4 (Merit)", minPercentage = 60.0, maxPercentage = 64.99, gpaPoints = 4.0),
                GradingScale(letter = "5 (Credit)", minPercentage = 55.0, maxPercentage = 59.99, gpaPoints = 5.0),
                GradingScale(letter = "6 (Credit)", minPercentage = 50.0, maxPercentage = 54.99, gpaPoints = 6.0),
                GradingScale(letter = "7 (Satisfactory)", minPercentage = 45.0, maxPercentage = 49.99, gpaPoints = 7.0),
                GradingScale(letter = "8 (Pass)", minPercentage = 40.0, maxPercentage = 44.99, gpaPoints = 8.0),
                GradingScale(letter = "9 (Fail)", minPercentage = 0.0, maxPercentage = 39.99, gpaPoints = 9.0)
            )
            for (scale in defaultScales) {
                dao.insertGradingScale(scale)
            }

            // 3. Insert Subjects
            val subjects = listOf(
                "English Language", 
                "Mathematics", 
                "Integrated Science", 
                "Social Studies", 
                "Creative and Technology Studies (CTS)", 
                "Zambian Languages", 
                "Special Paper 1 (SP1)", 
                "Special Paper 2 (SP2)"
            )
            val subjectIds = mutableListOf<Long>()
            for (subName in subjects) {
                subjectIds.add(dao.insertSubject(Subject(name = subName, maxMarks = 100.0, passingMarks = 40.0)))
            }

            // 4. Insert Grade Records (some Test 1, Midterms & Finals)
            // Student 1 (Emma Watson) - High Performer
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[0], examName = "Test 1", marksObtained = 88.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[1], examName = "Test 1", marksObtained = 92.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[0], examName = "Midterm", marksObtained = 98.0)) // Math
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[1], examName = "Midterm", marksObtained = 94.0)) // Science
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[2], examName = "Midterm", marksObtained = 95.0)) // English
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[3], examName = "Midterm", marksObtained = 88.0)) // History
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[4], examName = "Midterm", marksObtained = 92.0)) // Physics

            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[0], examName = "Final", marksObtained = 99.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[1], examName = "Final", marksObtained = 96.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[2], examName = "Final", marksObtained = 97.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[3], examName = "Final", marksObtained = 91.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[0], subjectId = subjectIds[4], examName = "Final", marksObtained = 95.0))

            // Student 2 (Liam Neeson) - Average Performer
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[0], examName = "Midterm", marksObtained = 72.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[1], examName = "Midterm", marksObtained = 78.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[2], examName = "Midterm", marksObtained = 85.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[3], examName = "Midterm", marksObtained = 64.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[4], examName = "Midterm", marksObtained = 69.0))
            
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[0], examName = "Final", marksObtained = 75.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[1], examName = "Final", marksObtained = 81.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[2], examName = "Final", marksObtained = 88.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[3], examName = "Final", marksObtained = 68.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[1], subjectId = subjectIds[4], examName = "Final", marksObtained = 70.0))

            // Student 3 (Chipo Banda) - Upper Primary (Grade 5)
            dao.insertGrade(GradeRecord(studentId = studentIds[2], subjectId = subjectIds[0], examName = "Test 1", marksObtained = 48.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[2], subjectId = subjectIds[1], examName = "Test 1", marksObtained = 45.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[2], subjectId = subjectIds[0], examName = "Midterm", marksObtained = 52.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[2], subjectId = subjectIds[1], examName = "Midterm", marksObtained = 50.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[2], subjectId = subjectIds[2], examName = "Midterm", marksObtained = 41.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[2], subjectId = subjectIds[3], examName = "Midterm", marksObtained = 46.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[2], subjectId = subjectIds[0], examName = "Final", marksObtained = 55.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[2], subjectId = subjectIds[1], examName = "Final", marksObtained = 52.0))

            // Student 4 (Mwansa Kabwe) - Lower Primary (Grade 1)
            dao.insertGrade(GradeRecord(studentId = studentIds[3], subjectId = subjectIds[0], examName = "Test 1", marksObtained = 78.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[3], subjectId = subjectIds[1], examName = "Test 1", marksObtained = 82.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[3], subjectId = subjectIds[0], examName = "Midterm", marksObtained = 82.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[3], subjectId = subjectIds[1], examName = "Midterm", marksObtained = 85.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[3], subjectId = subjectIds[2], examName = "Midterm", marksObtained = 71.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[3], subjectId = subjectIds[0], examName = "Final", marksObtained = 85.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[3], subjectId = subjectIds[1], examName = "Final", marksObtained = 88.0))

            // Student 5 (Albert Einstein) - Absolute genius in Physics/Math
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[0], examName = "Midterm", marksObtained = 100.0)) // Math
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[1], examName = "Midterm", marksObtained = 99.0)) // Science
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[2], examName = "Midterm", marksObtained = 60.0)) // English Lit
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[3], examName = "Midterm", marksObtained = 78.0)) // History
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[4], examName = "Midterm", marksObtained = 100.0)) // Physics

            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[0], examName = "Final", marksObtained = 100.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[1], examName = "Final", marksObtained = 100.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[2], examName = "Final", marksObtained = 65.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[3], examName = "Final", marksObtained = 82.0))
            dao.insertGrade(GradeRecord(studentId = studentIds[4], subjectId = subjectIds[4], examName = "Final", marksObtained = 100.0))

            // 5. Insert Attendance Records (past few days)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val todayStr = sdf.format(Date())
            val yesterdayStr = sdf.format(Date(System.currentTimeMillis() - 86400000))
            val dayBeforeStr = sdf.format(Date(System.currentTimeMillis() - 172800000))

            val defaultAttendance = listOf(
                // Today
                AttendanceRecord(studentId = studentIds[0], date = todayStr, status = "Present"),
                AttendanceRecord(studentId = studentIds[1], date = todayStr, status = "Absent"),
                AttendanceRecord(studentId = studentIds[2], date = todayStr, status = "Present"),
                AttendanceRecord(studentId = studentIds[3], date = todayStr, status = "Late"),
                AttendanceRecord(studentId = studentIds[4], date = todayStr, status = "Present"),

                // Yesterday
                AttendanceRecord(studentId = studentIds[0], date = yesterdayStr, status = "Present"),
                AttendanceRecord(studentId = studentIds[1], date = yesterdayStr, status = "Present"),
                AttendanceRecord(studentId = studentIds[2], date = yesterdayStr, status = "Present"),
                AttendanceRecord(studentId = studentIds[3], date = yesterdayStr, status = "Present"),
                AttendanceRecord(studentId = studentIds[4], date = yesterdayStr, status = "Late"),

                // Day before
                AttendanceRecord(studentId = studentIds[0], date = dayBeforeStr, status = "Present"),
                AttendanceRecord(studentId = studentIds[1], date = dayBeforeStr, status = "Absent"),
                AttendanceRecord(studentId = studentIds[2], date = dayBeforeStr, status = "Late"),
                AttendanceRecord(studentId = studentIds[3], date = dayBeforeStr, status = "Present"),
                AttendanceRecord(studentId = studentIds[4], date = dayBeforeStr, status = "Present")
            )
            dao.insertAttendanceList(defaultAttendance)

            // 6. Insert initial notification logs
            dao.insertNotification(NotificationLog(studentName = "Liam Neeson", parentContact = "liam.neeson@parent.com", message = "Exam Published: Term 'Midterm' report card is ready for download. Secured Digital ID appended."))
            dao.insertNotification(NotificationLog(studentName = "Albert Einstein", parentContact = "albert.einstein@parent.com", message = "Exam Published: Term 'Final' report card is ready for download. Perfect score achieved in Physics and Mathematics."))

            // 7. Insert initial communications / messages
            dao.insertMessage(Message(
                senderName = "Mrs. Sarah Jenkins (Math Dept)",
                type = "Direct Message",
                studentId = studentIds[0], // Emma Watson's parents
                title = "Emma's exceptional performance",
                content = "Dear Parent, Emma has achieved a perfect score on her calculus assessment today! She is displaying mathematical thinking, and we recommend her for the Math Olympiad team.",
                isRead = false,
                timestamp = System.currentTimeMillis() - 7200000 // 2 hours ago
            ))

            dao.insertMessage(Message(
                senderName = "Mr. David Miller (Science Head)",
                type = "Direct Message",
                studentId = studentIds[1], // Liam Neeson's parents
                title = "Science Lab report due",
                content = "Dear Parent, Liam was unable to submit his chemistry lab book yesterday. Please remind him to submit it by Monday morning for evaluation.",
                isRead = true,
                timestamp = System.currentTimeMillis() - 86400000 // 1 day ago
            ))

            dao.insertMessage(Message(
                senderName = "Principal Evelyn Vance",
                type = "School Broadcast",
                title = "Annual PTA General Assembly",
                content = "Dear Parents and Guardians, Our Annual PTA conference will be held next Friday at 5:00 PM in the auditorium. Refreshments will be served. We hope to see you there!",
                isRead = false,
                timestamp = System.currentTimeMillis() - 172800000 // 2 days ago
            ))

            dao.insertMessage(Message(
                senderName = "Grade 10 Lead Coordinators",
                type = "Class Announcement",
                gradeLevel = "Grade 10",
                title = "Semester Science Expo Schedule",
                content = "Hello Parents! The Class 10 Science Exhibition will be set up next Tuesday. Parents are cordially invited to visit and review student projects between 10:00 AM and 1:00 PM.",
                isRead = false,
                timestamp = System.currentTimeMillis() - 345600000 // 4 days ago
            ))
        }
    }
}
