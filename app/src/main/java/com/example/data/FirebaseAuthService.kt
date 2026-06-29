package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

/**
 * Handles Firebase role-based authentication and metadata synchronization.
 * Gracefully falls back to local database simulation if credentials are not configured in BuildConfig.
 */
class FirebaseAuthService(private val context: Context, private val schoolDao: SchoolDao) {

    private val TAG = "FirebaseAuthService"

    private var firebaseAuth: FirebaseAuth? = null
    private var firebaseFirestore: FirebaseFirestore? = null
    private var isRealFirebaseInitialized = false

    init {
        initializeFirebase()
    }

    private fun initializeFirebase() {
        try {
            // Check if Firebase is already initialized by system
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                firebaseAuth = FirebaseAuth.getInstance()
                firebaseFirestore = FirebaseFirestore.getInstance()
                isRealFirebaseInitialized = true
                Log.d(TAG, "Firebase initialized automatically through pre-existing system.")
                return
            }

            // Programmatic Firebase Setup using injected variables to bypass google-services.json mandate
            val apiKey = BuildConfig.FIREBASE_API_KEY
            val appId = BuildConfig.FIREBASE_APP_ID
            val projectId = BuildConfig.FIREBASE_PROJECT_ID

            val isValidKey = apiKey.isNotEmpty() && apiKey != "MY_FIREBASE_API_KEY_PLACEHOLDER"
            val isValidAppId = appId.isNotEmpty() && appId != "MY_FIREBASE_APP_ID_PLACEHOLDER"
            val isValidProject = projectId.isNotEmpty() && projectId != "MY_FIREBASE_PROJECT_ID_PLACEHOLDER"

            if (isValidKey && isValidAppId && isValidProject) {
                val options = FirebaseOptions.Builder()
                    .setApiKey(apiKey)
                    .setApplicationId(appId)
                    .setProjectId(projectId)
                    .build()

                FirebaseApp.initializeApp(context, options)
                firebaseAuth = FirebaseAuth.getInstance()
                firebaseFirestore = FirebaseFirestore.getInstance()
                isRealFirebaseInitialized = true
                Log.d(TAG, "Firebase initialized successfully with credentials.")
            } else {
                Log.w(TAG, "Using Local Room fallback. Firebase configuration not fully configured.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Firebase: ${e.message}. Using high-fidelity local mode.")
        }
    }

    fun isUsingRealFirebase(): Boolean {
        val apiKey = BuildConfig.FIREBASE_API_KEY
        val appId = BuildConfig.FIREBASE_APP_ID
        val projectId = BuildConfig.FIREBASE_PROJECT_ID

        val isValidKey = apiKey.isNotEmpty() && apiKey != "MY_FIREBASE_API_KEY_PLACEHOLDER"
        val isValidAppId = appId.isNotEmpty() && appId != "MY_FIREBASE_APP_ID_PLACEHOLDER"
        val isValidProject = projectId.isNotEmpty() && projectId != "MY_FIREBASE_PROJECT_ID_PLACEHOLDER"

        return isRealFirebaseInitialized && firebaseAuth != null && isValidKey && isValidAppId && isValidProject
    }

    /**
     * Signs up a new School Administrator in Firebase and creates school metadata in Firestore.
     */
    suspend fun registerSchoolAdmin(
        schoolName: String,
        schoolCode: String,
        address: String,
        contact: String,
        adminEmail: String,
        adminPass: String
    ): Result<School> {
        if (!isUsingRealFirebase()) {
            // Fallback: Local database simulation
            return try {
                val school = School(
                    name = schoolName,
                    schoolCode = schoolCode,
                    address = address,
                    contact = contact,
                    adminUsername = adminEmail,
                    adminPassword = adminPass
                )
                val newId = schoolDao.insertSchool(school)
                Result.success(school.copy(id = newId))
            } catch (e: Exception) {
                Log.e(TAG, "Local Sandbox School Admin registration failed for $adminEmail: ${e.message}", e)
                Result.failure(e)
            }
        }

        return try {
            val auth = firebaseAuth ?: throw Exception("Auth system unavailable")
            val firestore = firebaseFirestore ?: throw Exception("Database system unavailable")

            // 1. Create Firebase Auth account using email and password
            val authResult = auth.createUserWithEmailAndPassword(adminEmail, adminPass).await()
            val firebaseUser = authResult.user ?: throw Exception("Unable to create user credentials")

            // 2. Insert into Local DB (SQLite Room)
            val school = School(
                name = schoolName,
                schoolCode = schoolCode,
                address = address,
                contact = contact,
                adminUsername = adminEmail,
                adminPassword = adminPass
            )
            val localId = schoolDao.insertSchool(school)
            val completeSchool = school.copy(id = localId)

            // 3. Record Metadata in Firestore for Role-Based Access Controls
            val schoolMap = hashMapOf(
                "id" to localId,
                "name" to schoolName,
                "schoolCode" to schoolCode,
                "address" to address,
                "contact" to contact,
                "adminUid" to firebaseUser.uid,
                "adminEmail" to adminEmail,
                "role" to "admin"
            )
            firestore.collection("schools").document(localId.toString()).set(schoolMap).await()
            firestore.collection("users").document(firebaseUser.uid).set(
                hashMapOf(
                    "role" to "admin",
                    "schoolId" to localId,
                    "email" to adminEmail
                )
            ).await()

            Result.success(completeSchool)
        } catch (e: Exception) {
            Log.e(TAG, "Firebase School Admin registration failed for $adminEmail: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Authenticates a School Administrator using Firebase Auth.
     */
    suspend fun loginSchoolAdmin(adminEmail: String, adminPass: String): Result<School> {
        if (!isUsingRealFirebase()) {
            // Fallback: Local lookup
            val school = schoolDao.getSchoolByAdminUsername(adminEmail)
            return if (school != null && school.adminPassword == adminPass) {
                Result.success(school)
            } else {
                Result.failure(Exception("Invalid local administrator credentials"))
            }
        }

        return try {
            val auth = firebaseAuth ?: throw Exception("Auth system unavailable")
            val firestore = firebaseFirestore ?: throw Exception("Database system unavailable")

            val authResult = auth.signInWithEmailAndPassword(adminEmail, adminPass).await()
            val uid = authResult.user?.uid ?: throw Exception("User is null")

            // Inspect user role mapping in Firestore
            val userSnap = firestore.collection("users").document(uid).get().await()
            val role = userSnap.getString("role")
            val schoolId = userSnap.getLong("schoolId")

            if (role != "admin" || schoolId == null) {
                throw Exception("Access Denied: This account is not a school administrator.")
            }

            // Sync with local DB or fallback to Firestore source metadata
            var schoolLocal = schoolDao.getSchoolById(schoolId)
            if (schoolLocal == null) {
                val schoolSnap = firestore.collection("schools").document(schoolId.toString()).get().await()
                schoolLocal = School(
                    id = schoolId,
                    name = schoolSnap.getString("name") ?: "Zambian School",
                    schoolCode = schoolSnap.getString("schoolCode") ?: "ECZ/2026/001",
                    address = schoolSnap.getString("address") ?: "",
                    contact = schoolSnap.getString("contact") ?: "",
                    adminUsername = adminEmail,
                    adminPassword = adminPass
                )
                schoolDao.insertSchool(schoolLocal)
            }

            Result.success(schoolLocal)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Registers a new Teacher in Firebase and assigns them their grade.
     */
    suspend fun registerTeacher(
        schoolId: Long,
        name: String,
        employeeId: String,
        teacherEmail: String,
        teacherPass: String,
        assignedGrade: String
    ): Result<Teacher> {
        if (!isUsingRealFirebase()) {
            // Fallback: local
            return try {
                val teacher = Teacher(
                    schoolId = schoolId,
                    name = name,
                    employeeId = employeeId,
                    username = teacherEmail,
                    password = teacherPass,
                    assignedGrade = assignedGrade
                )
                val newId = schoolDao.insertTeacher(teacher)
                Result.success(teacher.copy(id = newId))
            } catch (e: Exception) {
                Log.e(TAG, "Local Sandbox Teacher registration failed for $teacherEmail: ${e.message}", e)
                Result.failure(e)
            }
        }

        return try {
            val auth = firebaseAuth ?: throw Exception("Auth system unavailable")
            val firestore = firebaseFirestore ?: throw Exception("Database system unavailable")

            // 1. Create User in Firebase Auth
            val authResult = auth.createUserWithEmailAndPassword(teacherEmail, teacherPass).await()
            val firebaseUser = authResult.user ?: throw Exception("Unable to register credentials")

            // 2. Insert into Local DB
            val teacher = Teacher(
                schoolId = schoolId,
                name = name,
                employeeId = employeeId,
                username = teacherEmail,
                password = teacherPass,
                assignedGrade = assignedGrade
            )
            val teacherId = schoolDao.insertTeacher(teacher)
            val completeTeacher = teacher.copy(id = teacherId)

            // 3. Document in Firestore (RBAC profiles)
            val usersMap = hashMapOf(
                "role" to "teacher",
                "schoolId" to schoolId,
                "teacherId" to teacherId,
                "email" to teacherEmail
            )
            val teachersMap = hashMapOf(
                "id" to teacherId,
                "schoolId" to schoolId,
                "name" to name,
                "employeeId" to employeeId,
                "assignedGrade" to assignedGrade,
                "email" to teacherEmail,
                "uid" to firebaseUser.uid
            )

            firestore.collection("users").document(firebaseUser.uid).set(usersMap).await()
            firestore.collection("teachers").document(teacherId.toString()).set(teachersMap).await()

            Result.success(completeTeacher)
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Teacher registration failed for $teacherEmail: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Authenticates a Class Teacher.
     */
    suspend fun loginTeacher(teacherEmail: String, teacherPass: String): Result<Pair<Teacher, School>> {
        if (!isUsingRealFirebase()) {
            val teacher = schoolDao.getTeacherByUsername(teacherEmail)
            return if (teacher != null && teacher.password == teacherPass) {
                val school = schoolDao.getSchoolById(teacher.schoolId) ?: School(
                    id = teacher.schoolId,
                    name = "Chalo Trust School",
                    schoolCode = "ECZ/LSK/204",
                    address = "Chamba Valley, Lusaka, Zambia",
                    contact = "+260 211 294021",
                    adminUsername = "admin",
                    adminPassword = "123"
                )
                Result.success(Pair(teacher, school))
            } else {
                Result.failure(Exception("Invalid local teacher credentials"))
            }
        }

        return try {
            val auth = firebaseAuth ?: throw Exception("Auth system unavailable")
            val firestore = firebaseFirestore ?: throw Exception("Database system unavailable")

            val authResult = auth.signInWithEmailAndPassword(teacherEmail, teacherPass).await()
            val uid = authResult.user?.uid ?: throw Exception("No credentials resolved")

            val userSnap = firestore.collection("users").document(uid).get().await()
            val role = userSnap.getString("role")
            val schoolId = userSnap.getLong("schoolId")
            val teacherId = userSnap.getLong("teacherId")

            if (role != "teacher" || schoolId == null || teacherId == null) {
                throw Exception("Access Denied: This account is not a verified teacher profile.")
            }

            // Lookup teacher & school configuration locally or restore
            var schoolLocal = schoolDao.getSchoolById(schoolId)
            if (schoolLocal == null) {
                val schoolSnap = firestore.collection("schools").document(schoolId.toString()).get().await()
                schoolLocal = School(
                    id = schoolId,
                    name = schoolSnap.getString("name") ?: "Zambian School",
                    schoolCode = schoolSnap.getString("schoolCode") ?: "ECZ/2026/001",
                    address = schoolSnap.getString("address") ?: "",
                    contact = schoolSnap.getString("contact") ?: "",
                    adminUsername = "admin",
                    adminPassword = "123"
                )
                schoolDao.insertSchool(schoolLocal)
            }

            val currentTeachersList = schoolDao.getTeachersForSchool(schoolId).first()
            var teacherLocal: Teacher? = currentTeachersList.find { it.id == teacherId }
            if (teacherLocal == null) {
                val teacherSnap = firestore.collection("teachers").document(teacherId.toString()).get().await()
                teacherLocal = Teacher(
                    id = teacherId,
                    schoolId = schoolId,
                    name = teacherSnap.getString("name") ?: "Unknown Teacher",
                    employeeId = teacherSnap.getString("employeeId") ?: "T-001",
                    username = teacherEmail,
                    password = teacherPass,
                    assignedGrade = teacherSnap.getString("assignedGrade") ?: "Grade 10"
                )
                schoolDao.insertTeacher(teacherLocal)
            }

            Result.success(Pair(teacherLocal, schoolLocal))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
