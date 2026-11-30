package com.vants.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vants.app.AppCheckBootstrap
import com.vants.app.BuildConfig
import com.vants.app.data.auth.EnrolledTotpFactor
import com.vants.app.data.auth.PendingTotpEnrollment
import com.vants.app.data.firebase.VantsFirebaseConfig
import com.vants.app.domain.LocalQrGenerator
import com.vants.app.domain.VantsTotpValidator
import com.vants.app.ui.VantsUiState
import com.vants.app.ui.theme.VantsColors

@Composable
fun ProfileScreen(
    state: VantsUiState,
    onOrganizationIdChange: (String) -> Unit,
    onResendVerification: () -> Unit,
    onReloadVerification: () -> Unit,
    onStartTotpEnrollment: () -> Unit = {},
    onConfirmTotpEnrollment: (code: String, label: String) -> Unit = { _, _ -> },
    onCancelTotpEnrollment: () -> Unit = {},
    onUnenrollTotpFactor: (factorUid: String) -> Unit = {},
    onSignOut: () -> Unit,
) {
    val user = state.user

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
            border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Perfil VANTS",
                    style = MaterialTheme.typography.titleMedium,
                    color = VantsColors.TextPrimary,
                )
                InfoLine("Nombre", user?.displayName.orEmpty())
                InfoLine("Correo", user?.email.orEmpty())
                InfoLine("UID", user?.uid.orEmpty())
                InfoLine(
                    "Verificación (firestore.rules)",
                    if (user?.emailVerified == true) "Verificado ✓" else "Pendiente de verificación",
                )

                if (user != null && !user.emailVerified) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onResendVerification,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Reenviar correo")
                        }
                        Button(
                            onClick = onReloadVerification,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Emerald),
                        ) {
                            Text("Ya verifiqué", color = VantsColors.Background, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Sección Seguridad 2FA TOTP (Solo App Autenticadora, sin SMS)
        TotpSecurityCard(
            emailVerified = user?.emailVerified == true,
            isBusy = state.isTotpBusy,
            enrolledFactors = state.enrolledTotpFactors,
            pendingEnrollment = state.pendingTotpEnrollment,
            onStartEnrollment = onStartTotpEnrollment,
            onConfirmEnrollment = onConfirmTotpEnrollment,
            onCancelEnrollment = onCancelTotpEnrollment,
            onUnenroll = onUnenrollTotpFactor,
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
            border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Organización activa",
                    style = MaterialTheme.typography.titleMedium,
                    color = VantsColors.TextPrimary,
                )
                OutlinedTextField(
                    value = state.organizationId,
                    onValueChange = onOrganizationIdChange,
                    label = { Text("organizationId (máx. 80 caracteres)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
            border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Seguridad y telemetría Android",
                    style = MaterialTheme.typography.titleMedium,
                    color = VantsColors.TextPrimary,
                )
                InfoLine("Versión APK", "${BuildConfig.VERSION_NAME} (Solo Android)")
                InfoLine("Application ID", BuildConfig.APPLICATION_ID)
                InfoLine("Firebase Project", VantsFirebaseConfig.PROJECT_ID)
                InfoLine("Firestore DB", VantsFirebaseConfig.FIRESTORE_DATABASE_ID)
                InfoLine("App Check", AppCheckBootstrap.PROVIDER_LABEL)
                InfoLine("Último modelo IA", state.lastModelUsed ?: "Aún sin ejecuciones")
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VantsColors.Crimson),
        ) {
            Text(
                text = "Cerrar sesión en este Android",
                color = VantsColors.CrimsonBright,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun TotpSecurityCard(
    emailVerified: Boolean,
    isBusy: Boolean,
    enrolledFactors: List<EnrolledTotpFactor>,
    pendingEnrollment: PendingTotpEnrollment?,
    onStartEnrollment: () -> Unit,
    onConfirmEnrollment: (code: String, label: String) -> Unit,
    onCancelEnrollment: () -> Unit,
    onUnenroll: (factorUid: String) -> Unit,
) {
    val context = LocalContext.current
    var totpCode by remember(pendingEnrollment) { mutableStateOf("") }
    var factorLabel by remember(pendingEnrollment) { mutableStateOf("App autenticadora") }

    Card(
        colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
        border = BorderStroke(1.dp, if (enrolledFactors.isNotEmpty()) VantsColors.Emerald else VantsColors.SurfaceBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Seguridad 2FA (TOTP)",
                    style = MaterialTheme.typography.titleMedium,
                    color = VantsColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (enrolledFactors.isNotEmpty()) "ACTIVO" else "DESACTIVADO",
                    color = if (enrolledFactors.isNotEmpty()) VantsColors.Emerald else VantsColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = "Solo app autenticadora (Google Authenticator, Authy, 1Password). Sin SMS y compatible 1:1 con la Web.",
                style = MaterialTheme.typography.bodyMedium,
                color = VantsColors.TextSecondary,
            )

            // Factores TOTP inscritos actualmente
            if (enrolledFactors.isNotEmpty()) {
                enrolledFactors.forEach { factor ->
                    Surface(
                        color = Color(0xFF141417),
                        border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(factor.displayName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("TOTP · UID ${factor.uid.take(10)}…", color = VantsColors.TextSecondary, fontSize = 11.sp)
                            }
                            TextButton(
                                onClick = { onUnenroll(factor.uid) },
                                enabled = !isBusy,
                            ) {
                                Text("Quitar", color = VantsColors.CrimsonBright, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (pendingEnrollment == null) {
                Button(
                    onClick = onStartEnrollment,
                    enabled = !isBusy && emailVerified,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Crimson),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (enrolledFactors.isEmpty()) "Activar 2FA (App autenticadora)" else "Agregar otra app autenticadora",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (!emailVerified) {
                    Text(
                        text = "Verifica tu correo primero para poder inscribir un factor 2FA TOTP.",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.Amber,
                    )
                }
            } else {
                HorizontalDivider(color = VantsColors.SurfaceBorder)

                // QR generado 100 % localmente en el dispositivo (cero envío del secreto a APIs externas)
                if (VantsTotpValidator.isSafeLocalOtpAuthUri(pendingEnrollment.otpAuthUri)) {
                    val qrMatrix = remember(pendingEnrollment.otpAuthUri) {
                        LocalQrGenerator.generateMatrix(pendingEnrollment.otpAuthUri, size = 180)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        LocalQrCanvas(matrix = qrMatrix, modifier = Modifier.size(180.dp))
                    }
                }

                Text(
                    text = "Clave secreta Base32 (generada localmente):",
                    style = MaterialTheme.typography.labelMedium,
                    color = VantsColors.TextSecondary,
                )
                Surface(
                    color = Color(0xFF0E0E11),
                    border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = VantsTotpValidator.formatSecretForDisplay(pendingEnrollment.sharedSecretKey),
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("VANTS 2FA Secret", pendingEnrollment.sharedSecretKey))
                            Toast.makeText(context, "Clave Base32 copiada", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Copiar clave", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pendingEnrollment.otpAuthUri))
                                context.startActivity(intent)
                            }.onFailure {
                                Toast.makeText(context, "Instala Google Authenticator o Authy", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Abrir app 2FA", maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = factorLabel,
                    onValueChange = { factorLabel = it.take(40) },
                    label = { Text("Nombre del dispositivo / app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = totpCode,
                    onValueChange = { totpCode = VantsTotpValidator.sanitizeTotpCode(it) },
                    label = { Text("Código de confirmación (6 dígitos)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onCancelEnrollment,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { onConfirmEnrollment(totpCode, factorLabel) },
                        enabled = !isBusy && VantsTotpValidator.isValidTotpCode(totpCode),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Emerald),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = VantsColors.Background, strokeWidth = 2.dp)
                        } else {
                            Text("Confirmar 2FA", color = VantsColors.Background, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalQrCanvas(
    matrix: Array<BooleanArray>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val rows = matrix.size
        if (rows == 0) return@Canvas
        val cols = matrix[0].size
        if (cols == 0) return@Canvas
        val cellW = size.width / cols
        val cellH = size.height / rows
        for (y in 0 until rows) {
            val row = matrix[y]
            for (x in 0 until cols) {
                if (row[x]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(x * cellW, y * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f),
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = VantsColors.TextSecondary,
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            color = VantsColors.TextPrimary,
        )
    }
}
