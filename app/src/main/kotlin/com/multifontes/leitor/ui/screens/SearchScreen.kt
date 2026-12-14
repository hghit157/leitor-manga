package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.multifontes.leitor.data.api.Sources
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
    ANIME("Animes Online")
}

data class SearchUiState(
    val results: List<Work> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searched: Boolean = false
)

class SearchViewModel : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state = _state.asStateFlow()

    fun search(query: String, filter: SearchFilter) {
        if (query.isBlank()) {
            _state.update { SearchUiState() }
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
                        found += manga.await()
                        found += anime.await()
                    }
                    SearchFilter.MANGAFLIX -> found += Sources.mangaFlix.search(query, 1)
                    SearchFilter.MANHASTRO -> found += Sources.manhastro.search(query, 1)
                    SearchFilter.VEGITOONS -> found += Sources.vegitoons.search(query, 1)
                    SearchFilter.IMPERIO_BRITANNIA -> found += Sources.imperioBritannia.search(query, 1)
                    SearchFilter.MANGAFIRE -> found += Sources.mangaFire.search(query, 1)
                    SearchFilter.GOLDENMANGA -> found += Sources.goldenManga.search(query, 1)
                    SearchFilter.ANIME -> found += Sources.anime.search(query, 1)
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

@Composable
fun SearchScreen(navController: NavController) {
    val viewModel: SearchViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SearchFilter.ALL) }

    // Debounce simples: só busca 500ms depois da última tecla.
    LaunchedEffect(query, filter) {
        delay(500)
        viewModel.search(query.trim(), filter)
    }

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
                    Text(text = state.error ?: "Erro na busca.")
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.search(query.trim(), filter) }) {
                        Text("Tentar de novo")
                    }
                }
            }
            !state.searched -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Busque por um mangá, manhwa ou anime",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
            state.results.isEmpty() -> {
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
                    items(state.results) { work ->
                        WorkCard(
                            work = work,
                            onClick = {
                                WorkStore.work = work
                                WorkStore.chapters = emptyList()
                                WorkStore.episodes = emptyList()
                                navController.navigate(Routes.DETAILS)
                            }
                        )
                    }
                }
            }
        }
    }
}
