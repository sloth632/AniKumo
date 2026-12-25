package com.anikumo.app

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Media(val id: Int, val title: String, val cover: String)

object AniListApi {
    private const val FIELDS = "{ id title { romaji english } coverImage { large } }"

    private val LISTS = listOf(
        Triple("trendingNow", "Trending Now", "media(type: ANIME, sort: TRENDING_DESC)"),
        Triple("trendingMovies", "Trending Movies", "media(type: ANIME, format: MOVIE, sort: TRENDING_DESC)"),
        Triple("currentlyAiring", "Currently Airing", "media(type: ANIME, status: RELEASING, sort: POPULARITY_DESC)"),
        Triple("popularMovies", "All-Time Popular Movies", "media(type: ANIME, format: MOVIE, sort: POPULARITY_DESC)"),
        Triple("popularAnime", "All-Time Popular Anime", "media(type: ANIME, sort: POPULARITY_DESC)"),
        Triple("newAnime", "New Anime", "media(type: ANIME, status: RELEASING, sort: START_DATE_DESC)"),
        Triple("upcomingAnime", "Upcoming Anime", "media(type: ANIME, status: NOT_YET_RELEASED, sort: POPULARITY_DESC)"),
        Triple("newMovies", "New Movies", "media(type: ANIME, format: MOVIE, status: FINISHED, sort: START_DATE_DESC)"),
        Triple("upcomingMovies", "Upcoming Movies", "media(type: ANIME, format: MOVIE, status: NOT_YET_RELEASED, sort: POPULARITY_DESC)"),
        Triple("topAnime", "Top Rated Anime", "media(type: ANIME, sort: SCORE_DESC)"),
        Triple("topMovies", "Top Rated Movies", "media(type: ANIME, format: MOVIE, sort: SCORE_DESC)")
    )

    private fun post(query: String): JSONObject {
        val body = JSONObject().put("query", query).toString()
        val conn = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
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

    private fun parse(arr: JSONArray): List<Media> {
        return (0 until arr.length()).map { i ->
            val m = arr.getJSONObject(i)
            val t = m.getJSONObject("title")
            val english = t.optString("english", "")
            val title = if (english.isNotBlank() && english != "null") english else t.optString("romaji", "Untitled")
            Media(m.getInt("id"), title, m.getJSONObject("coverImage").getString("large"))
        }
    }

    fun fetchDiscover(): List<Pair<String, List<Media>>> {
        val parts = LISTS.joinToString(" ") { (key, _, media) ->
            "$key: Page(perPage: 15) { $media $FIELDS }"
        }
        val data = post("query { $parts }")
        return LISTS.map { (key, title, _) ->
            title to parse(data.getJSONObject(key).getJSONArray("media"))
        }
    }

    fun fetchTrending(): List<Media> {
        return fetchDiscover().first().second
    }
}
