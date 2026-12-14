package com.multifontes.leitor.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.ui.platform.LocalContext
import com.multifontes.leitor.data.api.Sources
import com.multifontes.leitor.data.api.WorkIdNormalizer
import com.multifontes.leitor.data.downloads.DownloadManager
import com.multifontes.leitor.data.downloads.DownloadProvider
import com.multifontes.leitor.data.downloads.DownloadResult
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
    val error: String? = null,
    /**
     * Falha ao carregar a lista (1.3.0): separada de [error] para a obra já
     * carregada mostrar "falhou" em vez de "Nenhum capítulo encontrado."
     * — vazio e erro são estados diferentes (modelo do Komikku). null = sem falha.
     */
    val chaptersError: String? = null,
    /** Idem, para a lista de episódios de anime. */
    val episodesError: String? = null,
    /** Chaves ("FONTE:id:capituloId") dos capítulos já baixados para ler offline. */
    val downloadedKeys: Set<String> = emptySet(),
    /** Capítulos a baixar neste momento: chave -> (páginas já gravadas, total). */
    val downloading: Map<String, Pair<Int, Int>> = emptyMap(),
    /** Capítulos sem imagens (novel do Manhastro): não mostram botão de download. */
    val noImageChapters: Set<String> = emptySet(),
    val downloadError: String? = null,
    val downloadingAll: Boolean = false
)

/** Estado do botão de download de um capítulo na lista. */
private sealed interface ChapterDownloadUi {
    data object NotDownloaded : ChapterDownloadUi
    data class Downloading(val done: Int, val total: Int) : ChapterDownloadUi
    data object Downloaded : ChapterDownloadUi
    data object NoImages : ChapterDownloadUi
}

class DetailsViewModel(
    private val repository: LibraryRepository,
    private val downloadManager: DownloadManager
) : ViewModel() {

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
            _state.update { it.copy(isLoading = true, error = null, chaptersError = null, episodesError = null, work = work) }
            try {
                if (work.source == SourceId.ANIME) {
                    val (fullWork, episodes) = Sources.anime.details(work)
                    WorkStore.work = fullWork
                    WorkStore.episodes = episodes
                    _state.update { it.copy(isLoading = false, work = fullWork, episodes = episodes, episodesError = null) }
                } else {
                    val source = when (work.source) {
                        SourceId.MANGAFLIX -> Sources.mangaFlix
                        SourceId.MANHASTRO -> Sources.manhastro
                        SourceId.VEGITOONS -> Sources.vegitoons
                        SourceId.IMPERIO_BRITANNIA -> Sources.imperioBritannia
                        SourceId.MANGAFIRE -> Sources.mangaFire
                        SourceId.GOLDENMANGA -> Sources.goldenManga
                        else -> Sources.mangaFlix
                    }
                    // Favoritos importados do backup guardam o caminho do
                    // site no id (ex.: "/br/manga/<hex>") e a API espera o
                    // id próprio — normaliza-se só para a chamada; a chave
                    // guardada ("FONTE:id") não muda (ver WorkIdNormalizer).
                    val apiWork = WorkIdNormalizer.normalizeWork(work)
                    val (fullWork, chapters) = source.details(apiWork)
                    // Repõe o id guardado na obra da UI: favorito, progresso
                    // e downloads usam a chave guardada. Os capítulos já
                    // trazem o workId da API (é o que o pages() do Império
                    // precisa no caminho).
                    val uiWork = fullWork.copy(id = work.id)
                    WorkStore.work = uiWork
                    WorkStore.chapters = chapters
                    _state.update { it.copy(isLoading = false, work = uiWork, chapters = chapters, chaptersError = null) }
                    // Total e capa para os cartões da Biblioteca (1.3.0):
                    // grava o total conhecido e preenche a capa quando a
                    // guardada está vazia (ex.: as 11 do Império). Os
                    // géneros (1.3.3) alimentam a grade "Categorias" da
                    // Biblioteca. O UPDATE não faz nada quando a obra não
                    // é favorita.
                    viewModelScope.launch {
                        runCatching {
                            repository.updateFavoriteDetails(
                                workKey = work.workKey(),
                                totalChapters = chapters.size,
                                coverUrl = fullWork.coverUrl,
                                genres = fullWork.genres
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                val message = loadErrorMessage(work.source, e)
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = "Não foi possível carregar os detalhes.",
                        chaptersError = if (work.source == SourceId.ANIME) null else message,
                        episodesError = if (work.source == SourceId.ANIME) message else null
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.isFavorite(work.workKey()).collect { fav ->
                _state.update { it.copy(isFavorite = fav) }
            }
        }
        viewModelScope.launch {
            repository.downloadedChapterKeys(work.workKey()).collect { keys ->
                _state.update { it.copy(downloadedKeys = keys.toSet()) }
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

    /** Baixa um capítulo para ler offline (só mangá/manhwa). */
    fun downloadChapter(chapter: Chapter) {
        val work = _state.value.work ?: return
        if (work.source == SourceId.ANIME) return
        viewModelScope.launch {
            downloadChapterInternal(work, chapter)
        }
    }

    /** Baixa todos os capítulos ainda não baixados, um a seguir ao outro. */
    fun downloadAll() {
        val work = _state.value.work ?: return
        if (work.source == SourceId.ANIME) return
        viewModelScope.launch {
            _state.update { it.copy(downloadingAll = true, downloadError = null) }
            for (chapter in _state.value.chapters) {
                downloadChapterInternal(work, chapter)
            }
            _state.update { it.copy(downloadingAll = false) }
        }
    }

    /** Um download, com progresso e tratamento de novel/erro; ignora capítulos já tratados. */
    private suspend fun downloadChapterInternal(work: Work, chapter: Chapter) {
        val key = downloadManager.chapterKey(work, chapter)
        val current = _state.value
        if (key in current.downloadedKeys || current.downloading.containsKey(key) ||
            chapter.id in current.noImageChapters
        ) return
        _state.update { it.copy(downloadError = null, downloading = it.downloading + (key to (0 to 0))) }
        when (val result = downloadManager.downloadChapter(work, chapter) { done, total ->
            _state.update { it.copy(downloading = it.downloading + (key to (done to total))) }
        }) {
            is DownloadResult.Success -> Unit // o Flow de downloadedKeys atualiza o selo
            DownloadResult.NoImages -> {
                _state.update { it.copy(noImageChapters = it.noImageChapters + chapter.id) }
            }
            is DownloadResult.Error -> {
                _state.update { it.copy(downloadError = result.message) }
            }
        }
        _state.update { it.copy(downloading = it.downloading - key) }
    }
}

@Composable
fun DetailsScreen(navController: NavController, repository: LibraryRepository) {
    val context = LocalContext.current
    val downloadManager = remember(context) { DownloadProvider.get(context) }
    val factory = remember(repository, downloadManager) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DetailsViewModel(repository, downloadManager) as T
        }
    }
    val viewModel: DetailsViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsState()
    val work = state.work
    var synopsisExpanded by remember { mutableStateOf(false) }

    // Abre a Biblioteca filtrada por um género (1.3.4): grava o género
    // nas preferências da Biblioteca (para valer mesmo que o app seja
    // recriado) e no WorkStore (para a LibraryScreen aplicar por cima
    // do estado restaurado e abrir a secção de filtros), e navega
    // para a Biblioteca como a barra inferior faz.
    fun openLibraryWithGenre(genre: String) {
        context.getSharedPreferences(LIBRARY_PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_GENRE, genre)
            .putBoolean(KEY_FILTERS_EXPANDED, true)
            .apply()
        WorkStore.pendingLibraryGenre = genre
        navController.navigate(Routes.LIBRARY) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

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

                // Géneros em chips tocáveis (1.3.4, ideia marcada pelo
                // usuário no vídeo do Komikku — seta vermelha): tocar
                // num género abre a Biblioteca filtrada por ele.
                if (work.genres.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            work.genres.forEach { genre ->
                                AssistChip(
                                    onClick = { openLibraryWithGenre(genre) },
                                    label = { Text(genre) }
                                )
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

                // Selo de progresso + botão Continuar (só mangá/manhwa — anime tem o seu abaixo).
                val progress = state.progress
                if (progress != null && work.source != SourceId.ANIME) {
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
                // Anime: episódio assistido + botão Continuar para o player.
                if (progress != null && work.source == SourceId.ANIME) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "Assistido até o ep. ${progress.chapterNumber.toInt()}",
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
                                    val episode = state.episodes.firstOrNull { it.number == progress.chapterNumber }
                                        ?: state.episodes.firstOrNull { it.number > progress.chapterNumber }
                                    if (episode != null) {
                                        WorkStore.currentEpisode = episode
                                        navController.navigate(Routes.PLAYER)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Continuar — Ep. ${progress.chapterNumber.toInt()}")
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
                                text = "O app deteta o vídeo e toca no player do app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // Total de episódios, só quando a lista já carregou.
                            if (!state.isLoading && state.episodes.isNotEmpty()) {
                                Text(
                                    text = if (state.episodes.size == 1) "1 episódio"
                                    else "${state.episodes.size} episódios",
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
                    items(state.episodes) { episode ->
                        EpisodeRow(episode) {
                            WorkStore.currentEpisode = episode
                            navController.navigate(Routes.PLAYER)
                        }
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                    val episodesError = state.episodesError
                    if (episodesError != null) {
                        item {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = episodesError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = { viewModel.load() }) { Text("Tentar de novo") }
                            }
                        }
                    }
                    if (!state.isLoading && state.episodes.isEmpty() && state.episodesError == null) {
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
                        // Total conhecido só depois de a lista carregar; antes disso
                        // não se mostra nada (nunca "0 capítulos").
                        val totalChapters = state.chapters.size
                        val unreadCount = if (totalChapters == 0) {
                            null
                        } else if (progress == null) {
                            totalChapters
                        } else {
                            state.chapters.count { it.number > progress.chapterNumber }
                        }
                        // Capítulos que ainda dá para baixar (exclui baixados e novels sem imagens).
                        val remainingToDownload = state.chapters.filter { chapter ->
                            val key = downloadManager.chapterKey(work, chapter)
                            key !in state.downloadedKeys && chapter.id !in state.noImageChapters
                        }
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "Capítulos",
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (totalChapters > 0 && unreadCount != null) {
                                Text(
                                    text = chapterCountLabel(totalChapters, unreadCount, progress != null),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state.downloadedKeys.isNotEmpty()) {
                                Text(
                                    text = "${state.downloadedKeys.size} baixado(s) para ler offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Accent
                                )
                            }
                            if (remainingToDownload.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FilledTonalButton(
                                    onClick = { viewModel.downloadAll() },
                                    enabled = !state.downloadingAll,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (state.downloadingAll) "Baixando..."
                                        else "Baixar todos (${remainingToDownload.size})"
                                    )
                                }
                            }
                            if (state.downloadError != null) {
                                Text(
                                    text = "Falha no download: ${state.downloadError}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp)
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
                        val key = downloadManager.chapterKey(work, chapter)
                        val downloadState = when {
                            chapter.id in state.noImageChapters -> ChapterDownloadUi.NoImages
                            state.downloading[key] != null -> {
                                val (done, total) = state.downloading[key]!!
                                ChapterDownloadUi.Downloading(done, total)
                            }
                            key in state.downloadedKeys -> ChapterDownloadUi.Downloaded
                            else -> ChapterDownloadUi.NotDownloaded
                        }
                        ChapterRow(
                            chapter = chapter,
                            downloadState = downloadState,
                            onDownloadClick = { viewModel.downloadChapter(chapter) }
                        ) {
                            WorkStore.currentChapter = chapter
                            navController.navigate(Routes.READER)
                        }
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                    val chaptersError = state.chaptersError
                    if (chaptersError != null) {
                        item {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = chaptersError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = { viewModel.load() }) { Text("Tentar de novo") }
                            }
                        }
                    }
                    if (!state.isLoading && state.chapters.isEmpty() && state.chaptersError == null) {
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

/** Mensagem de falha de carregamento: usa o erro da fonte quando ela o diz (ex.: GoldenManga fora do ar), genérica nos outros casos. */
private fun loadErrorMessage(source: SourceId, e: Exception): String {
    val raw = e.message.orEmpty()
    if (source == SourceId.GOLDENMANGA && raw.startsWith("GoldenManga:")) {
        return raw.substringBefore(" (http")
    }
    return "Não foi possível carregar a lista. Verifique a conexão e tente de novo."
}

/** Total de capítulos com o que falta ler: "53 capítulos", "53 capítulos · 12 não lidos" ou "53 capítulos · Em dia". */
private fun chapterCountLabel(total: Int, unread: Int, hasProgress: Boolean): String {
    val totalLabel = if (total == 1) "1 capítulo" else "$total capítulos"
    if (!hasProgress) return totalLabel
    if (unread == 0) return "$totalLabel · Em dia"
    return if (unread == 1) "$totalLabel · 1 não lido" else "$totalLabel · $unread não lidos"
}

@Composable
private fun ChapterRow(
    chapter: Chapter,
    downloadState: ChapterDownloadUi,
    onDownloadClick: () -> Unit,
    onClick: () -> Unit
) {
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
        // Download offline: por baixar / a baixar com progresso / baixado / sem imagens.
        when (downloadState) {
            ChapterDownloadUi.NotDownloaded -> {
                IconButton(onClick = onDownloadClick) {
                    Icon(
                        Icons.Filled.Download,
                        contentDescription = "Baixar capítulo para ler offline",
                        tint = Secondary
                    )
                }
            }
            is ChapterDownloadUi.Downloading -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Secondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${downloadState.done}/${downloadState.total}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ChapterDownloadUi.Downloaded -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Baixado",
                        tint = Accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Baixado",
                        style = MaterialTheme.typography.labelSmall,
                        color = Accent
                    )
                }
            }
            ChapterDownloadUi.NoImages -> {
                Text(
                    text = "Sem imagens",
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
