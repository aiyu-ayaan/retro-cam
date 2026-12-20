package com.aiyu.retrocam.about

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GitHubUser(
    val name: String?, val bio: String?, val location: String?, val avatarUrl: String?,
    val followers: Int, val publicRepos: Int,
)

/** The developer's public GitHub card for the About screen. One unauthenticated GET each; any failure is null. */
object GitHubProfile {
    suspend fun fetch(login: String): GitHubUser? = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject(get("https://api.github.com/users/$login", "application/vnd.github+json").decodeToString())
            fun text(key: String) = json.optString(key).takeIf { it.isNotBlank() && it != "null" }
            GitHubUser(text("name"), text("bio"), text("location"), text("avatar_url"), json.optInt("followers"), json.optInt("public_repos"))
        }.getOrNull()
    }

    suspend fun avatar(url: String): ByteArray? = withContext(Dispatchers.IO) { runCatching { get("$url&s=240", "image/*") }.getOrNull() }

    private fun get(url: String, accept: String): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000; readTimeout = 12_000
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "RetroCam") // GitHub rejects requests without one
        }
        try {
            check(connection.responseCode in 200..299) { "HTTP ${connection.responseCode}" }
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }
}
