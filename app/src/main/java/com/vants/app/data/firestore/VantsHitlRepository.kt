package com.vants.app.data.firestore

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.vants.app.data.auth.VantsAuthUser
import com.vants.app.data.firebase.VantsFirebaseConfig
import com.vants.app.domain.AgentDomain
import com.vants.app.domain.AiTaskRecord
import com.vants.app.domain.ApprovalStatus
import com.vants.app.domain.OrchestratorOutput
import com.vants.app.domain.ScoutingReportRecord
import com.vants.app.domain.VantsFirestoreValidator
import com.vants.app.domain.VantsUserRole
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class CreatedTaskBundle(
    val taskId: String,
    val scoutingReportId: String?,
)

/**
 * Repositorio Firestore en tiempo real para la app Android de Núcleo VANTS.
 *
 * Garantías frente a `firestore.rules`:
 * - Consultas `list` siempre filtradas por `whereEqualTo("ownerUid", uid)`.
 * - Creación atómica con `WriteBatch` para `ai_tasks` + `scouting_reports`
 *   (satisface `existsAfter(/databases/$(database)/documents/ai_tasks/$(incoming().taskId))`).
 * - Actualizaciones HITL terminales que solo modifican `['status', 'updatedAt']`.
 * - Perfil `/users/{uid}` siempre marcado con `platform = "android"`.
 */
class VantsHitlRepository(
    private val firestore: FirebaseFirestore = VantsFirebaseConfig.firestore,
) {
    suspend fun ensureAndroidUserProfile(user: VantsAuthUser): Result<Unit> {
        if (!user.emailVerified) {
            return Result.success(Unit)
        }
        return try {
            val docRef = firestore
                .collection(VantsFirebaseConfig.COLLECTION_USERS)
                .document(user.uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = VantsFirestoreValidator.buildAndroidUserProfileCreatePayload(
                    uid = user.uid,
                    displayName = user.displayName,
                    serverTimestampSentinel = FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    fun observeAiTasks(ownerUid: String): Flow<List<AiTaskRecord>> = callbackFlow {
        val registration = firestore
            .collection(VantsFirebaseConfig.COLLECTION_AI_TASKS)
            .whereEqualTo("ownerUid", ownerUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val records = snapshot?.documents
                    ?.mapNotNull { it.toAiTaskRecord() }
                    ?.sortedByDescending { it.createdAtMillis }
                    .orEmpty()
                trySend(records)
            }
        awaitClose { registration.remove() }
    }

    fun observeScoutingReports(ownerUid: String): Flow<List<ScoutingReportRecord>> = callbackFlow {
        val registration = firestore
            .collection(VantsFirebaseConfig.COLLECTION_SCOUTING_REPORTS)
            .whereEqualTo("ownerUid", ownerUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val records = snapshot?.documents
                    ?.mapNotNull { it.toScoutingReportRecord() }
                    ?.sortedByDescending { it.createdAtMillis }
                    .orEmpty()
                trySend(records)
            }
        awaitClose { registration.remove() }
    }

    suspend fun createTaskAndOptionalScouting(
        ownerUid: String,
        output: OrchestratorOutput,
    ): Result<CreatedTaskBundle> {
        return try {
            val taskId = VantsFirestoreValidator.generateSafeDocumentId("task")
            val taskRef = firestore
                .collection(VantsFirebaseConfig.COLLECTION_AI_TASKS)
                .document(taskId)

            val taskPayload = VantsFirestoreValidator.buildAiTaskCreatePayload(
                ownerUid = ownerUid,
                output = output,
                serverTimestampSentinel = FieldValue.serverTimestamp(),
            )

            val batch = firestore.batch()
            batch.set(taskRef, taskPayload)

            var reportId: String? = null
            val draft = output.scoutingDraft
            if (draft != null) {
                val createdReportId = VantsFirestoreValidator.generateSafeDocumentId("scout")
                val reportRef = firestore
                    .collection(VantsFirebaseConfig.COLLECTION_SCOUTING_REPORTS)
                    .document(createdReportId)
                val reportPayload = VantsFirestoreValidator.buildScoutingReportCreatePayload(
                    ownerUid = ownerUid,
                    taskId = taskId,
                    draft = draft,
                    serverTimestampSentinel = FieldValue.serverTimestamp(),
                )
                batch.set(reportRef, reportPayload)
                reportId = createdReportId
            }

            batch.commit().await()
            Result.success(CreatedTaskBundle(taskId = taskId, scoutingReportId = reportId))
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    suspend fun decideTask(
        task: AiTaskRecord,
        decision: ApprovalStatus,
    ): Result<Unit> {
        return try {
            val payload = VantsFirestoreValidator.buildHitlDecisionUpdatePayload(
                currentStatus = task.status,
                decision = decision,
                serverTimestampSentinel = FieldValue.serverTimestamp(),
            )
            firestore
                .collection(VantsFirebaseConfig.COLLECTION_AI_TASKS)
                .document(task.id)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    suspend fun decideScoutingReport(
        report: ScoutingReportRecord,
        decision: ApprovalStatus,
    ): Result<Unit> {
        return try {
            val payload = VantsFirestoreValidator.buildHitlDecisionUpdatePayload(
                currentStatus = report.status,
                decision = decision,
                serverTimestampSentinel = FieldValue.serverTimestamp(),
            )
            firestore
                .collection(VantsFirebaseConfig.COLLECTION_SCOUTING_REPORTS)
                .document(report.id)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    private fun DocumentSnapshot.toAiTaskRecord(): AiTaskRecord? {
        val ownerUid = getString("ownerUid") ?: return null
        return AiTaskRecord(
            id = id,
            ownerUid = ownerUid,
            organizationId = getString("organizationId").orEmpty(),
            userRole = VantsUserRole.fromWire(getString("userRole")),
            prompt = getString("prompt").orEmpty(),
            targetAgent = AgentDomain.fromWire(getString("targetAgent")),
            priority = (getLong("priority") ?: 3L).toInt().coerceIn(1, 5),
            reasoning = getString("reasoning").orEmpty(),
            status = ApprovalStatus.fromWire(getString("status")),
            toolName = getString("toolName").orEmpty(),
            toolSummary = getString("toolSummary").orEmpty(),
            responseText = getString("responseText").orEmpty(),
            engineMode = getString("engineMode").orEmpty(),
            createdAtMillis = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toScoutingReportRecord(): ScoutingReportRecord? {
        val ownerUid = getString("ownerUid") ?: return null
        val strengthsRaw = (get("strengths") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val risksRaw = (get("riskFactors") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val score = getDouble("performanceScore") ?: (getLong("performanceScore")?.toDouble() ?: 0.0)
        return ScoutingReportRecord(
            id = id,
            ownerUid = ownerUid,
            taskId = getString("taskId").orEmpty(),
            playerTag = getString("playerTag").orEmpty(),
            gameTitle = getString("gameTitle").orEmpty(),
            region = getString("region").orEmpty(),
            performanceScore = score.coerceIn(0.0, 100.0),
            strengths = strengthsRaw,
            riskFactors = risksRaw,
            recommendation = getString("recommendation").orEmpty(),
            status = ApprovalStatus.fromWire(getString("status")),
            createdAtMillis = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }
}
