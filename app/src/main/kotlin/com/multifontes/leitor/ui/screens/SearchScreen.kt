package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.multifontes.leitor.data.api.Sources
import com.multifontes.leitor.data.settings.SearchHistoryStore
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.Routes
import com.multifontes.leitor.ui.nav.WorkStore
import com.multifontes.leitor.ui.nav.workKey
import com.multifontes.leitor.ui.theme.AccentTeal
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
    ANIMEFIRE("AnimeFire")
}

/** Ordenação dos resultados (filtros avançados, 1.3.5). */
enum class SearchSort(val label: String) {
    RELEVANCE("Relevância"),
    TITLE_AZ("Título A–Z"),
    RECENT("Mais recentes")
}

/** Géneros da grade do mockup (variante C, 1.3.7): rótulo em português +
 *  nomes que as fontes devolvem (inglês/português) para o filtro bater,
 *  e o ícone da pílula. */
enum class SearchGenre(val label: String, val aliases: List<String>, val icon: ImageVector) {
    ACAO("Ação", listOf("ação", "action"), Icons.Filled.AutoAwesome),
    AVENTURA("Aventura", listOf("aventura", "adventure"), Icons.Filled.ChevronRight),
    FANTASIA("Fantasia", listOf("fantasia", "fantasy"), Icons.Filled.StarBorder),
    ROMANCE("Romance", listOf("romance"), Icons.Filled.Favorite),
    COMEDIA("Comédia", listOf("comédia", "comedy"), Icons.Filled.SentimentSatisfied),
    DRAMA("Drama", listOf("drama"), Icons.Filled.TheaterComedy)
}

data class SearchUiState(
    val results: List<Work> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searched: Boolean = false,
    /** "Em alta agora": os populares reais do MangaFlix/Manhastro (sem API de tendências). */
    val trending: List<Work> = emptyList()
)

class SearchViewModel : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state = _state.asStateFlow()

    init {
        // "Em alta agora": 5 primeiros populares do MangaFlix + Manhastro, sem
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
                        val animeFire = async {
                            runCatching { Sources.animeFire.search(query, 1) }.getOrDefault(emptyList())
                        }
                        found += manga.await()
                        found += animeFire.await()
                    }
                    SearchFilter.MANGAFLIX -> found += Sources.mangaFlix.search(query, 1)
                    SearchFilter.MANHASTRO -> found += Sources.manhastro.search(query, 1)
                    SearchFilter.VEGITOONS -> found += Sources.vegitoons.search(query, 1)
                    SearchFilter.IMPERIO_BRITANNIA -> found += Sources.imperioBritannia.search(query, 1)
                    SearchFilter.MANGAFIRE -> found += Sources.mangaFire.search(query, 1)
                    SearchFilter.GOLDENMANGA -> found += Sources.goldenManga.search(query, 1)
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

/** Género da grade (1.3.7): bate com o nome que a fonte devolve, em PT ou EN. */
private fun matchesGenre(work: Work, genre: SearchGenre?): Boolean {
    if (genre == null) return true
    return work.genres.any { g -> g.trim().lowercase() in genre.aliases }
}

/** Selo por cima da capa nos resultados: total conhecido, senão nada.
 *  O Work não tem nota — o mockup mostra ★4.8, mas nada disso é inventado. */
private fun resultBadge(work: Work): String? =
    if (work.totalChapters > 0) "${work.totalChapters} caps" else null

/** Verde-água do mockup (variante C, 1.3.7): chip selecionado, FAB e destaques da Buscar. */
private val SearchTeal = AccentTeal.primary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(navController: NavController) {
    val viewModel: SearchViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SearchFilter.ALL) }
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var sort by remember { mutableStateOf(SearchSort.RELEVANCE) }
    var selectedGenre by remember { mutableStateOf<SearchGenre?>(null) }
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

    // Filtros avançados + género aplicados aos resultados (Estado + Ordenar + Género).
    val displayedResults = remember(state.results, statusFilter, sort, selectedGenre) {
        val filtered = state.results.filter {
            matchesStatus(it, statusFilter) && matchesGenre(it, selectedGenre)
        }
        when (sort) {
            SearchSort.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
            // Relevância e Mais recentes: ordem que as fontes devolveram.
            SearchSort.RELEVANCE, SearchSort.RECENT -> filtered
        }
    }
    // Sem busca escrita, o género filtra o "Em alta agora" e mostra-o como Resultados.
    val genreTrending = remember(state.trending, selectedGenre) {
        state.trending.filter { matchesGenre(it, selectedGenre) }
    }
    // Resultados visíveis: busca feita, ou género escolhido sem busca.
    val showResults = state.searched || selectedGenre != null
    val resultsToShow = if (state.searched) displayedResults else genreTrending

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            // Topo da variante C: título enorme à esquerda + busca em pílula à direita.
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Buscar",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Buscar...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Buscar") },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Limpar busca",
                                    modifier = Modifier.clickable { query = "" }
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.width(180.dp)
                    )
                }
            }

            // Chips de fonte (rolagem horizontal, como no mockup).
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SearchFilter.entries.size) { index ->
                        val item = SearchFilter.entries[index]
                        SourceChip(
                            label = item.label,
                            selected = filter == item,
                            onClick = { filter = item }
                        )
                    }
                }
            }

            // Buscas recentes.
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
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = { historyStore.clear() }) {
                            Text("Limpar")
                        }
                    }
                }
                item {
                    LazyRow(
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

            // Em alta agora: 4 cartões de capa em fila (populares reais das fontes).
            // Sem selo de nota: o Work não tem nota — o ★ 4.9 do mockup seria inventado.
            if (state.trending.isNotEmpty()) {
                item {
                    Text(
                        text = "Em alta agora",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                    )
                }
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        state.trending.take(4).forEach { work ->
                            TrendingCard(
                                work = work,
                                onClick = { openWork(work) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Géneros: grade 3×2 de pílulas com contorno e ícone; tocar filtra
            // os resultados (tocar outra vez limpa).
            item {
                Text(
                    text = "Gêneros",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchGenre.entries.chunked(3).forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            row.forEach { genre ->
                                GenreButton(
                                    genre = genre,
                                    selected = selectedGenre == genre,
                                    onClick = {
                                        selectedGenre = if (selectedGenre == genre) null else genre
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }

            // Resultados (grade de 2 colunas com cartões grandes, como no mockup).
            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Primary)
                    }
                }
            } else if (state.error != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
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
            } else if (showResults) {
                item {
                    Text(
                        text = "Resultados",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                    )
                }
                if (resultsToShow.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.searched) {
                                    "Nada encontrado para \"$query\""
                                } else {
                                    "Nada nesse gênero em alta — busca um título"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    resultsToShow.chunked(2).forEach { row ->
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                row.forEach { work ->
                                    WorkCard(
                                        work = work,
                                        onClick = { openWork(work) },
                                        badgeText = resultBadge(work),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(2 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            } else if (history.isEmpty() && state.trending.isEmpty()) {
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

        // FAB da variante C: abre os filtros avançados (Estado + Ordenar).
        FloatingActionButton(
            onClick = { showFilters = true },
            containerColor = SearchTeal,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 104.dp)
        ) {
            Icon(Icons.Filled.FilterList, contentDescription = "Filtros avançados")
        }

        // Filtros avançados em bottom sheet (antes eram uma secção em linha).
        // Ano fora: o Work não tem ano — o mockup mostra "Ano: 2024", mas não há dado.
        if (showFilters) {
            ModalBottomSheet(onDismissRequest = { showFilters = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Filtros avançados",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FilterDropdown(
                        value = "Estado: ${statusFilter ?: "Todos"}",
                        options = listOf("Todos", "Em andamento", "Concluído"),
                        onSelect = { statusFilter = if (it == "Todos") null else it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilterDropdown(
                        value = "Ordenar: ${sort.label}",
                        options = SearchSort.entries.map { it.label },
                        onSelect = { label ->
                            sort = SearchSort.entries.first { it.label == label }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                statusFilter = null
                                sort = SearchSort.RELEVANCE
                            }
                        ) {
                            Text("Limpar filtros")
                        }
                        Button(onClick = { showFilters = false }) {
                            Text("Aplicar")
                        }
                    }
                }
            }
        }
    }
}

/** Chip de fonte da variante C: selecionado = verde-água cheio; resto = contorno verde-água. */
@Composable
private fun SourceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val modifier = if (selected) {
        Modifier
            .clip(shape)
            .background(SearchTeal)
            .clickable(onClick = onClick)
    } else {
        Modifier
            .clip(shape)
            .border(1.dp, SearchTeal, shape)
            .clickable(onClick = onClick)
    }
    Box(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/** Cartão de capa do "Em alta agora": capa 2:3 + título em baixo.
 *  Não reaproveita o WorkCard — ele tem altura fixa de 180dp e ficaria
 *  estreito demais numa fila de 4. Sem selo de nota (não há dado real). */
@Composable
private fun TrendingCard(work: Work, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        AsyncImage(
            model = work.coverUrl,
            contentDescription = "Capa de ${work.title}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = work.title,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Botão de género da grade 3×2 (variante C): pílula com contorno e ícone;
 *  selecionado = verde-água cheio. */
@Composable
private fun GenreButton(
    genre: SearchGenre,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurface
    val boxModifier = if (selected) {
        modifier
            .clip(shape)
            .background(SearchTeal)
            .clickable(onClick = onClick)
    } else {
        modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
    }
    Row(
        modifier = boxModifier.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = genre.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = genre.label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Dropdown inline dos filtros avançados (Estado / Ordenar), agora no bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdown(
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(12.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onSelect(option); expanded = false }
                )
            }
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
