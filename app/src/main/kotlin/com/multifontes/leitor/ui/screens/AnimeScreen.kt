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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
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

/**
 * Teal da identidade da tela Anime (variante C, 1.3.7): fundo azul-marinho
 * escuro do tema + teal. `val` simples (não constante): Color() não é
 * expressão constante e declará-la como constante quebra o build.
 */
private val AnimeTeal = Color(0xFF14B8A6)

/**
 * Tela Anime — variante C (Ousada, 1.3.7): topo com busca e avatar, hero em
 * carrossel, abas do tracker, "Meus animes", faixa da semana, chips de tema
 * e grade "Atualizados hoje". Fonte AnimeFire; géneros em português.
 * A bottom nav é a partilhada do NavGraph — não é desenhada aqui.
 */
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
    // Tracker por chave, para o hero saber se a obra já está acompanhada.
    val trackerByKey = remember(state.tracker) {
        state.tracker.associateBy { it.workKey }
    }

    val popular = filtered(state.popular)
    val latest = filtered(state.latest)
    // Hero: em alta; se o filtro esvaziar o popular, cai para os atualizados.
    val heroWorks = (if (popular.isNotEmpty()) popular else latest).take(5)
    val heroPagerState = rememberPagerState(pageCount = { heroWorks.size })

    Column(modifier = Modifier.fillMaxSize()) {
        // Topo: título + busca + avatar (decorativo, sem perfil no app).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Animes",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { navController.navigate(Routes.SEARCH) }) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = "Buscar animes",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(2.dp, AnimeTeal, CircleShape)
                    .background(Surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    tint = AnimeTeal,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AnimeTeal)
                }
            }
            state.error != null -> {
                // Local val: `state.error` é propriedade delegada (`by`) —
                // smart cast não vale nela; o val local é que é seguro.
                val errorMessage = state.error ?: "Erro ao carregar."
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.load() }) { Text("Tentar de novo") }
                }
            }
            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // Hero em carrossel: arte grande, título, próximo episódio
                    // real (quando acompanhado) e botão circular teal de play.
                    if (heroWorks.isNotEmpty()) {
                        item {
                            HorizontalPager(
                                state = heroPagerState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(232.dp)
                                    .padding(horizontal = 16.dp)
                            ) { page ->
                                val work = heroWorks[page]
                                val tracked = trackerByKey[work.workKey()]
                                HeroCard(
                                    work = work,
                                    subtitle = heroSubtitle(work, tracked),
                                    isLoading = isContinuing,
                                    onPlay = {
                                        if (tracked != null) openNextEpisode(tracked) else openWork(work)
                                    },
                                    onClick = { openWork(work) }
                                )
                            }
                        }
                        // Bolinhas de paginação por baixo do hero.
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                repeat(heroWorks.size) { index ->
                                    val isCurrent = index == heroPagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .size(if (isCurrent) 10.dp else 8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCurrent) AnimeTeal
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                            )
                                    )
                                }
                            }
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

                    // Abas do tracker: Assistindo / Concluídos / Quero ver.
                    if (state.tracker.isNotEmpty() || state.wantToSee.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                TrackerFilter.entries.forEach { filter ->
                                    val selected = state.trackerFilter == filter
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { viewModel.selectTrackerFilter(filter) }
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) AnimeTeal
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(56.dp)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(if (selected) AnimeTeal else Color.Transparent)
                                        )
                                    }
                                }
                            }
                        }

                        // "Meus animes": cartões com capa, título e barra de progresso.
                        item { SectionHeader(title = "Meus animes") }
                        if (filteredTracker.isNotEmpty()) {
                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filteredTracker) { item ->
                                        TrackerMiniCard(
                                            item = item,
                                            onClick = { openTrackerItem(item) },
                                            onAdjust = { delta -> viewModel.adjustEpisode(item, delta) }
                                        )
                                    }
                                }
                            }
                        } else {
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

                    // Faixa da semana: a API não devolve dia de lançamento, por
                    // isso o rótulo é "Esta semana" com a contagem real de
                    // atualizados — não "SÁB", que seria inventado.
                    if (latest.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Surface)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.padding(end = 12.dp)) {
                                    Text(
                                        text = "Esta semana",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = AnimeTeal
                                    )
                                    Text(
                                        text = "${latest.size} lançamentos",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LazyRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(latest.take(9)) { work ->
                                        AsyncImage(
                                            model = work.coverUrl,
                                            contentDescription = "Capa de ${work.title}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(SurfaceVariant)
                                                .clickable { openWork(work) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Chips de tema/género (em português).
                    if (genres.isNotEmpty()) {
                        item { SectionHeader(title = "Temas") }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    ThemeChip(
                                        label = "Todos",
                                        selected = selectedGenre == null,
                                        onClick = { viewModel.selectGenre(null) }
                                    )
                                }
                                items(genres) { genre ->
                                    ThemeChip(
                                        label = translateAnimeGenre(genre),
                                        selected = selectedGenre == genre,
                                        onClick = { viewModel.selectGenre(genre) }
                                    )
                                }
                            }
                        }
                    }

                    // "Atualizados hoje": grade de 2 colunas com cartões grandes e selo NOVO.
                    if (latest.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = if (selectedGenrePt == null) "Atualizados hoje" else "Atualizados hoje — $selectedGenrePt"
                            )
                        }
                        items(latest.chunked(2)) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                row.forEach { work ->
                                    AnimeGridCard(
                                        work = work,
                                        onClick = { openWork(work) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                // Completa a linha quando só há 1 obra.
                                repeat(2 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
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

/**
 * Legenda do hero: próximo episódio real quando o anime está acompanhado;
 * senão os géneros (em português) ou o estado. A API não devolve dia de
 * lançamento, por isso não há "Lança sábado" inventado.
 */
private fun heroSubtitle(work: Work, tracked: TrackerItem?): String {
    if (tracked != null) return "Próximo: EP ${tracked.watched.toInt() + 1}"
    val genreText = work.genres.take(3).joinToString(" · ") { translateAnimeGenre(it) }
    if (genreText.isNotBlank()) return genreText
    return work.status.ifBlank { "AnimeFire" }
}

/** Hero do carrossel: arte grande com gradiente, título, legenda e play teal. */
@Composable
private fun HeroCard(
    work: Work,
    subtitle: String,
    isLoading: Boolean,
    onPlay: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = work.coverUrl,
                contentDescription = "Capa de ${work.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .background(SurfaceVariant)
            )
            // Gradiente na base para o título respirar sobre a arte.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xE60D0D17))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 16.dp, end = 88.dp)
            ) {
                Text(
                    text = work.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isLoading) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .size(56.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(AnimeTeal)
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Assistir ${work.title}",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

/** Cartão do tracker ("Meus animes"): capa, título, barra de progresso e −/+. */
@Composable
private fun TrackerMiniCard(item: TrackerItem, onClick: () -> Unit, onAdjust: (Float) -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = Modifier
            .width(150.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            AsyncImage(
                model = item.coverUrl,
                contentDescription = "Capa de ${item.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceVariant)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (item.total > 0) {
                LinearProgressIndicator(
                    progress = { (item.watched / item.total).coerceIn(0f, 1f) },
                    color = AnimeTeal,
                    trackColor = SurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (item.total > 0) {
                        "EP ${item.watched.toInt()}/${item.total}"
                    } else {
                        "EP ${item.watched.toInt()}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onAdjust(-1f) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Filled.Remove,
                        contentDescription = "Um episódio a menos",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onAdjust(1f) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Um episódio a mais",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/** Chip de tema: teal cheio quando selecionado, contorno teal quando não. */
@Composable
private fun ThemeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (selected) {
                    Modifier.background(AnimeTeal)
                } else {
                    Modifier.border(1.dp, AnimeTeal, RoundedCornerShape(16.dp))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Cartão grande da grade "Atualizados hoje": capa com selo NOVO e título. */
@Composable
private fun AnimeGridCard(work: Work, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        Box {
            AsyncImage(
                model = work.coverUrl,
                contentDescription = "Capa de ${work.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceVariant)
            )
            Text(
                text = "NOVO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AnimeTeal)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = work.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
