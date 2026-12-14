package com.multifontes.leitor.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.multifontes.leitor.db.HistoryEntity
import com.multifontes.leitor.db.ProgressEntity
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

data class HomeUiState(
    val isLoading: Boolean = true,
    val mangaFlixPopular: List<Work> = emptyList(),
    val manhastroPopular: List<Work> = emptyList(),
    val latest: List<Work> = emptyList(),
    val continuing: List<ProgressEntity> = emptyList(),
    val historyByKey: Map<String, HistoryEntity> = emptyMap(),
    val error: String? = null
)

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

    fun openWork(work: Work) {
        WorkStore.work = work
        WorkStore.chapters = emptyList()
        WorkStore.episodes = emptyList()
        navController.navigate(Routes.DETAILS)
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
                        append("Leitor")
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
                                ContinueCard(progress, state.historyByKey[progress.workKey]) {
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

                // Lançamentos (misto das duas fontes).
                if (state.latest.isNotEmpty()) {
                    item { SectionHeader(title = "Lançamentos") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.latest) { work ->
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
                    text = "Leitor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Versão 1.2.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Card horizontal de "Continuar lendo": capa, capítulo/episódio e barra de progresso. */
@Composable
private fun ContinueCard(
    progress: ProgressEntity,
    history: HistoryEntity?,
    onClick: () -> Unit
) {
    // Anime: o progresso é o episódio (chapterNumber) sobre o total de episódios.
    val isAnime = progress.source == SourceId.ANIME.name
    val fraction = if (isAnime) {
        if (progress.totalPages > 0) progress.chapterNumber / progress.totalPages.toFloat() else 0f
    } else if (progress.totalPages > 0) {
        (progress.pageIndex + 1).toFloat() / progress.totalPages.toFloat()
    } else 0f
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
                            "Episódio ${progress.chapterNumber.toInt()} de ${progress.totalPages}"
                        } else {
                            "Episódio ${progress.chapterNumber.toInt()}"
                        }
                    } else {
                        "Cap. ${progress.chapterNumber} — ${progress.chapterName}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    color = Primary,
                    trackColor = SurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isAnime) {
                        if (progress.totalPages > 0) {
                            "EP ${progress.chapterNumber.toInt()} de ${progress.totalPages}"
                        } else {
                            "EP ${progress.chapterNumber.toInt()}"
                        }
                    } else {
                        "Página ${progress.pageIndex + 1} de ${progress.totalPages}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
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
