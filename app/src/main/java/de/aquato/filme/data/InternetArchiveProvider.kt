package de.aquato.filme.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

/**
 * Searches Internet Archive movie items that declare a license URL.
 * Results link to the item's own page so users can inspect rights and playback there.
 */
object InternetArchiveProvider {
    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val phrase = query.trim().replace("\\", "\\\\").replace("\"", "\\\"")
        val archiveQuery = "mediatype:movies AND licenseurl:* AND (title:\"$phrase\" OR creator:\"$phrase\")"
        val params = listOf(
            "q" to archiveQuery,
            "fl[]" to "identifier,title,date,description,licenseurl,creator",
            "rows" to "30",
            "page" to "1",
            "output" to "json"
        ).joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, Charsets.UTF_8.name())}=${URLEncoder.encode(value, Charsets.UTF_8.name())}"
        }
        val connection = URL("https://archive.org/advancedsearch.php?$params")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 12_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            if (status !in 200..299) throw IllegalStateException("Internet Archive: HTTP $status")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val docs = JSONObject(body).optJSONObject("response")?.optJSONArray("docs")
                ?: throw IllegalStateException("Unerwartete Antwort vom Internet Archive")
            buildList {
                for (i in 0 until docs.length()) {
                    val item = docs.optJSONObject(i) ?: continue
                    val identifier = item.optString("identifier").trim()
                    val title = item.optString("title").trim()
                    if (identifier.isBlank() || title.isBlank()) continue
                    val date = item.optString("date")
                    val year = Regex("(19|20)\\d{2}").find(date)?.value?.toIntOrNull()
                    val description = item.optString("description").take(500)
                    val license = item.optString("licenseurl")
                    val creator = item.optString("creator")
                    val summary = listOfNotNull(
                        creator.takeIf { it.isNotBlank() },
                        description.takeIf { it.isNotBlank() },
                        license.takeIf { it.isNotBlank() }?.let { "Lizenzangabe: $it" }
                    ).joinToString("\n")
                    add(
                        Movie(
                            id = identifier,
                            title = title,
                            year = year,
                            overview = summary,
                            providerName = "Internet Archive",
                            detailUrl = "https://archive.org/details/$identifier"
                        )
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
