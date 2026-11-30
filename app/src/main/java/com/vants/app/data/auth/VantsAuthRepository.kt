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
import com.google.firebase.auth.FirebaseAuthMultiFactorException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.MultiFactorResolver
import com.google.firebase.auth.TotpMultiFactorGenerator
import com.google.firebase.auth.TotpSecret
import com.google.firebase.auth.UserProfileChangeRequest
import com.vants.app.data.firebase.VantsFirebaseConfig
import com.vants.app.domain.VantsTotpValidator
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

data class EnrolledTotpFactor(
    val uid: String,
    val displayName: String,
    val enrollmentTimestampSec: Long,
)

data class PendingTotpEnrollment(
    val secret: TotpSecret,
    val sharedSecretKey: String,
    val otpAuthUri: String,
)

data class PendingMfaChallenge(
    val resolver: MultiFactorResolver,
    val totpFactors: List<EnrolledTotpFactor>,
)

class VantsMfaRequiredException(
    val challenge: PendingMfaChallenge,
) : Exception("Ingresa el código de 6 dígitos de tu app autenticadora.")

/**
 * Repositorio de autenticación 100 % nativo Android usando Firebase Auth,
 * Android Credential Manager (Google Sign-In) y MFA TOTP (solo app autenticadora, sin SMS).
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

    fun listEnrolledTotpFactors(): List<EnrolledTotpFactor> {
        val user = auth.currentUser ?: return emptyList()
        return user.multiFactor.enrolledFactors
            .filter { it.factorId == TotpMultiFactorGenerator.FACTOR_ID }
            .map { info ->
                EnrolledTotpFactor(
                    uid = info.uid,
                    displayName = info.displayName?.trim().orEmpty().ifEmpty { "App autenticadora" },
                    enrollmentTimestampSec = info.enrollmentTimestamp,
                )
            }
    }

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
        } catch (mfaEx: FirebaseAuthMultiFactorException) {
            toMfaFailure(mfaEx)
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

    private fun toMfaFailure(mfaEx: FirebaseAuthMultiFactorException): Result<VantsAuthUser> {
        val resolver = mfaEx.resolver
        val totpFactors = resolver.hints
            .filter { it.factorId == TotpMultiFactorGenerator.FACTOR_ID }
            .map { info ->
                EnrolledTotpFactor(
                    uid = info.uid,
                    displayName = info.displayName?.trim().orEmpty().ifEmpty { "App autenticadora" },
                    enrollmentTimestampSec = info.enrollmentTimestamp,
                )
            }
        if (totpFactors.isEmpty()) {
            return Result.failure(
                IllegalStateException("Tu cuenta requiere un segundo factor no soportado aquí (solo TOTP de app autenticadora)."),
            )
        }
        return Result.failure(VantsMfaRequiredException(PendingMfaChallenge(resolver, totpFactors)))
    }

    /**
     * Completa el inicio de sesión resolviendo el reto 2FA TOTP de 6 dígitos
     * en compatibilidad 1:1 con la Web (TotpMultiFactorGenerator.getAssertionForSignIn).
     */
    suspend fun resolveTotpSignIn(
        challenge: PendingMfaChallenge,
        factorUid: String,
        code: String,
    ): Result<VantsAuthUser> {
        val cleanCode = VantsTotpValidator.sanitizeTotpCode(code)
        if (!VantsTotpValidator.isValidTotpCode(cleanCode)) {
            return Result.failure(IllegalArgumentException("Ingresa un código TOTP válido de 6 dígitos."))
        }
        return try {
            val assertion = TotpMultiFactorGenerator.getAssertionForSignIn(factorUid, cleanCode)
            val result = challenge.resolver.resolveSignIn(assertion).await()
            val user = result.user?.toVantsUser()
                ?: return Result.failure(IllegalStateException("No se pudo completar el inicio de sesión 2FA."))
            Result.success(user)
        } catch (error: Exception) {
            Result.failure(IllegalStateException(humanizeAuthError(error)))
        }
    }

    /**
     * Inicia inscripción de factor TOTP: multiFactor.session -> TotpMultiFactorGenerator.generateSecret.
     * La clave Base32 y la URI `otpauth://` se generan 100 % local (sin APIs externas).
     */
    suspend fun startTotpEnrollment(): Result<PendingTotpEnrollment> {
        val firebaseUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("No hay sesión activa."))
        if (!firebaseUser.isEmailVerified) {
            return Result.failure(IllegalStateException("Verifica tu correo electrónico antes de activar 2FA TOTP."))
        }
        return try {
            val session = firebaseUser.multiFactor.session.await()
            val secret = TotpMultiFactorGenerator.generateSecret(session).await()
            val accountName = firebaseUser.email?.trim().orEmpty().ifEmpty { firebaseUser.uid }
            val otpAuthUri = secret.generateQrCodeUrl(accountName, "VANTS")
            Result.success(
                PendingTotpEnrollment(
                    secret = secret,
                    sharedSecretKey = secret.sharedSecretKey,
                    otpAuthUri = otpAuthUri,
                ),
            )
        } catch (error: Exception) {
            Result.failure(IllegalStateException(humanizeAuthError(error)))
        }
    }

    /**
     * Confirma la inscripción TOTP con el código de 6 dígitos de la app autenticadora.
     */
    suspend fun finishTotpEnrollment(
        enrollment: PendingTotpEnrollment,
        code: String,
        displayName: String,
    ): Result<List<EnrolledTotpFactor>> {
        val firebaseUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("No hay sesión activa."))
        val cleanCode = VantsTotpValidator.sanitizeTotpCode(code)
        if (!VantsTotpValidator.isValidTotpCode(cleanCode)) {
            return Result.failure(IllegalArgumentException("Ingresa el código de 6 dígitos de tu app autenticadora."))
        }
        val cleanLabel = VantsTotpValidator.sanitizeFactorLabel(displayName)
        return try {
            val assertion = TotpMultiFactorGenerator.getAssertionForEnrollment(enrollment.secret, cleanCode)
            firebaseUser.multiFactor.enroll(assertion, cleanLabel).await()
            firebaseUser.reload().await()
            Result.success(listEnrolledTotpFactors())
        } catch (error: Exception) {
            Result.failure(IllegalStateException(humanizeAuthError(error)))
        }
    }

    /**
     * Elimina un factor TOTP inscrito por su UID.
     */
    suspend fun unenrollTotpFactor(factorUid: String): Result<List<EnrolledTotpFactor>> {
        val firebaseUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("No hay sesión activa."))
        return try {
            firebaseUser.multiFactor.unenroll(factorUid).await()
            firebaseUser.reload().await()
            Result.success(listEnrolledTotpFactors())
        } catch (error: Exception) {
            Result.failure(IllegalStateException(humanizeAuthError(error)))
        }
    }

    private fun humanizeAuthError(error: Exception): String = when (error) {
        is FirebaseAuthUserCollisionException ->
            "Este correo ya tiene cuenta. Usa 'Iniciar sesión' con tu contraseña o Google."
        is FirebaseAuthInvalidCredentialsException ->
            "Código o credenciales incorrectas. Verifica tus datos."
        is FirebaseAuthRecentLoginRequiredException ->
            "Por seguridad, cierra sesión y vuelve a entrar para modificar 2FA."
        else -> error.localizedMessage ?: "No se pudo completar la autenticación."
    }

    suspend fun signInWithEmail(email: String, password: String): Result<VantsAuthUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user?.toVantsUser()
                ?: return Result.failure(IllegalStateException("No se pudo iniciar sesión."))
            Result.success(user)
        } catch (mfaEx: FirebaseAuthMultiFactorException) {
            toMfaFailure(mfaEx)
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
            email?.substringBefore("@").orEmpty().ifEmpty { "Jugador VANTS" }
        },
        emailVerified = isEmailVerified,
        providerIds = providerData.map { it.providerId },
    )
}
