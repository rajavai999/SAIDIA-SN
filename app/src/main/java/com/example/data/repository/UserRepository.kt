package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.SecurityCrypto
import com.example.core.ValidationUtils
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.UserProfile
import com.example.data.model.UserSecurity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class PendingRegistration(
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String,
    val password: String
)

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path, auth)
                    }
                    throw error
                }
        )
    }

    suspend fun syncGoogleUserProfile(
        user: FirebaseUser,
        pending: PendingRegistration? = null
    ): Result<UserProfile> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Session mismatch" }

            val userRef = db.collection("users").document(uid)
            val existingSnap = userRef.get().await()
            var newlyCreatedName: String? = null

            if (pending != null) {
                val normalizedPhone = ValidationUtils.normalizeBangladeshPhone(pending.phone)
                val phoneHash = SecurityCrypto.sha256Hex(normalizedPhone)
                val phoneIndexRef = db.collection("phone_index").document(phoneHash)
                val phoneSnap = phoneIndexRef.get().await()
                if (phoneSnap.exists() && phoneSnap.getString("userId") != uid) {
                    return Result.failure(IllegalStateException("এই মোবাইল নাম্বারটি ইতিমধ্যে অন্য অ্যাকাউন্টে ব্যবহৃত হয়েছে।"))
                }

                if (!phoneSnap.exists()) {
                    phoneIndexRef.set(
                        mapOf(
                            "userId" to uid,
                            "maskedPhone" to SecurityCrypto.maskBangladeshPhone(normalizedPhone),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                val salt = SecurityCrypto.generateSaltBase64()
                val hash = SecurityCrypto.hashPasswordPbkdf2(pending.password, salt)
                db.collection("users").document(uid).collection("private").document("security")
                    .set(
                        mapOf(
                            "userId" to uid,
                            "passwordSalt" to salt,
                            "passwordHash" to hash,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()

                if (existingSnap.exists()) {
                    userRef.update(
                        mapOf(
                            "firstName" to pending.firstName.trim(),
                            "lastName" to pending.lastName.trim(),
                            "phone" to normalizedPhone,
                            "emailVerified" to user.isEmailVerified,
                            "authProvider" to "LINKED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    newlyCreatedName = "${pending.firstName.trim()} ${pending.lastName.trim()}".trim()
                    userRef.set(
                        mapOf(
                            "uid" to uid,
                            "firstName" to pending.firstName.trim(),
                            "lastName" to pending.lastName.trim(),
                            "email" to (user.email ?: pending.email.trim()),
                            "phone" to normalizedPhone,
                            "profileImage" to (user.photoUrl?.toString() ?: ""),
                            "defaultDistrict" to "",
                            "defaultThana" to "",
                            "defaultAddress" to "",
                            "suspended" to false,
                            "role" to "USER",
                            "emailVerified" to user.isEmailVerified,
                            "authProvider" to "GOOGLE",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (!existingSnap.exists()) {
                val parts = (user.displayName ?: "SAIDIA User").trim().split(" ", limit = 2)
                val first = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: "SAIDIA"
                val last = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "User"
                newlyCreatedName = "$first $last".trim()
                userRef.set(
                    mapOf(
                        "uid" to uid,
                        "firstName" to first,
                        "lastName" to last,
                        "email" to (user.email ?: ""),
                        "phone" to "",
                        "profileImage" to (user.photoUrl?.toString() ?: ""),
                        "defaultDistrict" to "",
                        "defaultThana" to "",
                        "defaultAddress" to "",
                        "suspended" to false,
                        "role" to "USER",
                        "emailVerified" to user.isEmailVerified,
                        "authProvider" to "GOOGLE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingVerified = existingSnap.getBoolean("emailVerified") ?: false
                if (user.isEmailVerified && !existingVerified) {
                    userRef.update(
                        mapOf(
                            "emailVerified" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            if (!newlyCreatedName.isNullOrBlank()) {
                runCatching {
                    db.collection("notifications").document("user_reg_$uid")
                        .set(
                            mapOf(
                                "recipientType" to "ADMIN",
                                "targetUserId" to "ADMIN",
                                "titleBn" to "নতুন কাস্টমার নিবন্ধন",
                                "bodyBn" to "$newlyCreatedName SAIDIA SN-এ নতুন অ্যাকাউন্ট খুলেছেন।",
                                "category" to "USER",
                                "referenceId" to uid,
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
            }

            val updatedSnap = userRef.get().await()
            val profile = updatedSnap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(uid = uid, email = user.email ?: "")
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun verifyUserLoginWithSignedInAccount(
        emailOrPhone: String,
        password: String
    ): Result<Boolean> {
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid).get().await()
            val profile = userDoc.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("প্রোফাইল পাওয়া যায়নি।"))

            val input = emailOrPhone.trim()
            val matchesIdentifier = if (input.contains("@")) {
                profile.email.equals(input, ignoreCase = true)
            } else {
                val normalized = ValidationUtils.normalizeBangladeshPhone(input)
                val phoneHash = SecurityCrypto.sha256Hex(normalized)
                val phoneIndexSnap = db.collection("phone_index").document(phoneHash).get().await()
                val indexedUid = phoneIndexSnap.getString("userId")
                indexedUid == uid || profile.phone == normalized
            }

            if (!matchesIdentifier) {
                return Result.failure(IllegalStateException("ইমেইল বা মোবাইল নাম্বার এই অ্যাকাউন্টের সাথে মিলছে না।"))
            }

            val securitySnap = db.collection("users").document(uid)
                .collection("private").document("security").get().await()
            if (!securitySnap.exists()) {
                return Result.failure(IllegalStateException("এই অ্যাকাউন্টে পাসওয়ার্ড সেট করা নেই। Google দিয়ে সাইন ইন করুন।"))
            }
            val security = securitySnap.toObject(UserSecurity::class.java)
                ?: return Result.failure(IllegalStateException("নিরাপত্তা তথ্য পড়া যায়নি।"))

            val ok = SecurityCrypto.verifyPasswordPbkdf2(password, security.passwordSalt, security.passwordHash)
            if (!ok) {
                return Result.failure(IllegalStateException("পাসওয়ার্ড সঠিক নয়।"))
            }
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users", auth)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        firstName: String,
        lastName: String,
        phone: String,
        profileImage: String? = null,
        defaultDistrict: String? = null,
        defaultThana: String? = null,
        defaultAddress: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            require(firstName.trim().isNotEmpty() && firstName.trim().length <= 60) {
                "সঠিক ফাস্ট নেম লিখুন।"
            }
            require(lastName.trim().isNotEmpty() && lastName.trim().length <= 60) {
                "সঠিক লাস্ট নেম লিখুন।"
            }

            val normalizedPhone = if (phone.isBlank()) "" else {
                val norm = ValidationUtils.normalizeBangladeshPhone(phone)
                require(ValidationUtils.isValidBangladeshPhone(norm)) {
                    "সঠিক বাংলাদেশি মোবাইল নাম্বার দিন।"
                }
                norm
            }

            val userRef = db.collection("users").document(currentUid)
            val existingSnap = userRef.get().await()
            val oldPhone = existingSnap.getString("phone") ?: ""

            if (normalizedPhone.isNotEmpty() && normalizedPhone != oldPhone) {
                val newPhoneHash = SecurityCrypto.sha256Hex(normalizedPhone)
                val phoneRef = db.collection("phone_index").document(newPhoneHash)
                val phoneSnap = phoneRef.get().await()
                if (phoneSnap.exists() && phoneSnap.getString("userId") != currentUid) {
                    return Result.failure(IllegalStateException("এই মোবাইল নাম্বারটি ইতিমধ্যে ব্যবহৃত হয়েছে।"))
                }
                if (!phoneSnap.exists()) {
                    phoneRef.set(
                        mapOf(
                            "userId" to currentUid,
                            "maskedPhone" to SecurityCrypto.maskBangladeshPhone(normalizedPhone),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (oldPhone.isNotEmpty()) {
                    val oldPhoneHash = SecurityCrypto.sha256Hex(oldPhone)
                    runCatching { db.collection("phone_index").document(oldPhoneHash).delete().await() }
                }
            }

            val updates = mutableMapOf<String, Any>(
                "firstName" to firstName.trim(),
                "lastName" to lastName.trim(),
                "phone" to normalizedPhone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profileImage != null) {
                require(profileImage.length <= 180_000) { "প্রোফাইল ছবির আকার সীমার মধ্যে হতে হবে।" }
                updates["profileImage"] = profileImage
            }
            if (defaultDistrict != null) {
                updates["defaultDistrict"] = defaultDistrict.trim().take(80)
            }
            if (defaultThana != null) {
                updates["defaultThana"] = defaultThana.trim().take(80)
            }
            if (defaultAddress != null) {
                updates["defaultAddress"] = defaultAddress.trim().take(300)
            }

            userRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun changeUserPassword(currentPassword: String, newPassword: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/private/security"
        return try {
            val currentUid = requireUserId()
            val strength = ValidationUtils.evaluatePasswordStrength(newPassword)
            if (newPassword.length < 8 || strength.score < 0.6f) {
                return Result.failure(IllegalStateException("নতুন পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের শক্তিশালী হতে হবে।"))
            }

            val secRef = db.collection("users").document(currentUid)
                .collection("private").document("security")
            val existing = secRef.get().await()
            if (existing.exists()) {
                val sec = existing.toObject(UserSecurity::class.java)
                if (sec != null && !SecurityCrypto.verifyPasswordPbkdf2(
                        currentPassword,
                        sec.passwordSalt,
                        sec.passwordHash
                    )
                ) {
                    return Result.failure(IllegalStateException("বর্তমান পাসওয়ার্ড সঠিক নয়।"))
                }
            }

            val newSalt = SecurityCrypto.generateSaltBase64()
            val newHash = SecurityCrypto.hashPasswordPbkdf2(newPassword, newSalt)
            secRef.set(
                mapOf(
                    "userId" to currentUid,
                    "passwordSalt" to newSalt,
                    "passwordHash" to newHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun sendEmailVerification(): Result<Unit> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("ব্যবহারকারী লগইন করা নেই।"))
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reloadEmailVerificationStatus(): Result<Boolean> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("ব্যবহারকারী লগইন করা নেই।"))
            user.reload().await()
            val verified = auth.currentUser?.isEmailVerified == true
            if (verified) {
                db.collection("users").document(user.uid).update(
                    mapOf(
                        "emailVerified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(verified)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            val clean = email.trim()
            if (!ValidationUtils.isValidEmail(clean)) {
                return Result.failure(IllegalStateException("সঠিক ইমেইল ঠিকানা দিন।"))
            }
            auth.sendPasswordResetEmail(clean).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
