package de.aquato.filme

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import de.aquato.filme.data.JsonMovieProvider
import de.aquato.filme.data.Movie
import de.aquato.filme.data.ProviderConfig
import de.aquato.filme.data.ProviderStorage
import de.aquato.filme.playback.Media3PlayerActivity
import kotlinx.coroutines.launch
import java.util.UUID

private val Night = Color(0xFF090B10)
private val Panel = Color(0xFF151923)
private val Accent = Color(0xFFFF6B35)
private val Muted = Color(0xFF9BA3B4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FilmeApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilmeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var showPlaybackDialog by remember { mutableStateOf(false) }
    var directMediaUrl by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var providerUrl by remember { mutableStateOf("") }
    var providerName by remember { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    var providers by remember { mutableStateOf(ProviderStorage.load(context)) }
    var searchResults by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var searchMessage by remember { mutableStateOf("Suche nach einem Film und entdecke passende Treffer.") }
    var isSearching by remember { mutableStateOf(false) }

    fun persist(updated: List<ProviderConfig>) {
        providers = updated
        ProviderStorage.save(context, updated)
    }

    fun searchMovies() {
        if (query.isBlank() || isSearching) return
        val activeProviders = providers.filter { it.enabled }
        isSearching = true
        searchResults = emptyList()
        searchMessage = "Wir durchsuchen deine Filmquellen …"
        scope.launch {
            val found = mutableListOf<Movie>()
            val errors = mutableListOf<String>()
            activeProviders.forEach { provider ->
                runCatching { JsonMovieProvider.search(provider, query.trim()) }
                    .onSuccess { found.addAll(it) }
                    .onFailure { errors.add("${provider.displayName}: ${it.message ?: "Unbekannter Fehler"}") }
            }
            searchResults = found.distinctBy { "${it.providerName}:${it.id}" }
            searchMessage = when {
                searchResults.isNotEmpty() && errors.isEmpty() -> "${searchResults.size} Filme gefunden"
                searchResults.isNotEmpty() -> "${searchResults.size} Filme gefunden · einzelne Quellen nicht erreichbar"
                errors.isNotEmpty() -> "Suche fehlgeschlagen: ${errors.joinToString(" | ")}"
                else -> "Keine passenden Filme gefunden."
            }
            isSearching = false
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Color.White,
            secondary = Color(0xFFFFB18F),
            background = Night,
            surface = Panel,
            surfaceVariant = Color(0xFF222836),
            onBackground = Color(0xFFF4F5F8),
            onSurface = Color(0xFFF4F5F8),
            onSurfaceVariant = Muted
        )
    ) {
        if (showPlaybackDialog) {
            AlertDialog(
                onDismissRequest = { showPlaybackDialog = false },
                title = { Text("Direkte Medienquelle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hier kannst du eine direkte Medienadresse einfügen, für die du Wiedergaberechte hast. Unterstützt werden MP4, HLS (M3U8) und DASH (MPD). Webseiten und Hoster-Seiten sind keine direkten Medienquellen.")
                        OutlinedTextField(
                            value = directMediaUrl,
                            onValueChange = { directMediaUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("HTTPS-Medien-URL") },
                            placeholder = { Text("https://example.org/video.m3u8") }
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = directMediaUrl.isNotBlank(),
                        onClick = {
                            context.startActivity(
                                Intent(context, de.aquato.filme.playback.Media3PlayerActivity::class.java)
                                    .putExtra(de.aquato.filme.playback.Media3PlayerActivity.EXTRA_URL, directMediaUrl.trim())
                                    .putExtra(de.aquato.filme.playback.Media3PlayerActivity.EXTRA_TITLE, "Filme")
                            )
                            showPlaybackDialog = false
                        }
                    ) { Text("Abspielen", color = Accent) }
                },
                dismissButton = {
                    TextButton(onClick = { showPlaybackDialog = false }) { Text("Abbrechen") }
                }
            )
        }
        Scaffold(
            containerColor = Night,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("FILMWELT", fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                            Text(if (selectedTab == 0) "Dein Kino für unterwegs" else "Verwalte deine Kataloge", style = MaterialTheme.typography.labelSmall, color = Muted)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showPlaybackDialog = true }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Direkte Medienquelle abspielen", tint = Color.White)
                        }
                        IconButton(onClick = { selectedTab = 1 }) {
                            Icon(Icons.Default.Settings, contentDescription = "Quellen", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Night)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Search, contentDescription = null) },
                        label = { Text("Entdecken") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Accent.copy(alpha = 0.14f))
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Quellen") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Accent.copy(alpha = 0.14f))
                    )
                }
            }
        ) { padding ->
            if (selectedTab == 0) {
                Column(Modifier.fillMaxSize().padding(padding)) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Box(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF49251F), Color(0xFF1D202B), Color(0xFF151923))))
                                    .padding(20.dp)
                            ) {
                                Column {
                                    Text("DEIN NÄCHSTER FILMABEND", color = Color(0xFFFFB18F), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Finde Filme.\nFinde dein Kino.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                    Spacer(Modifier.height(7.dp))
                                    Text("Durchsuche kostenlose und eigene Filmkataloge an einem Ort.", color = Color(0xFFD4D7DF), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                placeholder = { Text("Filmtitel suchen …") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Accent) },
                                trailingIcon = {
                                    if (query.isNotBlank()) {
                                        TextButton(onClick = { searchMovies() }, enabled = !isSearching) { Text("SUCHEN", color = Accent, fontWeight = FontWeight.Bold) }
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Accent,
                                    unfocusedBorderColor = Color(0xFF343B4B),
                                    focusedContainerColor = Panel,
                                    unfocusedContainerColor = Panel
                                )
                            )
                        }
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (searchResults.isEmpty()) "Film entdecken" else "Suchergebnisse", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                if (isSearching) CircularProgressIndicator(Modifier.size(20.dp), color = Accent, strokeWidth = 2.dp)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(searchMessage, style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                        if (searchResults.isNotEmpty()) {
                            item {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 2000.dp),
                                    userScrollEnabled = false,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(searchResults, key = { "${it.providerName}-${it.id}" }) { movie ->
                                        PosterCard(movie) {
                                            val provider = providers.firstOrNull {
                                                it.enabled && it.displayName == movie.providerName
                                            }
                                            if (provider == null) {
                                                searchMessage = "Die Filmquelle ist nicht mehr aktiv."
                                            } else {
                                                scope.launch {
                                                    runCatching { JsonMovieProvider.playbackUrl(provider, movie) }
                                                        .onSuccess { mediaUrl ->
                                                            context.startActivity(
                                                                Intent(context, Media3PlayerActivity::class.java)
                                                                    .putExtra(Media3PlayerActivity.EXTRA_URL, mediaUrl)
                                                                    .putExtra(Media3PlayerActivity.EXTRA_TITLE, movie.title)
                                                            )
                                                        }
                                                        .onFailure { error ->
                                                            searchMessage = "Keine direkte, unterstützte Wiedergabequelle: " + (error.message ?: "Unbekannter Fehler")
                                                        }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (!isSearching) {
                            item {
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = Accent, modifier = Modifier.size(34.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("Bereit für deine Suche?", fontWeight = FontWeight.SemiBold)
                                    Text("Gib oben einen Titel ein, um passende Filme zu finden.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Deine Quellen", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Verbinde kompatible Filmkataloge mit einer dokumentierten JSON-API.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = providerName,
                        onValueChange = { providerName = it; validationMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Name der Quelle") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = providerUrl,
                        onValueChange = { providerUrl = it; validationMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("API-Basis-URL (HTTPS)") },
                        singleLine = true,
                        placeholder = { Text("https://api.beispiel.de") },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = {
                            val normalizedUrl = ProviderStorage.normalizeHttpsUrl(providerUrl)
                            when {
                                providerName.isBlank() -> validationMessage = "Bitte einen Namen eingeben."
                                normalizedUrl == null -> validationMessage = "Bitte eine gültige HTTPS-Adresse eingeben."
                                providers.any { it.baseUrl.equals(normalizedUrl, ignoreCase = true) } -> validationMessage = "Diese Quelle ist bereits gespeichert."
                                else -> {
                                    persist(providers + ProviderConfig(UUID.randomUUID().toString(), providerName.trim(), normalizedUrl))
                                    providerName = ""
                                    providerUrl = ""
                                    validationMessage = "Quelle wurde gespeichert."
                                }
                            }
                        },
                        enabled = providerName.isNotBlank() && providerUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) { Text("Quelle hinzufügen", fontWeight = FontWeight.Bold) }
                    validationMessage?.let { Text(it, color = Accent, style = MaterialTheme.typography.bodySmall) }
                    Text("Gespeicherte Quellen (${providers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (providers.isEmpty()) {
                        Text("Noch keine eigenen Quellen hinzugefügt.", color = Muted)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            items(providers, key = { it.id }) { provider ->
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(provider.displayName, fontWeight = FontWeight.SemiBold)
                                            Text(provider.baseUrl, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(if (provider.enabled) "Aktiv" else "Deaktiviert", color = Accent, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Switch(checked = provider.enabled, onCheckedChange = { enabled ->
                                            persist(providers.map { if (it.id == provider.id) it.copy(enabled = enabled) else it })
                                        })
                                        IconButton(onClick = { persist(providers.filterNot { it.id == provider.id }) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Quelle löschen", tint = Muted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        "API-Format: GET BASE_URL/search?q=Suchbegriff. JSON-Antwort mit einem results-Array; jedes Element benötigt title. Optional: id, year, overview und posterUrl.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterCard(movie: Movie, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Panel)
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier.fillMaxWidth().height(218.dp)
                .background(Color(0xFF252B38)),
            contentAlignment = Alignment.Center
        ) {
            if (!movie.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = movie.posterUrl,
                    contentDescription = "Filmplakat ${movie.title}",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF687184), modifier = Modifier.size(38.dp))
            }
            Surface(
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(movie.providerName, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp), color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        Column(Modifier.padding(11.dp)) {
            Text(movie.title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            movie.year?.let { Text(it.toString(), color = Muted, style = MaterialTheme.typography.labelSmall) }
            if (movie.overview.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(movie.overview, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
