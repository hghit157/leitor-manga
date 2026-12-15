package com.multifontes.leitor.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.content.Context
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.multifontes.leitor.R
import com.multifontes.leitor.data.api.Sources
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.db.DownloadedChapterEntity
import com.multifontes.leitor.db.FavoriteEntity
import com.multifontes.leitor.db.HistoryEntity
import com.multifontes.leitor.db.ProgressEntity
import com.multifontes.leitor.db.genreList
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.Routes
import com.multifontes.leitor.ui.nav.WorkStore
import com.multifontes.leitor.ui.nav.workKey
import com.multifontes.leitor.ui.theme.Accent
import com.multifontes.leitor.ui.theme.Primary
import com.multifontes.leitor.ui.theme.Secondary
import com.multifontes.leitor.ui.theme.Surface
import com.multifontes.leitor.ui.theme.SurfaceVariant
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

data class HomeUiState(
    val isLoading: Boolean = true,
    val mangaFlixPopular: List<Work> = emptyList(),
    val manhastroPopular: List<Work> = emptyList(),
    val latest: List<Work> = emptyList(),
    val continuing: List<ProgressEntity> = emptyList(),
    val historyByKey: Map<String, HistoryEntity> = emptyMap(),
    /** Favoritos (para Recomendados e Estatísticas) e progresso completo (Estatísticas). */
    val favorites: List<FavoriteEntity> = emptyList(),
    val allProgress: List<ProgressEntity> = emptyList(),
    val downloads: List<DownloadedChapterEntity> = emptyList(),
    val error: String? = null
)

/**
 * true quando o progresso é de anime. Só ANIMEFIRE (1.3.6): a fonte antiga saiu.
 */
private fun isAnimeSource(source: String): Boolean =
    SourceId.fromName(source) == SourceId.ANIMEFIRE

/** Chave "filter" das preferências da Biblioteca — espelha a KEY_FILTER privada da LibraryScreen. */
private const val LIBRARY_FILTER_KEY = "filter"

class HomeViewModel(private val repository: LibraryRepository) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state = _state.asStateFlow()

    init {
        load()
        // Progresso e histórico chegam do Room e atualizam a secção "Continuar lendo".
        viewModelScope.launch {
            repository.recentProgress(10).collect { progress ->
                _state.update { it.copy(continuing = progress) }
            }
        }
        viewModelScope.launch {
            repository.history().collect { history ->
                _state.update { it.copy(historyByKey = history.associateBy { h -> h.workKey }) }
            }
        }
        viewModelScope.launch {
            repository.favorites().collect { favorites ->
                _state.update { it.copy(favorites = favorites) }
            }
        }
        viewModelScope.launch {
            repository.progress().collect { progress ->
                _state.update { it.copy(allProgress = progress) }
            }
        }
        viewModelScope.launch {
            repository.downloads().collect { downloads ->
                _state.update { it.copy(downloads = downloads) }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                // Popular + lançamentos das duas fontes em paralelo.
                val flixPopular = async { Sources.mangaFlix.popular(1) }
                val manhastroPopular = async { Sources.manhastro.popular(1) }
                val flixLatest = async { Sources.mangaFlix.latest(1) }
                val manhastroLatest = async { Sources.manhastro.latest(1) }
                _state.update {
                    it.copy(
                        isLoading = false,
                        mangaFlixPopular = flixPopular.await(),
                        manhastroPopular = manhastroPopular.await(),
                        latest = (flixLatest.await() + manhastroLatest.await())
                            .distinctBy { w -> w.workKey() }
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = "Não foi possível carregar. Verifique a conexão.") }
            }
        }
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Bom dia"
    in 12..17 -> "Boa tarde"
    else -> "Boa noite"
}

@Composable
fun HomeScreen(navController: NavController, repository: LibraryRepository) {
    val factory = remember(repository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(repository) as T
        }
    }
    val viewModel: HomeViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var showStats by remember { mutableStateOf(false) }

    fun openWork(work: Work) {
        WorkStore.work = work
        WorkStore.chapters = emptyList()
        WorkStore.episodes = emptyList()
        navController.navigate(Routes.DETAILS)
    }

    /**
     * Abre a Biblioteca já com um filtro aplicado: a LibraryScreen lê as
     * preferências "library_prefs" ao abrir (mesmo mecanismo que a
     * DetailsScreen usa para o género pedido). filterName null = não mexe
     * no filtro guardado.
     */
    fun openLibrary(filterName: String?, expandFilters: Boolean) {
        val prefs = context.getSharedPreferences(LIBRARY_PREFS, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        if (filterName != null) editor.putString(LIBRARY_FILTER_KEY, filterName)
        editor.putBoolean(KEY_FILTERS_EXPANDED, expandFilters)
        editor.apply()
        navController.navigate(Routes.LIBRARY)
    }

    // Recomendados: populares com géneros em comum com os favoritos; sem
    // favoritos (ou sem géneros guardados), os populares da outra fonte
    // (Manhastro). Sem selo de nota — o modelo Work não tem avaliação.
    val recommended = remember(state.mangaFlixPopular, state.manhastroPopular, state.favorites) {
        val allPopular = (state.mangaFlixPopular + state.manhastroPopular)
            .distinctBy { w -> w.workKey() }
        val favoriteKeys = state.favorites.map { it.workKey }.toSet()
        val favoriteGenres = state.favorites.flatMap { it.genreList() }
            .map { it.lowercase() }.toSet()
        val byGenre = if (favoriteGenres.isNotEmpty()) {
            allPopular.filter { work ->
                work.workKey() !in favoriteKeys &&
                    work.genres.any { genre -> genre.lowercase() in favoriteGenres }
            }
        } else {
            emptyList()
        }
        if (byGenre.isNotEmpty()) {
            byGenre.take(6)
        } else {
            state.manhastroPopular.filter { it.workKey() !in favoriteKeys }.take(6)
        }
    }
    // Total de capítulos conhecido por obra (favoritos), para a barra de
    // "Continuar lendo" ser capítulo/total em vez de página/capítulo.
    val totalChaptersByKey = remember(state.favorites) {
        state.favorites.associate { it.workKey to it.totalChapters }
    }

    if (showStats) {
        StatsDialog(
            favorites = state.favorites,
            allProgress = state.allProgress,
            downloads = state.downloads,
            onDismiss = { showStats = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Cartão "Sobre": discreto, com a Alice.
        item { AboutCard() }

        // Topo: saudação + nome do app estilizado.
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = greeting(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = buildAnnotatedString {
                        append("Otaku Life")
                        withStyle(SpanStyle(color = Secondary, fontWeight = FontWeight.ExtraBold)) {
                            append(".")
                        }
                    },
                    style = MaterialTheme.typography.displayMedium
                )
                Text(
                    text = "Mangás, manhwas e animes num só lugar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            state.isLoading -> {
                item { HomeShimmer() }
            }
            state.error != null -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = state.error ?: "Erro ao carregar.")
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { viewModel.load() }) { Text("Tentar de novo") }
                    }
                }
            }
            else -> {
                // Continuar lendo.
                if (state.continuing.isNotEmpty()) {
                    item { SectionHeader(title = "Continuar lendo") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.continuing) { progress ->
                                ContinueCard(
                                    progress = progress,
                                    history = state.historyByKey[progress.workKey],
                                    totalChapters = totalChaptersByKey[progress.workKey] ?: 0
                                ) {
                                    // Abre os detalhes; de lá o botão "Continuar" retoma o capítulo.
                                    val hist = state.historyByKey[progress.workKey]
                                    if (hist != null) {
                                        openWork(
                                            Work(
                                                id = hist.workKey.substringAfter(":"),
                                                source = SourceId.fromName(hist.source),
                                                title = hist.title,
                                                coverUrl = hist.coverUrl,
                                                description = "",
                                                genres = emptyList(),
                                                status = "",
                                                detailUrl = hist.detailUrl,
                                                extraInfo = ""
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Destaque: primeira obra popular do MangaFlix, em card grande.
                val highlight = state.mangaFlixPopular.firstOrNull()
                if (highlight != null) {
                    item { SectionHeader(title = "Destaque") }
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { openWork(highlight) }
                        ) {
                            Box {
                                AsyncImage(
                                    model = highlight.coverUrl,
                                    contentDescription = "Capa de ${highlight.title}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .background(SurfaceVariant)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color(0xCC0D0D17),
                                                    Color(0xFF0D0D17)
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        text = "EM DESTAQUE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Accent
                                    )
                                    Text(
                                        text = highlight.title,
                                        style = MaterialTheme.typography.headlineMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (highlight.genres.isNotEmpty()) {
                                        Text(
                                            text = highlight.genres.take(3).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Atalhos rápidos: botões reais para a Biblioteca.
                // Downloads abre-a com o filtro "Só baixados"; Categorias
                // abre-a com a secção de filtros expandida; Histórico não
                // tem deep-link (a aba é estado local da LibraryScreen),
                // por isso abre a Biblioteca normal; Estatísticas abre o
                // diálogo com as contagens reais do repositório.
                item { SectionHeader(title = "Atalhos rápidos") }
                item {
                    QuickShortcuts(
                        onDownloads = { openLibrary("DOWNLOADED", true) },
                        onHistory = { navController.navigate(Routes.LIBRARY) },
                        onCategories = { openLibrary(null, true) },
                        onStats = { showStats = true }
                    )
                }

                // Populares por fonte.
                if (state.mangaFlixPopular.isNotEmpty()) {
                    item { SectionHeader(title = "Populares no MangaFlix") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.mangaFlixPopular) { work ->
                                WorkCard(work = work, onClick = { openWork(work) }, modifier = Modifier.width(120.dp))
                            }
                        }
                    }
                }
                if (state.manhastroPopular.isNotEmpty()) {
                    item { SectionHeader(title = "Populares no Manhastro") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.manhastroPopular) { work ->
                                WorkCard(work = work, onClick = { openWork(work) }, modifier = Modifier.width(120.dp))
                            }
                        }
                    }
                }

                // Atualizações: os itens de "Lançamentos" já carregados,
                // com selo NOVO por cima da capa.
                if (state.latest.isNotEmpty()) {
                    item { SectionHeader(title = "Atualizações") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.latest) { work ->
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

                // Recomendados: sem selo de nota/estrelas — não há dados
                // de avaliação no modelo Work.
                if (recommended.isNotEmpty()) {
                    item { SectionHeader(title = "Recomendados para você") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(recommended) { work ->
                                WorkCard(work = work, onClick = { openWork(work) }, modifier = Modifier.width(120.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Cartão "Sobre" discreto no topo da Home: imagem da Alice, nome do app e versão. */
@Composable
private fun AboutCard() {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.alice_full),
                contentDescription = "Alice",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceVariant)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Otaku Life",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Versão 1.3.5",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Card horizontal de "Continuar lendo": capa, capítulo/episódio e barra
 * de progresso capítulo/total (quando o total é conhecido; sem total,
 * mostra só o capítulo atual, sem barra). Tempo restante estimado:
 * páginas restantes × 20 s; para anime mostra o próximo episódio.
 */
@Composable
private fun ContinueCard(
    progress: ProgressEntity,
    history: HistoryEntity?,
    totalChapters: Int,
    onClick: () -> Unit
) {
    val isAnime = isAnimeSource(progress.source)
    val chapterNumber = progress.chapterNumber
    // Total conhecido: capítulos (mangá) ou episódios (anime, totalPages).
    val totalKnown = if (isAnime) progress.totalPages else totalChapters
    val fraction = if (totalKnown > 0) {
        (chapterNumber / totalKnown.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    // Páginas restantes: o resto do capítulo atual + os capítulos que
    // faltam, estimados com as páginas do capítulo atual (totalPages).
    // 20 s por página; arredondado para minutos, mínimo 1.
    val remainingText: String? = if (isAnime) {
        null
    } else if (totalChapters > 0 && progress.totalPages > 0) {
        val pagesLeft = (totalChapters - chapterNumber) * progress.totalPages +
            (progress.totalPages - progress.pageIndex - 1)
        val minutes = ((pagesLeft * 20) / 60f).roundToInt().coerceAtLeast(1)
        "~$minutes min restantes"
    } else {
        null
    }
    val bottomText = when {
        isAnime -> {
            if (progress.totalPages > 0 && chapterNumber >= progress.totalPages) {
                "Concluído"
            } else {
                "Próximo: EP ${chapterNumber.toInt() + 1}"
            }
        }
        totalKnown > 0 -> {
            val percent = (fraction * 100).toInt()
            val time = remainingText
            if (time != null) "$percent% · $time" else "$percent%"
        }
        else -> null
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = Modifier
            .width(300.dp)
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = history?.coverUrl,
                contentDescription = "Capa de ${history?.title ?: "obra"}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 64.dp, height = 88.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceVariant)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = history?.title ?: progress.workKey,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isAnime) {
                        if (progress.totalPages > 0) {
                            "Episódio ${chapterNumber.toInt()} de ${progress.totalPages}"
                        } else {
                            "Episódio ${chapterNumber.toInt()}"
                        }
                    } else if (totalChapters > 0) {
                        "Cap. ${chapterNumber.toInt()} de $totalChapters — ${progress.chapterName}"
                    } else {
                        "Cap. ${chapterNumber.toInt()} — ${progress.chapterName}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (totalKnown > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = Primary,
                        trackColor = SurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val bottom = bottomText
                if (bottom != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bottom,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Linha de atalhos rápidos (Downloads, Histórico, Categorias, Estatísticas). */
@Composable
private fun QuickShortcuts(
    onDownloads: () -> Unit,
    onHistory: () -> Unit,
    onCategories: () -> Unit,
    onStats: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        QuickShortcutButton(icon = Icons.Filled.Download, label = "Downloads", onClick = onDownloads)
        QuickShortcutButton(icon = Icons.Filled.History, label = "Histórico", onClick = onHistory)
        QuickShortcutButton(icon = Icons.Filled.GridView, label = "Categorias", onClick = onCategories)
        QuickShortcutButton(icon = Icons.Filled.BarChart, label = "Estatísticas", onClick = onStats)
    }
}

@Composable
private fun QuickShortcutButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Primary)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall)
    }
}

/** true quando o favorito está concluído: último capítulo/episódio lido chegou ao total conhecido. */
private fun isWorkCompleted(favorite: FavoriteEntity, progress: ProgressEntity?): Boolean {
    val current = progress ?: return false
    return if (isAnimeSource(favorite.source)) {
        current.totalPages > 0 && current.chapterNumber >= current.totalPages
    } else {
        favorite.totalChapters > 0 && current.chapterNumber >= favorite.totalChapters
    }
}

/** Diálogo de estatísticas com contagens reais do repositório. */
@Composable
private fun StatsDialog(
    favorites: List<FavoriteEntity>,
    allProgress: List<ProgressEntity>,
    downloads: List<DownloadedChapterEntity>,
    onDismiss: () -> Unit
) {
    val progressByKey = remember(allProgress) {
        allProgress.associateBy { it.workKey }
    }
    val completed = favorites.count { favorite -> isWorkCompleted(favorite, progressByKey[favorite.workKey]) }
    val reading = favorites.count { favorite -> progressByKey.containsKey(favorite.workKey) } - completed
    val notStarted = favorites.size - reading - completed
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        },
        title = { Text("Estatísticas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Favoritos: ${favorites.size}")
                Text("Lendo: $reading")
                Text("Concluídos: $completed")
                Text("Não iniciados: $notStarted")
                Text("Capítulos baixados: ${downloads.size}")
            }
        }
    )
}

/** Shimmer simples: blocos com cor pulsando enquanto carrega. */
@Composable
private fun HomeShimmer() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    Column(modifier = Modifier.padding(16.dp)) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(SurfaceVariant.copy(alpha = alpha))
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        CircularProgressIndicator(color = Primary, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}
