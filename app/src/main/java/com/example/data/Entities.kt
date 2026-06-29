package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rollNumber: String,
    val name: String,
    val gradeLevel: String, // e.g. "Grade 10"
    val parentEmail: String,
    val parentPhone: String,
    val schoolId: Long = 1L
)

@Entity(tableName = "schools")
data class School(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val schoolCode: String, // e.g. "ECZ/LSK/204"
    val address: String,
    val contact: String,
    val adminUsername: String,
    val adminPassword: String
)

@Entity(tableName = "teachers")
data class Teacher(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: Long,
    val name: String,
    val employeeId: String,
    val username: String,
    val password: String,
    val assignedGrade: String, // e.g., "Grade 10", "Grade 11"
    val subjectId: Long? = null, // Optional subject being taught
    val email: String = "teacher@school.zm",
    val isEmailVerified: Boolean = false,
    val verificationCode: String? = null
)

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val maxMarks: Double = 100.0,
    val passingMarks: Double = 40.0
)

@Entity(tableName = "grade_records")
data class GradeRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val subjectId: Long,
    val examName: String, // e.g. "Term Exam 1", "Term Exam 2"
    val marksObtained: Double
)

@Entity(tableName = "attendance_records")
data class AttendanceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val date: String, // "YYYY-MM-DD"
    val status: String // "Present", "Absent", "Late"
)

@Entity(tableName = "grading_scales")
data class GradingScale(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val letter: String, // "A+", "A", "B", etc.
    val minPercentage: Double,
    val maxPercentage: Double,
    val gpaPoints: Double
)

@Entity(tableName = "notification_logs")
data class NotificationLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentName: String,
    val parentContact: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderName: String,
    val type: String, // "Direct Message", "Class Announcement", "School Broadcast"
    val studentId: Long? = null, // null for Broadcasts
    val gradeLevel: String? = null, // e.g., "Grade 10" for Class Announcement, null for Direct/School
    val title: String,
    val content: String,
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val senderRole: String = "teacher", // "teacher", "parent", "admin"
    val teacherId: Long? = null // Specific teacher involved in direct message threads
)

