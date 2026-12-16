package de.aquato.filme.data

data class Movie(
    val id: String,
    val title: String,
    val year: Int? = null,
    val overview: String = "",
    val posterUrl: String? = null,
    val providerName: String,
    val detailUrl: String? = null
)

data class ProviderConfig(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val enabled: Boolean = true
)

/**
 * Contract for integrations backed by an authorized, documented API or feed.
 * Implementations must respect the source's terms, access controls and licensing.
 */
interface MovieProvider {
    val id: String
    val displayName: String
    suspend fun search(query: String): List<Movie>
}
