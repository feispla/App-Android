package com.vants.app

import com.vants.app.domain.MatchEventDraft
import com.vants.app.domain.MatchEventStatus
import com.vants.app.domain.MatchProvider
import com.vants.app.domain.VantsPhase2Validator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VantsPhase2ValidatorTest {
    private val ts = "SERVER_TIMESTAMP"

    private val draft = MatchEventDraft(
        provider = MatchProvider.RIOT,
        gameTitle = "Wild Rift",
        tournament = "Copa VANTS " + "x".repeat(200),
        region = "LATAM",
        mvpTag = "Kairox#LATAM",
        score = "13-9",
    )

    @Test
    fun `match event payload has exact 11 keys, ingested status and bounded strings`() {
        val payload = VantsPhase2Validator.buildMatchEventCreatePayload("user_01", "task_abc", draft, ts)
        assertEquals(VantsPhase2Validator.MATCH_EVENT_KEYS, payload.keys)
        assertEquals(11, payload.size)
        assertEquals("ingested", payload["status"])
        assertEquals("riot", payload["provider"])
        assertEquals("task_abc", payload["linkedTaskId"])
        assertTrue((payload["tournament"] as String).length <= 100)
    }

    @Test
    fun `la app solo ofrece proveedores de esports moviles`() {
        assertEquals(
            listOf(MatchProvider.RIOT, MatchProvider.DISCORD, MatchProvider.TWITCH, MatchProvider.YOUTUBE),
            MatchProvider.MOVIL,
        )
        assertFalse(MatchProvider.STEAM in MatchProvider.MOVIL)
        assertFalse(MatchProvider.FACEIT in MatchProvider.MOVIL)
        // Los eventos antiguos con proveedores de PC se siguen pudiendo leer.
        assertEquals(MatchProvider.FACEIT, MatchProvider.fromWire("faceit"))
    }

    @Test
    fun `IGDB solo muestra juegos moviles`() {
        assertTrue(com.vants.app.domain.PlataformasMovil.esMovil(listOf("PC", "Android")))
        assertTrue(com.vants.app.domain.PlataformasMovil.esMovil(listOf("iOS")))
        assertFalse(com.vants.app.domain.PlataformasMovil.esMovil(listOf("PC", "PS5", "XONE")))
        assertFalse(com.vants.app.domain.PlataformasMovil.esMovil(emptyList()))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `match event rejects invalid linkedTaskId`() {
        VantsPhase2Validator.buildMatchEventCreatePayload("user_01", "../bad", draft, ts)
    }

    @Test
    fun `process update touches only status and updatedAt`() {
        val payload = VantsPhase2Validator.buildMatchEventProcessUpdatePayload(MatchEventStatus.INGESTED, ts)
        assertEquals(setOf("status", "updatedAt"), payload.keys)
        assertEquals("processed", payload["status"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun `processed event cannot be processed again`() {
        VantsPhase2Validator.buildMatchEventProcessUpdatePayload(MatchEventStatus.PROCESSED, ts)
    }

    @Test
    fun `leaderboard create payload is public with exact 6 keys and clamped score`() {
        val payload = VantsPhase2Validator.buildLeaderboardCreatePayload("user_01", "Coach", 5_000_000L, ts)
        assertEquals(VantsPhase2Validator.LEADERBOARD_KEYS, payload.keys)
        assertEquals("public", payload["visibility"])
        assertEquals(1_000_000L, payload["score"])
    }

    @Test
    fun `leaderboard update never changes visibility or createdAt`() {
        val payload = VantsPhase2Validator.buildLeaderboardUpdatePayload("Coach", -50L, ts)
        assertEquals(setOf("displayName", "score", "updatedAt"), payload.keys)
        assertEquals(0L, payload["score"])
    }

    @Test
    fun `operator score weights approved tasks, scouting and processed events`() {
        assertEquals(100L * 2 + 50L * 3 + 25L * 4, VantsPhase2Validator.computeOperatorScore(2, 3, 4))
        assertEquals(0L, VantsPhase2Validator.computeOperatorScore(0, 0, 0))
    }

    @Test
    fun `biometric required only for priority 4 and above`() {
        assertFalse(VantsPhase2Validator.requiresBiometric(3))
        assertTrue(VantsPhase2Validator.requiresBiometric(4))
        assertTrue(VantsPhase2Validator.requiresBiometric(5))
    }
}
