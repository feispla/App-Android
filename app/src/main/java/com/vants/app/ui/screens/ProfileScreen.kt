package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vants.app.AppCheckBootstrap
import com.vants.app.BuildConfig
import com.vants.app.data.firebase.VantsFirebaseConfig
import com.vants.app.ui.VantsUiState
import com.vants.app.ui.theme.VantsColors

@Composable
fun ProfileScreen(
    state: VantsUiState,
    onOrganizationIdChange: (String) -> Unit,
    onResendVerification: () -> Unit,
    onReloadVerification: () -> Unit,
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
                    text = "Operador Android",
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

        Spacer(modifier = Modifier.height(12.dp))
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
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = VantsColors.TextPrimary,
        )
    }
}
