package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.MutableContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleCredentialHelper {
    private const val TAG = "Auth"

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        val currentUser = Firebase.auth.currentUser
        if (currentUser != null) {
            onAuthSuccess(currentUser)
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val user = result.user
                    if (user != null) onAuthSuccess(user) else onUnauthenticated()
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        targetAuth: FirebaseAuth = Firebase.auth,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In কনফিগারেশন পাওয়া যায়নি (default_web_client_id)।")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val activity = context as? Activity
                    ?: run {
                        onAuthError("সাইন ইন চালু করতে Activity প্রয়োজন।")
                        return@launch
                    }
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = targetAuth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val user = result.user
                    if (user != null) {
                        onAuthSuccess(user)
                    } else {
                        onAuthError("Google অ্যাকাউন্ট যাচাই করা যায়নি।")
                    }
                } else {
                    onAuthError("অপ্রত্যাশিত ক্রেডেনশিয়াল ধরন।")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google সাইন ইন ব্যর্থ হয়েছে।")
            }
        }
    }

    fun signOutUser(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }

    /**
     * Signs out ONLY the isolated secondary Admin FirebaseAuth session.
     * Primary User session (Firebase.auth) remains untouched.
     */
    fun signOutAdminOnly(
        adminAuth: FirebaseAuth,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                adminAuth.signOut()
                onSignOutComplete()
            }
        }
    }

    /**
     * Prompts Android / Google Password Manager to allow saving the Seller Admin's
     * email/phone and password for seamless future logins.
     */
    suspend fun savePasswordToGoogleManager(
        context: Context,
        credentialManager: CredentialManager,
        identifier: String,
        password: String
    ): Boolean {
        val cleanId = identifier.trim()
        if (cleanId.isEmpty() || password.isEmpty()) return false
        val activity = context as? Activity ?: return false
        return try {
            val request = CreatePasswordRequest(id = cleanId, password = password)
            val wrappedContext = MutableContextWrapper(activity)
            credentialManager.createCredential(
                context = wrappedContext,
                request = request
            )
            true
        } catch (e: CreateCredentialCancellationException) {
            Log.w(TAG, "User declined saving password to Google Password Manager: ${e.message}")
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: CreateCredentialException) {
            Log.w(TAG, "Password Manager save skipped/unavailable: ${e.message}")
            false
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected error saving password credential: ${e.message}")
            false
        }
    }

    /**
     * Retrieves a saved email/phone + password credential from Google Password Manager
     * using an isolated single-option GetCredentialRequest(GetPasswordOption).
     */
    fun getSavedPasswordFromGoogleManager(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSuccess: (identifier: String, password: String) -> Unit,
        onCancelledOrEmpty: () -> Unit = {},
        onError: (String) -> Unit
    ) {
        val activity = context as? Activity
        if (activity == null) {
            onError("সেভ করা পাসওয়ার্ড খুলতে Activity প্রয়োজন।")
            return
        }
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetPasswordOption())
            .build()

        scope.launch {
            try {
                val response = credentialManager.getCredential(
                    context = MutableContextWrapper(activity),
                    request = request
                )
                val cred = response.credential
                if (cred is PasswordCredential) {
                    onSuccess(cred.id, cred.password)
                } else {
                    onCancelledOrEmpty()
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Saved password selection cancelled: ${e.message}")
                onCancelledOrEmpty()
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No saved password found in Google Password Manager")
                onCancelledOrEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read saved password: ${e.message}")
                onError(e.localizedMessage ?: "সেভ করা পাসওয়ার্ড লোড করা যায়নি।")
            }
        }
    }
}
