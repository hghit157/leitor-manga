package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.multifontes.leitor.data.api.Sources
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.Routes
import com.multifontes.leitor.ui.nav.WorkStore
import com.multifontes.leitor.ui.nav.workKey
import com.multifontes.leitor.ui.theme.Primary
import com.multifontes.leitor.ui.theme.Surface
import com.multifontes.leitor.ui.theme.SurfaceVariant
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Um anime acompanhado: episódio assistido e total conhecido (0 = desconhecido). */
data class TrackerItem(
    val workKey: String,
    val title: String,
    val coverUrl: String?,
    val detailUrl: String,
    val watched: Float,
    val total: Int,
)

data class AnimeUiState(
    val isLoading: Boolean = true,
    val popular: List<Work> = emptyList(),
    val latest: List<Work> = emptyList(),
    val tracker: List<TrackerItem> = emptyList(),
    val selectedGenre: String? = null,
    val error: String? = null
)

class AnimeViewModel(private val repository: LibraryRepository) : ViewModel() {

    private val _state = MutableStateFlow(AnimeUiState())
    val state = _state.asStateFlow()

    init {
        load()
        // Tracker: progresso de anime guardado no Room + título/capa do histórico.
        viewModelScope.launch {
            combine(repository.progress(), repository.history()) { progress, history ->
                val byKey = history.associateBy { it.workKey }
                progress.filter { it.source == SourceId.ANIME.name }
                    .distinctBy { it.workKey }
                    .mapNotNull { p ->
                        val h = byKey[p.workKey] ?: return@mapNotNull null
                        TrackerItem(
                            workKey = p.workKey,
                            title = h.title,
                            coverUrl = h.coverUrl,
                            detailUrl = h.detailUrl,
                            watched = p.chapterNumber,
                            total = p.totalPages
                        )
                    }
            }.collect { tracker ->
                _state.update { it.copy(tracker = tracker) }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val popular = async { Sources.anime.popular(1) }
                val latest = async { Sources.anime.latest(1) }
                _state.update {
                    it.copy(
                        isLoading = false,
                        popular = popular.await(),
                        latest = latest.await().distinctBy { w -> w.workKey() }
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = "Não foi possível carregar os animes.") }
            }
        }
    }

    fun selectGenre(genre: String?) {
        _state.update { it.copy(selectedGenre = genre) }
    }

    /** Botões +/− do tracker: ajusta o episódio assistido sem precisar da lista de episódios. */
    fun adjustEpisode(item: TrackerItem, delta: Float) {
        val max = if (item.total > 0) item.total.toFloat() else Float.MAX_VALUE
        val newWatched = (item.watched + delta).coerceIn(0f, max)
        if (newWatched == item.watched) return
        val work = Work(
            id = item.workKey.substringAfter(":"),
            source = SourceId.ANIME,
            title = item.title,
            coverUrl = item.coverUrl,
            description = "",
            genres = emptyList(),
            status = "",
            detailUrl = item.detailUrl,
            extraInfo = ""
        )
        viewModelScope.launch {
            runCatching { repository.setEpisodeNumber(work, newWatched, item.total) }
        }
    }
}

@Composable
fun AnimeScreen(navController: NavController, repository: LibraryRepository) {
    val factory = remember(repository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AnimeViewModel(repository) as T
        }
    }
    val viewModel: AnimeViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsState()

    fun openWork(work: Work) {
        WorkStore.work = work
        WorkStore.chapters = emptyList()
        WorkStore.episodes = emptyList()
        navController.navigate(Routes.DETAILS)
    }

    // Géneros reais das obras carregadas, por frequência — chips e grade usam só estes.
    val genres = remember(state.popular, state.latest) {
        (state.popular + state.latest).flatMap { it.genres }
            .groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .take(12).map { it.key }
    }
    val selectedGenre = state.selectedGenre
    fun filtered(works: List<Work>): List<Work> =
        if (selectedGenre == null) works else works.filter { selectedGenre in it.genres }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Animes",
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier.padding(16.dp)
        )
        Text(
            text = "Animes Online — o app deteta o vídeo e oferece abrir no Arc Player",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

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
                    Text(text = state.error ?: "Erro ao carregar.")
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.load() }) { Text("Tentar de novo") }
                }
            }
            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // Tracker "Meus animes": cartões com progresso e botões +/−.
                    if (state.tracker.isNotEmpty()) {
                        item { SectionHeader(title = "Meus animes") }
                        items(state.tracker) { item ->
                            TrackerCard(
                                item = item,
                                onClick = {
                                    openWork(
                                        Work(
                                            id = item.workKey.substringAfter(":"),
                                            source = SourceId.ANIME,
                                            title = item.title,
                                            coverUrl = item.coverUrl,
                                            description = "",
                                            genres = emptyList(),
                                            status = "",
                                            detailUrl = item.detailUrl,
                                            extraInfo = ""
                                        )
                                    )
                                },
                                onAdjust = { delta -> viewModel.adjustEpisode(item, delta) }
                            )
                        }
                    }

                    // Chips de tema/género.
                    if (genres.isNotEmpty()) {
                        item { SectionHeader(title = "Temas") }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = selectedGenre == null,
                                        onClick = { viewModel.selectGenre(null) },
                                        label = { Text("Todos") }
                                    )
                                }
                                items(genres) { genre ->
                                    FilterChip(
                                        selected = selectedGenre == genre,
                                        onClick = { viewModel.selectGenre(genre) },
                                        label = { Text(genre) }
                                    )
                                }
                            }
                        }
                    }

                    // Grade de categorias (os 9 géneros mais frequentes).
                    if (genres.isNotEmpty()) {
                        item { SectionHeader(title = "Categorias") }
                        item {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                genres.take(9).chunked(3).forEach { row ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        row.forEach { genre ->
                                            OutlinedButton(
                                                onClick = { viewModel.selectGenre(genre) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = genre,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        // Completa a linha quando não há 3 géneros.
                                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }

                    val popular = filtered(state.popular)
                    val latest = filtered(state.latest)
                    if (popular.isNotEmpty()) {
                        item { SectionHeader(title = if (selectedGenre == null) "Em alta" else "Em alta — $selectedGenre") }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(popular) { work ->
                                    WorkCard(work = work, onClick = { openWork(work) }, modifier = Modifier.width(120.dp))
                                }
                            }
                        }
                    }
                    if (latest.isNotEmpty()) {
                        item { SectionHeader(title = if (selectedGenre == null) "Atualizados" else "Atualizados — $selectedGenre") }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(latest) { work ->
                                    WorkCard(work = work, onClick = { openWork(work) }, modifier = Modifier.width(120.dp))
                                }
                            }
                        }
                    }
                    if (popular.isEmpty() && latest.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Nada por aqui ainda",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Cartão do tracker: capa, título, "EP x/y" e botões −/+ do episódio assistido. */
@Composable
private fun TrackerCard(item: TrackerItem, onClick: () -> Unit, onAdjust: (Float) -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.coverUrl,
                contentDescription = "Capa de ${item.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 56.dp, height = 76.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceVariant)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.total > 0) {
                        "EP ${item.watched.toInt()}/${item.total}"
                    } else {
                        "EP ${item.watched.toInt()}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { onAdjust(-1f) }) {
                Icon(Icons.Filled.Remove, contentDescription = "Um episódio a menos")
            }
            IconButton(onClick = { onAdjust(1f) }) {
                Icon(Icons.Filled.Add, contentDescription = "Um episódio a mais")
            }
        }
    }
}
