package com.vants.app.domain

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Competición VANTS en Android: torneos y ranking leídos de la API pública de vants.cc.
 * La app es solo Android, así que solo se muestran torneos de juegos móviles.
 */

data class TorneoVants(
    val slug: String,
    val nombre: String,
    val descripcion: String?,
    val juegoSlug: String,
    val juegoNombre: String,
    val estado: String,
    val region: String?,
    val premioValor: Double?,
    val premioMoneda: String?,
    val cuota: Double,
    val maxEquipos: Int?,
    val inicio: String?,
    val formato: String?,
    val logoUrl: String?,
    val esDemo: Boolean,
) {
    val premioTexto: String?
        get() = premioValor?.takeIf { it > 0 }?.let { "${formatoNumero(it)} ${premioMoneda ?: "USD"}" }

    val inscripcionAbierta: Boolean get() = estado == "upcoming"
    val enCurso: Boolean get() = estado == "ongoing" || estado == "live"
}

data class FilaRanking(
    val pos: Int,
    val nick: String,
    val xp: Long,
    val avatar: String?,
    val equipo: String?,
    val fundador: Boolean,
)

data class ResumenTorneos(val abiertos: Int, val enCurso: Int, val total: Int)

object VantsCompeticion {
    /** Slugs de juegos móviles admitidos en la app (sin PC ni consola). */
    val JUEGOS_MOVIL: List<Pair<String, String>> = listOf(
        "freefire" to "Free Fire",
        "wildrift" to "Wild Rift",
        "mlbb" to "Mobile Legends",
        "codm" to "CoD Mobile",
    )

    fun esJuegoMovil(slug: String): Boolean {
        val s = slug.lowercase(Locale.ROOT).replace("-", "").replace("_", "")
        return JUEGOS_MOVIL.any { it.first == s } ||
            s.contains("freefire") || s.contains("wildrift") || s.contains("mobilelegends") ||
            s.contains("codmobile") || s.contains("pubgmobile")
    }

    /** `{ data: { items: [...] } }` de /api/tournaments. */
    fun parsearTorneos(json: String): List<TorneoVants> {
        val raiz = JSONObject(json)
        val data = raiz.optJSONObject("data") ?: return emptyList()
        val items = data.optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i -> items.optJSONObject(i)?.let(::torneoDe) }
    }

    /** `{ data: {...} }` de /api/tournaments/:slug. */
    fun parsearTorneo(json: String): TorneoVants? =
        JSONObject(json).optJSONObject("data")?.let(::torneoDe)

    /** `{ equipos: [...] }` de /api/torneos/bracket: número de inscritos. */
    fun contarInscritos(json: String): Int =
        JSONObject(json).optJSONArray("equipos")?.length() ?: 0

    /** `{ xp: [...] }` de int.vants.cc/ranking (ranking VANTS por XP, sin juego de PC). */
    fun parsearRankingXp(json: String): List<FilaRanking> {
        val xp = JSONObject(json).optJSONArray("xp") ?: JSONArray()
        return (0 until xp.length()).mapNotNull { i ->
            val o = xp.optJSONObject(i) ?: return@mapNotNull null
            FilaRanking(
                pos = o.optInt("pos", i + 1),
                nick = o.optString("nick", "Jugador"),
                xp = o.optLong("xp", 0),
                avatar = o.textoONull("avatar"),
                equipo = o.optJSONObject("equipo")?.textoONull("nombre"),
                fundador = o.optBoolean("fundador", false),
            )
        }.sortedBy { it.pos }
    }

    /** Solo torneos reales de juegos móviles, abiertos primero y luego por fecha. */
    fun torneosParaAndroid(todos: List<TorneoVants>): List<TorneoVants> =
        todos.filter { !it.esDemo && esJuegoMovil(it.juegoSlug) }
            .distinctBy { it.slug }
            .sortedWith(compareBy<TorneoVants>({ ordenEstado(it.estado) }, { it.inicio ?: "9999" }))

    fun resumen(torneos: List<TorneoVants>) = ResumenTorneos(
        abiertos = torneos.count { it.inscripcionAbierta },
        enCurso = torneos.count { it.enCurso },
        total = torneos.size,
    )

    fun buscar(torneos: List<TorneoVants>, texto: String): List<TorneoVants> {
        val q = texto.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return torneos
        return torneos.filter { listOf(it.nombre, it.juegoNombre, it.formato.orEmpty(), it.region.orEmpty()).any { c -> c.lowercase(Locale.ROOT).contains(q) } }
    }

    /** Progreso de cupos de 0 a 1 (0 si no hay límite). */
    fun progresoCupos(inscritos: Int, max: Int?): Float =
        if (max == null || max <= 0) 0f else (inscritos.toFloat() / max).coerceIn(0f, 1f)

    /** "lun 1 dic, 7:00 p. m." en la zona indicada; null si no hay fecha válida. (Sin java.time: minSdk 24.) */
    fun fechaCorta(iso: String?, zona: TimeZone = TimeZone.getDefault()): String? {
        if (iso.isNullOrBlank()) return null
        val limpio = iso.trim().replace(" ", "T").replace(Regex("\\.\\d+"), "").removeSuffix("Z").replace(Regex("[+-]\\d{2}:?\\d{2}$"), "")
        return try {
            val entrada = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val fecha = entrada.parse(if (limpio.length == 16) "$limpio:00" else limpio) ?: return null
            SimpleDateFormat("EEE d MMM, h:mm a", Locale("es")).apply { timeZone = zona }.format(fecha)
        } catch (_: Exception) {
            null
        }
    }

    /** 1250 → "1,2 mil XP"; 950 → "950 XP". */
    fun formatoXp(xp: Long): String =
        if (xp >= 1000) String.format(Locale("es"), "%.1f mil XP", xp / 1000.0) else "$xp XP"

    private fun ordenEstado(e: String) = when (e) { "live", "ongoing" -> 0; "upcoming" -> 1; else -> 2 }

    private fun torneoDe(o: JSONObject): TorneoVants {
        val juego = o.optJSONObject("game")
        val premio = o.optJSONObject("prize")
        return TorneoVants(
            slug = o.optString("slug"),
            nombre = o.optString("nombre", "Torneo"),
            descripcion = o.textoONull("descripcion"),
            juegoSlug = juego?.optString("slug").orEmpty(),
            juegoNombre = juego?.optString("nombre").orEmpty(),
            estado = o.optString("estado", "upcoming"),
            region = o.textoONull("region"),
            premioValor = premio?.optDouble("value")?.takeIf { !it.isNaN() },
            premioMoneda = premio?.textoONull("currency"),
            cuota = o.optDouble("fee", 0.0).let { if (it.isNaN()) 0.0 else it },
            maxEquipos = if (o.isNull("max_teams")) null else o.optInt("max_teams"),
            inicio = o.textoONull("starts_at"),
            formato = o.textoONull("formato"),
            logoUrl = o.textoONull("logo_url"),
            esDemo = o.optBoolean("is_demo", false),
        )
    }

    private fun JSONObject.textoONull(k: String): String? =
        if (isNull(k)) null else optString(k).takeIf { it.isNotBlank() }
}

internal fun formatoNumero(v: Double): String =
    if (v % 1.0 == 0.0) String.format(Locale("es"), "%,d", v.toLong()) else String.format(Locale("es"), "%,.2f", v)
