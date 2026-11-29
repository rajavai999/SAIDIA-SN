package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.core.SecurityCrypto
import com.example.core.ValidationUtils
import com.example.data.firebase.FirebaseSecondaryAppManager
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminActivityLog
import com.example.data.model.AdminSettings
import com.example.data.model.Category
import com.example.data.model.InventoryLog
import com.example.data.model.NotificationItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.SellerAdminProfile
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Uses the isolated Secondary FirebaseApp exclusively so Admin authentication,
 * catalog/order/inventory management, and Admin Logout never affect the active User session.
 */
class AdminRepository(context: Context) {
    private val adminAuth: FirebaseAuth = FirebaseSecondaryAppManager.getAdminAuth(context)
    private val adminDb: FirebaseFirestore = FirebaseSecondaryAppManager.getAdminFirestore(context)

    fun getSecondaryAuth(): FirebaseAuth = adminAuth

    fun isSecondaryAdminSignedIn(): Boolean = adminAuth.currentUser != null

    fun currentAdminEmail(): String? = adminAuth.currentUser?.email

    fun isCurrentMainAdmin(): Boolean {
        val user = adminAuth.currentUser ?: return false
        return user.email.equals("businessman2856@gmail.com", ignoreCase = true) && user.isEmailVerified
    }

    fun signOutSecondaryAuthOnly() {
        adminAuth.signOut()
    }

    private fun requireAdminAuthUid(): String {
        return adminAuth.currentUser?.uid
            ?: throw IllegalStateException("অ্যাডমিন Google সেশন যাচাই করা হয়নি।")
    }

    private fun safeFirestoreImage(url: String): String {
        return if (url.length <= 180_000) url else ""
    }

    private suspend fun recordAdminActivity(
        adminId: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        runCatching {
            val adminName = adminAuth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Main Admin"
            val logId = "act_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
            adminDb.collection("admin_activity_logs").document(logId)
                .set(
                    mapOf(
                        "adminId" to adminId,
                        "adminName" to adminName.take(80),
                        "action" to action.take(120),
                        "targetType" to targetType.take(60),
                        "targetId" to targetId.take(128),
                        "details" to details.take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    suspend fun hasInitializedSettings(): Result<Boolean> {
        val path = "admin_settings/main"
        return try {
            requireAdminAuthUid()
            val snap = adminDb.collection("admin_settings").document("main").get().await()
            Result.success(snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun verifyAdminCredentials(loginId: String, password: String): Result<AdminSettings> {
        val path = "admin_settings/main"
        return try {
            val cleanId = loginId.trim()
            if (cleanId.isEmpty() || password.isEmpty()) {
                return Result.failure(IllegalArgumentException("Admin Login ID এবং Password লিখুন।"))
            }

            val envId = BuildConfig.SAIDIA_ADMIN_LOGIN_ID.trim()
            val envPassHash = BuildConfig.SAIDIA_ADMIN_PASSWORD_HASH.trim()
            val isEnvConfigured = envId.isNotEmpty() &&
                envPassHash.isNotEmpty() &&
                envId != "UNCONFIGURED_ADMIN_LOGIN_ID" &&
                envPassHash != "UNCONFIGURED_ADMIN_PASSWORD_HASH"
            val envMatches = if (isEnvConfigured) {
                val inputPassSha = SecurityCrypto.sha256Hex(password)
                SecurityCrypto.constantTimeEquals(cleanId, envId) &&
                    SecurityCrypto.constantTimeEquals(inputPassSha, envPassHash)
            } else {
                false
            }

            if (adminAuth.currentUser != null) {
                val snap = adminDb.collection("admin_settings").document("main").get().await()
                if (snap.exists()) {
                    val settings = snap.toObject(
                        AdminSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (settings != null) {
                        val idHash = SecurityCrypto.sha256Hex(cleanId)
                        val idOk = SecurityCrypto.constantTimeEquals(idHash, settings.adminIdHash)
                        val pwOk = SecurityCrypto.verifyPasswordPbkdf2(
                            password,
                            settings.passwordSalt,
                            settings.passwordHash
                        )
                        if (idOk && pwOk) {
                            return Result.success(settings)
                        }
                        if (!envMatches) {
                            return Result.failure(IllegalStateException("Admin Login ID অথবা Password সঠিক নয়।"))
                        }
                    }
                } else if (!envMatches) {
                    return Result.failure(IllegalStateException("ADMIN_NOT_INITIALIZED"))
                }
            } else if (!envMatches) {
                return Result.failure(IllegalStateException("প্রথমে Google দিয়ে অ্যাডমিন সেশন যাচাই করুন।"))
            }

            if (envMatches) {
                return Result.success(
                    AdminSettings(
                        id = "main",
                        adminIdentityKey = "SAIDIA_SN_MAIN_ADMIN",
                        displayName = "SAIDIA SN Main Admin",
                        role = "MAIN_ADMIN"
                    )
                )
            }

            Result.failure(IllegalStateException("Admin Login ID অথবা Password সঠিক নয়।"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.GET, path, adminAuth)
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                Result.failure(IllegalStateException("এই Google অ্যাকাউন্টের অ্যাডমিন অনুমতি নেই।"))
            } else {
                Result.failure(IllegalStateException("অ্যাডমিন তথ্য যাচাই ব্যর্থ হয়েছে। আবার চেষ্টা করুন।"))
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path, adminAuth)
            Result.failure(IllegalStateException("Admin Login ID অথবা Password সঠিক নয়।"))
        }
    }

    suspend fun initializeMainAdminSettings(
        loginId: String,
        password: String,
        displayName: String
    ): Result<AdminSettings> {
        val path = "admin_settings/main"
        return try {
            val adminUid = requireAdminAuthUid()
            val cleanId = loginId.trim()
            require(cleanId.length >= 4) { "Admin Login ID কমপক্ষে ৪ অক্ষরের হতে হবে।" }
            val strength = ValidationUtils.evaluatePasswordStrength(password)
            require(password.length >= 8 && strength.score >= 0.6f) {
                "শক্তিশালী অ্যাডমিন পাসওয়ার্ড দিন (কমপক্ষে ৮ অক্ষর, অক্ষর ও সংখ্যা/চিহ্নসহ)।"
            }
            val cleanDisplay = displayName.trim().ifEmpty { "SAIDIA SN Main Admin" }.take(60)
            val idHash = SecurityCrypto.sha256Hex(cleanId)
            val salt = SecurityCrypto.generateSaltBase64()
            val pwHash = SecurityCrypto.hashPasswordPbkdf2(password, salt)

            val docRef = adminDb.collection("admin_settings").document("main")
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "adminIdHash" to idHash,
                        "passwordSalt" to salt,
                        "passwordHash" to pwHash,
                        "displayName" to cleanDisplay,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recordAdminActivity(adminUid, "RESET_ADMIN_CREDENTIALS", "ADMIN", "main", "Updated main admin credentials")
            } else {
                docRef.set(
                    mapOf(
                        "adminIdentityKey" to "SAIDIA_SN_MAIN_ADMIN",
                        "adminIdHash" to idHash,
                        "passwordSalt" to salt,
                        "passwordHash" to pwHash,
                        "displayName" to cleanDisplay,
                        "profileImage" to "",
                        "role" to "MAIN_ADMIN",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recordAdminActivity(adminUid, "INIT_ADMIN_CREDENTIALS", "ADMIN", "main", "Initialized main admin credentials")
            }

            val saved = docRef.get().await().toObject(
                AdminSettings::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: AdminSettings(
                id = "main",
                adminIdentityKey = "SAIDIA_SN_MAIN_ADMIN",
                displayName = cleanDisplay,
                role = "MAIN_ADMIN"
            )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun hasRegisteredSellerAdmin(): Result<Boolean> {
        val uid = adminAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("অ্যাডমিন Google সেশন যাচাই করা হয়নি।"))
        val path = "admins/$uid"
        return try {
            val snap = adminDb.collection("admins").document(uid).get().await()
            Result.success(snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun registerSellerAdmin(
        adminName: String,
        email: String,
        phone: String,
        password: String
    ): Result<SellerAdminProfile> {
        val uid = requireAdminAuthUid()
        val path = "admins/$uid"
        return try {
            val validation = ValidationUtils.validateSellerAdminSignUp(
                adminName = adminName,
                email = email,
                phone = phone,
                password = password,
                confirmPassword = password
            )
            if (!validation.isValid) {
                val firstErr = validation.adminNameError ?: validation.emailError
                    ?: validation.phoneError ?: validation.passwordError
                    ?: "সব তথ্য সঠিকভাবে পূরণ করুন।"
                return Result.failure(IllegalArgumentException(firstErr))
            }

            val adminRef = adminDb.collection("admins").document(uid)
            val existingAdmin = adminRef.get().await()
            if (existingAdmin.exists()) {
                return Result.failure(IllegalStateException("এই Google অ্যাকাউন্টটি ইতিমধ্যে অ্যাডমিন হিসেবে নিবন্ধিত। অনুগ্রহ করে লগইন করুন।"))
            }

            val cleanName = adminName.trim().take(80)
            val cleanEmail = email.trim()
            val emailLower = cleanEmail.lowercase()
            val normalizedPhone = ValidationUtils.normalizeBangladeshPhone(phone)
            val phoneHash = SecurityCrypto.sha256Hex(normalizedPhone)
            val emailHash = SecurityCrypto.sha256Hex(emailLower)

            val phoneIndexRef = adminDb.collection("admin_phone_index").document(phoneHash)
            val phoneSnap = phoneIndexRef.get().await()
            if (phoneSnap.exists() && phoneSnap.getString("adminUid") != uid) {
                return Result.failure(IllegalStateException("এই মোবাইল নাম্বারটি ইতিমধ্যে অন্য অ্যাডমিন অ্যাকাউন্টে ব্যবহৃত হয়েছে।"))
            }

            val emailIndexRef = adminDb.collection("admin_email_index").document(emailHash)
            val emailSnap = emailIndexRef.get().await()
            if (emailSnap.exists() && emailSnap.getString("adminUid") != uid) {
                return Result.failure(IllegalStateException("এই ইমেইলটি ইতিমধ্যে অন্য অ্যাডমিন অ্যাকাউন্টে ব্যবহৃত হয়েছে।"))
            }

            if (!phoneSnap.exists()) {
                phoneIndexRef.set(
                    mapOf(
                        "adminUid" to uid,
                        "maskedValue" to SecurityCrypto.maskBangladeshPhone(normalizedPhone),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (!emailSnap.exists()) {
                val maskedEmail = emailLower.replace(Regex("(^.).*(@.*$)"), "$1***$2").take(80)
                emailIndexRef.set(
                    mapOf(
                        "adminUid" to uid,
                        "maskedValue" to maskedEmail,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val salt = SecurityCrypto.generateSaltBase64()
            val pwHash = SecurityCrypto.hashPasswordPbkdf2(password, salt)
            val role = if (isCurrentMainAdmin()) "MAIN_ADMIN" else "SELLER_ADMIN"

            adminRef.set(
                mapOf(
                    "uid" to uid,
                    "adminName" to cleanName,
                    "email" to cleanEmail,
                    "emailLower" to emailLower,
                    "phone" to normalizedPhone,
                    "phoneHash" to phoneHash,
                    "passwordSalt" to salt,
                    "passwordHash" to pwHash,
                    "role" to role,
                    "active" to true,
                    "profileImage" to (adminAuth.currentUser?.photoUrl?.toString()?.let { safeFirestoreImage(it) } ?: ""),
                    "authProvider" to "GOOGLE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordAdminActivity(uid, "SELLER_ADMIN_SIGNUP", "ADMIN", uid, "Registered $role: $cleanName")
            runCatching {
                adminDb.collection("notifications").document("admin_reg_$uid")
                    .set(
                        mapOf(
                            "recipientType" to "ADMIN",
                            "targetUserId" to "ADMIN",
                            "titleBn" to "নতুন সেলার অ্যাডমিন যোগ হয়েছে",
                            "bodyBn" to "$cleanName ($cleanEmail) সেলার অ্যাডমিন হিসেবে নিবন্ধন করেছেন।",
                            "category" to "USER",
                            "referenceId" to uid,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            val saved = adminRef.get().await().toObject(
                SellerAdminProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: SellerAdminProfile(
                id = uid,
                uid = uid,
                adminName = cleanName,
                email = cleanEmail,
                emailLower = emailLower,
                phone = normalizedPhone,
                role = role,
                active = true
            )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun loginSellerAdminWithEmailOrPhone(
        emailOrPhone: String,
        password: String
    ): Result<SellerAdminProfile> {
        val uid = adminAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("GOOGLE_AUTH_REQUIRED"))
        val path = "admins/$uid"
        return try {
            val cleanInput = emailOrPhone.trim()
            if (cleanInput.isEmpty() || password.isEmpty()) {
                return Result.failure(IllegalArgumentException("ইমেইল বা ফোন নাম্বার এবং পাসওয়ার্ড লিখুন।"))
            }

            val snap = adminDb.collection("admins").document(uid).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("ADMIN_NOT_REGISTERED"))
            }

            val profile = snap.toObject(
                SellerAdminProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("অ্যাডমিন প্রোফাইল পড়া যায়নি।"))

            if (!profile.active) {
                return Result.failure(IllegalStateException("এই সেলার অ্যাডমিন অ্যাকাউন্টটি বর্তমানে নিষ্ক্রিয় করা হয়েছে।"))
            }

            val identifierMatches = if (cleanInput.contains("@")) {
                profile.emailLower.equals(cleanInput.lowercase(), ignoreCase = true) ||
                    profile.email.equals(cleanInput, ignoreCase = true)
            } else {
                val normalized = ValidationUtils.normalizeBangladeshPhone(cleanInput)
                profile.phone == normalized
            }

            if (!identifierMatches) {
                return Result.failure(IllegalStateException("ইমেইল বা ফোন নাম্বার এই Google অ্যাকাউন্টের অ্যাডমিন তথ্যের সাথে মিলছে না।"))
            }

            val pwOk = SecurityCrypto.verifyPasswordPbkdf2(password, profile.passwordSalt, profile.passwordHash)
            if (!pwOk) {
                return Result.failure(IllegalStateException("পাসওয়ার্ড সঠিক নয়।"))
            }

            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun resetCurrentSellerAdminPassword(
        emailOrPhone: String,
        newPassword: String
    ): Result<SellerAdminProfile> {
        val uid = requireAdminAuthUid()
        val path = "admins/$uid"
        return try {
            val snap = adminDb.collection("admins").document(uid).get().await()
            val profile = snap.toObject(
                SellerAdminProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("এই Google অ্যাকাউন্টে এখনো কোনো অ্যাডমিন প্রোফাইল তৈরি হয়নি।"))

            val cleanInput = emailOrPhone.trim()
            val matches = if (cleanInput.contains("@")) {
                profile.emailLower.equals(cleanInput.lowercase(), ignoreCase = true)
            } else {
                profile.phone == ValidationUtils.normalizeBangladeshPhone(cleanInput)
            }
            if (!matches) {
                return Result.failure(IllegalStateException("প্রদত্ত ইমেইল বা ফোন নাম্বার এই অ্যাকাউন্টের সাথে মিলছে না।"))
            }

            val strength = ValidationUtils.evaluatePasswordStrength(newPassword)
            require(newPassword.length >= 8 && strength.score >= 0.6f) {
                "নতুন পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের শক্তিশালী হতে হবে।"
            }

            val newSalt = SecurityCrypto.generateSaltBase64()
            val newHash = SecurityCrypto.hashPasswordPbkdf2(newPassword, newSalt)
            adminDb.collection("admins").document(uid).update(
                mapOf(
                    "passwordSalt" to newSalt,
                    "passwordHash" to newHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAdminActivity(uid, "RESET_SELLER_PASSWORD", "ADMIN", uid, "Reset password for ${profile.adminName}")
            val refreshed = adminDb.collection("admins").document(uid).get().await()
                .toObject(SellerAdminProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: profile
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    fun observeCurrentSellerAdminProfile(): Flow<SellerAdminProfile?> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(null)
            return@flow
        }
        val path = "admins/$uid"
        emitAll(
            adminDb.collection("admins").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            SellerAdminProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && adminAuth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path, adminAuth)
                    }
                    emit(null)
                }
        )
    }

    private fun <T> observeCollection(
        path: String,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> T
    ): Flow<T> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("অ্যাডমিন সেশন সক্রিয় নেই।")
        }
        emitAll(
            adminDb.collection(path)
                .snapshots()
                .map(mapper)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && adminAuth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path, adminAuth)
                    }
                    throw error
                }
        )
    }

    fun observeAdminSettings(): Flow<AdminSettings?> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank() || !isCurrentMainAdmin()) {
            emit(null)
            return@flow
        }
        val path = "admin_settings/main"
        emitAll(
            adminDb.collection("admin_settings").document("main")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AdminSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && adminAuth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path, adminAuth)
                    }
                    emit(null)
                }
        )
    }

    fun observeStoreConfig(): Flow<StoreConfig> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(StoreConfig())
            return@flow
        }
        val path = "admin_settings/store_config"
        emitAll(
            adminDb.collection("admin_settings").document("store_config")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StoreConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: StoreConfig()
                    } else StoreConfig()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && adminAuth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path, adminAuth)
                    }
                    emit(StoreConfig())
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            observeCollection("users") { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            observeCollection("orders") { snap ->
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    fun observeAllCategories(): Flow<List<Category>> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            observeCollection("categories") { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
        )
    }

    fun observeAllProducts(): Flow<List<Product>> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            observeCollection("products") { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    fun observeAdminNotifications(): Flow<List<NotificationItem>> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "notifications"
        emitAll(
            adminDb.collection(path)
                .whereEqualTo("recipientType", "ADMIN")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && adminAuth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path, adminAuth)
                    }
                    throw error
                }
        )
    }

    fun observeInventoryLogs(): Flow<List<InventoryLog>> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            observeCollection("inventory_logs") { snap ->
                snap.toObjects(InventoryLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    fun observeAdminActivityLogs(): Flow<List<AdminActivityLog>> = flow {
        val uid = adminAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            observeCollection("admin_activity_logs") { snap ->
                snap.toObjects(AdminActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    suspend fun markAdminNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireAdminAuthUid()
            adminDb.collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(
        categoryId: String?,
        nameBn: String,
        nameEn: String,
        iconName: String,
        imageUrl: String,
        sortOrder: Long,
        active: Boolean
    ): Result<Unit> {
        val targetId = categoryId?.takeIf { it.isNotBlank() }
            ?: "cat_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val path = "categories/$targetId"
        return try {
            val adminUid = requireAdminAuthUid()
            require(nameBn.trim().isNotEmpty() && nameBn.trim().length <= 80) { "ক্যাটাগরির নাম লিখুন।" }
            val cleanEn = nameEn.trim().ifEmpty { nameBn.trim() }.take(80)
            val safeImg = safeFirestoreImage(imageUrl)
            val ref = adminDb.collection("categories").document(targetId)

            if (categoryId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "nameBn" to nameBn.trim(),
                        "nameEn" to cleanEn,
                        "iconName" to iconName.ifBlank { "category" }.take(50),
                        "imageUrl" to safeImg,
                        "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recordAdminActivity(adminUid, "CREATE_CATEGORY", "CATEGORY", targetId, "Created ${nameBn.trim()}")
            } else {
                ref.update(
                    mapOf(
                        "nameBn" to nameBn.trim(),
                        "nameEn" to cleanEn,
                        "iconName" to iconName.ifBlank { "category" }.take(50),
                        "imageUrl" to safeImg,
                        "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recordAdminActivity(adminUid, "UPDATE_CATEGORY", "CATEGORY", targetId, "Updated ${nameBn.trim()}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun toggleCategoryPublish(category: Category): Result<Unit> {
        val path = "categories/${category.id}"
        return try {
            val adminUid = requireAdminAuthUid()
            val newActive = !category.active
            adminDb.collection("categories").document(category.id)
                .update(mapOf("active" to newActive, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            recordAdminActivity(
                adminUid,
                if (newActive) "PUBLISH_CATEGORY" else "UNPUBLISH_CATEGORY",
                "CATEGORY",
                category.id,
                "${category.nameBn} -> $newActive"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(category: Category): Result<Unit> {
        val path = "categories/${category.id}"
        return try {
            val adminUid = requireAdminAuthUid()
            adminDb.collection("categories").document(category.id).delete().await()
            recordAdminActivity(adminUid, "DELETE_CATEGORY", "CATEGORY", category.id, "Deleted ${category.nameBn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
        productId: String?,
        titleBn: String,
        titleEn: String,
        description: String,
        categoryId: String,
        images: List<String>,
        discountPriceBdt: Double,
        originalPriceBdt: Double,
        stockQuantity: Long,
        badgeText: String,
        featured: Boolean,
        newArrival: Boolean,
        active: Boolean
    ): Result<Unit> {
        val targetId = productId?.takeIf { it.isNotBlank() }
            ?: "prod_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val path = "products/$targetId"
        return try {
            val adminUid = requireAdminAuthUid()
            require(titleBn.trim().isNotEmpty() && titleBn.trim().length <= 160) { "পণ্যের নাম লিখুন।" }
            require(categoryId.isNotBlank()) { "ক্যাটাগরি নির্বাচন করুন।" }
            require(discountPriceBdt >= 0.0 && originalPriceBdt >= 0.0) { "সঠিক মূল্য দিন।" }
            require(stockQuantity >= 0L) { "স্টক সংখ্যা ০ বা তার বেশি হতে হবে।" }

            val cleanEn = titleEn.trim().ifEmpty { titleBn.trim() }.take(160)
            val cleanImages = images.filter { it.isNotBlank() && it.length <= 180_000 }.take(6)
            val primaryImg = cleanImages.firstOrNull() ?: ""
            val effOriginal = maxOf(originalPriceBdt, discountPriceBdt)
            val discountPct = ValidationUtils.computeDiscountPercent(effOriginal, discountPriceBdt)

            val ref = adminDb.collection("products").document(targetId)
            val existingSnap = if (!productId.isNullOrBlank()) ref.get().await() else null

            if (existingSnap == null || !existingSnap.exists()) {
                ref.set(
                    mapOf(
                        "titleBn" to titleBn.trim(),
                        "titleEn" to cleanEn,
                        "description" to description.trim().take(2500),
                        "categoryId" to categoryId,
                        "images" to cleanImages,
                        "imageUrl" to primaryImg,
                        "priceBdt" to discountPriceBdt,
                        "originalPriceBdt" to effOriginal,
                        "discountPercent" to discountPct,
                        "rating" to 4.8,
                        "reviewCount" to 0L,
                        "badgeText" to badgeText.trim().take(40),
                        "featured" to featured,
                        "newArrival" to newArrival,
                        "initialStock" to stockQuantity,
                        "totalStockAdded" to stockQuantity,
                        "soldQuantity" to 0L,
                        "reservedQuantity" to 0L,
                        "availableStock" to stockQuantity,
                        "inStock" to (stockQuantity > 0L),
                        "active" to active,
                        "createdBy" to adminUid,
                        "updatedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                adminDb.collection("inventory_logs").document("inv_create_$targetId")
                    .set(
                        mapOf(
                            "productId" to targetId,
                            "productName" to titleBn.trim().take(160),
                            "changeType" to "RESTOCK",
                            "quantityDelta" to stockQuantity,
                            "previousAvailable" to 0L,
                            "newAvailable" to stockQuantity,
                            "actorId" to adminUid,
                            "note" to "নতুন পণ্য যোগ ও প্রাথমিক স্টক",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                recordAdminActivity(adminUid, "CREATE_PRODUCT", "PRODUCT", targetId, "Added ${titleBn.trim()} (stock=$stockQuantity)")
            } else {
                val prevAvailable = existingSnap.getLong("availableStock") ?: 0L
                val prevTotalAdded = existingSnap.getLong("totalStockAdded") ?: prevAvailable
                val delta = stockQuantity - prevAvailable
                val newTotalAdded = if (delta > 0L) prevTotalAdded + delta else prevTotalAdded

                ref.update(
                    mapOf(
                        "titleBn" to titleBn.trim(),
                        "titleEn" to cleanEn,
                        "description" to description.trim().take(2500),
                        "categoryId" to categoryId,
                        "images" to cleanImages,
                        "imageUrl" to primaryImg,
                        "priceBdt" to discountPriceBdt,
                        "originalPriceBdt" to effOriginal,
                        "discountPercent" to discountPct,
                        "badgeText" to badgeText.trim().take(40),
                        "featured" to featured,
                        "newArrival" to newArrival,
                        "totalStockAdded" to newTotalAdded,
                        "availableStock" to stockQuantity,
                        "inStock" to (stockQuantity > 0L),
                        "active" to active,
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                if (delta != 0L) {
                    val logId = "inv_edit_${targetId}_${System.currentTimeMillis()}"
                    adminDb.collection("inventory_logs").document(logId)
                        .set(
                            mapOf(
                                "productId" to targetId,
                                "productName" to titleBn.trim().take(160),
                                "changeType" to if (delta > 0L) "RESTOCK" else "ADJUST",
                                "quantityDelta" to delta,
                                "previousAvailable" to prevAvailable,
                                "newAvailable" to stockQuantity,
                                "actorId" to adminUid,
                                "note" to "অ্যাডমিন পণ্য এডিটের মাধ্যমে স্টক আপডেট",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
                recordAdminActivity(adminUid, "UPDATE_PRODUCT", "PRODUCT", targetId, "Updated ${titleBn.trim()}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun adjustProductStock(productId: String, addDelta: Long, note: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            val adminUid = requireAdminAuthUid()
            require(addDelta != 0L) { "স্টক পরিবর্তনের পরিমাণ ০ হতে পারবে না।" }
            adminDb.runTransaction { tx ->
                val ref = adminDb.collection("products").document(productId)
                val snap = tx.get(ref)
                val prod = snap.toObject(Product::class.java)
                    ?: throw IllegalStateException("পণ্য পাওয়া যায়নি।")
                val prevAvail = snap.getLong("availableStock") ?: 0L
                val prevTotalAdded = snap.getLong("totalStockAdded") ?: prevAvail
                val newAvail = (prevAvail + addDelta).coerceAtLeast(0L)
                val actualDelta = newAvail - prevAvail
                val newTotalAdded = if (actualDelta > 0L) prevTotalAdded + actualDelta else prevTotalAdded

                tx.update(
                    ref,
                    mapOf(
                        "availableStock" to newAvail,
                        "totalStockAdded" to newTotalAdded,
                        "inStock" to (newAvail > 0L),
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val logId = "inv_adj_${productId}_${System.currentTimeMillis()}"
                tx.set(
                    adminDb.collection("inventory_logs").document(logId),
                    mapOf(
                        "productId" to productId,
                        "productName" to prod.titleBn.take(160),
                        "changeType" to if (actualDelta > 0L) "RESTOCK" else "ADJUST",
                        "quantityDelta" to actualDelta,
                        "previousAvailable" to prevAvail,
                        "newAvailable" to newAvail,
                        "actorId" to adminUid,
                        "note" to note.trim().ifBlank { "ম্যানুয়াল স্টক আপডেট" }.take(240),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            recordAdminActivity(adminUid, "ADJUST_STOCK", "PRODUCT", productId, "Delta: $addDelta")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun toggleProductPublish(product: Product): Result<Unit> {
        val path = "products/${product.id}"
        return try {
            val adminUid = requireAdminAuthUid()
            val newActive = !product.active
            adminDb.collection("products").document(product.id)
                .update(
                    mapOf(
                        "active" to newActive,
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            recordAdminActivity(
                adminUid,
                if (newActive) "PUBLISH_PRODUCT" else "UNPUBLISH_PRODUCT",
                "PRODUCT",
                product.id,
                "${product.titleBn} -> $newActive"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(product: Product): Result<Unit> {
        val path = "products/${product.id}"
        return try {
            val adminUid = requireAdminAuthUid()
            adminDb.collection("products").document(product.id).delete().await()
            recordAdminActivity(adminUid, "DELETE_PRODUCT", "PRODUCT", product.id, "Deleted ${product.titleBn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, targetStatus: OrderStatus): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val adminUid = requireAdminAuthUid()
            adminDb.runTransaction { tx ->
                val orderRef = dbOrderRef(orderId)
                val snap = tx.get(orderRef)
                val order = snap.toObject(Order::class.java)
                    ?: throw IllegalStateException("অর্ডার পাওয়া যায়নি।")

                val current = OrderStatus.fromCode(order.status)
                if (current == targetStatus) {
                    throw IllegalStateException("অর্ডারটি ইতিমধ্যেই ${targetStatus.labelBn} অবস্থায় আছে।")
                }
                if (current == OrderStatus.DELIVERED || current == OrderStatus.CANCELLED) {
                    throw IllegalStateException("চূড়ান্ত হওয়া অর্ডারের স্ট্যাটাস পরিবর্তন করা যাবে না।")
                }

                data class ProdMutation(
                    val ref: com.google.firebase.firestore.DocumentReference,
                    val productId: String,
                    val title: String,
                    val prevAvail: Long,
                    val newAvail: Long,
                    val newReserved: Long,
                    val newSold: Long,
                    val logType: String,
                    val delta: Long
                )

                val mutations = mutableListOf<ProdMutation>()
                if (targetStatus == OrderStatus.DELIVERED || targetStatus == OrderStatus.CANCELLED) {
                    for (item in order.items) {
                        val pRef = adminDb.collection("products").document(item.productId)
                        val pSnap = tx.get(pRef)
                        if (pSnap.exists()) {
                            val avail = pSnap.getLong("availableStock") ?: 0L
                            val reserved = pSnap.getLong("reservedQuantity") ?: 0L
                            val sold = pSnap.getLong("soldQuantity") ?: 0L
                            if (targetStatus == OrderStatus.DELIVERED) {
                                val consumeReserved = minOf(item.quantity, reserved)
                                val remainingFromAvail = (item.quantity - consumeReserved).coerceAtMost(avail)
                                val newReserved = (reserved - consumeReserved).coerceAtLeast(0L)
                                val newAvail = (avail - remainingFromAvail).coerceAtLeast(0L)
                                mutations.add(
                                    ProdMutation(
                                        ref = pRef,
                                        productId = item.productId,
                                        title = item.titleBn,
                                        prevAvail = avail,
                                        newAvail = newAvail,
                                        newReserved = newReserved,
                                        newSold = sold + item.quantity,
                                        logType = "SALE_COMPLETE",
                                        delta = -remainingFromAvail
                                    )
                                )
                            } else {
                                val restoreQty = minOf(item.quantity, reserved).coerceAtLeast(0L)
                                mutations.add(
                                    ProdMutation(
                                        ref = pRef,
                                        productId = item.productId,
                                        title = item.titleBn,
                                        prevAvail = avail,
                                        newAvail = avail + restoreQty,
                                        newReserved = (reserved - restoreQty).coerceAtLeast(0L),
                                        newSold = sold,
                                        logType = "RESTORE",
                                        delta = restoreQty
                                    )
                                )
                            }
                        }
                    }
                }

                mutations.forEach { m ->
                    tx.update(
                        m.ref,
                        mapOf(
                            "availableStock" to m.newAvail,
                            "reservedQuantity" to m.newReserved,
                            "soldQuantity" to m.newSold,
                            "inStock" to (m.newAvail > 0L),
                            "updatedBy" to adminUid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val logId = "inv_${targetStatus.code.lowercase()}_${orderId}_${m.productId}"
                    tx.set(
                        adminDb.collection("inventory_logs").document(logId),
                        mapOf(
                            "productId" to m.productId,
                            "productName" to m.title.take(160),
                            "changeType" to m.logType,
                            "quantityDelta" to m.delta,
                            "previousAvailable" to m.prevAvail,
                            "newAvailable" to m.newAvail,
                            "actorId" to adminUid,
                            "note" to "অর্ডার #$orderId স্ট্যাটাস: ${targetStatus.labelBn}",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val updatedHistory = order.statusHistory.map {
                    mapOf("status" to it.status, "note" to it.note, "timestampMillis" to it.timestampMillis)
                } + mapOf(
                    "status" to targetStatus.code,
                    "note" to "অ্যাডমিন স্ট্যাটাস আপডেট: ${targetStatus.labelBn}",
                    "timestampMillis" to System.currentTimeMillis()
                )

                val orderUpdates = mutableMapOf<String, Any>(
                    "status" to targetStatus.code,
                    "statusHistory" to updatedHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (targetStatus == OrderStatus.DELIVERED && order.paymentMethod == "COD") {
                    orderUpdates["paymentStatus"] = PaymentStatus.VERIFIED.code
                }
                tx.update(orderRef, orderUpdates)

                val notifId = "ord_usr_${orderId}_${targetStatus.code}_${System.currentTimeMillis()}"
                tx.set(
                    adminDb.collection("notifications").document(notifId),
                    mapOf(
                        "recipientType" to "USER",
                        "targetUserId" to order.userId,
                        "titleBn" to "অর্ডার আপডেট: ${targetStatus.labelBn}",
                        "bodyBn" to "আপনার অর্ডার #${orderId.takeLast(6)} এখন '${targetStatus.labelBn}' অবস্থায় আছে।",
                        "category" to "ORDER",
                        "referenceId" to orderId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            recordAdminActivity(adminUid, "ORDER_STATUS_${targetStatus.code}", "ORDER", orderId, "Moved order to ${targetStatus.code}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun verifyOrderPayment(orderId: String, verified: Boolean): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val adminUid = requireAdminAuthUid()
            val targetPaymentStatus = if (verified) PaymentStatus.VERIFIED else PaymentStatus.FAILED
            adminDb.runTransaction { tx ->
                val orderRef = dbOrderRef(orderId)
                val snap = tx.get(orderRef)
                val order = snap.toObject(Order::class.java)
                    ?: throw IllegalStateException("অর্ডার পাওয়া যায়নি।")

                val updatedHistory = order.statusHistory.map {
                    mapOf("status" to it.status, "note" to it.note, "timestampMillis" to it.timestampMillis)
                } + mapOf(
                    "status" to order.status,
                    "note" to "পেমেন্ট অবস্থা: ${targetPaymentStatus.labelBn}",
                    "timestampMillis" to System.currentTimeMillis()
                )

                tx.update(
                    orderRef,
                    mapOf(
                        "paymentStatus" to targetPaymentStatus.code,
                        "statusHistory" to updatedHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifId = "pay_usr_${orderId}_${System.currentTimeMillis()}"
                tx.set(
                    adminDb.collection("notifications").document(notifId),
                    mapOf(
                        "recipientType" to "USER",
                        "targetUserId" to order.userId,
                        "titleBn" to targetPaymentStatus.labelBn,
                        "bodyBn" to "অর্ডার #${orderId.takeLast(6)} এর ${order.paymentMethod} পেমেন্ট ${targetPaymentStatus.labelBn} হয়েছে।",
                        "category" to "PAYMENT",
                        "referenceId" to orderId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            recordAdminActivity(adminUid, "VERIFY_PAYMENT", "ORDER", orderId, "Payment -> ${targetPaymentStatus.code}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun toggleUserSuspension(user: UserProfile, suspended: Boolean): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val adminUid = requireAdminAuthUid()
            adminDb.collection("users").document(user.uid)
                .update(
                    mapOf(
                        "suspended" to suspended,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            recordAdminActivity(
                adminUid,
                if (suspended) "SUSPEND_USER" else "UNSUSPEND_USER",
                "USER",
                user.uid,
                "${user.email} suspended=$suspended"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfig(config: StoreConfig): Result<Unit> {
        val path = "admin_settings/store_config"
        return try {
            val adminUid = requireAdminAuthUid()
            require(config.storeName.trim().isNotEmpty() && config.storeName.trim().length <= 80) {
                "দোকানের নাম লিখুন।"
            }
            require(config.insideDhakaCharge >= 0.0 && config.outsideDhakaCharge >= 0.0 && config.customDeliveryCharge >= 0.0) {
                "ডেলিভারি চার্জ ০ বা তার বেশি হতে হবে।"
            }
            adminDb.collection("admin_settings").document("store_config")
                .set(
                    mapOf(
                        "storeName" to config.storeName.trim(),
                        "storeDescription" to config.storeDescription.trim().take(500),
                        "storeContact" to config.storeContact.trim().take(40),
                        "storeLogo" to safeFirestoreImage(config.storeLogo),
                        "insideDhakaCharge" to config.insideDhakaCharge,
                        "outsideDhakaCharge" to config.outsideDhakaCharge,
                        "customDeliveryCharge" to config.customDeliveryCharge,
                        "bkashNumber" to config.bkashNumber.trim().take(30),
                        "nagadNumber" to config.nagadNumber.trim().take(30),
                        "paymentInstructions" to config.paymentInstructions.trim().take(500),
                        "promoTitle" to config.promoTitle.trim().take(120),
                        "promoSubtitle" to config.promoSubtitle.trim().take(200),
                        "promoImageUrl" to safeFirestoreImage(config.promoImageUrl),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            recordAdminActivity(adminUid, "UPDATE_STORE_CONFIG", "SETTINGS", "store_config", "Updated delivery/payment/promo settings")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, adminAuth)
            Result.failure(e)
        }
    }

    private fun dbOrderRef(orderId: String) = adminDb.collection("orders").document(orderId)

    suspend fun updateAdminDisplayName(newName: String): Result<Unit> {
        val adminUid = adminAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("অ্যাডমিন সেশন সক্রিয় নেই।"))
        val path = "admins/$adminUid"
        return try {
            val clean = newName.trim()
            require(clean.length in 2..80) { "অ্যাডমিন নাম ২ থেকে ৮০ অক্ষরের হতে হবে।" }
            val adminRef = adminDb.collection("admins").document(adminUid)
            if (adminRef.get().await().exists()) {
                adminRef.update(
                    mapOf(
                        "adminName" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (isCurrentMainAdmin()) {
                val mainRef = adminDb.collection("admin_settings").document("main")
                if (mainRef.get().await().exists()) {
                    mainRef.update(
                        mapOf(
                            "displayName" to clean.take(60),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            recordAdminActivity(adminUid, "UPDATE_ADMIN_NAME", "ADMIN", adminUid, "Display name -> $clean")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun updateAdminProfileImage(imageData: String): Result<Unit> {
        val adminUid = adminAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("অ্যাডমিন সেশন সক্রিয় নেই।"))
        val path = "admins/$adminUid"
        return try {
            require(imageData.length <= 180_000) { "ছবির আকার অনেক বড়।" }
            val adminRef = adminDb.collection("admins").document(adminUid)
            if (adminRef.get().await().exists()) {
                adminRef.update(
                    mapOf(
                        "profileImage" to imageData,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (isCurrentMainAdmin()) {
                val mainRef = adminDb.collection("admin_settings").document("main")
                if (mainRef.get().await().exists()) {
                    mainRef.update(
                        mapOf(
                            "profileImage" to imageData,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            recordAdminActivity(adminUid, "UPDATE_ADMIN_AVATAR", "ADMIN", adminUid, "Updated admin photo")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun changeAdminPassword(currentPassword: String, newPassword: String): Result<Unit> {
        val adminUid = adminAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("অ্যাডমিন সেশন সক্রিয় নেই।"))
        val path = "admins/$adminUid"
        return try {
            val strength = ValidationUtils.evaluatePasswordStrength(newPassword)
            if (newPassword.length < 8 || strength.score < 0.6f) {
                return Result.failure(IllegalStateException("নতুন পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের শক্তিশালী হতে হবে।"))
            }

            val adminRef = adminDb.collection("admins").document(adminUid)
            val adminSnap = adminRef.get().await()
            if (adminSnap.exists()) {
                val profile = adminSnap.toObject(SellerAdminProfile::class.java)
                    ?: return Result.failure(IllegalStateException("অ্যাডমিন প্রোফাইল পাওয়া যায়নি।"))
                if (!SecurityCrypto.verifyPasswordPbkdf2(currentPassword, profile.passwordSalt, profile.passwordHash)) {
                    return Result.failure(IllegalStateException("বর্তমান অ্যাডমিন পাসওয়ার্ড সঠিক নয়।"))
                }
                val newSalt = SecurityCrypto.generateSaltBase64()
                val newHash = SecurityCrypto.hashPasswordPbkdf2(newPassword, newSalt)
                adminRef.update(
                    mapOf(
                        "passwordSalt" to newSalt,
                        "passwordHash" to newHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recordAdminActivity(adminUid, "CHANGE_ADMIN_PASSWORD", "ADMIN", adminUid, "Changed seller admin password")
                return Result.success(Unit)
            }

            if (isCurrentMainAdmin()) {
                val snap = adminDb.collection("admin_settings").document("main").get().await()
                val settings = snap.toObject(AdminSettings::class.java)
                    ?: return Result.failure(IllegalStateException("অ্যাডমিন সেটিংস পাওয়া যায়নি।"))
                if (!SecurityCrypto.verifyPasswordPbkdf2(currentPassword, settings.passwordSalt, settings.passwordHash)) {
                    return Result.failure(IllegalStateException("বর্তমান অ্যাডমিন পাসওয়ার্ড সঠিক নয়।"))
                }
                val newSalt = SecurityCrypto.generateSaltBase64()
                val newHash = SecurityCrypto.hashPasswordPbkdf2(newPassword, newSalt)
                adminDb.collection("admin_settings").document("main").update(
                    mapOf(
                        "passwordSalt" to newSalt,
                        "passwordHash" to newHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recordAdminActivity(adminUid, "CHANGE_ADMIN_PASSWORD", "ADMIN", "main", "Changed main admin password")
                return Result.success(Unit)
            }

            Result.failure(IllegalStateException("অ্যাডমিন প্রোফাইল পাওয়া যায়নি।"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, adminAuth)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalog(): Result<Unit> {
        val path = "categories"
        return try {
            val adminUid = requireAdminAuthUid()
            val batch = adminDb.batch()
            val cats = listOf(
                Triple("cat_electronics", "ইলেকট্রনিক্স", "Electronics") to Pair("devices", 1L),
                Triple("cat_fashion", "ফ্যাশন ও লাইফস্টাইল", "Fashion") to Pair("checkroom", 2L),
                Triple("cat_beauty", "বিউটি ও কেয়ার", "Beauty") to Pair("spa", 3L),
                Triple("cat_home", "হোম ও কিচেন", "Home & Kitchen") to Pair("home", 4L)
            )
            val existingCats = adminDb.collection("categories").limit(1).get().await()
            if (existingCats.isEmpty) {
                cats.forEach { (idPair, meta) ->
                    val ref = adminDb.collection("categories").document(idPair.first)
                    batch.set(
                        ref,
                        mapOf(
                            "nameBn" to idPair.second,
                            "nameEn" to idPair.third,
                            "iconName" to meta.first,
                            "imageUrl" to "",
                            "sortOrder" to meta.second,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val existingProds = adminDb.collection("products").get().await()
            if (existingProds.isEmpty) {
                val starterProducts = listOf(
                    mapOf(
                        "id" to "prod_earbuds_01",
                        "titleBn" to "প্রো ওয়্যারলেস ইয়ারবাডস ANC",
                        "titleEn" to "Pro Wireless Earbuds ANC",
                        "description" to "অ্যাক্টিভ নয়েজ ক্যান্সেলেশন, ৩০ ঘন্টা ব্যাটারি ব্যাকআপ এবং ক্রিস্টাল ক্লিয়ার কল কোয়ালিটি।",
                        "categoryId" to "cat_electronics",
                        "priceBdt" to 1890.0,
                        "originalPriceBdt" to 2650.0,
                        "discountPercent" to 29L,
                        "rating" to 4.8,
                        "reviewCount" to 124L,
                        "badgeText" to "ফ্ল্যাশ সেল",
                        "featured" to true,
                        "newArrival" to true,
                        "stock" to 25L,
                        "sold" to 18L
                    ),
                    mapOf(
                        "id" to "prod_watch_02",
                        "titleBn" to "স্মার্ট ফিটনেস ওয়াচ AMOLED",
                        "titleEn" to "Smart Fitness Watch AMOLED",
                        "description" to "AMOLED ডিসপ্লে, হার্ট রেট ও স্লিপ ট্র্যাকিং এবং ব্লুটুথ কলিং সুবিধা।",
                        "categoryId" to "cat_electronics",
                        "priceBdt" to 3250.0,
                        "originalPriceBdt" to 4200.0,
                        "discountPercent" to 23L,
                        "rating" to 4.7,
                        "reviewCount" to 89L,
                        "badgeText" to "বেস্টসেলার",
                        "featured" to true,
                        "newArrival" to false,
                        "stock" to 18L,
                        "sold" to 42L
                    ),
                    mapOf(
                        "id" to "prod_panjabi_03",
                        "titleBn" to "প্রিমিয়াম কটন পাঞ্জাবি",
                        "titleEn" to "Premium Cotton Panjabi",
                        "description" to "১০০% খাঁটি আরামদায়ক কটন ফ্যাব্রিকে তৈরি আধুনিক ডিজাইনের পাঞ্জাবি।",
                        "categoryId" to "cat_fashion",
                        "priceBdt" to 1450.0,
                        "originalPriceBdt" to 1950.0,
                        "discountPercent" to 26L,
                        "rating" to 4.9,
                        "reviewCount" to 210L,
                        "badgeText" to "নতুন কালেকশন",
                        "featured" to true,
                        "newArrival" to true,
                        "stock" to 30L,
                        "sold" to 65L
                    ),
                    mapOf(
                        "id" to "prod_bag_04",
                        "titleBn" to "লেদার ক্রসবডি হ্যান্ডব্যাগ",
                        "titleEn" to "Leather Crossbody Handbag",
                        "description" to "প্রতিদিনের ব্যবহার ও অফিসের জন্য স্টাইলিশ এবং টেকসই লেদার হ্যান্ডব্যাগ।",
                        "categoryId" to "cat_fashion",
                        "priceBdt" to 1680.0,
                        "originalPriceBdt" to 2200.0,
                        "discountPercent" to 24L,
                        "rating" to 4.6,
                        "reviewCount" to 64L,
                        "badgeText" to "জনপ্রিয়",
                        "featured" to false,
                        "newArrival" to true,
                        "stock" to 14L,
                        "sold" to 27L
                    )
                )
                starterProducts.forEach { p ->
                    val docId = p["id"] as String
                    val stock = p["stock"] as Long
                    val sold = p["sold"] as Long
                    val ref = adminDb.collection("products").document(docId)
                    batch.set(
                        ref,
                        mapOf(
                            "titleBn" to p["titleBn"]!!,
                            "titleEn" to p["titleEn"]!!,
                            "description" to p["description"]!!,
                            "categoryId" to p["categoryId"]!!,
                            "images" to emptyList<String>(),
                            "imageUrl" to "",
                            "priceBdt" to p["priceBdt"]!!,
                            "originalPriceBdt" to p["originalPriceBdt"]!!,
                            "discountPercent" to p["discountPercent"]!!,
                            "rating" to p["rating"]!!,
                            "reviewCount" to p["reviewCount"]!!,
                            "badgeText" to p["badgeText"]!!,
                            "featured" to p["featured"]!!,
                            "newArrival" to p["newArrival"]!!,
                            "initialStock" to stock,
                            "totalStockAdded" to stock,
                            "soldQuantity" to sold,
                            "reservedQuantity" to 0L,
                            "availableStock" to stock,
                            "inStock" to true,
                            "active" to true,
                            "createdBy" to adminUid,
                            "updatedBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                // Backfill legacy Phase 1 docs missing availableStock so checkout transactions work smoothly
                existingProds.documents.forEach { doc ->
                    if (doc.getLong("availableStock") == null) {
                        val fallbackStock = if (doc.getBoolean("inStock") == false) 0L else 20L
                        batch.update(
                            doc.reference,
                            mapOf(
                                "initialStock" to fallbackStock,
                                "totalStockAdded" to fallbackStock,
                                "soldQuantity" to 0L,
                                "reservedQuantity" to 0L,
                                "availableStock" to fallbackStock,
                                "inStock" to (fallbackStock > 0L),
                                "updatedBy" to adminUid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            // Initialize store_config if missing
            val storeConfigRef = adminDb.collection("admin_settings").document("store_config")
            val storeConfigSnap = storeConfigRef.get().await()
            if (!storeConfigSnap.exists()) {
                batch.set(
                    storeConfigRef,
                    mapOf(
                        "storeName" to "SAIDIA SN",
                        "storeDescription" to "Your Shopping, Your Choice.",
                        "storeContact" to "01700000000",
                        "storeLogo" to "",
                        "insideDhakaCharge" to 60.0,
                        "outsideDhakaCharge" to 120.0,
                        "customDeliveryCharge" to 0.0,
                        "bkashNumber" to "01700000000",
                        "nagadNumber" to "01800000000",
                        "paymentInstructions" to "উপরের নাম্বারে Send Money করে Transaction ID (TxID) লিখে অর্ডার কনফার্ম করুন।",
                        "promoTitle" to "ঈদ ও সিজনাল স্পেশাল অফার",
                        "promoSubtitle" to "সেরা কালেকশনে ৫০% পর্যন্ত আকর্ষণীয় ছাড়!",
                        "promoImageUrl" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            recordAdminActivity(adminUid, "SEED_CATALOG", "CATALOG", "starter", "Seeded/migrated catalog & store config")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, adminAuth)
            Result.failure(e)
        }
    }
}
