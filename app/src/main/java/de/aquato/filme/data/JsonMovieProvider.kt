package de.aquato.filme.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

/**
 * Generic adapter contract:
 * GET {baseUrl}/search?q={url-encoded query}
 *
 * Expected JSON:
 * {
 *   "results": [
 *     {"id":"movie-1","title":"Example","year":2024,
 *      "overview":"Description","posterUrl":"https://..."}
 *   ]
 * }
 */
object JsonMovieProvider {
    suspend fun search(config: ProviderConfig, query: String): List<Movie> =
        withContext(Dispatchers.IO) {
            val encodedQuery = URLEncoder.encode(query, Charsets.UTF_8.name())
            val base = config.baseUrl.trimEnd('/')
            val connection = (URL("$base/search?q=$encodedQuery").openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.setRequestProperty("Accept", "application/json")
                connection.instanceFollowRedirects = true

                val status = connection.responseCode
                if (status !in 200..299) {
                    throw IllegalStateException("HTTP $status")
                }

                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(body)
                val results = root.optJSONArray("results")
                    ?: throw IllegalStateException("JSON enthält kein Array namens 'results'")

                buildList {
                    for (index in 0 until results.length()) {
                        val item = results.optJSONObject(index) ?: continue
                        val title = item.optString("title").trim()
                        if (title.isBlank()) continue
                        val id = item.optString("id").takeIf { it.isNotBlank() }
                            ?: "${config.id}-$index"
                        val year = if (item.has("year") && !item.isNull("year")) {
                            item.optInt("year").takeIf { it > 0 }
                        } else null
                        add(
                            Movie(
                                id = id,
                                title = title,
                                year = year,
                                overview = item.optString("overview", ""),
                                posterUrl = item.optString("posterUrl").takeIf { it.startsWith("https://") || it.startsWith("http://") },
                                providerName = config.displayName
                            )
                        )
                    }
                }
            } finally {
                connection.disconnect()
            }
        }


}
