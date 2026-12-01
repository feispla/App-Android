package com.vants.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class VantsCompeticionTest {
    private fun torneo(slug: String, juego: String, estado: String = "upcoming", demo: Boolean = false, inicio: String? = null) =
        """{"slug":"$slug","nombre":"Copa $slug","descripcion":null,"game":{"slug":"$juego","nombre":"$juego"},"estado":"$estado",
           "region":"LATAM","prize":{"value":200,"currency":"USD"},"fee":0,"max_teams":32,"starts_at":${inicio?.let { "\"$it\"" } ?: "null"},
           "formato":"Doble eliminación","logo_url":null,"is_demo":$demo}"""

    @Test
    fun parseaTorneosYSoloDejaMovilesReales() {
        val json = """{"data":{"pag":1,"total":4,"items":[${torneo("ff", "freefire")},${torneo("cs", "cs2")},${torneo("demo", "wildrift", demo = true)},${torneo("ml", "mlbb", estado = "ongoing")}]}}"""
        val todos = VantsCompeticion.parsearTorneos(json)
        assertEquals(4, todos.size)
        val android = VantsCompeticion.torneosParaAndroid(todos)
        assertEquals(listOf("ml", "ff"), android.map { it.slug })
        assertEquals("200 USD", android.last().premioTexto)
        assertEquals(ResumenTorneos(abiertos = 1, enCurso = 1, total = 2), VantsCompeticion.resumen(android))
    }

    @Test
    fun noAdmiteJuegosDePcNiConsola() {
        assertTrue(VantsCompeticion.esJuegoMovil("free-fire"))
        assertTrue(VantsCompeticion.esJuegoMovil("codm"))
        assertFalse(VantsCompeticion.esJuegoMovil("valorant"))
        assertFalse(VantsCompeticion.esJuegoMovil("fc27"))
    }

    @Test
    fun rankingXpOrdenadoConEquipo() {
        val json = """{"faceit":[],"xp":[{"pos":2,"nick":"B","xp":900,"fundador":false,"equipo":null},{"pos":1,"nick":"A","xp":1200,"avatar":"https://x/a.png","fundador":true,"equipo":{"nombre":"Alfa"}}]}"""
        val r = VantsCompeticion.parsearRankingXp(json)
        assertEquals(listOf("A", "B"), r.map { it.nick })
        assertEquals("Alfa", r.first().equipo)
        assertNull(r.last().avatar)
        assertEquals("950 XP", VantsCompeticion.formatoXp(950))
        assertEquals("1,2 mil XP", VantsCompeticion.formatoXp(1200))
    }

    @Test
    fun cuposBuscadorYFecha() {
        assertEquals(0.25f, VantsCompeticion.progresoCupos(8, 32), 0.001f)
        assertEquals(0f, VantsCompeticion.progresoCupos(3, null), 0.001f)
        assertEquals(3, VantsCompeticion.contarInscritos("""{"equipos":[{},{},{}]}"""))
        val lista = VantsCompeticion.parsearTorneos("""{"data":{"items":[${torneo("a", "freefire")},${torneo("b", "mlbb")}]}}""")
        assertEquals(listOf("b"), VantsCompeticion.buscar(lista, "MLBB").map { it.slug })
        val utc = TimeZone.getTimeZone("UTC")
        assertEquals(VantsCompeticion.fechaCorta("2026-12-01T19:00:00.000Z", utc), VantsCompeticion.fechaCorta("2026-12-01 19:00:00", utc))
        assertTrue(VantsCompeticion.fechaCorta("2026-12-01T19:00:00Z", utc)!!.contains("1"))
        assertNull(VantsCompeticion.fechaCorta("no es fecha", utc))
    }
}
