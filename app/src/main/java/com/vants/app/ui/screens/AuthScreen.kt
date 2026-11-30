package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.vants.app.ui.theme.VantsColors

@Composable
fun AuthScreen(
    isBusy: Boolean,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (email: String, password: String) -> Unit,
    onEmailRegister: (displayName: String, email: String, password: String) -> Unit,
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
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(VantsColors.Crimson, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Android,
                    contentDescription = "Núcleo VANTS Android",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column {
                Text(
                    text = "NÚCLEO VANTS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = VantsColors.TextPrimary,
                )
                Text(
                    text = "Aplicación Nativa Android · Fase 1",
                    style = MaterialTheme.typography.labelMedium,
                    color = VantsColors.CrimsonBright,
                )
            }
        }

        Text(
            text = "Orquestador multi-agente para esports móviles con aprobación humana obligatoria (HITL) y reglas estrictas en Firestore.",
            style = MaterialTheme.typography.bodyMedium,
            color = VantsColors.TextSecondary,
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
            border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Acceso seguro Android",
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
                            text = "Continuar con Google (Credential Manager)",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = VantsColors.SurfaceBorder)
                    Text(
                        text = "o correo verificado",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = VantsColors.SurfaceBorder)
                }

                if (isRegisterMode) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(48) },
                        label = { Text("Nombre de operador (Coach / Director)") },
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
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                ) {
                    Text(
                        text = if (isRegisterMode) "Crear cuenta Android" else "Iniciar sesión con correo",
                        color = VantsColors.TextPrimary,
                    )
                }

                TextButton(
                    onClick = { isRegisterMode = !isRegisterMode },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = if (isRegisterMode) {
                            "¿Ya tienes cuenta? Inicia sesión"
                        } else {
                            "¿Nuevo operador? Registra tu cuenta"
                        },
                        color = VantsColors.TextSecondary,
                    )
                }
            }
        }

        Surface(
            color = VantsColors.SurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SecurityRow(
                    icon = Icons.Default.VerifiedUser,
                    text = "Firebase App Check (Play Integrity) y cero llaves privadas dentro del APK.",
                )
                SecurityRow(
                    icon = Icons.Default.Lock,
                    text = "Toda orden IA nace en pending_approval y requiere decisión humana terminal (HITL).",
                )
            }
        }
    }
}

@Composable
private fun SecurityRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = VantsColors.Emerald,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = VantsColors.TextSecondary,
        )
    }
}
