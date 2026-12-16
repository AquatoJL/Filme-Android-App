package de.aquato.filme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.aquato.filme.data.Movie
import de.aquato.filme.data.ProviderConfig
import de.aquato.filme.data.ProviderStorage
import java.util.UUID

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
    var query by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) }
    var providerUrl by remember { mutableStateOf("") }
    var providerName by remember { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    var providers by remember { mutableStateOf(ProviderStorage.load(context)) }

    val sampleMovies = remember {
        listOf(
            Movie("demo-1", "Beispiel: Interstellar", 2014, "Demo-Eintrag – hier erscheinen später Ergebnisse angebundener Filmkataloge.", providerName = "Demo"),
            Movie("demo-2", "Beispiel: The Dark Knight", 2008, "Demo-Eintrag – noch ist keine Filmquelle verbunden.", providerName = "Demo"),
            Movie("demo-3", "Beispiel: Dune", 2021, "Demo-Eintrag – die Suche wird mit autorisierten Quellen verbunden.", providerName = "Demo")
        )
    }

    fun persist(updated: List<ProviderConfig>) {
        providers = updated
        ProviderStorage.save(context, updated)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFFB7C7FF),
            secondary = androidx.compose.ui.graphics.Color(0xFFBBC7E8),
            background = androidx.compose.ui.graphics.Color(0xFF101218),
            surface = androidx.compose.ui.graphics.Color(0xFF191D26)
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (selectedTab == 0) "Filme" else "Quellen", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { selectedTab = 1 }) {
                            Icon(Icons.Default.Settings, contentDescription = "Quellen konfigurieren")
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Search, contentDescription = null) }, label = { Text("Entdecken") })
                    NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) }, label = { Text("Quellen") })
                }
            }
        ) { padding ->
            if (selectedTab == 0) {
                Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                    Text("Filme entdecken", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Suche über deine verbundenen Filmkataloge.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text("Filmtitel suchen") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        shape = RoundedCornerShape(16.dp)
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(if (query.isBlank()) "Vorschau" else "Suchvorschau für „$query“", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(sampleMovies.filter { query.isBlank() || it.title.contains(query, true) }) { movie ->
                            MovieCard(movie)
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                    Text("Filmquellen", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Speichere hier die Basis-Adressen deiner autorisierten Filmkataloge.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = providerName, onValueChange = { providerName = it; validationMessage = null },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Anzeigename") }, singleLine = true
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = providerUrl, onValueChange = { providerUrl = it; validationMessage = null },
                        modifier = Modifier.fillMaxWidth(), label = { Text("API-/Feed-Basis-URL (HTTPS)") },
                        singleLine = true, placeholder = { Text("https://api.beispiel.de") }
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val normalizedUrl = ProviderStorage.normalizeHttpsUrl(providerUrl)
                            when {
                                providerName.isBlank() -> validationMessage = "Bitte einen Anzeigenamen eingeben."
                                normalizedUrl == null -> validationMessage = "Bitte eine gültige HTTPS-Adresse mit Hostnamen eingeben."
                                providers.any { it.baseUrl.equals(normalizedUrl, ignoreCase = true) } ->
                                    validationMessage = "Diese Adresse ist bereits gespeichert."
                                else -> {
                                    persist(providers + ProviderConfig(UUID.randomUUID().toString(), providerName.trim(), normalizedUrl))
                                    providerName = ""
                                    providerUrl = ""
                                    validationMessage = "Quelle wurde auf diesem Gerät gespeichert."
                                }
                            }
                        },
                        enabled = providerName.isNotBlank() && providerUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Quelle speichern") }

                    validationMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(20.dp))
                    Text("Gespeicherte Quellen (${providers.size})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (providers.isEmpty()) {
                        Text("Noch keine Quellen gespeichert.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(providers, key = { it.id }) { provider ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(provider.displayName, fontWeight = FontWeight.SemiBold)
                                            Text(provider.baseUrl, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(if (provider.enabled) "Aktiv" else "Deaktiviert",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary)
                                        }
                                        Switch(checked = provider.enabled, onCheckedChange = { enabled ->
                                            persist(providers.map { if (it.id == provider.id) it.copy(enabled = enabled) else it })
                                        })
                                        IconButton(onClick = { persist(providers.filterNot { it.id == provider.id }) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Quelle löschen")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Wichtig: Das Speichern einer Domain verbindet noch keine Filmsuche. Dafür braucht jede Quelle eine dokumentierte API oder einen autorisierten Feed und einen passenden Adapter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MovieCard(movie: Movie) {
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(width = 64.dp, height = 88.dp),
                shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(movie.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                movie.year?.let { Text(it.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.height(4.dp))
                Text(movie.overview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(movie.providerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
