package com.anikumo.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Media(val id: Int, val title: String, val cover: String)

object AniListApi {
    fun fetchTrending(): List<Media> {
        val query = "query { Page(perPage: 15) { media(type: ANIME, sort: TRENDING_DESC) { id title { romaji english } coverImage { large } } } }"
        val body = JSONObject().put("query", query).toString()
        val conn = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toByteArray()) }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        val arr = JSONObject(text)
            .getJSONObject("data")
            .getJSONObject("Page")
            .getJSONArray("media")
        return (0 until arr.length()).map { i ->
            val m = arr.getJSONObject(i)
            val t = m.getJSONObject("title")
            val english = t.optString("english", "")
            val title = if (english.isNotBlank() && english != "null") english else t.optString("romaji", "Untitled")
            Media(m.getInt("id"), title, m.getJSONObject("coverImage").getString("large"))
        }
    }
}
