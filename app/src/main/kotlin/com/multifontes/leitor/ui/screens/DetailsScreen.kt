package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.multifontes.leitor.db.ProgressEntity
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.Episode
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.Routes
import com.multifontes.leitor.ui.nav.WorkStore
import com.multifontes.leitor.ui.nav.workKey
import com.multifontes.leitor.ui.theme.Accent
import com.multifontes.leitor.ui.theme.Primary
import com.multifontes.leitor.ui.theme.Secondary
import com.multifontes.leitor.ui.theme.SurfaceVariant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailsUiState(
    val work: Work? = null,
    val chapters: List<Chapter> = emptyList(),
    val episodes: List<Episode> = emptyList(),
    val isFavorite: Boolean = false,
    val progress: ProgressEntity? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

class DetailsViewModel(private val repository: LibraryRepository) : ViewModel() {

    private val _state = MutableStateFlow(DetailsUiState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        val work = WorkStore.work
        if (work == null) {
            _state.update { it.copy(isLoading = false, error = "Obra não encontrada. Volte e toque numa capa.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, work = work) }
            try {
                if (work.source == SourceId.ANIME) {
                    val (fullWork, episodes) = Sources.anime.details(work)
                    WorkStore.work = fullWork
                    WorkStore.episodes = episodes
                    _state.update { it.copy(isLoading = false, work = fullWork, episodes = episodes) }
                } else {
                    val source = when (work.source) {
                        SourceId.MANGAFLIX -> Sources.mangaFlix
                        SourceId.MANHASTRO -> Sources.manhastro
                        else -> Sources.mangaFlix
                    }
                    val (fullWork, chapters) = source.details(work)
                    WorkStore.work = fullWork
                    WorkStore.chapters = chapters
                    _state.update { it.copy(isLoading = false, work = fullWork, chapters = chapters) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = "Não foi possível carregar os detalhes.") }
            }
        }
        viewModelScope.launch {
            repository.isFavorite(work.workKey()).collect { fav ->
                _state.update { it.copy(isFavorite = fav) }
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(progress = repository.getProgress(work.workKey())) }
        }
    }

    fun toggleFavorite() {
        val work = _state.value.work ?: return
        viewModelScope.launch {
            runCatching { repository.toggleFavorite(work) }
        }
    }
}

@Composable
fun DetailsScreen(navController: NavController, repository: LibraryRepository) {
    val factory = remember(repository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DetailsViewModel(repository) as T
        }
    }
    val viewModel: DetailsViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsState()
    val work = state.work
    var synopsisExpanded by remember { mutableStateOf(false) }

    when {
        state.isLoading && work == null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }
        }
        state.error != null && work == null -> {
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
        work != null -> {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                // Header: capa grande com gradiente, título por cima.
                item {
                    Box {
                        AsyncImage(
                            model = work.coverUrl,
                            contentDescription = "Capa de ${work.title}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                                .background(SurfaceVariant)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x660D0D17),
                                            Color.Transparent,
                                            Color(0xFF0D0D17)
                                        )
                                    )
                                )
                        )
                        IconButton(
                            onClick = { navController.popBackStack() },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x990D0D17))
                        ) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            if (work.status.isNotBlank()) {
                                Text(
                                    text = work.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Primary)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Text(text = work.title, style = MaterialTheme.typography.headlineLarge)
                            if (work.extraInfo.isNotBlank()) {
                                Text(
                                    text = work.extraInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Géneros em chips.
                if (work.genres.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            work.genres.take(5).forEach { genre ->
                                AssistChip(onClick = {}, label = { Text(genre) })
                            }
                        }
                    }
                }

                // Sinopse expansível.
                if (work.description.isNotBlank()) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = work.description,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = if (synopsisExpanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (work.description.length > 220) {
                                Text(
                                    text = if (synopsisExpanded) "Ver menos" else "Ver mais",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Secondary,
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clickable { synopsisExpanded = !synopsisExpanded }
                                )
                            }
                        }
                    }
                }

                // Selo de progresso + botão Continuar.
                val progress = state.progress
                if (progress != null) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "Lido até o cap. ${progress.chapterNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Accent.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val chapter = state.chapters.firstOrNull { it.id == progress.chapterId }
                                        ?: state.chapters.firstOrNull { it.number.toString() == progress.chapterNumber.toString() }
                                    if (chapter != null) {
                                        WorkStore.currentChapter = chapter
                                        navController.navigate(Routes.READER)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Continuar — Cap. ${progress.chapterNumber}")
                            }
                        }
                    }
                }

                // Botão Favoritar.
                item {
                    FilledTonalButton(
                        onClick = { viewModel.toggleFavorite() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (state.isFavorite) "Favoritado" else "Favoritar")
                    }
                }

                // Lista de capítulos ou episódios.
                if (work.source == SourceId.ANIME) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(text = "Episódios", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Os episódios abrem no player embutido (WebView).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (state.isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator(color = Primary) }
                        }
                    }
                    items(state.episodes) { episode ->
                        EpisodeRow(episode) {
                            WorkStore.currentEpisode = episode
                            navController.navigate(Routes.PLAYER)
                        }
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                    if (!state.isLoading && state.episodes.isEmpty()) {
                        item {
                            Text(
                                text = "Nenhum episódio encontrado.",
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    item {
                        val progress = state.progress
                        val unreadCount = if (state.isLoading || state.chapters.isEmpty()) {
                            null
                        } else if (progress == null) {
                            state.chapters.size
                        } else {
                            state.chapters.count { it.number > progress.chapterNumber }
                        }
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "Capítulos",
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (unreadCount != null) {
                                Text(
                                    text = if (unreadCount == 0) "Em dia" else "$unreadCount capítulos não lidos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (state.isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator(color = Primary) }
                        }
                    }
                    items(state.chapters) { chapter ->
                        ChapterRow(chapter) {
                            WorkStore.currentChapter = chapter
                            navController.navigate(Routes.READER)
                        }
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                    if (!state.isLoading && state.chapters.isEmpty()) {
                        item {
                            Text(
                                text = "Nenhum capítulo encontrado.",
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ChapterRow(chapter: Chapter, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Primary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = chapter.number.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = Secondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (chapter.name.isNotBlank()) chapter.name else "Capítulo ${chapter.number}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val date = formatDateBr(chapter.dateMillis)
            if (date.isNotEmpty()) {
                Text(
                    text = date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: Episode, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Secondary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Secondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (episode.name.isNotBlank()) episode.name else "Episódio ${episode.number}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val date = formatDateBr(episode.dateMillis)
            if (date.isNotEmpty()) {
                Text(
                    text = date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
