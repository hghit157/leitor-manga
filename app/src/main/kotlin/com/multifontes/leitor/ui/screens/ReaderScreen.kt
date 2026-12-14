package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.pointer.pointerInput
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
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.WorkStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Leitor vertical de mangá/manhwa.
//
// Limites documentados:
// - Zoom: por toque duplo (alterna 1x ↔ 2x) em cada página, em vez de pinça.
//   A pinça (Modifier.transformable) brigaria com o scroll vertical do
//   LazyColumn; o toque duplo é simples, previsível e não quebra a rolagem.
//   O zoom é por página: ao trocar de página, a escala volta para 1x.
// - O progresso é salvo a cada troca de página visível e ao sair da tela.

/** Estados possíveis da tela do leitor. */
sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Error(val message: String) : ReaderUiState
    data class Loaded(val pages: List<String>, val resumePage: Int) : ReaderUiState
}

/** ViewModel interno do leitor: carrega as páginas e cuida do progresso. */
internal class ReaderViewModel(
    private val repository: LibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    // Obra e capítulo vindos da navegação (WorkStore é o contrato com as outras telas).
    var work: Work? = WorkStore.work
        private set
    var chapter: Chapter? = WorkStore.currentChapter
        private set

    init {
        loadCurrentChapter()
    }

    /** Carrega o capítulo atual do WorkStore. */
    fun loadCurrentChapter() {
        val chapter = chapter ?: run {
            _uiState.value = ReaderUiState.Error("Nenhum capítulo selecionado.")
            return
        }
        loadChapter(chapter)
    }

    /** Carrega um capítulo qualquer (usado pelos botões anterior/próximo). */
    fun loadChapter(newChapter: Chapter) {
        chapter = newChapter
        WorkStore.currentChapter = newChapter
        _currentPage.value = 0
        viewModelScope.launch {
            _uiState.value = ReaderUiState.Loading
            try {
                // Escolhe a fonte pelo chapter.source, conforme o contrato.
                val source = when (newChapter.source) {
                    SourceId.MANGAFLIX -> Sources.mangaFlix
                    SourceId.MANHASTRO -> Sources.manhastro
                    SourceId.ANIME -> error("Capítulos de anime não abrem no leitor de mangá.")
                }
                val pages = source.pages(newChapter)
                if (pages.isEmpty()) {
                    _uiState.value = ReaderUiState.Error("Nenhuma página encontrada neste capítulo.")
                    return@launch
                }
                // Retoma de onde parou, se houver progresso salvo.
                val resumePage = work?.let { w ->
                    val workKey = "${w.source.name}:${w.id}"
                    repository.getProgress(workKey)?.pageIndex
                        ?.coerceIn(0, pages.size - 1)
                } ?: 0
                _currentPage.value = resumePage
                _uiState.value = ReaderUiState.Loaded(pages, resumePage)
            } catch (e: Exception) {
                _uiState.value = ReaderUiState.Error(
                    "Não foi possível carregar o capítulo: ${e.message ?: "erro desconhecido"}",
                )
            }
        }
    }

    /** Chamado quando a página visível muda; atualiza o contador e salva o progresso. */
    fun onPageVisible(pageIndex: Int, totalPages: Int) {
        if (_currentPage.value == pageIndex) return
        _currentPage.value = pageIndex
        saveProgress(pageIndex, totalPages)
    }

    /** Salva a página atual como progresso da obra. */
    fun saveProgress(pageIndex: Int, totalPages: Int) {
        val work = work ?: return
        val chapter = chapter ?: return
        if (totalPages <= 0) return
        viewModelScope.launch {
            runCatching {
                repository.saveProgress(work, chapter, pageIndex.coerceIn(0, totalPages - 1), totalPages)
            }
        }
    }

    /** Capítulo anterior na lista (por número), se existir. */
    fun previousChapter(): Chapter? {
        val current = chapter ?: return null
        return WorkStore.chapters
            .sortedBy { it.number }
            .lastOrNull { it.number < current.number }
    }

    /** Próximo capítulo na lista (por número), se existir. */
    fun nextChapter(): Chapter? {
        val current = chapter ?: return null
        return WorkStore.chapters
            .sortedBy { it.number }
            .firstOrNull { it.number > current.number }
    }
}

@Composable
fun ReaderScreen(navController: NavController, repository: LibraryRepository) {
    // Factory simples porque o ViewModel precisa do repositório.
    val viewModel: ReaderViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ReaderViewModel(repository) as T
            }
        },
    )
    val uiState by viewModel.uiState.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val listState = rememberLazyListState()

    // Mostra/esconde as barras superior e inferior com um toque na tela.
    var barsVisible by remember { mutableStateOf(true) }

    // Ao sair da tela, salva a última página lida.
    DisposableEffect(Unit) {
        onDispose {
            val state = viewModel.uiState.value
            if (state is ReaderUiState.Loaded) {
                viewModel.saveProgress(viewModel.currentPage.value, state.pages.size)
            }
        }
    }

    // Quando as páginas carregam, rola até a página salva.
    LaunchedEffect(uiState) {
        val state = uiState
        if (state is ReaderUiState.Loaded && state.resumePage > 0) {
            listState.scrollToItem(state.resumePage)
        }
    }

    // Observa a página visível e avisa o ViewModel (que salva o progresso).
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            val state = viewModel.uiState.value
            if (state is ReaderUiState.Loaded && state.pages.isNotEmpty()) {
                viewModel.onPageVisible(index.coerceIn(0, state.pages.size - 1), state.pages.size)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when (val state = uiState) {
            ReaderUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = Color.White)
                    Text(
                        text = "Carregando capítulo...",
                        color = Color.White,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }

            is ReaderUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(text = state.message, color = Color.White)
                    Button(
                        onClick = { viewModel.loadCurrentChapter() },
                        modifier = Modifier.padding(top = 16.dp),
                    ) {
                        Text(text = "Tentar de novo")
                    }
                    Button(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Text(text = "Voltar")
                    }
                }
            }

            is ReaderUiState.Loaded -> {
                val pages = state.pages
                val totalPages = pages.size

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(pages, key = { _, url -> url }) { index, pageUrl ->
                        // Zoom por página: toque duplo alterna 1x ↔ 2x.
                        // O estado vive dentro do item, então some ao trocar de página.
                        var scale by remember { mutableFloatStateOf(1f) }
                        AsyncImage(
                            model = pageUrl,
                            contentDescription = "Página ${index + 1}",
                            contentScale = ContentScale.FillWidth,
                            placeholder = ColorPainter(Color(0xFF1A1A1A)),
                            error = ColorPainter(Color(0xFF1A1A1A)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = { barsVisible = !barsVisible },
                                        onDoubleTap = { scale = if (scale == 1f) 2f else 1f },
                                    )
                                },
                        )
                    }
                }

                // Barra superior: voltar + título do capítulo + contador.
                if (barsVisible) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = Color.White,
                            )
                        }
                        Text(
                            text = chapterTitle(viewModel.chapter),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${currentPage + 1}/$totalPages",
                            color = Color.White,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    }
                }

                // Barra inferior: slider + anterior/próximo capítulo.
                if (barsVisible) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Slider(
                            value = currentPage.toFloat(),
                            onValueChange = { value ->
                                // Pular para a página arrastada no slider.
                                viewModel.onPageVisible(value.toInt(), totalPages)
                            },
                            onValueChangeFinished = {
                                // O scroll real acontece aqui, fora do arraste.
                                // (Feito via LaunchedEffect abaixo pelo currentPage.)
                            },
                            valueRange = 0f..(totalPages - 1).coerceAtLeast(0).toFloat(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val prev = viewModel.previousChapter()
                            val next = viewModel.nextChapter()
                            IconButton(
                                onClick = { prev?.let { viewModel.loadChapter(it) } },
                                enabled = prev != null,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronLeft,
                                    contentDescription = "Capítulo anterior",
                                    tint = Color.White,
                                )
                            }
                            Text(
                                text = "Página ${currentPage + 1} de $totalPages",
                                color = Color.White,
                            )
                            IconButton(
                                onClick = { next?.let { viewModel.loadChapter(it) } },
                                enabled = next != null,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "Próximo capítulo",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                } else {
                    // Indicador flutuante quando as barras estão escondidas.
                    Text(
                        text = "Página ${currentPage + 1} de $totalPages",
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .background(Color.Black.copy(alpha = 0.6f), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                // Rola até a página escolhida no slider.
                LaunchedEffect(currentPage) {
                    if (listState.firstVisibleItemIndex != currentPage) {
                        listState.scrollToItem(currentPage)
                    }
                }
            }
        }
    }
}

/** Título exibido na barra superior: "Capítulo N — nome" ou só o nome/número. */
private fun chapterTitle(chapter: Chapter?): String {
    if (chapter == null) return "Leitor"
    val name = chapter.name.takeIf { it.isNotBlank() }
    return if (name != null) "Capítulo ${chapter.number} — $name" else "Capítulo ${chapter.number}"
}
