package com.vants.app.domain

import java.util.UUID

/**
 * Validador y constructor de payloads estrictamente alineado con `firestore.rules`
 * y `firebase-blueprint.json` (solo cliente Android: `platform = "android"`,
 * `engineMode = "firebase_ai_logic"`, bloqueo terminal HITL y listas acotadas).
 *
 * No depende de APIs de Android/UI para poder validarse al 100 % con JUnit en JVM.
 */
object VantsFirestoreValidator {
    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

    const val ENGINE_MODE_ANDROID: String = "firebase_ai_logic"
    const val PLATFORM_ANDROID: String = "android"

    val AI_TASK_KEYS: Set<String> = setOf(
        "ownerUid",
        "organizationId",
        "userRole",
        "prompt",
        "targetAgent",
        "priority",
        "reasoning",
        "status",
        "toolName",
        "toolSummary",
        "responseText",
        "engineMode",
        "createdAt",
        "updatedAt",
    )

    val SCOUTING_REPORT_KEYS: Set<String> = setOf(
        "ownerUid",
        "taskId",
        "playerTag",
        "gameTitle",
        "region",
        "performanceScore",
        "strengths",
        "riskFactors",
        "recommendation",
        "status",
        "createdAt",
        "updatedAt",
    )

    val USER_PROFILE_KEYS: Set<String> = setOf(
        "uid",
        "displayName",
        "platform",
        "checkedItems",
        "completedSteps",
        "createdAt",
        "updatedAt",
    )

    fun isValidId(id: String?): Boolean {
        if (id.isNullOrEmpty() || id.length > 128) return false
        return VALID_ID_REGEX.matches(id)
    }

    fun generateSafeDocumentId(prefix: String): String {
        val cleanPrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "").take(24).ifEmpty { "doc" }
        val suffix = UUID.randomUUID().toString().replace("-", "").take(16)
        return "${cleanPrefix}_$suffix"
    }

    fun sanitizeString(raw: String?, maxLen: Int, fallback: String): String {
        val cleaned = raw.orEmpty().trim()
        val chosen = if (cleaned.isEmpty()) fallback else cleaned
        return chosen.take(maxLen)
    }

    fun sanitizeStringList(items: List<String>, maxItems: Int, maxItemLen: Int): List<String> =
        items.asSequence()
            .map { it.trim().take(maxItemLen) }
            .filter { it.isNotEmpty() }
            .take(maxItems)
            .toList()

    /**
     * Construye el mapa exacto de creación para `/ai_tasks/{taskId}`.
     * Garantiza `status = "pending_approval"` y exactamente las 14 claves permitidas por `hasOnly`.
     */
    fun buildAiTaskCreatePayload(
        ownerUid: String,
        output: OrchestratorOutput,
        serverTimestampSentinel: Any,
    ): Map<String, Any> {
        require(isValidId(ownerUid)) { "ownerUid inválido según firestore.rules" }
        val priority = output.priority.coerceIn(1, 5)
        return linkedMapOf(
            "ownerUid" to ownerUid,
            "organizationId" to sanitizeString(output.organizationId, 80, "vants_mobile_latam"),
            "userRole" to output.userRole.wireValue,
            "prompt" to sanitizeString(output.prompt, 2000, "Orden operativa móvil VANTS"),
            "targetAgent" to output.targetAgent.wireValue,
            "priority" to priority,
            "reasoning" to sanitizeString(output.reasoning, 600, "Clasificación automática Android VANTS."),
            "status" to ApprovalStatus.PENDING_APPROVAL.wireValue,
            "toolName" to sanitizeString(output.toolName, 64, output.targetAgent.defaultToolName),
            "toolSummary" to sanitizeString(output.toolSummary, 1500, "Ejecución completada en Android."),
            "responseText" to sanitizeString(output.responseText, 6000, "Sin contenido generado."),
            "engineMode" to ENGINE_MODE_ANDROID,
            "createdAt" to serverTimestampSentinel,
            "updatedAt" to serverTimestampSentinel,
        )
    }

    /**
     * Construye el mapa exacto de creación para `/scouting_reports/{reportId}` vinculado a `taskId`.
     */
    fun buildScoutingReportCreatePayload(
        ownerUid: String,
        taskId: String,
        draft: ScoutingDraft,
        serverTimestampSentinel: Any,
    ): Map<String, Any> {
        require(isValidId(ownerUid)) { "ownerUid inválido según firestore.rules" }
        require(isValidId(taskId)) { "taskId inválido según firestore.rules" }
        val score = draft.performanceScore.coerceIn(0.0, 100.0)
        return linkedMapOf(
            "ownerUid" to ownerUid,
            "taskId" to taskId,
            "playerTag" to sanitizeString(draft.playerTag, 64, "Jugador#LATAM"),
            "gameTitle" to sanitizeString(draft.gameTitle, 64, "Mobile Legends"),
            "region" to sanitizeString(draft.region, 32, "LATAM"),
            "performanceScore" to score,
            "strengths" to sanitizeStringList(draft.strengths, maxItems = 10, maxItemLen = 200),
            "riskFactors" to sanitizeStringList(draft.riskFactors, maxItems = 10, maxItemLen = 200),
            "recommendation" to sanitizeString(draft.recommendation, 200, "Mantener en seguimiento competitivo."),
            "status" to ApprovalStatus.PENDING_APPROVAL.wireValue,
            "createdAt" to serverTimestampSentinel,
            "updatedAt" to serverTimestampSentinel,
        )
    }

    /**
     * Construye el mapa exacto de creación de perfil `/users/{uid}` para cliente Android.
     */
    fun buildAndroidUserProfileCreatePayload(
        uid: String,
        displayName: String,
        serverTimestampSentinel: Any,
    ): Map<String, Any> {
        require(isValidId(uid)) { "uid inválido según firestore.rules" }
        return linkedMapOf(
            "uid" to uid,
            "displayName" to sanitizeString(displayName, 48, "Operador VANTS"),
            "platform" to PLATFORM_ANDROID,
            "checkedItems" to emptyList<String>(),
            "completedSteps" to emptyList<String>(),
            "createdAt" to serverTimestampSentinel,
            "updatedAt" to serverTimestampSentinel,
        )
    }

    /**
     * Genera la transición HITL terminal permitida por `firestore.rules`:
     * `existing().status == 'pending_approval'` -> `incoming().status in ['approved', 'rejected']`
     * modificando ÚNICAMENTE `['status', 'updatedAt']`.
     */
    fun buildHitlDecisionUpdatePayload(
        currentStatus: ApprovalStatus,
        decision: ApprovalStatus,
        serverTimestampSentinel: Any,
    ): Map<String, Any> {
        require(currentStatus == ApprovalStatus.PENDING_APPROVAL) {
            "Bloqueo terminal HITL: una tarea en estado ${currentStatus.wireValue} no puede volver a modificarse."
        }
        require(decision == ApprovalStatus.APPROVED || decision == ApprovalStatus.REJECTED) {
            "La decisión HITL solo puede ser approved o rejected."
        }
        return linkedMapOf(
            "status" to decision.wireValue,
            "updatedAt" to serverTimestampSentinel,
        )
    }
}
