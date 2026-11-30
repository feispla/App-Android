package com.vants.app

import android.app.Application
import com.google.firebase.FirebaseApp

/**
 * Punto de entrada exclusivo de la app Android nativa de Núcleo VANTS (`com.vants.app`).
 * Inicializa Firebase y protege todas las llamadas a AI Logic y Firestore con App Check
 * (Play Integrity en producción / Debug provider en desarrollo) sin incrustar secretos.
 */
class VantsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        AppCheckBootstrap.install()
    }
}
