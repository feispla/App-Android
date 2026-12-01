package com.vants.app.domain

/** Proveedores permitidos por `isValidMatchEvent` en firestore.rules. */
enum class MatchProvider(val wireValue: String, val labelEs: String) {
    RIOT("riot", "Riot"),
    STEAM("steam", "Steam"),
    FACEIT("faceit", "FACEIT"),
    TWITCH("twitch", "Twitch"),
    YOUTUBE("youtube", "YouTube"),
    DISCORD("discord", "Discord");

    companion object {
        fun fromWire(raw: String?): MatchProvider =
            entries.firstOrNull { it.wireValue == raw?.trim()?.lowercase() } ?: DISCORD

        /**
         * Proveedores que se ofrecen en la app: solo esports móviles (Riot = Wild Rift,
         * Discord, Twitch y YouTube). STEAM y FACEIT son plataformas de PC: se conservan
         * en el enum únicamente para leer eventos antiguos de Firestore.
         */
        val MOVIL: List<MatchProvider> = listOf(RIOT, DISCORD, TWITCH, YOUTUBE)
    }
}

/** Plataformas de IGDB que cuentan como juego móvil en VANTS Android. */
object PlataformasMovil {
    private val MOVIL = setOf("android", "ios", "ipad", "iphone")

    fun esMovil(plataformas: List<String>): Boolean =
        plataformas.any { p -> p.trim().lowercase() in MOVIL }
}

enum class MatchEventStatus(val wireValue: String, val labelEs: String) {
    INGESTED("ingested", "Ingerido"),
    PROCESSED("processed", "Procesado");

    companion object {
        fun fromWire(raw: String?): MatchEventStatus =
            entries.firstOrNull { it.wireValue == raw?.trim()?.lowercase() } ?: INGESTED
    }
}

data class MatchEventDraft(
    val provider: MatchProvider,
    val gameTitle: String,
    val tournament: String,
    val region: String,
    val mvpTag: String,
    val score: String,
)

data class MatchEventRecord(
    val id: String,
    val ownerUid: String,
    val provider: MatchProvider,
    val gameTitle: String,
    val tournament: String,
    val region: String,
    val mvpTag: String,
    val score: String,
    val status: MatchEventStatus,
    val linkedTaskId: String,
    val createdAtMillis: Long,
)

data class LeaderboardEntryRecord(
    val uid: String,
    val displayName: String,
    val score: Long,
)

/**
 * Payloads de Fase 2 alineados verbatim con `firestore.rules`
 * (`/match_events`, `/leaderboard`). Puro JVM para poder probarse con JUnit.
 */
object VantsPhase2Validator {
    val MATCH_EVENT_KEYS: Set<String> = setOf(
        "ownerUid", "provider", "gameTitle", "tournament", "region", "mvpTag",
        "score", "status", "linkedTaskId", "createdAt", "updatedAt",
    )

    val LEADERBOARD_KEYS: Set<String> = setOf(
        "uid", "displayName", "score", "visibility", "createdAt", "updatedAt",
    )

    const val LEADERBOARD_VISIBILITY_PUBLIC: String = "public"
    const val MAX_LEADERBOARD_SCORE: Long = 1_000_000L

    /** Las decisiones HITL con prioridad >= 4 exigen confirmación biométrica (si el equipo la soporta). */
    const val BIOMETRIC_PRIORITY_THRESHOLD: Int = 4

    fun requiresBiometric(priority: Int): Boolean = priority >= BIOMETRIC_PRIORITY_THRESHOLD

    fun buildMatchEventCreatePayload(
        ownerUid: String,
        linkedTaskId: String,
        draft: MatchEventDraft,
        serverTimestampSentinel: Any,
    ): Map<String, Any> {
        require(VantsFirestoreValidator.isValidId(ownerUid)) { "ownerUid inválido según firestore.rules" }
        require(VantsFirestoreValidator.isValidId(linkedTaskId)) { "linkedTaskId inválido según firestore.rules" }
        return linkedMapOf(
            "ownerUid" to ownerUid,
            "provider" to draft.provider.wireValue,
            "gameTitle" to VantsFirestoreValidator.sanitizeString(draft.gameTitle, 64, "Mobile Legends"),
            "tournament" to VantsFirestoreValidator.sanitizeString(draft.tournament, 100, "Torneo VANTS"),
            "region" to VantsFirestoreValidator.sanitizeString(draft.region, 32, "LATAM"),
            "mvpTag" to VantsFirestoreValidator.sanitizeString(draft.mvpTag, 64, "MVP#LATAM"),
            "score" to VantsFirestoreValidator.sanitizeString(draft.score, 32, "0-0"),
            "status" to MatchEventStatus.INGESTED.wireValue,
            "linkedTaskId" to linkedTaskId,
            "createdAt" to serverTimestampSentinel,
            "updatedAt" to serverTimestampSentinel,
        )
    }

    /** Transición permitida: `ingested` -> `processed` tocando solo `status` y `updatedAt`. */
    fun buildMatchEventProcessUpdatePayload(
        currentStatus: MatchEventStatus,
        serverTimestampSentinel: Any,
    ): Map<String, Any> {
        require(currentStatus == MatchEventStatus.INGESTED) {
            "Un evento ya procesado no puede volver a modificarse."
        }
        return linkedMapOf(
            "status" to MatchEventStatus.PROCESSED.wireValue,
            "updatedAt" to serverTimestampSentinel,
        )
    }

    fun clampScore(raw: Long): Long = raw.coerceIn(0L, MAX_LEADERBOARD_SCORE)

    fun buildLeaderboardCreatePayload(
        uid: String,
        displayName: String,
        score: Long,
        serverTimestampSentinel: Any,
    ): Map<String, Any> {
        require(VantsFirestoreValidator.isValidId(uid)) { "uid inválido según firestore.rules" }
        return linkedMapOf(
            "uid" to uid,
            "displayName" to VantsFirestoreValidator.sanitizeString(displayName, 48, "Operador VANTS"),
            "score" to clampScore(score),
            "visibility" to LEADERBOARD_VISIBILITY_PUBLIC,
            "createdAt" to serverTimestampSentinel,
            "updatedAt" to serverTimestampSentinel,
        )
    }

    /** Update permitido: solo `displayName`/`score` + `updatedAt` (visibility y createdAt inmutables). */
    fun buildLeaderboardUpdatePayload(
        displayName: String,
        score: Long,
        serverTimestampSentinel: Any,
    ): Map<String, Any> = linkedMapOf(
        "displayName" to VantsFirestoreValidator.sanitizeString(displayName, 48, "Operador VANTS"),
        "score" to clampScore(score),
        "updatedAt" to serverTimestampSentinel,
    )

    /** Puntaje de operador: 100 por tarea aprobada, 50 por scouting aprobado y 25 por evento procesado. */
    fun computeOperatorScore(approvedTasks: Int, approvedScouting: Int, processedEvents: Int): Long =
        clampScore(approvedTasks * 100L + approvedScouting * 50L + processedEvents * 25L)
}
