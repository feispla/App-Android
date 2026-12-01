package com.vants.app.data.web

import com.vants.app.domain.FilaRanking
import com.vants.app.domain.TorneoVants
import com.vants.app.domain.VantsCompeticion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Lectura de la API pública oficial (vants.cc e int.vants.cc). Solo GET, sin credenciales.
 */
class VantsWebClient(
    private val web: String = "https://vants.cc",
    private val integraciones: String = "https://int.vants.cc",
) {
    suspend fun torneos(): List<TorneoVants> {
        val estados = listOf("ongoing", "upcoming")
        val todos = estados.flatMap { e ->
            runCatching { VantsCompeticion.parsearTorneos(get("$web/api/tournaments?estado=$e&pag=1&porPagina=100")) }.getOrDefault(emptyList())
        }
        return VantsCompeticion.torneosParaAndroid(todos)
    }

    suspend fun torneo(slug: String): TorneoVants? =
        VantsCompeticion.parsearTorneo(get("$web/api/tournaments/" + enc(slug)))

    suspend fun inscritos(slug: String): Int =
        runCatching { VantsCompeticion.contarInscritos(get("$web/api/torneos/bracket?torneo=" + enc(slug))) }.getOrDefault(0)

    suspend fun rankingXp(): List<FilaRanking> =
        VantsCompeticion.parsearRankingXp(get("$integraciones/ranking"))

    fun urlTorneo(slug: String) = "$web/torneos/" + enc(slug)
    fun urlCrearTorneo() = "$web/torneos/crear"

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val con = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "VANTS-Android")
        }
        try {
            val code = con.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            con.inputStream.bufferedReader().use { it.readText() }
        } finally {
            con.disconnect()
        }
    }
}
