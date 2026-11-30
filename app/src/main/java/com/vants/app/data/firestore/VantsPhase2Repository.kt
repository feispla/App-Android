package com.vants.app.data.firestore

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.vants.app.data.ai.VantsAndroidOrchestrator
import com.vants.app.data.firebase.VantsFirebaseConfig
import com.vants.app.domain.AgentDomain
import com.vants.app.domain.LeaderboardEntryRecord
import com.vants.app.domain.MatchEventDraft
import com.vants.app.domain.MatchEventRecord
import com.vants.app.domain.MatchEventStatus
import com.vants.app.domain.MatchProvider
import com.vants.app.domain.VantsFirestoreValidator
import com.vants.app.domain.VantsPhase2Validator
import com.vants.app.domain.VantsUserRole
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Repositorio de Fase 2 (solo Android): eventos de torneo y ranking público opt-in.
 *
 * - `match_events` exige `existsAfter(ai_tasks/{linkedTaskId})`, por eso el evento y su tarea HITL
 *   se escriben en un único `WriteBatch`.
 * - `leaderboard` solo permite `list` si la consulta fija `visibility == "public"`.
 */
class VantsPhase2Repository(
    private val firestore: FirebaseFirestore = VantsFirebaseConfig.firestore,
) {
    fun observeMatchEvents(ownerUid: String): Flow<List<MatchEventRecord>> = callbackFlow {
        val registration = firestore
            .collection(COLLECTION_MATCH_EVENTS)
            .whereEqualTo("ownerUid", ownerUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                trySend(
                    snapshot?.documents
                        ?.mapNotNull { it.toMatchEvent() }
                        ?.sortedByDescending { it.createdAtMillis }
                        .orEmpty()
                )
            }
        awaitClose { registration.remove() }
    }

    fun observePublicLeaderboard(): Flow<List<LeaderboardEntryRecord>> = callbackFlow {
        val registration = firestore
            .collection(COLLECTION_LEADERBOARD)
            .whereEqualTo("visibility", VantsPhase2Validator.LEADERBOARD_VISIBILITY_PUBLIC)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                trySend(
                    snapshot?.documents
                        ?.mapNotNull { it.toLeaderboardEntry() }
                        // Orden en cliente: evita requerir un índice compuesto (visibility + score).
                        ?.sortedByDescending { it.score }
                        ?.take(50)
                        .orEmpty()
                )
            }
        awaitClose { registration.remove() }
    }

    /** Crea el evento (ingested) junto con su tarea HITL de inteligencia competitiva, de forma atómica. */
    suspend fun ingestMatchEvent(
        ownerUid: String,
        organizationId: String,
        role: VantsUserRole,
        draft: MatchEventDraft,
    ): Result<String> {
        return try {
            val taskId = VantsFirestoreValidator.generateSafeDocumentId("task")
            val eventId = VantsFirestoreValidator.generateSafeDocumentId("evt")

            val summary = "Evento ${draft.provider.labelEs}: ${draft.tournament} · ${draft.gameTitle} " +
                "(${draft.region}) marcador ${draft.score}, MVP ${draft.mvpTag}. Analiza impacto competitivo."
            val output = VantsAndroidOrchestrator.buildDeterministicFallback(
                prompt = summary,
                organizationId = organizationId,
                userRole = role,
                domain = AgentDomain.COMPETITIVE_INTEL,
            )

            val batch = firestore.batch()
            batch.set(
                firestore.collection(VantsFirebaseConfig.COLLECTION_AI_TASKS).document(taskId),
                VantsFirestoreValidator.buildAiTaskCreatePayload(
                    ownerUid = ownerUid,
                    output = output,
                    serverTimestampSentinel = FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                firestore.collection(COLLECTION_MATCH_EVENTS).document(eventId),
                VantsPhase2Validator.buildMatchEventCreatePayload(
                    ownerUid = ownerUid,
                    linkedTaskId = taskId,
                    draft = draft,
                    serverTimestampSentinel = FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(eventId)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    suspend fun markEventProcessed(event: MatchEventRecord): Result<Unit> {
        return try {
            val payload = VantsPhase2Validator.buildMatchEventProcessUpdatePayload(
                currentStatus = event.status,
                serverTimestampSentinel = FieldValue.serverTimestamp(),
            )
            firestore.collection(COLLECTION_MATCH_EVENTS).document(event.id).update(payload).await()
            Result.success(Unit)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    /** Publica o actualiza la entrada propia del ranking (`/leaderboard/{uid}`). */
    suspend fun upsertLeaderboardEntry(uid: String, displayName: String, score: Long): Result<Unit> {
        return try {
            val ref = firestore.collection(COLLECTION_LEADERBOARD).document(uid)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    VantsPhase2Validator.buildLeaderboardUpdatePayload(
                        displayName = displayName,
                        score = score,
                        serverTimestampSentinel = FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    VantsPhase2Validator.buildLeaderboardCreatePayload(
                        uid = uid,
                        displayName = displayName,
                        score = score,
                        serverTimestampSentinel = FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    private fun DocumentSnapshot.toMatchEvent(): MatchEventRecord? {
        val ownerUid = getString("ownerUid") ?: return null
        return MatchEventRecord(
            id = id,
            ownerUid = ownerUid,
            provider = MatchProvider.fromWire(getString("provider")),
            gameTitle = getString("gameTitle").orEmpty(),
            tournament = getString("tournament").orEmpty(),
            region = getString("region").orEmpty(),
            mvpTag = getString("mvpTag").orEmpty(),
            score = getString("score").orEmpty(),
            status = MatchEventStatus.fromWire(getString("status")),
            linkedTaskId = getString("linkedTaskId").orEmpty(),
            createdAtMillis = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }

    private fun DocumentSnapshot.toLeaderboardEntry(): LeaderboardEntryRecord? {
        val uid = getString("uid") ?: return null
        return LeaderboardEntryRecord(
            uid = uid,
            displayName = getString("displayName").orEmpty(),
            score = getLong("score") ?: 0L,
        )
    }

    companion object {
        const val COLLECTION_MATCH_EVENTS = "match_events"
        const val COLLECTION_LEADERBOARD = "leaderboard"
    }
}
