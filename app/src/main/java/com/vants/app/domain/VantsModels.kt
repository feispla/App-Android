package com.vants.app.domain

/**
 * Dominios oficiales de los 6 agentes de Núcleo VANTS sincronizados 1:1 con `firestore.rules`.
 */
enum class AgentDomain(
    val wireValue: String,
    val agentName: String,
    val labelEs: String,
    val defaultToolName: String,
) {
    SCOUTING("scouting", "ScoutAgent", "Scouting", "fetchPlayerTelemetry"),
    TACTICS("tactics", "TacticsAgent", "Táctica y Draft", "simulateMatchupPlan"),
    SPONSORSHIP("sponsorship", "SponsorAgent", "Patrocinios EMV", "calculateSponsorRoi"),
    COMMUNITY("community", "CommunityAgent", "Comunidad", "publishDiscordAlert"),
    PLATFORM_OPS("platform_ops", "PlatformOpsAgent", "Ops Android", "inspectPlatformBlueprint"),
    COMPETITIVE_INTEL("competitive_intel", "IntelAgent", "Inteligencia", "benchmarkCompetitors");

    companion object {
        fun fromWire(raw: String?): AgentDomain =
            entries.firstOrNull { it.wireValue == raw?.trim()?.lowercase() } ?: SCOUTING
    }
}

/**
 * Roles operativos permitidos por `firestore.rules` y `firebase-blueprint.json`.
 */
enum class VantsUserRole(val wireValue: String, val labelEs: String) {
    HEAD_COACH("head_coach", "Head Coach"),
    ESPORTS_DIRECTOR("esports_director", "Director Esports"),
    CMO("cmo", "CMO / Patrocinios"),
    COMMUNITY_MANAGER("community_manager", "Community Manager"),
    PLATFORM_ARCHITECT("platform_architect", "Arquitecto Android"),
    AUTOMATED_TOURNAMENT_SYSTEM("automated_tournament_system", "Sistema de Torneos");

    companion object {
        fun fromWire(raw: String?): VantsUserRole =
            entries.firstOrNull { it.wireValue == raw?.trim()?.lowercase() } ?: HEAD_COACH
    }
}

/**
 * Estados del ciclo Human-in-the-Loop (HITL).
 * Toda creación inicia obligatoriamente en PENDING_APPROVAL y al pasar a APPROVED o REJECTED
 * queda bloqueada de forma terminal según `firestore.rules`.
 */
enum class ApprovalStatus(val wireValue: String, val labelEs: String) {
    PENDING_APPROVAL("pending_approval", "Pendiente"),
    APPROVED("approved", "Aprobada"),
    REJECTED("rejected", "Rechazada");

    val isTerminal: Boolean get() = this != PENDING_APPROVAL

    companion object {
        fun fromWire(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.wireValue == raw?.trim()?.lowercase() } ?: PENDING_APPROVAL
    }
}

data class ScoutingDraft(
    val playerTag: String,
    val gameTitle: String,
    val region: String,
    val performanceScore: Double,
    val strengths: List<String>,
    val riskFactors: List<String>,
    val recommendation: String,
)

data class OrchestratorOutput(
    val organizationId: String,
    val userRole: VantsUserRole,
    val prompt: String,
    val targetAgent: AgentDomain,
    val priority: Int,
    val reasoning: String,
    val toolName: String,
    val toolSummary: String,
    val responseText: String,
    val modelUsed: String,
    val scoutingDraft: ScoutingDraft? = null,
)

data class AiTaskRecord(
    val id: String,
    val ownerUid: String,
    val organizationId: String,
    val userRole: VantsUserRole,
    val prompt: String,
    val targetAgent: AgentDomain,
    val priority: Int,
    val reasoning: String,
    val status: ApprovalStatus,
    val toolName: String,
    val toolSummary: String,
    val responseText: String,
    val engineMode: String,
    val createdAtMillis: Long,
)

data class ScoutingReportRecord(
    val id: String,
    val ownerUid: String,
    val taskId: String,
    val playerTag: String,
    val gameTitle: String,
    val region: String,
    val performanceScore: Double,
    val strengths: List<String>,
    val riskFactors: List<String>,
    val recommendation: String,
    val status: ApprovalStatus,
    val createdAtMillis: Long,
)
