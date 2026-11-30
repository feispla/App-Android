package com.vants.app

import com.vants.app.data.ai.VantsAndroidOrchestrator
import com.vants.app.domain.AgentDomain
import com.vants.app.domain.ApprovalStatus
import com.vants.app.domain.OrchestratorOutput
import com.vants.app.domain.ScoutingDraft
import com.vants.app.domain.VantsFirestoreValidator
import com.vants.app.domain.VantsUserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VantsFirestoreValidatorTest {

    private val timestampSentinel = "SERVER_TIMESTAMP"

    @Test
    fun `isValidId enforces firestore rules regex and max length`() {
        assertTrue(VantsFirestoreValidator.isValidId("uid_123-ABC"))
        assertFalse(VantsFirestoreValidator.isValidId(""))
        assertFalse(VantsFirestoreValidator.isValidId("../escape"))
        assertFalse(VantsFirestoreValidator.isValidId("user with spaces"))
        assertFalse(VantsFirestoreValidator.isValidId("a".repeat(129)))
    }

    @Test
    fun `buildAiTaskCreatePayload matches exact 14 keys and pending_approval rule`() {
        val output = OrchestratorOutput(
            organizationId = "vants_mobile_latam",
            userRole = VantsUserRole.HEAD_COACH,
            prompt = "Evalúa draft para torneo móvil",
            targetAgent = AgentDomain.TACTICS,
            priority = 99,
            reasoning = "Alta prioridad competitiva",
            toolName = "simulateMatchupPlan",
            toolSummary = "Simulación lista",
            responseText = "Plan de rotaciones para aprobación HITL",
            modelUsed = "gemini-2.5-flash",
        )

        val payload = VantsFirestoreValidator.buildAiTaskCreatePayload(
            ownerUid = "androidUser_01",
            output = output,
            serverTimestampSentinel = timestampSentinel,
        )

        assertEquals(VantsFirestoreValidator.AI_TASK_KEYS, payload.keys)
        assertEquals(14, payload.size)
        assertEquals("pending_approval", payload["status"])
        assertEquals("firebase_ai_logic", payload["engineMode"])
        assertEquals(5, payload["priority"])
        assertEquals(timestampSentinel, payload["createdAt"])
        assertEquals(timestampSentinel, payload["updatedAt"])
    }

    @Test
    fun `buildScoutingReportCreatePayload matches exact 12 keys and bounds`() {
        val draft = ScoutingDraft(
            playerTag = "Kairox#LATAM",
            gameTitle = "Mobile Legends",
            region = "LATAM",
            performanceScore = 142.0,
            strengths = (1..15).map { "Fortaleza $it " + "x".repeat(250) },
            riskFactors = listOf("  ", "Riesgo de sobreextensión"),
            recommendation = "Agendar tryout supervisado.",
        )

        val payload = VantsFirestoreValidator.buildScoutingReportCreatePayload(
            ownerUid = "androidUser_01",
            taskId = "task_abc123",
            draft = draft,
            serverTimestampSentinel = timestampSentinel,
        )

        assertEquals(VantsFirestoreValidator.SCOUTING_REPORT_KEYS, payload.keys)
        assertEquals(12, payload.size)
        assertEquals("pending_approval", payload["status"])
        assertEquals(100.0, payload["performanceScore"])

        @Suppress("UNCHECKED_CAST")
        val strengths = payload["strengths"] as List<String>
        assertEquals(10, strengths.size)
        assertTrue(strengths.all { it.length <= 200 })

        @Suppress("UNCHECKED_CAST")
        val risks = payload["riskFactors"] as List<String>
        assertEquals(1, risks.size)
        assertEquals("Riesgo de sobreextensión", risks.first())
    }

    @Test
    fun `buildAndroidUserProfileCreatePayload forces platform android and 7 exact keys`() {
        val payload = VantsFirestoreValidator.buildAndroidUserProfileCreatePayload(
            uid = "uid_android_99",
            displayName = "Coach Android " + "Z".repeat(80),
            serverTimestampSentinel = timestampSentinel,
        )

        assertEquals(VantsFirestoreValidator.USER_PROFILE_KEYS, payload.keys)
        assertEquals("android", payload["platform"])
        assertTrue((payload["displayName"] as String).length <= 48)
    }

    @Test
    fun `buildHitlDecisionUpdatePayload only modifies status and updatedAt`() {
        val approved = VantsFirestoreValidator.buildHitlDecisionUpdatePayload(
            currentStatus = ApprovalStatus.PENDING_APPROVAL,
            decision = ApprovalStatus.APPROVED,
            serverTimestampSentinel = timestampSentinel,
        )
        assertEquals(setOf("status", "updatedAt"), approved.keys)
        assertEquals("approved", approved["status"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun `terminal HITL status cannot transition again`() {
        VantsFirestoreValidator.buildHitlDecisionUpdatePayload(
            currentStatus = ApprovalStatus.APPROVED,
            decision = ApprovalStatus.REJECTED,
            serverTimestampSentinel = timestampSentinel,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `HITL decision cannot remain pending_approval`() {
        VantsFirestoreValidator.buildHitlDecisionUpdatePayload(
            currentStatus = ApprovalStatus.PENDING_APPROVAL,
            decision = ApprovalStatus.PENDING_APPROVAL,
            serverTimestampSentinel = timestampSentinel,
        )
    }

    @Test
    fun `android orchestrator routes mobile esports prompts accurately`() {
        assertEquals(
            AgentDomain.SCOUTING,
            VantsAndroidOrchestrator.classifyDomainLocally(
                "Evalúa al jugador Nova#LATAM en Mobile Legends",
                VantsUserRole.HEAD_COACH,
            ),
        )
        assertEquals(
            AgentDomain.TACTICS,
            VantsAndroidOrchestrator.classifyDomainLocally(
                "Plan de draft y rotaciones en Free Fire",
                VantsUserRole.ESPORTS_DIRECTOR,
            ),
        )
        assertEquals(
            AgentDomain.SPONSORSHIP,
            VantsAndroidOrchestrator.classifyDomainLocally(
                "Calcula el ROI y EMV de patrocinio móvil",
                VantsUserRole.HEAD_COACH,
            ),
        )
        assertEquals(
            AgentDomain.PLATFORM_OPS,
            VantsAndroidOrchestrator.classifyDomainLocally(
                "Revisa Play Integrity y reglas Firestore del APK Android",
                VantsUserRole.HEAD_COACH,
            ),
        )
    }

    @Test
    fun `deterministic fallback creates scoutingDraft only for scouting domain`() {
        val scoutingResult = VantsAndroidOrchestrator.buildDeterministicFallback(
            prompt = "Scouting de Kairox#LATAM en Mobile Legends región LATAM",
            organizationId = "vants_mobile_latam",
            userRole = VantsUserRole.ESPORTS_DIRECTOR,
            domain = AgentDomain.SCOUTING,
        )
        assertNotNull(scoutingResult.scoutingDraft)
        assertEquals("Kairox#LATAM", scoutingResult.scoutingDraft?.playerTag)
        assertEquals("Mobile Legends", scoutingResult.scoutingDraft?.gameTitle)

        val tacticsResult = VantsAndroidOrchestrator.buildDeterministicFallback(
            prompt = "Plan de rotaciones para torneo Free Fire",
            organizationId = "vants_mobile_latam",
            userRole = VantsUserRole.HEAD_COACH,
            domain = AgentDomain.TACTICS,
        )
        assertNull(tacticsResult.scoutingDraft)
    }

    @Test
    fun `stripMarkdownCodeFences removes json wrappers`() {
        val raw = "```json\n{\"targetAgent\":\"scouting\"}\n```"
        assertEquals("{\"targetAgent\":\"scouting\"}", VantsAndroidOrchestrator.stripMarkdownCodeFences(raw))
    }
}
