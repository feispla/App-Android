package com.vants.app.data.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.vants.app.data.firebase.VantsFirebaseConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class VantsAuthUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val emailVerified: Boolean,
    val providerIds: List<String>,
)

/**
 * Repositorio de autenticación 100 % nativo Android usando Firebase Auth
 * y Android Credential Manager para inicio de sesión con Google.
 */
class VantsAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    val authState: Flow<VantsAuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toVantsUser())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toVantsUser())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUser(): VantsAuthUser? = auth.currentUser?.toVantsUser()

    suspend fun signInWithGoogle(activityContext: Context): Result<VantsAuthUser> {
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val idToken = requestSignInWithGoogleToken(credentialManager, activityContext)
                ?: requestGoogleIdToken(
                    credentialManager = credentialManager,
                    activityContext = activityContext,
                    filterByAuthorizedAccounts = false,
                )

            if (idToken.isNullOrBlank()) {
                return Result.failure(
                    IllegalStateException("Google no devolvió sesión. Inicia con tu correo o registra el SHA-1 debug en Firebase."),
                )
            }

            val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user?.toVantsUser()
                ?: return Result.failure(IllegalStateException("Firebase Auth no devolvió un usuario activo."))
            Result.success(user)
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Inicio de sesión con Google cancelado."))
        } catch (error: Exception) {
            Result.failure(IllegalStateException(humanizeAuthError(error)))
        }
    }

    private suspend fun requestSignInWithGoogleToken(
        credentialManager: CredentialManager,
        activityContext: Context,
    ): String? {
        return try {
            val option = GetSignInWithGoogleOption.Builder(VantsFirebaseConfig.GOOGLE_WEB_CLIENT_ID)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val response = credentialManager.getCredential(request = request, context = activityContext)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } else {
                null
            }
        } catch (_: NoCredentialException) {
            null
        }
    }

    private suspend fun requestGoogleIdToken(
        credentialManager: CredentialManager,
        activityContext: Context,
        filterByAuthorizedAccounts: Boolean,
    ): String? {
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts)
                .setServerClientId(VantsFirebaseConfig.GOOGLE_WEB_CLIENT_ID)
                .setAutoSelectEnabled(filterByAuthorizedAccounts)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext,
            )

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } else {
                null
            }
        } catch (_: NoCredentialException) {
            null
        }
    }

    private fun humanizeAuthError(error: Exception): String = when (error) {
        is FirebaseAuthUserCollisionException ->
            "Este correo ya tiene cuenta. Usa 'Iniciar sesión' con tu contraseña o Google."
        is FirebaseAuthInvalidCredentialsException ->
            "Correo o contraseña incorrectos. Verifica tus datos."
        else -> error.localizedMessage ?: "No se pudo completar la autenticación."
    }

    suspend fun signInWithEmail(email: String, password: String): Result<VantsAuthUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user?.toVantsUser()
                ?: return Result.failure(IllegalStateException("No se pudo iniciar sesión."))
            Result.success(user)
        } catch (error: Exception) {
            Result.failure(IllegalStateException(humanizeAuthError(error)))
        }
    }

    suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<VantsAuthUser> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = result.user
                ?: return Result.failure(IllegalStateException("No se pudo crear la cuenta."))

            val cleanName = displayName.trim().take(48)
            if (cleanName.isNotEmpty()) {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                firebaseUser.updateProfile(profileUpdates).await()
            }
            firebaseUser.sendEmailVerification().await()
            firebaseUser.reload().await()
            Result.success(firebaseUser.toVantsUser())
        } catch (error: Exception) {
            Result.failure(IllegalStateException(humanizeAuthError(error)))
        }
    }

    suspend fun resendVerificationEmail(): Result<Unit> {
        return try {
            val firebaseUser = auth.currentUser
                ?: return Result.failure(IllegalStateException("No hay sesión activa."))
            firebaseUser.sendEmailVerification().await()
            Result.success(Unit)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    /**
     * Recarga el usuario y fuerza renovación del JWT (`getIdToken(true)`) para que
     * `firestore.rules` reconozca `request.auth.token.email_verified == true` de inmediato.
     */
    suspend fun reloadAndRefreshToken(): Result<VantsAuthUser> {
        return try {
            val firebaseUser = auth.currentUser
                ?: return Result.failure(IllegalStateException("No hay sesión activa."))
            firebaseUser.reload().await()
            firebaseUser.getIdToken(true).await()
            Result.success(firebaseUser.toVantsUser())
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    suspend fun signOut(context: Context) {
        auth.signOut()
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Exception) {
            // Ignoramos errores al limpiar estado de credenciales si no había sesión Google activa.
        }
    }

    private fun FirebaseUser.toVantsUser(): VantsAuthUser = VantsAuthUser(
        uid = uid,
        email = email.orEmpty(),
        displayName = displayName?.trim().orEmpty().ifEmpty {
            email?.substringBefore("@").orEmpty().ifEmpty { "Operador VANTS" }
        },
        emailVerified = isEmailVerified,
        providerIds = providerData.map { it.providerId },
    )
}
