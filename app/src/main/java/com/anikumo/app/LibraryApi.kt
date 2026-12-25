package com.anikumo.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object LibraryApi {
    private fun post(query: String, token: String): JSONObject {
        val body = JSONObject().put("query", query).toString()
        val conn = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toByteArray()) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val text = stream.bufferedReader().use { it.readText() }
        val json = JSONObject(text)
        if (json.has("errors")) {
            throw Exception(json.getJSONArray("errors").getJSONObject(0).optString("message", "AniList error"))
        }
        return json.getJSONObject("data")
    }

    fun fetchLibrary(token: String): List<Pair<String, List<Media>>> {
        val userId = post("query { Viewer { id } }", token)
            .getJSONObject("Viewer")
            .getInt("id")
        val query = "query { MediaListCollection(userId: $userId, type: ANIME) { lists { isCustomList status entries { media { id title { romaji english } coverImage { large } } } } } }"
        val lists = post(query, token)
            .getJSONObject("MediaListCollection")
            .getJSONArray("lists")

        val byStatus = mutableMapOf<String, MutableList<Media>>()
        for (i in 0 until lists.length()) {
            val list = lists.getJSONObject(i)
            if (list.optBoolean("isCustomList")) continue
            val status = list.optString("status", "")
            val entries = list.getJSONArray("entries")
            for (j in 0 until entries.length()) {
                val m = entries.getJSONObject(j).getJSONObject("media")
                val t = m.getJSONObject("title")
                val english = t.optString("english", "")
                val title = if (english.isNotBlank() && english != "null") english else t.optString("romaji", "Untitled")
                byStatus.getOrPut(status) { mutableListOf() }.add(
                    Media(m.getInt("id"), title, m.getJSONObject("coverImage").getString("large"))
                )
            }
        }

        val order = listOf(
            "CURRENT" to "Watching",
            "PLANNING" to "Plan to watch",
            "PAUSED" to "On hold",
            "COMPLETED" to "Completed",
            "DROPPED" to "Dropped",
            "REPEATING" to "Repeating"
        )
        return order.map { (key, label) -> label to (byStatus[key] ?: emptyList<Media>()) }
    }
}
