package com.vants.app.data.firebase

import com.google.firebase.Firebase
import com.google.firebase.app
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

/**
 * Configuración oficial de Firebase para Núcleo VANTS Android (`semiotic-ion-508913-r1`).
 * No contiene secretos de servidor; el Web Client ID es el identificador OAuth público
 * declarado en `app/google-services.json` (`client_type: 3`).
 */
object VantsFirebaseConfig {
    const val PROJECT_ID: String = "semiotic-ion-508913-r1"
    const val FIRESTORE_DATABASE_ID: String =
        "ai-studio-firebaseailogics-1453d4f7-0169-4df0-9180-4064e23d2005"
    const val GOOGLE_WEB_CLIENT_ID: String =
        "238603325169-gsr0mvn1pqqa90bpdobaomqccva8ehb6.apps.googleusercontent.com"
    const val DEFAULT_ORGANIZATION_ID: String = "vants_mobile_latam"

    const val COLLECTION_USERS: String = "users"
    const val COLLECTION_AI_TASKS: String = "ai_tasks"
    const val COLLECTION_SCOUTING_REPORTS: String = "scouting_reports"

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(Firebase.app, FIRESTORE_DATABASE_ID).apply {
            firestoreSettings = firestoreSettings {
                setLocalCacheSettings(
                    persistentCacheSettings {
                        // Caché offline persistente (50 MB) para operar en torneos móviles sin señal estable.
                        setSizeBytes(50L * 1024L * 1024L)
                    }
                )
            }
        }
    }
}
