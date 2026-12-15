package com.multifontes.leitor.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.multifontes.leitor.data.settings.SettingsStore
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
    val downloadingAll: Boolean = false,
    /** Sugestões (1.3.5): obras da mesma fonte com géneros em comum. */
    val suggestions: List<Work> = emptyList()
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
    private val downloadManager: DownloadManager,
    /**
     * Pref fetchDetailsOnFavorite (1.3.5): só atualiza totalChapters/géneros
     * do favorito quando ligada. Null = sem SettingsStore, comporta-se
     * como ligada (o valor por omissão da pref).
     */
    private val settingsStore: SettingsStore? = null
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
            _state.update { it.copy(isLoading = true, error = null, chaptersError = null, episodesError = null, work = work, suggestions = emptyList()) }
            loadSuggestions(work)
            try {
                // Anime (1.3.6): só o AnimeFire.
                if (isAnimeSource(work.source)) {
                    val (fullWork, episodes) = Sources.animeFire.details(work)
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
                    // é favorita. Só se grava quando a pref
                    // fetchDetailsOnFavorite está ligada (1.3.5).
                    if (settingsStore?.fetchDetailsOnFavorite != false) {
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
                }
            } catch (e: Exception) {
                val message = loadErrorMessage(work.source, e)
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = "Não foi possível carregar os detalhes.",
                        chaptersError = if (isAnimeSource(work.source)) null else message,
                        episodesError = if (isAnimeSource(work.source)) message else null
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

    /**
     * Sugestões (1.3.5): populares da mesma fonte com géneros em comum com
     * esta obra, sem ela própria, até 6. Sem géneros na obra ou com falha
     * de rede, a lista fica vazia e a secção fica escondida.
     */
    private fun loadSuggestions(work: Work) {
        if (work.genres.isEmpty()) return
        viewModelScope.launch {
            val suggestions = runCatching {
                val popular = when (work.source) {
                    SourceId.ANIMEFIRE -> Sources.animeFire.popular(1)
                    SourceId.MANGAFLIX -> Sources.mangaFlix.popular(1)
                    SourceId.MANHASTRO -> Sources.manhastro.popular(1)
                    SourceId.VEGITOONS -> Sources.vegitoons.popular(1)
                    SourceId.IMPERIO_BRITANNIA -> Sources.imperioBritannia.popular(1)
                    SourceId.MANGAFIRE -> Sources.mangaFire.popular(1)
                    SourceId.GOLDENMANGA -> Sources.goldenManga.popular(1)
                    else -> emptyList()
                }
                val ownKey = work.workKey()
                popular.filter { candidate ->
                    candidate.workKey() != ownKey &&
                        candidate.genres.any { genre -> genre in work.genres }
                }.distinctBy { it.workKey() }.take(6)
            }.getOrDefault(emptyList())
            _state.update { it.copy(suggestions = suggestions) }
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
        if (isAnimeSource(work.source)) return
        viewModelScope.launch {
            downloadChapterInternal(work, chapter)
        }
    }

    /** Baixa todos os capítulos ainda não baixados, um a seguir ao outro. */
    fun downloadAll() {
        val work = _state.value.work ?: return
        if (isAnimeSource(work.source)) return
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
    // SettingsStore (1.3.5): a DetailsScreen não o recebe do NavGraph, por
    // isso cria a sua instância — lê as SharedPreferences na construção.
    // Serve só para a pref fetchDetailsOnFavorite do ViewModel.
    val settingsStore = remember(context) { SettingsStore(context.applicationContext) }
    val factory = remember(repository, downloadManager, settingsStore) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DetailsViewModel(repository, downloadManager, settingsStore) as T
        }
    }
    val viewModel: DetailsViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsState()
    val work = state.work
    var synopsisExpanded by remember { mutableStateOf(false) }
    // Busca de capítulo/episódio (1.3.5): filtra a lista em tempo real.
    var chapterQuery by remember { mutableStateOf("") }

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

    // Partilha por ACTION_SEND (1.3.5): título + link dos detalhes.
    // Sem dados inventados: se não houver link, partilha só o título.
    fun shareWork(work: Work) {
        val text = if (work.detailUrl.isNotBlank()) "${work.title}\n${work.detailUrl}" else work.title
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, work.title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Compartilhar ${work.title}"))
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
                            Text(text = work.title, style = MaterialTheme.typography.headlineLarge)
                            if (work.extraInfo.isNotBlank()) {
                                Text(
                                    text = work.extraInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // Selos (1.3.5) por baixo do título: só o que existe
                            // de verdade — status, fonte e total de capítulos ou
                            // episódios. Sem ano nem visualizações: o modelo Work
                            // não tem esses dados. Sem avaliação: as fontes não
                            // devolvem nota.
                            val totalKnown = totalCount(work, state)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (work.status.isNotBlank()) {
                                    InfoChip(work.status)
                                }
                                InfoChip(sourceDisplayName(work.source))
                                if (totalKnown > 0) {
                                    InfoChip(totalLabel(work.source, totalKnown))
                                }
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
                // "Lido até" = último capítulo lido; "Continuar" = o próximo por ler
                // (1.3.6: antes o botão reabria o capítulo já lido e, com o progresso
                // do backup acima da lista da fonte, não fazia nada).
                val progress = state.progress
                if (progress != null && !isAnimeSource(work.source)) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "Lido até o cap. ${formatChapterNumber(progress.chapterNumber)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Accent.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            val continueChapter = nextUnreadChapter(state.chapters, progress.chapterNumber)
                            if (continueChapter != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        WorkStore.currentChapter = continueChapter
                                        navController.navigate(Routes.READER)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Continuar — Cap. ${formatChapterNumber(continueChapter.number)}")
                                }
                            }
                        }
                    }
                }
                // Anime: episódio assistido + botão Continuar para o player.
                // "Assistido até" = último episódio visto; "Continuar" = o próximo
                // por ver (1.3.6: antes o botão mostrava e abria o episódio já
                // assistido, apesar de o código já calcular o próximo).
                if (progress != null && isAnimeSource(work.source)) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "Assistido até o ep. ${formatChapterNumber(progress.chapterNumber)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Accent.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            val continueEpisode = nextUnwatchedEpisode(state.episodes, progress.chapterNumber)
                            if (continueEpisode != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        WorkStore.currentEpisode = continueEpisode
                                        navController.navigate(Routes.PLAYER)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Continuar — Ep. ${formatChapterNumber(continueEpisode.number)}")
                                }
                            }
                        }
                    }
                }

                // Favoritar + Compartilhar (1.3.5).
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.toggleFavorite() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (state.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (state.isFavorite) "Favoritado" else "Favoritar")
                        }
                        OutlinedButton(
                            onClick = { shareWork(work) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Compartilhar")
                        }
                    }
                }

                // Lista de capítulos ou episódios.
                if (isAnimeSource(work.source)) {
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
                            // Busca de episódio (1.3.5): filtra por número ou nome.
                            Spacer(modifier = Modifier.height(8.dp))
                            ChapterSearchField(
                                query = chapterQuery,
                                onQueryChange = { chapterQuery = it },
                                label = "Buscar episódio..."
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
                    // Lista filtrada pela busca (1.3.5); sem busca, a lista toda.
                    val filteredEpisodes = state.episodes.filter { episode ->
                        matchesQuery(episode.number, episode.name, chapterQuery)
                    }
                    items(filteredEpisodes) { episode ->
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
                    if (!state.isLoading && filteredEpisodes.isEmpty() && state.episodesError == null) {
                        item {
                            Text(
                                text = if (chapterQuery.isBlank()) "Nenhum episódio encontrado."
                                else "Nenhum episódio corresponde à busca.",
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
                            // Busca de capítulo (1.3.5): filtra por número ou nome.
                            Spacer(modifier = Modifier.height(8.dp))
                            ChapterSearchField(
                                query = chapterQuery,
                                onQueryChange = { chapterQuery = it },
                                label = "Buscar capítulo..."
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
                    // Lista filtrada pela busca (1.3.5); sem busca, a lista toda.
                    val filteredChapters = state.chapters.filter { chapter ->
                        matchesQuery(chapter.number, chapter.name, chapterQuery)
                    }
                    items(filteredChapters) { chapter ->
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
                    if (!state.isLoading && filteredChapters.isEmpty() && state.chaptersError == null) {
                        item {
                            Text(
                                text = if (chapterQuery.isBlank()) "Nenhum capítulo encontrado."
                                else "Nenhum capítulo corresponde à busca.",
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Sugestões (1.3.5): obras da mesma fonte com géneros em comum.
                // Sem nota: as fontes não devolvem avaliação. Secção escondida
                // quando a lista está vazia.
                if (state.suggestions.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(text = "Sugestões", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(state.suggestions) { suggestion ->
                                    SuggestionCard(work = suggestion) {
                                        WorkStore.work = suggestion
                                        WorkStore.chapters = emptyList()
                                        WorkStore.episodes = emptyList()
                                        navController.navigate(Routes.DETAILS)
                                    }
                                }
                            }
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
                text = formatChapterNumber(chapter.number),
                style = MaterialTheme.typography.titleMedium,
                color = Secondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (chapter.name.isNotBlank()) chapter.name else "Capítulo ${formatChapterNumber(chapter.number)}",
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
                text = if (episode.name.isNotBlank()) episode.name else "Episódio ${formatChapterNumber(episode.number)}",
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

/** true para a fonte de anime (AnimeFire, 1.3.6). */
private fun isAnimeSource(source: SourceId): Boolean = source == SourceId.ANIMEFIRE

/** Total conhecido de capítulos/episódios: o guardado na obra, ou o tamanho da lista já carregada; 0 = desconhecido (não se mostra). */
private fun totalCount(work: Work, state: DetailsUiState): Int {
    if (work.totalChapters > 0) return work.totalChapters
    return if (isAnimeSource(work.source)) state.episodes.size else state.chapters.size
}

/** "381 capítulos", "1 capítulo", "12 episódios" ou "1 episódio". */
private fun totalLabel(source: SourceId, total: Int): String {
    val isAnime = isAnimeSource(source)
    return when {
        total == 1 && isAnime -> "1 episódio"
        total == 1 -> "1 capítulo"
        isAnime -> "$total episódios"
        else -> "$total capítulos"
    }
}

/** Nome de exibição da fonte (ex.: MangaFlix, AnimeFire). */
private fun sourceDisplayName(source: SourceId): String = when (source) {
    SourceId.MANGAFLIX -> "MangaFlix"
    SourceId.MANHASTRO -> "Manhastro"
    SourceId.VEGITOONS -> "Vegitoons"
    SourceId.IMPERIO_BRITANNIA -> "Império"
    SourceId.MANGAFIRE -> "MangaFire"
    SourceId.GOLDENMANGA -> "GoldenManga"
    SourceId.ANIMEFIRE -> "AnimeFire"
}

/** "52.0" → "52"; "52.5" fica "52.5" (mesma regra da Biblioteca, 1.3.2). */
private fun formatChapterNumber(number: Float): String =
    if (number == number.toInt().toFloat()) number.toInt().toString() else number.toString()

/**
 * Capítulo de continuação (1.3.6): o primeiro capítulo ainda não lido
 * (menor número maior que o último lido); se não houver nenhum — o último
 * lido já é o fim da lista, ou o progresso importado do backup está acima
 * da numeração da fonte — o último capítulo da lista; null sem lista.
 * Independente da ordem da lista.
 */
private fun nextUnreadChapter(chapters: List<Chapter>, lastRead: Float): Chapter? {
    if (chapters.isEmpty()) return null
    return chapters.filter { it.number > lastRead }.minByOrNull { it.number }
        ?: chapters.maxByOrNull { it.number }
}

/** Idem, para episódios de anime: o próximo por ver, ou o último da lista. */
private fun nextUnwatchedEpisode(episodes: List<Episode>, lastWatched: Float): Episode? {
    if (episodes.isEmpty()) return null
    return episodes.filter { it.number > lastWatched }.minByOrNull { it.number }
        ?: episodes.maxByOrNull { it.number }
}

/** Filtra capítulos/episódios por número ou nome, em tempo real. */
private fun matchesQuery(number: Float, name: String, query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    return formatChapterNumber(number).contains(q) || name.lowercase().contains(q)
}

/** Selo pequeno de informação (status, fonte, total) — texto sobre fundo suave. */
@Composable
private fun InfoChip(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

/** Campo de busca de capítulo/episódio por cima da lista. */
@Composable
private fun ChapterSearchField(query: String, onQueryChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(label) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true
    )
}

/** Cartão de sugestão: capa + título, sem nota (não há dados de avaliação). */
@Composable
private fun SuggestionCard(work: Work, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(120.dp)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = work.coverUrl,
            contentDescription = "Capa de ${work.title}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariant)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = work.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
