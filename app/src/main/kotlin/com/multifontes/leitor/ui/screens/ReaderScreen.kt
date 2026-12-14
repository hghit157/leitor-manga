package com.multifontes.leitor.ui.screens

import android.app.Activity
import android.view.WindowManager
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.multifontes.leitor.data.downloads.DownloadManager
import com.multifontes.leitor.data.downloads.DownloadProvider
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.data.settings.ReadingDirection
import com.multifontes.leitor.data.settings.ReadingLayout
import com.multifontes.leitor.data.settings.SettingsStore
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.WorkStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Leitor de mangá/manhwa: vertical (rolagem contínua) ou paginado (uma página
// por vez, com HorizontalPager). A direção RTL inverte a ordem das páginas.
//
// Limites documentados:
// - Zoom: por toque duplo (alterna 1x ↔ 2x) em cada página, em vez de pinça.
//   A pinça (Modifier.transformable) brigaria com o scroll vertical do
//   LazyColumn; o toque duplo é simples, previsível e não quebra a rolagem.
//   O zoom é por página: ao trocar de página, a escala volta para 1x.
// - O progresso é salvo a cada troca de página visível e ao sair da tela.
// - A direção RTL só inverte a ordem das páginas no modo paginado; no modo
//   vertical a leitura continua de cima para baixo.

/** Estados possíveis da tela do leitor. */
sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Error(val message: String) : ReaderUiState
    data class Loaded(val pages: List<String>, val resumePage: Int) : ReaderUiState
}

/** Textos localizados usados pelo ViewModel (passados pela tela, que tem stringResource). */
data class ReaderStrings(
    val noChapterSelected: String,
    val noPagesFound: String,
    /** Formato com %1$s para a mensagem do erro. */
    val loadErrorFormat: String,
)

/** ViewModel interno do leitor: carrega as páginas e cuida do progresso. */
internal class ReaderViewModel(
    private val repository: LibraryRepository,
    private val strings: ReaderStrings,
    private val downloadManager: DownloadManager? = null,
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
            _uiState.value = ReaderUiState.Error(strings.noChapterSelected)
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
                // Offline-first (1.2.0): capítulo baixado carrega do disco, sem rede.
                // Sem download, vai à rede como antes.
                val localPages = work?.let { w ->
                    runCatching { downloadManager?.localPages(w, newChapter) }.getOrNull()
                }
                val pages = if (!localPages.isNullOrEmpty()) {
                    localPages
                } else {
                    // Escolhe a fonte pelo chapter.source, conforme o contrato.
                    val source = when (newChapter.source) {
                        SourceId.MANGAFLIX -> Sources.mangaFlix
                        SourceId.MANHASTRO -> Sources.manhastro
                        SourceId.VEGITOONS -> Sources.vegitoons
                        SourceId.IMPERIO_BRITANNIA -> Sources.imperioBritannia
                        SourceId.MANGAFIRE -> Sources.mangaFire
                        SourceId.GOLDENMANGA -> Sources.goldenManga
                        SourceId.ANIME -> error("Capítulos de anime não abrem no leitor de mangá.")
                    }
                    source.pages(newChapter)
                }
                if (pages.isEmpty()) {
                    _uiState.value = ReaderUiState.Error(strings.noPagesFound)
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
                    strings.loadErrorFormat.format(e.message ?: "erro desconhecido"),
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

/**
 * Converte índice real da página para o índice exibido no pager.
 * Com RTL, a primeira página exibida é a última do capítulo (e vice-versa).
 */
private fun realToDisplay(realIndex: Int, totalPages: Int, rtl: Boolean): Int =
    if (rtl) (totalPages - 1 - realIndex).coerceIn(0, totalPages - 1) else realIndex

/** Inverso de [realToDisplay]: a conversão é a mesma nos dois sentidos. */
private fun displayToReal(displayIndex: Int, totalPages: Int, rtl: Boolean): Int =
    realToDisplay(displayIndex, totalPages, rtl)

@Composable
fun ReaderScreen(
    navController: NavController,
    repository: LibraryRepository,
    settingsStore: SettingsStore,
) {
    val readerStrings = ReaderStrings(
        noChapterSelected = stringResource(R.string.reader_no_chapter),
        noPagesFound = stringResource(R.string.reader_no_pages),
        loadErrorFormat = stringResource(R.string.reader_load_error),
    )
    // Factory simples porque o ViewModel precisa do repositório.
    val context = LocalContext.current
    val downloadManager = remember(context) { DownloadProvider.get(context) }
    val viewModel: ReaderViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ReaderViewModel(repository, readerStrings, downloadManager) as T
            }
        },
    )
    val uiState by viewModel.uiState.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val settings by settingsStore.settings.collectAsState()
    val isPaged = settings.readingLayout == ReadingLayout.PAGED
    val isRtl = settings.readingDirection == ReadingDirection.RTL
    val listState = rememberLazyListState()
    val pagerState = rememberPagerState(
        pageCount = { (uiState as? ReaderUiState.Loaded)?.pages?.size ?: 0 },
    )

    // Mostra/esconde as barras superior e inferior com um toque na tela.
    var barsVisible by remember { mutableStateOf(true) }

    // Manter a tela ligada enquanto lê, se a opção estiver ativa.
    DisposableEffect(settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Ao sair da tela, salva a última página lida.
    DisposableEffect(Unit) {
        onDispose {
            val state = viewModel.uiState.value
            if (state is ReaderUiState.Loaded) {
                viewModel.saveProgress(viewModel.currentPage.value, state.pages.size)
            }
        }
    }

    // Quando as páginas carregam, vai até a página salva.
    LaunchedEffect(uiState, isPaged, isRtl) {
        val state = uiState
        if (state is ReaderUiState.Loaded && state.resumePage > 0) {
            if (isPaged) {
                pagerState.scrollToPage(realToDisplay(state.resumePage, state.pages.size, isRtl))
            } else {
                listState.scrollToItem(state.resumePage)
            }
        }
    }

    // Observa a página visível no modo vertical e avisa o ViewModel.
    if (!isPaged) {
        LaunchedEffect(listState) {
            snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
                val state = viewModel.uiState.value
                if (state is ReaderUiState.Loaded && state.pages.isNotEmpty()) {
                    viewModel.onPageVisible(index.coerceIn(0, state.pages.size - 1), state.pages.size)
                }
            }
        }
    }

    // Observa a página visível no modo paginado e avisa o ViewModel.
    if (isPaged) {
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.currentPage }.collect { displayIndex ->
                val state = viewModel.uiState.value
                if (state is ReaderUiState.Loaded && state.pages.isNotEmpty()) {
                    viewModel.onPageVisible(
                        displayToReal(displayIndex, state.pages.size, isRtl),
                        state.pages.size,
                    )
                }
            }
        }
    }

    // Rola até a página escolhida no slider.
    if (!isPaged) {
        LaunchedEffect(currentPage) {
            if (listState.firstVisibleItemIndex != currentPage) {
                listState.scrollToItem(currentPage)
            }
        }
    }
    if (isPaged) {
        LaunchedEffect(currentPage) {
            val state = viewModel.uiState.value
            if (state is ReaderUiState.Loaded) {
                val display = realToDisplay(currentPage, state.pages.size, isRtl)
                if (pagerState.currentPage != display) {
                    pagerState.scrollToPage(display)
                }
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
                        text = stringResource(R.string.reader_loading_chapter),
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
                        Text(text = stringResource(R.string.action_retry))
                    }
                    Button(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Text(text = stringResource(R.string.action_back))
                    }
                }
            }

            is ReaderUiState.Loaded -> {
                val pages = state.pages
                val totalPages = pages.size

                if (isPaged) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { displayIndex ->
                        val realIndex = displayToReal(displayIndex, totalPages, isRtl)
                        PageImage(
                            pageUrl = pages[realIndex],
                            pageNumber = realIndex + 1,
                            onTap = { barsVisible = !barsVisible },
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(pages, key = { _, url -> url }) { index, pageUrl ->
                            PageImage(
                                pageUrl = pageUrl,
                                pageNumber = index + 1,
                                onTap = { barsVisible = !barsVisible },
                            )
                        }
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
                                contentDescription = stringResource(R.string.action_back),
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
                            text = stringResource(R.string.reader_page_of, currentPage + 1, totalPages),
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
                                // (Feito via LaunchedEffect acima pelo currentPage.)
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
                                    contentDescription = stringResource(R.string.reader_prev_chapter),
                                    tint = Color.White,
                                )
                            }
                            Text(
                                text = stringResource(R.string.reader_page_of, currentPage + 1, totalPages),
                                color = Color.White,
                            )
                            IconButton(
                                onClick = { next?.let { viewModel.loadChapter(it) } },
                                enabled = next != null,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = stringResource(R.string.reader_next_chapter),
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                } else {
                    // Indicador flutuante quando as barras estão escondidas.
                    Text(
                        text = stringResource(R.string.reader_page_of, currentPage + 1, totalPages),
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .background(Color.Black.copy(alpha = 0.6f), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/** Uma página do capítulo, com zoom por toque duplo e toque simples para as barras. */
@Composable
private fun PageImage(pageUrl: String, pageNumber: Int, onTap: () -> Unit) {
    // Zoom por página: toque duplo alterna 1x ↔ 2x.
    // O estado vive dentro do item, então some ao trocar de página.
    var scale by remember { mutableFloatStateOf(1f) }
    AsyncImage(
        model = pageUrl,
        contentDescription = stringResource(R.string.reader_page_number, pageNumber),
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
                    onTap = { onTap() },
                    onDoubleTap = { scale = if (scale == 1f) 2f else 1f },
                )
            },
    )
}

/** Título exibido na barra superior: "Capítulo N — nome" ou só o nome/número. */
@Composable
private fun chapterTitle(chapter: Chapter?): String {
    if (chapter == null) return stringResource(R.string.reader_title)
    val name = chapter.name.takeIf { it.isNotBlank() }
    val chapterLabel = stringResource(R.string.reader_chapter_number, chapter.number.toString())
    return if (name != null) "$chapterLabel — $name" else chapterLabel
}
