package de.aquato.filme.playback

import android.net.Uri

/**
 * Resolves a source supplied by a catalog the user is authorized to access.
 *
 * A page URL (for example an HTML player/hoster page) is deliberately not treated
 * as a media URL. Provider-specific integrations must implement this interface
 * only for documented, authorized APIs and return a direct media resource.
 */
data class ResolvedMediaSource(
    val uri: Uri,
    val mimeType: String?,
    val title: String
)

fun interface MediaSourceResolver {
    suspend fun resolve(source: String, title: String): ResolvedMediaSource
}

/**
 * Safe baseline resolver for direct media URLs.
 * It does not scrape websites, execute page scripts, or bypass hoster protections.
 */
class DirectMediaSourceResolver : MediaSourceResolver {
    override suspend fun resolve(source: String, title: String): ResolvedMediaSource {
        val uri = Uri.parse(source.trim())
        require(uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) {
            "Nur HTTP- oder HTTPS-Medienquellen sind erlaubt."
        }
        require(!uri.host.isNullOrBlank() && uri.userInfo == null) {
            "Ungültige Medienadresse."
        }

        val path = (uri.path ?: "").lowercase()
        val mime = when {
            path.endsWith(".m3u8") -> "application/x-mpegURL"
            path.endsWith(".mpd") -> "application/dash+xml"
            path.endsWith(".mp4") || path.endsWith(".m4v") -> "video/mp4"
            path.endsWith(".webm") -> "video/webm"
            path.endsWith(".mp3") -> "audio/mpeg"
            path.endsWith(".m4a") -> "audio/mp4"
            else -> null
        }
        require(mime != null) {
            "Die Adresse sieht nicht wie eine direkte Mediendatei aus. Webseiten und Hoster-Seiten werden nicht abgespielt."
        }
        return ResolvedMediaSource(uri, mime, title.ifBlank { "Wiedergabe" })
    }
}
