package com.example.alphaplayer.data.repository

import android.content.Context
import android.util.Patterns
import com.example.alphaplayer.Security.SecurePreferencesManager
import com.example.alphaplayer.data.model.UserModel
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(private val context: Context) {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val securePrefs = SecurePreferencesManager(context)

    // ==========================================
    // 1. SECURE ACCOUNT CREATION & EMAIL VERIFICATION
    // ==========================================
    suspend fun createAccount(
        fullName: String, email: String, password: String
    ): Result<Boolean> {
        return try {
            val trimmedEmail = email.trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                return Result.failure(IllegalArgumentException("Please enter a valid email address."))
            }

            if (password.length < 8) {
                return Result.failure(IllegalArgumentException("Password must be at least 8 characters long."))
            }

            val result = auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
            val firebaseUser = result.user ?: throw Exception("User ID is null")
            val uid = firebaseUser.uid

            // Send email verification link in background (non-blocking) to optimize speed
            firebaseUser.sendEmailVerification()

            val user = UserModel(
                uid = uid, fullName = fullName.trim(), email = trimmedEmail
            )

            firestore.collection("users").document(uid).set(user).await()

            // Sign out immediately so user cannot access home page without verifying email first
            auth.signOut()

            Result.success(true)
        } catch (e: FirebaseAuthWeakPasswordException) {
            Result.failure(Exception("Password is too weak."))
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(Exception("This email is already registered."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Please enter a valid email address."))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Account creation failed. Please try again."))
        }
    }

    // ==========================================
    // 2. SECURE LOGIN & EMAIL VERIFICATION CHECK
    // ==========================================
    suspend fun login(
        email: String, password: String
    ): Result<Boolean> {
        return try {
            val trimmedEmail = email.trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                return Result.failure(IllegalArgumentException("Invalid email format."))
            }

            val result = auth.signInWithEmailAndPassword(trimmedEmail, password).await()
            val user = result.user ?: return Result.failure(Exception("User is null"))

            // Block login if email is not verified yet
            if (!user.isEmailVerified) {
                auth.signOut()
                return Result.failure(Exception("Please verify your email address before logging in. Check your inbox."))
            }

            // SECURITY: Get fresh Firebase Auth token and encrypt & save it locally
            user.getIdToken(true).await().token?.let { token ->
                securePrefs.saveSecureToken("auth_token", token)
            }

            Result.success(true)
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("No account found with this email."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Invalid email or password."))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Login failed. Please try again."))
        }
    }

    // ==========================================
    // 3. SECURE GOOGLE SIGN-IN & TOKEN SAVING
    // ==========================================
    suspend fun signInWithGoogle(idToken: String): Result<Unit> {
        return try {
            if (idToken.isBlank()) {
                return Result.failure(Exception("Invalid Google ID Token."))
            }

            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = auth.signInWithCredential(credential).await()
            val firebaseUser = authResult.user ?: return Result.failure(Exception("User is null"))

            // SECURITY: Save Firebase Token securely after Google Sign-In
            firebaseUser.getIdToken(true).await().token?.let { token ->
                securePrefs.saveSecureToken("auth_token", token)
            }

            val userDocRef = firestore.collection("users").document(firebaseUser.uid)
            val userSnapshot = userDocRef.get().await()

            if (!userSnapshot.exists()) {
                val newUser = UserModel(
                    uid = firebaseUser.uid,
                    fullName = firebaseUser.displayName ?: "Google User",
                    email = firebaseUser.email ?: "",
                    profileImage = firebaseUser.photoUrl?.toString() ?: ""
                )
                userDocRef.set(newUser).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Google Sign-In failed securely."))
        }
    }

    // ==========================================
    // 4. SECURE PASSWORD RESET
    // ==========================================
    suspend fun resetPassword(email: String): Result<Boolean> {
        return try {
            val trimmedEmail = email.trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                return Result.failure(IllegalArgumentException("Invalid email format."))
            }

            auth.sendPasswordResetEmail(trimmedEmail).await()
            Result.success(true)
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("No account found with this email."))
        } catch (e: Exception) {
            Result.failure(Exception("Unable to send reset link."))
        }
    }

    // ==========================================
    // 5. EMAIL EXISTENCE CHECK
    // ==========================================
    suspend fun checkEmailExists(email: String): Boolean {
        return try {
            val trimmedEmail = email.trim()
            val result = firestore.collection("users").whereEqualTo("email", trimmedEmail).get().await()
            !result.isEmpty
        } catch (e: Exception) {
            false
        }
    }

    // ==========================================
    // 6. GET CURRENT USER WITH NULL SAFETY
    // ==========================================
    suspend fun getCurrentUser(): UserModel? {
        return try {
            val uid = auth.currentUser?.uid ?: return null
            firestore.collection("users").document(uid).get().await()
                .toObject(UserModel::class.java)
        } catch (e: Exception) {
            null
        }
    }

    // ==========================================
    // 7. SECURE PROFILE UPDATE
    // ==========================================
    suspend fun updateProfile(
        fullName: String, phone: String, profileImage: String
    ): Result<Boolean> {
        return try {
            val uid = auth.currentUser?.uid ?: return Result.failure(Exception("User not logged in"))

            val sanitizedName = fullName.trim()
            val sanitizedPhone = phone.trim()

            firestore.collection("users").document(uid).update(
                mapOf(
                    "fullName" to sanitizedName,
                    "phone" to sanitizedPhone,
                    "profileImage" to profileImage.trim()
                )
            ).await()

            Result.success(true)
        } catch (e: Exception) {
            Result.failure(Exception("Profile update failed."))
        }
    }

    // ==========================================
    // 8. SECURE PASSWORD CHANGE
    // ==========================================
    suspend fun changePassword(
        currentPassword: String,
        newPassword: String
    ): Result<Boolean> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("User not logged in"))
            val email = user.email ?: return Result.failure(Exception("Email not found"))

            if (newPassword.length < 8) {
                return Result.failure(Exception("New password must be at least 8 characters long."))
            }

            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()

            Result.success(true)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Current password is incorrect."))
        } catch (e: Exception) {
            Result.failure(Exception("Password change failed."))
        }
    }

    // ==========================================
    // 9. SECURE LOGOUT & CLEAR ENCRYPTED SESSION
    // ==========================================
    fun logout() {
        auth.signOut()
        securePrefs.clearSecureData()
    }

    // ==========================================
    // 10. AUTH STATE CHECK (WITH VERIFICATION VALIDATION)
    // ==========================================
    fun isUserLoggedIn(): Boolean {
        val currentUser = auth.currentUser
        return currentUser != null && currentUser.isEmailVerified
    }

    // ==========================================
    // 11. REFRESH USER STATE & CHECK VERIFICATION FROM SERVER
    // ==========================================
    suspend fun refreshAndCheckVerification(): Boolean {
        return try {
            val currentUser = auth.currentUser ?: return false
            // Firebase server se latest state fetch karein
            currentUser.reload().await()
            currentUser.isEmailVerified
        } catch (e: Exception) {
            false
        }
    }
}