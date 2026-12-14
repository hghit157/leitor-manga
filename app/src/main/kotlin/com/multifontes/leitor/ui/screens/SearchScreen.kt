package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.multifontes.leitor.data.api.Sources
import com.multifontes.leitor.data.settings.SearchHistoryStore
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.Routes
import com.multifontes.leitor.ui.nav.WorkStore
import com.multifontes.leitor.ui.nav.workKey
import com.multifontes.leitor.ui.theme.Primary
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Filtro da busca. Precisa ser público: SearchViewModel.search() é pública e o recebe. */
enum class SearchFilter(val label: String) {
    ALL("Todas"),
    MANGAFLIX("MangaFlix"),
    MANHASTRO("Manhastro"),
    VEGITOONS("Vegitoons"),
    IMPERIO_BRITANNIA("Império"),
    MANGAFIRE("MangaFire"),
    GOLDENMANGA("GoldenManga"),
    ANIME("Animes Online"),
    ANIMEFIRE("AnimeFire")
}

/** Ordenação dos resultados (filtros avançados, 1.3.5). */
enum class SearchSort(val label: String) {
    RELEVANCE("Relevância"),
    TITLE_AZ("Título A–Z"),
    RECENT("Mais recentes")
}

data class SearchUiState(
    val results: List<Work> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searched: Boolean = false,
    /** "Em alta": os populares reais do MangaFlix/Manhastro (sem API de tendências). */
    val trending: List<Work> = emptyList()
)

class SearchViewModel : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state = _state.asStateFlow()

    init {
        // "Em alta": 5 primeiros populares do MangaFlix + Manhastro, sem
        // números de ranking inventados — só a ordem que as fontes devolvem.
        viewModelScope.launch {
            val trending = mutableListOf<Work>()
            runCatching { trending += Sources.mangaFlix.popular(1) }
            runCatching { trending += Sources.manhastro.popular(1) }
            if (trending.isNotEmpty()) {
                _state.update { it.copy(trending = trending.distinctBy { w -> w.workKey() }.take(5)) }
            }
        }
    }

    fun search(query: String, filter: SearchFilter) {
        if (query.isBlank()) {
            _state.update { SearchUiState(trending = _state.value.trending) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val found = mutableListOf<Work>()
                when (filter) {
                    SearchFilter.ALL -> {
                        val manga = async {
                            Sources.mangaSources.flatMap { source ->
                                runCatching { source.search(query, 1) }.getOrDefault(emptyList())
                            }
                        }
                        val anime = async {
                            runCatching { Sources.anime.search(query, 1) }.getOrDefault(emptyList())
                        }
                        val animeFire = async {
                            runCatching { Sources.animeFire.search(query, 1) }.getOrDefault(emptyList())
                        }
                        found += manga.await()
                        found += anime.await()
                        found += animeFire.await()
                    }
                    SearchFilter.MANGAFLIX -> found += Sources.mangaFlix.search(query, 1)
                    SearchFilter.MANHASTRO -> found += Sources.manhastro.search(query, 1)
                    SearchFilter.VEGITOONS -> found += Sources.vegitoons.search(query, 1)
                    SearchFilter.IMPERIO_BRITANNIA -> found += Sources.imperioBritannia.search(query, 1)
                    SearchFilter.MANGAFIRE -> found += Sources.mangaFire.search(query, 1)
                    SearchFilter.GOLDENMANGA -> found += Sources.goldenManga.search(query, 1)
                    SearchFilter.ANIME -> found += Sources.anime.search(query, 1)
                    SearchFilter.ANIMEFIRE -> found += Sources.animeFire.search(query, 1)
                }
                _state.update {
                    it.copy(
                        isLoading = false,
                        searched = true,
                        results = found.distinctBy { w -> w.workKey() }
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, searched = true, error = "Falha na busca. Tente de novo.") }
            }
        }
    }
}

/** Estado ("Em andamento"/"Concluído") conforme Work.status; null = todos. */
private fun matchesStatus(work: Work, status: String?): Boolean {
    if (status == null) return true
    val s = work.status.lowercase()
    // Sem estado conhecido na obra: não a esconde em nenhum dos filtros.
    if (s.isBlank()) return true
    return when (status) {
        "Em andamento" -> "andamento" in s || "ongoing" in s
        "Concluído" -> "conclu" in s || "finaliz" in s || "complet" in s
        else -> true
    }
}

@Composable
fun SearchScreen(navController: NavController) {
    val viewModel: SearchViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SearchFilter.ALL) }
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var sort by remember { mutableStateOf(SearchSort.RELEVANCE) }
    var showFilters by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val historyStore = remember { SearchHistoryStore(context) }
    val history by historyStore.history.collectAsState()

    // Debounce simples: só busca 500ms depois da última tecla.
    // A busca que dispara é guardada no histórico de recentes.
    LaunchedEffect(query, filter) {
        delay(500)
        val trimmed = query.trim()
        viewModel.search(trimmed, filter)
        if (trimmed.isNotBlank()) historyStore.add(trimmed)
    }

    fun openWork(work: Work) {
        WorkStore.work = work
        WorkStore.chapters = emptyList()
        WorkStore.episodes = emptyList()
        navController.navigate(Routes.DETAILS)
    }

    // Filtros avançados aplicados aos resultados (Estado + Ordenar).
    val displayedResults = remember(state.results, statusFilter, sort) {
        val filtered = state.results.filter { matchesStatus(it, statusFilter) }
        when (sort) {
            SearchSort.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
            // Relevância e Mais recentes: ordem que as fontes devolveram.
            SearchSort.RELEVANCE, SearchSort.RECENT -> filtered
        }
    }

    if (showFilters) {
        AlertDialog(
            onDismissRequest = { showFilters = false },
            title = { Text("Filtros avançados") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "Estado", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf<String?>(null, "Em andamento", "Concluído").forEach { option ->
                            FilterChip(
                                selected = statusFilter == option,
                                onClick = { statusFilter = option },
                                label = { Text(option ?: "Todos") }
                            )
                        }
                    }
                    Text(text = "Ordenar", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SearchSort.entries.forEach { option ->
                            FilterChip(
                                selected = sort == option,
                                onClick = { sort = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilters = false }) { Text("Aplicar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    statusFilter = null
                    sort = SearchSort.RELEVANCE
                }) { Text("Limpar") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar mangá, manhwa ou anime...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Buscar") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )

            // Chips de fonte.
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchFilter.entries.size) { index ->
                    val item = SearchFilter.entries[index]
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Primary)
                    }
                }
                state.error != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = state.error ?: "Erro na busca.",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { viewModel.search(query.trim(), filter) }) {
                            Text("Tentar de novo")
                        }
                    }
                }
                !state.searched -> {
                    // Tela inicial da busca: recentes + em alta (sem texto inventado).
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        if (history.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Buscas recentes",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    TextButton(onClick = { historyStore.clear() }) {
                                        Text("Limpar")
                                    }
                                }
                            }
                            item {
                                androidx.compose.foundation.lazy.LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(history.size) { index ->
                                        val term = history[index]
                                        RecentSearchChip(
                                            term = term,
                                            onClick = { query = term },
                                            onRemove = { historyStore.remove(term) }
                                        )
                                    }
                                }
                            }
                        }
                        if (state.trending.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Em alta",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            items(state.trending.size) { index ->
                                val work = state.trending[index]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openWork(work) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = work.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = work.source.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (history.isEmpty() && state.trending.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Busque por um mangá, manhwa ou anime",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                displayedResults.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Nada encontrado para \"$query\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(32.dp)
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(displayedResults) { work ->
                            WorkCard(work = work, onClick = { openWork(work) })
                        }
                    }
                }
            }
        }

        // FAB dos filtros avançados (1.3.5): Estado e Ordenar — só dados reais.
        FloatingActionButton(
            onClick = { showFilters = true },
            containerColor = Primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Filled.Tune, contentDescription = "Filtros avançados")
        }
    }
}

/** Chip de busca recente: toca para repetir a busca, X para remover só ela. */
@Composable
private fun RecentSearchChip(term: String, onClick: () -> Unit, onRemove: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = term,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remover \"$term\" do histórico",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .clickable(onClick = onRemove)
            )
        }
    }
}
