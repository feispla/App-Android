package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vants.app.R
import com.vants.app.data.auth.PendingMfaChallenge
import com.vants.app.domain.VantsTotpValidator
import com.vants.app.ui.theme.VantsColors

@Composable
fun AuthScreen(
    isBusy: Boolean,
    pendingMfaChallenge: PendingMfaChallenge? = null,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (email: String, password: String) -> Unit,
    onEmailRegister: (displayName: String, email: String, password: String) -> Unit,
    onResolveTotp: (factorUid: String, code: String) -> Unit = { _, _ -> },
    onCancelMfa: () -> Unit = {},
) {
    var isRegisterMode by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VantsColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Logo oficial VANTS + título limpio "VANTS"
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(Color(0xFF121216), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.vants_logo),
                    contentDescription = "VANTS",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(
                text = "VANTS",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
            border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (isRegisterMode) "Crear cuenta" else "Iniciar sesión",
                    style = MaterialTheme.typography.titleMedium,
                    color = VantsColors.TextPrimary,
                )

                Button(
                    onClick = onGoogleSignIn,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Crimson),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = "Continuar con Google",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = VantsColors.SurfaceBorder)
                    Text(
                        text = "o con tu correo",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = VantsColors.SurfaceBorder)
                }

                if (isRegisterMode) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Nombre de jugador") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedButton(
                    onClick = {
                        if (isRegisterMode) {
                            onEmailRegister(displayName, email, password)
                        } else {
                            onEmailSignIn(email, password)
                        }
                    },
                    enabled = !isBusy && email.isNotBlank() && password.length >= 6 && (!isRegisterMode || displayName.isNotBlank()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                ) {
                    Text(
                        text = if (isRegisterMode) "Crear cuenta" else "Entrar con correo",
                        color = VantsColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                TextButton(
                    onClick = { isRegisterMode = !isRegisterMode },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = if (isRegisterMode) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate",
                        color = VantsColors.TextSecondary,
                    )
                }
            }
        }
    }

    if (pendingMfaChallenge != null) {
        TotpSignInDialog(
            challenge = pendingMfaChallenge,
            isBusy = isBusy,
            onConfirm = onResolveTotp,
            onDismiss = onCancelMfa,
        )
    }
}

@Composable
private fun TotpSignInDialog(
    challenge: PendingMfaChallenge,
    isBusy: Boolean,
    onConfirm: (factorUid: String, code: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedFactorUid by remember(challenge) {
        mutableStateOf(challenge.totpFactors.firstOrNull()?.uid.orEmpty())
    }
    var totpCode by remember(challenge) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = VantsColors.Surface,
        title = {
            Text(
                text = "Verificación 2FA (TOTP)",
                color = VantsColors.TextPrimary,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Ingresa el código de 6 dígitos generado por tu app autenticadora (Google Authenticator, Authy, 1Password, etc.).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VantsColors.TextSecondary,
                )

                if (challenge.totpFactors.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        challenge.totpFactors.forEach { factor ->
                            FilterChip(
                                selected = selectedFactorUid == factor.uid,
                                onClick = { selectedFactorUid = factor.uid },
                                label = { Text(factor.displayName) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = totpCode,
                    onValueChange = { totpCode = VantsTotpValidator.sanitizeTotpCode(it) },
                    label = { Text("Código TOTP (6 dígitos)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedFactorUid, totpCode) },
                enabled = !isBusy && selectedFactorUid.isNotBlank() && VantsTotpValidator.isValidTotpCode(totpCode),
                colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Crimson),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Verificar y entrar", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancelar", color = VantsColors.TextSecondary)
            }
        },
    )
}
