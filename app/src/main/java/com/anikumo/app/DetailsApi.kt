package com.anikumo.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Details(
    val title: String,
    val cover: String,
    val banner: String?,
    val description: String,
    val status: String,
    val studio: String,
    val episodes: Int,
    val score: Int,
    val genres: List<String>,
    val siteUrl: String,
    val trailerUrl: String?,
    val trailerThumb: String?,
    val listStatus: String?,
    val progress: Int
)

private fun JSONObject.text(key: String): String? =
    if (isNull(key)) null else optString(key).ifBlank { null }

object DetailsApi {
    private fun postGraphQL(query: String, token: String?, variables: JSONObject? = null): JSONObject {
        val conn = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
        conn.doOutput = true

        val payload = JSONObject().put("query", query)
        if (variables != null) payload.put("variables", variables)

        conn.outputStream.use { it.write(payload.toString().toByteArray()) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val json = JSONObject(stream.bufferedReader().use { it.readText() })
        if (json.has("errors")) {
            throw Exception(json.getJSONArray("errors").getJSONObject(0).optString("message", "AniList error"))
        }
        return json
    }

    fun fetch(id: Int, token: String?): Details {
        val query = """
            query(${'$'}id: Int) {
              Media(id: ${'$'}id) {
                title { romaji english }
                coverImage { large }
                bannerImage
                description(asHtml: false)
                status
                episodes
                averageScore
                genres
                siteUrl
                studios(isMain: true) { nodes { name } }
                trailer { id site thumbnail }
                mediaListEntry { status progress }
              }
            }
        """.trimIndent()

        val vars = JSONObject().put("id", id)
        val json = postGraphQL(query, token, vars)

        val m = json.getJSONObject("data").getJSONObject("Media")
        val t = m.getJSONObject("title")
        val trailer = m.optJSONObject("trailer")
        val videoId = trailer?.text("id")
        val trailerUrl = if (videoId == null) null else when (trailer?.text("site")) {
            "youtube" -> "https://www.youtube.com/watch?v=$videoId"
            "dailymotion" -> "https://www.dailymotion.com/video/$videoId"
            else -> null
        }
        val genres = m.getJSONArray("genres")
        val studios = m.getJSONObject("studios").getJSONArray("nodes")
        val entry = m.optJSONObject("mediaListEntry")

        return Details(
            title = t.text("english") ?: t.text("romaji") ?: "Untitled",
            cover = m.getJSONObject("coverImage").getString("large"),
            banner = m.text("bannerImage"),
            description = (m.text("description") ?: "No description.")
                .replace(Regex("<br\\s*/?>"), "")
                .replace(Regex("<[^>]+>"), ""),
            status = (m.text("status") ?: "UNKNOWN").replace('_', ' '),
            studio = if (studios.length() > 0) studios.getJSONObject(0).getString("name") else "Unknown studio",
            episodes = m.optInt("episodes"),
            score = m.optInt("averageScore"),
            genres = (0 until genres.length()).map { genres.getString(it) },
            siteUrl = m.getString("siteUrl"),
            trailerUrl = trailerUrl,
            trailerThumb = trailer?.text("thumbnail"),
            listStatus = entry?.text("status"),
            progress = entry?.optInt("progress") ?: 0
        )
    }

    fun saveEntry(id: Int, token: String, status: String?, progress: Int): Pair<String?, Int> {
        val mutation = """
            mutation(${'$'}mediaId: Int, ${'$'}progress: Int, ${'$'}status: MediaListStatus) {
              SaveMediaListEntry(mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status) {
                status
                progress
              }
            }
        """.trimIndent()

        val vars = JSONObject()
            .put("mediaId", id)
            .put("progress", progress)
            .put("status", status ?: JSONObject.NULL)

        val json = postGraphQL(mutation, token, vars)
        val entry = json.getJSONObject("data").getJSONObject("SaveMediaListEntry")
        return entry.text("status") to entry.optInt("progress")
    }
}
