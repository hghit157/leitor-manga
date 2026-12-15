package com.multifontes.leitor.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.multifontes.leitor.ui.theme.Primary
import com.multifontes.leitor.ui.theme.Surface
import com.multifontes.leitor.ui.theme.SurfaceVariant
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Verde-água do mockup da Início (botão do destaque, barras de progresso, "Ver tudo"). */
private val Teal = Color(0xFF14B8A6)

data class HomeUiState(
    val isLoading: Boolean = true,
    val mangaFlixPopular: List<Work> = emptyList(),
    val manhastroPopular: List<Work> = emptyList(),
    val latest: List<Work> = emptyList(),
    val continuing: List<ProgressEntity> = emptyList(),
    val historyByKey: Map<String, HistoryEntity> = emptyMap(),
    /** Favoritos (para Recomendados, Em andamento e Estatísticas) e progresso completo (Estatísticas). */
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

/** "457.0" → "457", "52.5" fica "52.5" (mesma regra da DetailsScreen). */
private fun formatChapterNumber(number: Float): String =
    if (number == number.toInt().toFloat()) number.toInt().toString() else number.toString()

/**
 * Fração lida de um progresso: capítulo atual / total conhecido
 * (total de capítulos do favorito, ou totalPages para anime).
 * 0f quando o total é desconhecido.
 */
private fun progressFraction(progress: ProgressEntity, totalChapters: Int): Float {
    val totalKnown = if (isAnimeSource(progress.source)) progress.totalPages else totalChapters
    return if (totalKnown > 0) {
        (progress.chapterNumber / totalKnown.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
}

private fun FavoriteEntity.toWork(): Work = Work(
    id = workKey.substringAfter(":"),
    source = SourceId.fromName(source),
    title = title,
    coverUrl = coverUrl,
    description = "",
    genres = emptyList(),
    status = "",
    detailUrl = "",
    extraInfo = "",
    totalChapters = totalChapters
)

/**
 * Início variante C — "Ousada" (1.3.7, mockup aprovado): título "Início" +
 * sino + avatar; hero "EM DESTAQUE" com a arte em cima e título/géneros +
 * botão teal "Continuar lendo" no painel de baixo; "Continuar lendo" em
 * cartões horizontais de largura total (capa à esquerda, "Cap. N, X%" +
 * barra de progresso); "Populares no MangaFlix" em 3 capas grandes;
 * "Em andamento" em 3 mini-cartões com título, % e barra; "Recomendados
 * para você" em 3 capas grandes com o título sobre a capa. Sem selo de
 * nota/estrelas nos Recomendados — o modelo Work não tem avaliação (1.3.5).
 * A bottom nav vive no NavGraph, fora deste ficheiro.
 */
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

    fun openWork(work: Work) {
        WorkStore.work = work
        WorkStore.chapters = emptyList()
        WorkStore.episodes = emptyList()
        navController.navigate(Routes.DETAILS)
    }

    fun openHistoryWork(progress: ProgressEntity) {
        val hist = state.historyByKey[progress.workKey] ?: return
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
            byGenre.take(3)
        } else {
            state.manhastroPopular.filter { it.workKey() !in favoriteKeys }.take(3)
        }
    }
    // Total de capítulos conhecido por obra (favoritos), para as barras de
    // "Continuar lendo" e "Em andamento" serem capítulo/total.
    val totalChaptersByKey = remember(state.favorites) {
        state.favorites.associate { it.workKey to it.totalChapters }
    }
    val progressByKey = remember(state.allProgress) {
        state.allProgress.associateBy { it.workKey }
    }
    // Em andamento: favoritos com progresso, ainda não concluídos, os mais
    // recentes primeiro (3, como no mockup).
    val inProgress = remember(state.favorites, state.allProgress) {
        state.favorites.mapNotNull { favorite ->
            val progress = progressByKey[favorite.workKey] ?: return@mapNotNull null
            if (isWorkCompleted(favorite, progress)) null else favorite to progress
        }.sortedByDescending { (_, progress) -> progress.updatedAt }.take(3)
    }
    // Continuar lendo: só os 3 primeiros com capa/título no histórico.
    val continuingTop = remember(state.continuing, state.historyByKey) {
        state.continuing.filter { state.historyByKey.containsKey(it.workKey) }.take(3)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Topo: "Início" + sino + avatar (a foto é a capa do app).
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Início",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                // Sino: não há sistema de notificações; abre a Biblioteca
                // (histórico/atividade). Avatar abre os Ajustes.
                IconButton(onClick = { navController.navigate(Routes.LIBRARY) }) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = "Notificações",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(2.dp, Teal, CircleShape)
                        .clickable { navController.navigate(Routes.SETTINGS) }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.alice_full),
                        contentDescription = "Perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Teal)
                            .border(1.5.dp, Surface, CircleShape)
                    )
                }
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
                // Destaque (variante C): arte grande em cima com o selo
                // "EM DESTAQUE"; em baixo, título + géneros à esquerda e
                // o botão teal "Continuar lendo" à direita.
                val highlight = state.mangaFlixPopular.firstOrNull()
                if (highlight != null) {
                    item {
                        HeroCard(
                            work = highlight,
                            onClick = { openWork(highlight) }
                        )
                    }
                }

                // Continuar lendo: cartões horizontais de largura total
                // (capa à esquerda, "Cap. N, X%" + barra de progresso).
                if (continuingTop.isNotEmpty()) {
                    item {
                        HomeSectionHeader(
                            title = "Continuar lendo",
                            onSeeAll = { navController.navigate(Routes.LIBRARY) }
                        )
                    }
                    continuingTop.forEach { progress ->
                        item {
                            ContinueReadingRow(
                                progress = progress,
                                history = state.historyByKey[progress.workKey],
                                totalChapters = totalChaptersByKey[progress.workKey] ?: 0,
                                onClick = { openHistoryWork(progress) }
                            )
                        }
                    }
                }

                // Populares no MangaFlix: 3 capas grandes em fila, sem
                // texto por baixo (os títulos vêm na própria arte).
                if (state.mangaFlixPopular.isNotEmpty()) {
                    item {
                        HomeSectionHeader(
                            title = "Populares no MangaFlix",
                            onSeeAll = { navController.navigate(Routes.SEARCH) }
                        )
                    }
                    item {
                        CoverRow(
                            works = state.mangaFlixPopular.take(3),
                            onClick = { work -> openWork(work) }
                        )
                    }
                }

                // Em andamento: 3 mini-cartões com título, % e barra.
                if (inProgress.isNotEmpty()) {
                    item {
                        HomeSectionHeader(
                            title = "Em andamento",
                            onSeeAll = { navController.navigate(Routes.LIBRARY) }
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            inProgress.forEach { (favorite, progress) ->
                                InProgressMiniCard(
                                    favorite = favorite,
                                    progress = progress,
                                    onClick = { openWork(favorite.toWork()) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Recomendados: 3 capas grandes com o título sobre a capa.
                // Sem selo de nota — não há dados de avaliação no Work.
                if (recommended.isNotEmpty()) {
                    item {
                        HomeSectionHeader(
                            title = "Recomendados para você",
                            onSeeAll = { navController.navigate(Routes.SEARCH) }
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            recommended.forEach { work ->
                                RecommendedCard(
                                    work = work,
                                    onClick = { openWork(work) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Título de secção: título à esquerda, "Ver tudo ›" em teal à direita. */
@Composable
private fun HomeSectionHeader(
    title: String,
    onSeeAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (onSeeAll != null) {
            Text(
                text = "Ver tudo ›",
                style = MaterialTheme.typography.bodyMedium,
                color = Teal,
                modifier = Modifier.clickable(onClick = onSeeAll)
            )
        }
    }
}

/**
 * Hero da variante C: arte grande em cima com o selo "EM DESTAQUE" e,
 * em baixo, título + géneros à esquerda e o botão teal à direita.
 */
@Composable
private fun HeroCard(
    work: Work,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box {
                AsyncImage(
                    model = work.coverUrl,
                    contentDescription = "Capa de ${work.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(SurfaceVariant)
                )
                Text(
                    text = "EM DESTAQUE",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Teal,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = work.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (work.genres.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = work.genres.take(3).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Teal,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text("Continuar lendo")
                }
            }
        }
    }
}

/**
 * Cartão horizontal de "Continuar lendo" (variante C): capa à esquerda,
 * título, "Cap. N, X%" (ou "Ep. N, X%" para anime) e barra de progresso.
 */
@Composable
private fun ContinueReadingRow(
    progress: ProgressEntity,
    history: HistoryEntity?,
    totalChapters: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAnime = isAnimeSource(progress.source)
    val fraction = progressFraction(progress, totalChapters)
    val chapterLabel = if (isAnime) {
        "Ep. ${formatChapterNumber(progress.chapterNumber)}"
    } else {
        "Cap. ${formatChapterNumber(progress.chapterNumber)}"
    }
    val progressLabel = if (fraction > 0f) {
        "$chapterLabel, ${(fraction * 100).toInt()}%"
    } else {
        chapterLabel
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = history?.coverUrl,
                contentDescription = "Capa de ${history?.title ?: "obra"}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 96.dp, height = 64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceVariant)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = history?.title ?: progress.workKey,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (fraction > 0f) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = Teal,
                        trackColor = SurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/** Fila de 3 capas grandes, sem texto (variante C, "Populares no MangaFlix"). */
@Composable
private fun CoverRow(
    works: List<Work>,
    onClick: (Work) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        works.forEach { work ->
            AsyncImage(
                model = work.coverUrl,
                contentDescription = "Capa de ${work.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(1f)
                    .height(160.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceVariant)
                    .clickable { onClick(work) }
            )
        }
    }
}

/**
 * Mini-cartão de "Em andamento" (variante C): título, % e barra de
 * progresso. Sem miniatura — o mockup só a mostra num dos três cartões.
 */
@Composable
private fun InProgressMiniCard(
    favorite: FavoriteEntity,
    progress: ProgressEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAnime = isAnimeSource(favorite.source)
    val fraction = progressFraction(progress, favorite.totalChapters)
    val percentLabel = if (fraction > 0f) {
        "${(fraction * 100).toInt()}%"
    } else if (isAnime) {
        "Ep. ${formatChapterNumber(progress.chapterNumber)}"
    } else {
        "Cap. ${formatChapterNumber(progress.chapterNumber)}"
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = favorite.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(36.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = percentLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (fraction > 0f) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    color = Teal,
                    trackColor = SurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Cartão de "Recomendados" (variante C): capa grande com o título sobre
 * a parte de baixo. Sem selo de nota — o modelo Work não tem avaliação.
 */
@Composable
private fun RecommendedCard(
    work: Work,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(160.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceVariant)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = work.coverUrl,
            contentDescription = "Capa de ${work.title}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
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
        Text(
            text = work.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        )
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
