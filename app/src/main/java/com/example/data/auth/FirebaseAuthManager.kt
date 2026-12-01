package com.example.data.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.data.model.UserEntity
import com.example.data.repository.PlayLoopRepository
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class FirebaseAuthManager(
    private val context: Context,
    private val repository: PlayLoopRepository
) {
    val auth: FirebaseAuth = Firebase.auth

    private val _firebaseUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val firebaseUser: StateFlow<FirebaseUser?> = _firebaseUser.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _firebaseUser.value = firebaseAuth.currentUser
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    suspend fun signInWithGoogle(
        activityContext: Context,
        selectedRole: String = "PLAYER"
    ): Result<UserEntity> {
        return try {
            val serverClientId = activityContext.getString(R.string.default_web_client_id)
            val credentialManager = CredentialManager.create(activityContext)

            val googleIdOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                context = activityContext,
                request = request
            )

            val credential = result.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken

                val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = auth.signInWithCredential(authCredential).await()
                val user = authResult.user ?: throw IllegalStateException("Firebase user was null after Google sign in")

                val email = user.email ?: "${user.uid}@playloop.local"
                val existing = repository.loginWithMongo(email, passwordless = true).getOrNull()
                    ?: repository.getUserByEmail(email)
                    ?: repository.getUser(user.uid)

                val userEntity = if (existing != null) {
                    existing
                } else {
                    val displayName = user.displayName?.ifBlank { "PlayLoop Player" } ?: "PlayLoop Player"
                    val avatarUrl = user.photoUrl?.toString() ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150"
                    val baseUsername = email.substringBefore("@").filter { it.isLetterOrDigit() || it == '_' }.take(15).lowercase().ifBlank { "player" }
                    var uniqueUsername = baseUsername
                    var suffix = 1
                    while (repository.isUsernameTaken(uniqueUsername)) {
                        uniqueUsername = "${baseUsername.take(13)}_${(100..999).random()}"
                        suffix++
                        if (suffix > 15) break
                    }

                    val newUser = UserEntity(
                        id = user.uid,
                        email = email,
                        username = uniqueUsername,
                        password = "",
                        displayName = displayName,
                        role = selectedRole,
                        avatarUrl = avatarUrl,
                        preferredSports = if (selectedRole == "OWNER") "Facility Owner" else "Cricket, Football",
                        skillLevel = "Intermediate",
                        locationArea = "Bengaluru",
                        latitude = 12.9716,
                        longitude = 77.5946,
                        locationSharingEnabled = true,
                        gamesPlayed = 0,
                        attendancePercentage = 100,
                        ratingAverage = 5.0f,
                        ratingsCount = 0,
                        reliabilityScore = 100
                    )
                    repository.registerWithMongo(newUser).getOrElse { newUser }
                }
                Result.success(userEntity)
            } else {
                Result.failure(IllegalStateException("Unsupported credential type received from CredentialManager"))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(Exception("Google Sign-In was cancelled"))
        } catch (e: GetCredentialException) {
            Result.failure(Exception("Google Sign-In failed: ${e.localizedMessage ?: e.message}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        auth.signOut()
    }
}
