# Núcleo VANTS — App Nativa Android (`com.vants.app`)

Aplicación **100 % Android nativa** en **Kotlin + Jetpack Compose + Material 3**, sin código ni dependencias de escritorio/PC.

## Arquitectura y seguridad (Firebase + `firestore.rules`)

- **Proyecto Firebase:** `semiotic-ion-508913-r1` (`app/google-services.json`).
- **Base de datos Firestore nombrada:** `ai-studio-firebaseailogics-1453d4f7-0169-4df0-9180-4064e23d2005` con caché offline persistente de 50 MB.
- **Firebase App Check:** `PlayIntegrityAppCheckProviderFactory` en `release` y `DebugAppCheckProviderFactory` en `debug`. Cero llaves privadas en el APK.
- **Reglas estrictas (`firestore.rules` del proyecto Firebase `semiotic-ion-508913-r1`):**
  - Verificación de correo obligatoria (`isVerifiedUser()`) con recarga y refresco de token JWT desde la app.
  - Perfil `/users/{uid}` con `platform = "android"`.
  - Toda tarea `/ai_tasks/{taskId}` inicia en `pending_approval` (`engineMode = "firebase_ai_logic"`) y usa bloqueo terminal HITL (`approved` / `rejected` modificando únicamente `['status', 'updatedAt']`).
  - Creación atómica por `WriteBatch` de `/ai_tasks/{taskId}` + `/scouting_reports/{reportId}` para cumplir `existsAfter(...)`.

## Plan por Fases (Solo Android)

### Fase 1 — Base Nativa, Auth, Orquestador IA y Cola HITL (Completada)
- Estructura Gradle/Kotlin/Compose Material 3 (tema oscuro esports `#09090B` / `#DC2626`).
- Autenticación con **Google Credential Manager** y correo verificado.
- Orquestador nativo con **Firebase AI Logic** (`GenerativeBackend.googleAI()`) + respaldo determinista offline para los 6 agentes (`ScoutAgent`, `TacticsAgent`, `SponsorAgent`, `CommunityAgent`, `PlatformOpsAgent`, `IntelAgent`).
- 4 pestañas móviles: **Consola**, **Cola HITL**, **Scouting** y **Android**.
- Suite JUnit (`VantsFirestoreValidatorTest`) validando contratos exactos de `firestore.rules`.

### Fase 2 — Operación en Torneos Móviles y Biometría (Completada, salvo FCM)
- **Torneos (`/match_events`)**: pestaña *Torneos*; cada evento se crea junto a una tarea de `IntelAgent` en `pending_approval` mediante un único `WriteBatch` (cumple `existsAfter(...)`) y pasa de `ingested` a `processed` tocando solo `status`/`updatedAt`.
- **Ranking (`/leaderboard`)**: pestaña *Ranking*; publicación opt-in con `visibility = "public"` y consulta `whereEqualTo("visibility", "public")` exigida por las reglas.
- **Biometría (`androidx.biometric`)**: confirmación por huella/rostro o credencial del dispositivo antes de sellar decisiones HITL con `priority >= 4` y reportes de scouting.
- **Pendiente — Notificaciones push (FCM)**: requiere un backend (Cloud Function que escuche `ai_tasks` y envíe el push), por lo que se aborda aparte.

### Fase 3 — Firma de Release, Play Integrity y Distribución Android
- Firma `release` (keystore fuera de Git) y generación de `.apk` / `.aab` optimizado con R8.
- Registro de huellas SHA-256 en Firebase Console y activación de Enforcement de **Play Integrity App Check**.
- Workflow de CI/CD en GitHub Actions para compilar pruebas unitarias y artefactos Android automáticamente.

## Compilación local

```bash
# desde la raíz del repositorio
./gradlew testDebugUnitTest assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.
