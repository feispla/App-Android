package com.vants.core.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class IgdbGameItem(
    val igdbId: Int,
    val name: String,
    val slug: String,
    val coverUrl: String?,
    val thumbUrl: String?,
    val bannerUrl: String?,
    val platforms: List<String>,
    val genres: List<String>,
)

/**
 * Cliente ligero de catálogo IGDB para la app Android (APK).
 * Consume exclusivamente los endpoints cacheados de https://int.vants.cc/api/igdb/*
 * usando t_cover_big / t_thumb para optimizar datos móviles. Cero credenciales en el APK.
 */
class IgdbCatalogClient(
    private val baseUrl: String = "https://int.vants.cc",
) {
    suspend fun searchGames(
        query: String,
        limit: Int = 10,
        size: String = "t_cover_big",
    ): List<IgdbGameItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val safeSize = if (size == "t_thumb" || size == "t_cover_big") size else "t_cover_big"
        val endpoint = "${baseUrl.trimEnd('/')}/api/igdb/search?q=$encoded&limit=$limit&size=$safeSize"
        val body = httpGet(endpoint) ?: return@withContext emptyList()
        val root = JSONObject(body)
        val arr = root.optJSONArray("games") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                parseGame(arr.getJSONObject(i))?.let(::add)
            }
        }
    }

    suspend fun getGame(igdbId: Int, size: String = "t_cover_big"): IgdbGameItem? = withContext(Dispatchers.IO) {
        if (igdbId <= 0) return@withContext null
        val safeSize = if (size == "t_thumb" || size == "t_cover_big") size else "t_cover_big"
        val endpoint = "${baseUrl.trimEnd('/')}/api/igdb/game/$igdbId?size=$safeSize"
        val body = httpGet(endpoint) ?: return@withContext null
        val root = JSONObject(body)
        val obj = root.optJSONObject("game") ?: return@withContext null
        parseGame(obj)
    }

    private fun httpGet(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun parseGame(obj: JSONObject): IgdbGameItem? {
        val id = obj.optInt("igdb_id", 0)
        if (id <= 0) return null
        val platforms = buildList {
            val arr = obj.optJSONArray("platforms")
            if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
        }
        val genres = buildList {
            val arr = obj.optJSONArray("genres")
            if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
        }
        return IgdbGameItem(
            igdbId = id,
            name = obj.optString("name", ""),
            slug = obj.optString("slug", ""),
            coverUrl = obj.optString("cover_url").ifBlank { null },
            thumbUrl = obj.optString("thumb_url").ifBlank { null },
            bannerUrl = obj.optString("banner_url").ifBlank { null },
            platforms = platforms,
            genres = genres,
        )
    }
}
