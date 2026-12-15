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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.multifontes.leitor.model.Episode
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

/**
 * Géneros do AnimeFire em português (1.3.6). A API devolve os géneros em
 * inglês (AFAnime.genres / hero.genres — valores livres do site, sem enum
 * no AnimeFireApi.kt); valores sem tradução ficam como estão. Géneros +18
 * (Ecchi, Erotica, Hentai) ficam de fora de propósito.
 */
private val animeGenrePt: Map<String, String> = mapOf(
    "Action" to "Ação",
    "Adventure" to "Aventura",
    "Adult Cast" to "Elenco adulto",
    "Anthropomorphic" to "Antropomórfico",
    "Avant Garde" to "Vanguarda",
    "Award Winning" to "Premiado",
    "CGDCT" to "CGDCT",
    "Childcare" to "Cuidado infantil",
    "Combat Sports" to "Esporte de combate",
    "Comedy" to "Comédia",
    "Crossdressing" to "Crossdressing",
    "Delinquents" to "Delinquentes",
    "Demons" to "Demônios",
    "Detective" to "Detetive",
    "Drama" to "Drama",
    "Educational" to "Educacional",
    "Fantasy" to "Fantasia",
    "Gag Humor" to "Humor",
    "Game" to "Jogos",
    "Gore" to "Gore",
    "Gourmet" to "Gourmet",
    "High Stakes Game" to "Jogos de aposta",
    "Historical" to "Histórico",
    "Horror" to "Terror",
    "Idols" to "Ídolos",
    "Isekai" to "Isekai",
    "Iyashikei" to "Iyashikei",
    "Josei" to "Josei",
    "Kids" to "Infantil",
    "Love Polygon" to "Triângulo amoroso",
    "Magical Sex Shift" to "Troca de sexo mágica",
    "Mahou Shoujo" to "Mahou Shoujo",
    "Martial Arts" to "Artes marciais",
    "Mecha" to "Mecha",
    "Medical" to "Médico",
    "Military" to "Militar",
    "Music" to "Música",
    "Mystery" to "Mistério",
    "Mythology" to "Mitologia",
    "Organized Crime" to "Crime organizado",
    "Otaku Culture" to "Cultura otaku",
    "Parody" to "Paródia",
    "Performing Arts" to "Artes cênicas",
    "Pets" to "Animais",
    "Police" to "Policial",
    "Psychological" to "Psicológico",
    "Racing" to "Corrida",
    "Reincarnation" to "Reencarnação",
    "Reverse Harem" to "Harém reverso",
    "Romance" to "Romance",
    "Romantic Subtext" to "Subtexto romântico",
    "Samurai" to "Samurai",
    "School" to "Escolar",
    "Sci-Fi" to "Ficção científica",
    "SciFi" to "Ficção científica",
    "Seinen" to "Seinen",
    "Shoujo" to "Shoujo",
    "Shounen" to "Shounen",
    "Showbiz" to "Showbiz",
    "Slice of Life" to "Cotidiano",
    "Space" to "Espacial",
    "Sports" to "Esporte",
    "Strategy Game" to "Jogo de estratégia",
    "Super Power" to "Superpoderes",
    "Supernatural" to "Sobrenatural",
    "Survival" to "Sobrevivência",
    "Suspense" to "Suspense",
    "Team Sports" to "Esporte em equipe",
    "Thriller" to "Suspense",
    "Time Travel" to "Viagem no tempo",
    "Vampire" to "Vampiros",
    "Video Game" to "Videogame",
    "Visual Arts" to "Artes visuais",
    "Workplace" to "Trabalho"
)

/** Traduz um género do AnimeFire para português; sem tradução, devolve o original. */
private fun translateAnimeGenre(genre: String): String =
    animeGenrePt[genre]
        ?: animeGenrePt.entries.firstOrNull { it.key.equals(genre, ignoreCase = true) }?.value
        ?: genre

/** Um anime acompanhado: episódio assistido e total conhecido (0 = desconhecido). */
data class TrackerItem(
    val workKey: String,
    val title: String,
    val coverUrl: String?,
    val detailUrl: String,
    val watched: Float,
    val total: Int,
    /** Fonte do anime (AnimeFire, única fonte de anime na 1.3.6). */
    val source: SourceId = SourceId.ANIMEFIRE
)

/** Próximo episódio resolvido para o "Continuar assistindo" abrir direto no player. */
data class NextEpisode(
    val work: Work,
    val episodes: List<Episode>,
    val episode: Episode
)

/** Filtro do tracker "Meus animes" (1.3.5), com dados reais do Room. */
enum class TrackerFilter(val label: String) {
    WATCHING("Assistindo"),
    COMPLETED("Concluídos"),
    WANT_TO_SEE("Quero ver")
}

data class AnimeUiState(
    val isLoading: Boolean = true,
    val popular: List<Work> = emptyList(),
    val latest: List<Work> = emptyList(),
    val tracker: List<TrackerItem> = emptyList(),
    /** Favoritos de anime sem entrada de progresso ("Quero ver"). */
    val wantToSee: List<TrackerItem> = emptyList(),
    val trackerFilter: TrackerFilter = TrackerFilter.WATCHING,
    val selectedGenre: String? = null,
    val error: String? = null,
    /** Falha da fonte AnimeFire (mensagem da exceção); a tela mostra-a inline com retry. */
    val animeFireError: String? = null
)

class AnimeViewModel(private val repository: LibraryRepository) : ViewModel() {

    private val _state = MutableStateFlow(AnimeUiState())
    val state = _state.asStateFlow()

    init {
        load()
        // Tracker: progresso de anime guardado no Room + título/capa do histórico.
        // "Quero ver": favoritos de anime (ANIMEFIRE) sem entrada de progresso.
        viewModelScope.launch {
            combine(repository.progress(), repository.history(), repository.favorites()) { progress, history, favorites ->
                val byKey = history.associateBy { it.workKey }
                val animeSources = setOf(SourceId.ANIMEFIRE.name)
                val tracker = progress.filter { it.source in animeSources }
                    .distinctBy { it.workKey }
                    .mapNotNull { p ->
                        val h = byKey[p.workKey] ?: return@mapNotNull null
                        TrackerItem(
                            workKey = p.workKey,
                            title = h.title,
                            coverUrl = h.coverUrl,
                            detailUrl = h.detailUrl,
                            watched = p.chapterNumber,
                            total = p.totalPages,
                            source = SourceId.fromName(p.source)
                        )
                    }
                val trackedKeys = tracker.map { it.workKey }.toSet()
                val wantToSee = favorites
                    .filter { it.source in animeSources && it.workKey !in trackedKeys }
                    .map { f ->
                        // FavoriteEntity não guarda detailUrl: usa o do histórico
                        // quando existir (a obra já foi aberta) e "" se não.
                        TrackerItem(
                            workKey = f.workKey,
                            title = f.title,
                            coverUrl = f.coverUrl,
                            detailUrl = byKey[f.workKey]?.detailUrl ?: "",
                            watched = 0f,
                            total = f.totalChapters,
                            source = SourceId.fromName(f.source)
                        )
                    }
                tracker to wantToSee
            }.collect { (tracker, wantToSee) ->
                _state.update { it.copy(tracker = tracker, wantToSee = wantToSee) }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, animeFireError = null) }
            // AnimeFire é a única fonte de anime (1.3.6): cada lista falha
            // por si — uma falha nunca some em silêncio nem apaga a outra.
            val popularDeferred = async { runCatching { Sources.animeFire.popular(1) } }
            val latestDeferred = async { runCatching { Sources.animeFire.latest(1) } }
            val popularResult = popularDeferred.await()
            val latestResult = latestDeferred.await()
            val fireError = popularResult.exceptionOrNull()?.message
                ?: latestResult.exceptionOrNull()?.message
            _state.update {
                it.copy(
                    isLoading = false,
                    popular = popularResult.getOrDefault(emptyList()),
                    latest = latestResult.getOrDefault(emptyList()),
                    animeFireError = fireError,
                    error = if (popularResult.isFailure && latestResult.isFailure) {
                        "Não foi possível carregar os animes."
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun selectGenre(genre: String?) {
        _state.update { it.copy(selectedGenre = genre) }
    }

    fun selectTrackerFilter(filter: TrackerFilter) {
        _state.update { it.copy(trackerFilter = filter) }
    }

    /** Botões +/− do tracker: ajusta o episódio assistido sem precisar da lista de episódios. */
    fun adjustEpisode(item: TrackerItem, delta: Float) {
        val max = if (item.total > 0) item.total.toFloat() else Float.MAX_VALUE
        val newWatched = (item.watched + delta).coerceIn(0f, max)
        if (newWatched == item.watched) return
        val work = Work(
            id = item.workKey.substringAfter(":"),
            source = item.source,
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

    /**
     * Resolve o próximo episódio de um item do tracker (assistido + 1) para
     * o "Continuar assistindo" abrir direto no player. Null = sem próximo
     * episódio (tudo visto) ou falha a carregar os detalhes — a tela cai
     * para os detalhes nesses casos.
     */
    suspend fun resolveNextEpisode(item: TrackerItem): NextEpisode? {
        val work = Work(
            id = item.workKey.substringAfter(":"),
            source = item.source,
            title = item.title,
            coverUrl = item.coverUrl,
            description = "",
            genres = emptyList(),
            status = "",
            detailUrl = item.detailUrl,
            extraInfo = ""
        )
        return runCatching {
            val (fullWork, episodes) = Sources.animeFire.details(work)
            val episode = episodes.firstOrNull { it.number == item.watched + 1f }
                ?: episodes.firstOrNull { it.number > item.watched }
                ?: return@runCatching null
            NextEpisode(work = fullWork, episodes = episodes, episode = episode)
        }.getOrNull()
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
    val continueScope = rememberCoroutineScope()
    var isContinuing by remember { mutableStateOf(false) }

    fun openWork(work: Work) {
        WorkStore.work = work
        WorkStore.chapters = emptyList()
        WorkStore.episodes = emptyList()
        navController.navigate(Routes.DETAILS)
    }

    fun openTrackerItem(item: TrackerItem) {
        openWork(
            Work(
                id = item.workKey.substringAfter(":"),
                source = item.source,
                title = item.title,
                coverUrl = item.coverUrl,
                description = "",
                genres = emptyList(),
                status = "",
                detailUrl = item.detailUrl,
                extraInfo = ""
            )
        )
    }

    /**
     * "Continuar assistindo": abre o PRÓXIMO episódio (assistido + 1) direto
     * no player, consistente com o rótulo "Próximo: EP n". Sem próximo
     * episódio ou se a fonte falhar, cai para os detalhes.
     */
    fun openNextEpisode(item: TrackerItem) {
        if (isContinuing) return
        continueScope.launch {
            isContinuing = true
            val next = viewModel.resolveNextEpisode(item)
            isContinuing = false
            if (next != null) {
                WorkStore.work = next.work
                WorkStore.chapters = emptyList()
                WorkStore.episodes = next.episodes
                WorkStore.currentEpisode = next.episode
                navController.navigate(Routes.PLAYER)
            } else {
                openTrackerItem(item)
            }
        }
    }

    // Géneros reais das obras carregadas, por frequência — chips e grade usam só estes.
    val genres = remember(state.popular, state.latest) {
        (state.popular + state.latest).flatMap { it.genres }
            .groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .take(12).map { it.key }
    }
    val selectedGenre = state.selectedGenre
    // Nome em português do género selecionado (o filtro usa o valor original da API).
    val selectedGenrePt = selectedGenre?.let(::translateAnimeGenre)
    fun filtered(works: List<Work>): List<Work> =
        if (selectedGenre == null) works else works.filter { selectedGenre in it.genres }

    // Tracker filtrado pelo estado escolhido (dados reais do Room).
    val filteredTracker = remember(state.tracker, state.wantToSee, state.trackerFilter) {
        when (state.trackerFilter) {
            TrackerFilter.WATCHING -> state.tracker.filter { it.total <= 0 || it.watched < it.total }
            TrackerFilter.COMPLETED -> state.tracker.filter { it.total > 0 && it.watched >= it.total }
            TrackerFilter.WANT_TO_SEE -> state.wantToSee
        }
    }
    // "Continuar assistindo": primeiro anime do tracker com progresso.
    val continueWatching = remember(state.tracker) {
        state.tracker.firstOrNull { it.watched > 0 }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Animes",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(16.dp)
        )
        Text(
            text = "AnimeFire — o vídeo toca no player do app",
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
                    Text(
                        text = state.error ?: "Erro ao carregar.",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.load() }) { Text("Tentar de novo") }
                }
            }
            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // "Continuar assistindo": próximo episódio real + barra de progresso.
                    if (continueWatching != null) {
                        item { SectionHeader(title = "Continuar assistindo") }
                        item {
                            ContinueWatchingCard(
                                item = continueWatching,
                                onClick = { openNextEpisode(continueWatching) },
                                isLoading = isContinuing
                            )
                        }
                    }

                    // Falha do AnimeFire: nunca some em silêncio — linha inline com retry.
                    // Só aparece em falha parcial (em falha total a tela de erro já tem retry).
                    if (state.animeFireError != null) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .clickable { viewModel.load() }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AnimeFire: não foi possível carregar — tocar para tentar de novo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Filtro por estado do tracker.
                    if (state.tracker.isNotEmpty() || state.wantToSee.isNotEmpty()) {
                        item { SectionHeader(title = "Meus animes") }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(TrackerFilter.entries.size) { index ->
                                    val filterItem = TrackerFilter.entries[index]
                                    FilterChip(
                                        selected = state.trackerFilter == filterItem,
                                        onClick = { viewModel.selectTrackerFilter(filterItem) },
                                        label = { Text(filterItem.label) }
                                    )
                                }
                            }
                        }
                        items(filteredTracker) { item ->
                            TrackerCard(
                                item = item,
                                onClick = { openTrackerItem(item) },
                                onAdjust = { delta -> viewModel.adjustEpisode(item, delta) }
                            )
                        }
                        if (filteredTracker.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (state.trackerFilter) {
                                            TrackerFilter.WATCHING -> "Nenhum anime em andamento"
                                            TrackerFilter.COMPLETED -> "Nenhum anime concluído"
                                            TrackerFilter.WANT_TO_SEE -> "Nenhum anime na lista de quero ver"
                                            // Defesa: o enum só tem estes 3 valores; o else
                                            // existe para o `when` nunca falhar a exaustividade
                                            // (o compile-check sem Compose já o marcou uma vez).
                                            else -> ""
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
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
                                        label = { Text(translateAnimeGenre(genre)) }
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
                                                    text = translateAnimeGenre(genre),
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
                        item { SectionHeader(title = if (selectedGenrePt == null) "Em alta — AnimeFire" else "Em alta — AnimeFire — $selectedGenrePt") }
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
                        item { SectionHeader(title = if (selectedGenrePt == null) "Atualizados hoje — AnimeFire" else "Atualizados hoje — AnimeFire — $selectedGenrePt") }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(latest) { work ->
                                    WorkCard(
                                        work = work,
                                        onClick = { openWork(work) },
                                        modifier = Modifier.width(120.dp),
                                        badgeText = "NOVO"
                                    )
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

/** "Continuar assistindo": próximo episódio real e barra de progresso (1.3.5). */
@Composable
private fun ContinueWatchingCard(item: TrackerItem, onClick: () -> Unit, isLoading: Boolean = false) {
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
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Próximo: EP ${item.watched.toInt() + 1}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.total > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (item.watched / item.total).coerceIn(0f, 1f) },
                        color = Primary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "EP ${item.watched.toInt()}/${item.total}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isLoading) {
                CircularProgressIndicator(color = Primary, modifier = Modifier.size(24.dp))
            } else {
                IconButton(onClick = onClick) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Continuar assistindo ${item.title}")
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
                    color = MaterialTheme.colorScheme.onSurface,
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
