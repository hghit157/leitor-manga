package com.multifontes.leitor.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
// - Barra lateral (1.3.5): brilho, direção, zoom e ajustes, junto com as
//   barras. O brilho é só da sessão: aplica-se em
//   WindowManager.LayoutParams.screenBrightness da Activity e volta ao
//   brilho do sistema (BRIGHTNESS_OVERRIDE_NONE) ao sair da tela.
// - O zoom (1x ↔ 2x) vive na tela, não em cada página: o duplo toque e o
//   botão de zoom da barra lateral alternam o mesmo estado.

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
                        SourceId.ANIMEFIRE -> error("Capítulos de anime não abrem no leitor de mangá.")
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

    // Zoom da tela (1x ↔ 2x): o mesmo estado para o duplo toque e para o
    // botão de zoom da barra lateral. Volta a 1x ao trocar de capítulo.
    var zoomed by remember { mutableStateOf(false) }
    LaunchedEffect(uiState) {
        if (uiState is ReaderUiState.Loading) zoomed = false
    }

    // Brilho só da sessão (1.3.5): BRIGHTNESS_OVERRIDE_NONE (-1f) = brilho
    // do sistema; qualquer outro valor (0.1f..1.0f) é o brilho manual.
    var brightness by remember {
        mutableFloatStateOf(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
    }
    // Painel de brilho e diálogos da barra lateral; o painel inferior
    // "Capítulos" do mockup v2 começa expandido (lista visível).
    var brightnessPanelOpen by remember { mutableStateOf(false) }
    var readerSettingsOpen by remember { mutableStateOf(false) }
    var chaptersExpanded by remember { mutableStateOf(true) }

    // Aplica o brilho na janela da Activity e repõe o brilho do sistema
    // ao sair da tela (o onDispose corre quando a composição sai).
    DisposableEffect(brightness) {
        val window = (context as? Activity)?.window
        val attrs = window?.attributes
        if (window != null && attrs != null) {
            attrs.screenBrightness = brightness
            window.attributes = attrs
        }
        onDispose {
            val win = (context as? Activity)?.window
            val winAttrs = win?.attributes
            if (win != null && winAttrs != null) {
                winAttrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                win.attributes = winAttrs
            }
        }
    }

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
                            zoomed = zoomed,
                            onDoubleTap = { zoomed = !zoomed },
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
                                zoomed = zoomed,
                                onDoubleTap = { zoomed = !zoomed },
                                onTap = { barsVisible = !barsVisible },
                            )
                        }
                    }
                }

                // Barra superior (mockup v2): título da obra em negrito à
                // esquerda e "Cap. N" à direita; o contador de páginas
                // vive no painel inferior.
                if (barsVisible) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(Color(0xFF1E1E33))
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
                            text = viewModel.work?.title?.takeIf { it.isNotBlank() }
                                ?: chapterTitle(viewModel.chapter),
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        viewModel.chapter?.let { chapter ->
                            Text(
                                text = "Cap. ${formatChapterNumber(chapter.number)}",
                                color = Color(0xFF9A9AB0),
                                fontSize = 16.sp,
                                modifier = Modifier.padding(end = 16.dp),
                            )
                        }
                    }
                }

                // Barra lateral de ferramentas (mockup v2): pílula azul-escura
                // flutuante à direita, logo abaixo da barra superior — sol
                // (brilho) e engrenagem (ajustes) em verde-água, seta curva
                // (direção) e lupa (zoom) em branco. Aparece e some com as barras.
                if (barsVisible) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 76.dp, end = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier.background(
                                Color(0xFF1E1E33).copy(alpha = 0.95f),
                                shape = RoundedCornerShape(16.dp),
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Brilho: abre o painel com slider e −/+.
                            IconButton(onClick = {
                                if (brightness == WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
                                    brightness = 0.5f
                                }
                                brightnessPanelOpen = !brightnessPanelOpen
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.WbSunny,
                                    contentDescription = "Brilho",
                                    tint = Color(0xFF4DD0C4),
                                )
                            }
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            // Direção: alterna a mesma pref das Ajustes (LTR ↔ RTL).
                            IconButton(onClick = {
                                settingsStore.setReadingDirection(
                                    if (isRtl) ReadingDirection.LTR else ReadingDirection.RTL,
                                )
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = stringResource(R.string.settings_reading_direction),
                                    tint = Color.White.copy(alpha = 0.85f),
                                )
                            }
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            // Zoom: alterna o mesmo estado do duplo toque (1x ↔ 2x).
                            IconButton(onClick = { zoomed = !zoomed }) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Zoom",
                                    tint = Color.White.copy(alpha = 0.85f),
                                )
                            }
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            // Ajustes de leitura: abre o diálogo com os controlos reais.
                            IconButton(onClick = { readerSettingsOpen = true }) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "Ajustes de leitura",
                                    tint = Color(0xFF4DD0C4),
                                )
                            }
                        }
                        // Painel de brilho: slider + botões −/+ + voltar ao sistema.
                        if (brightnessPanelOpen) {
                            Column(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .background(
                                        Color.Black.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        brightness = (brightness - 0.1f).coerceIn(0.1f, 1f)
                                    }) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Menos brilho",
                                            tint = Color.White,
                                        )
                                    }
                                    Slider(
                                        value = brightness.coerceIn(0.1f, 1f),
                                        onValueChange = { brightness = it.coerceIn(0.1f, 1f) },
                                        valueRange = 0.1f..1.0f,
                                        modifier = Modifier.width(120.dp),
                                    )
                                    IconButton(onClick = {
                                        brightness = (brightness + 0.1f).coerceIn(0.1f, 1f)
                                    }) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Mais brilho",
                                            tint = Color.White,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${(brightness.coerceIn(0.1f, 1f) * 100).toInt()}%",
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(onClick = {
                                        brightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                                        brightnessPanelOpen = false
                                    }) {
                                        Text(text = "Sistema", color = Color(0xFF4DD0C4))
                                    }
                                }
                            }
                        }
                    }
                }

                // Painel inferior "Capítulos" (mockup v2 aprovado): cabeçalho
                // recolhível com a lista de capítulos (atual destacado em
                // verde-água com visto, os outros com seta), slider de
                // páginas com "N / total", Anterior/Próximo e a pílula do
                // próximo capítulo. Substitui a barra inferior da 1.3.5 e
                // o diálogo de lista rápida de capítulos.
                if (barsVisible) {
                    val prev = viewModel.previousChapter()
                    val next = viewModel.nextChapter()
                    val chaptersDesc = WorkStore.chapters.sortedByDescending { it.number }
                    val currentIndex = chaptersDesc.indexOfFirst {
                        it.number == viewModel.chapter?.number
                    }
                    // Janela de 4 capítulos a partir do atual (o atual no topo).
                    val visibleChapters = if (currentIndex >= 0) {
                        chaptersDesc.drop(currentIndex).take(4)
                    } else {
                        chaptersDesc.take(4)
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Color(0xFF1E1E33),
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Capítulos",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { chaptersExpanded = !chaptersExpanded }) {
                                Icon(
                                    imageVector = if (chaptersExpanded) {
                                        Icons.Filled.KeyboardArrowDown
                                    } else {
                                        Icons.Filled.KeyboardArrowUp
                                    },
                                    contentDescription = if (chaptersExpanded) {
                                        "Recolher capítulos"
                                    } else {
                                        "Expandir capítulos"
                                    },
                                    tint = Color(0xFF4DD0C4),
                                )
                            }
                        }
                        if (chaptersExpanded) {
                            val currentNumber = viewModel.chapter?.number
                            visibleChapters.forEach { chapter ->
                                val isCurrent = chapter.number == currentNumber
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .background(
                                            if (isCurrent) Color(0xFF237A71) else Color(0xFF2C2C44),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable { viewModel.loadChapter(chapter) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Cap. ${formatChapterNumber(chapter.number)}",
                                        color = if (isCurrent) Color(0xFFB8F1E8) else Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = if (isCurrent) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF7DE3D6),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.ChevronRight,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.6f),
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "${currentPage + 1} / $totalPages",
                            color = Color(0xFF9A9AB0),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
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
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF4DD0C4),
                                activeTrackColor = Color(0xFF4DD0C4),
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { prev?.let { viewModel.loadChapter(it) } },
                                enabled = prev != null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2C2C44),
                                    contentColor = Color.White,
                                    disabledContainerColor = Color(0xFF2C2C44).copy(alpha = 0.5f),
                                    disabledContentColor = Color.White.copy(alpha = 0.4f),
                                ),
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Anterior", fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = stringResource(R.string.reader_page_of, currentPage + 1, totalPages),
                                color = Color(0xFF9A9AB0),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { next?.let { viewModel.loadChapter(it) } },
                                enabled = next != null,
                            ) {
                                Text(
                                    text = "Próximo",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Redo,
                                    contentDescription = stringResource(R.string.reader_next_chapter),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        // Pílula "Próximo capítulo": só quando existe um próximo.
                        if (next != null) {
                            OutlinedButton(
                                onClick = { viewModel.loadChapter(next) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFF4DD0C4),
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    Color(0xFF4DD0C4),
                                ),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(top = 8.dp),
                            ) {
                                Text(
                                    text = "Próximo capítulo: Cap. ${formatChapterNumber(next.number)}",
                                    color = Color(0xFF4DD0C4),
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFF4DD0C4),
                                    modifier = Modifier.size(18.dp),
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
                            .background(Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                // Diálogo de ajustes de leitura (engrenagem da barra lateral):
                // os mesmos controlos das Ajustes, via SettingsStore.
                if (readerSettingsOpen) {
                    AlertDialog(
                        onDismissRequest = { readerSettingsOpen = false },
                        title = { Text(text = stringResource(R.string.settings_reading)) },
                        text = {
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_reading_layout),
                                    color = Color.White,
                                )
                                ReaderOptionRow(
                                    label = stringResource(R.string.settings_reading_layout_vertical),
                                    selected = settings.readingLayout == ReadingLayout.VERTICAL,
                                    onClick = { settingsStore.setReadingLayout(ReadingLayout.VERTICAL) },
                                )
                                ReaderOptionRow(
                                    label = stringResource(R.string.settings_reading_layout_paged),
                                    selected = settings.readingLayout == ReadingLayout.PAGED,
                                    onClick = { settingsStore.setReadingLayout(ReadingLayout.PAGED) },
                                )
                                Text(
                                    text = stringResource(R.string.settings_reading_direction),
                                    color = Color.White,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                                ReaderOptionRow(
                                    label = stringResource(R.string.settings_reading_direction_ltr),
                                    selected = settings.readingDirection == ReadingDirection.LTR,
                                    onClick = { settingsStore.setReadingDirection(ReadingDirection.LTR) },
                                )
                                ReaderOptionRow(
                                    label = stringResource(R.string.settings_reading_direction_rtl),
                                    selected = settings.readingDirection == ReadingDirection.RTL,
                                    onClick = { settingsStore.setReadingDirection(ReadingDirection.RTL) },
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_keep_screen_on),
                                        color = Color.White,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = settings.keepScreenOn,
                                        onCheckedChange = { settingsStore.setKeepScreenOn(it) },
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { readerSettingsOpen = false }) {
                                Text(text = "Fechar")
                            }
                        },
                    )
                }

            }
        }
    }
}

/** Uma página do capítulo, com zoom por toque duplo e toque simples para as barras. */
@Composable
private fun PageImage(
    pageUrl: String,
    pageNumber: Int,
    zoomed: Boolean,
    onDoubleTap: () -> Unit,
    onTap: () -> Unit,
) {
    // Zoom partilhado com a tela: toque duplo e o botão de zoom da barra
    // lateral alternam o mesmo estado (1x ↔ 2x).
    val scale = if (zoomed) 2f else 1f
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
                    onDoubleTap = { onDoubleTap() },
                )
            },
    )
}

/** Linha de opção (layout/direção) do diálogo de ajustes do leitor. */
@Composable
private fun ReaderOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text = label, color = Color.White)
    }
}

/** "52.0" → "52", "52.5" fica "52.5" (mesma regra da DetailsScreen). */
private fun formatChapterNumber(number: Float): String =
    if (number == number.toInt().toFloat()) number.toInt().toString() else number.toString()

/** Título exibido na barra superior: "Capítulo N — nome" ou só o nome/número. */
@Composable
private fun chapterTitle(chapter: Chapter?): String {
    if (chapter == null) return stringResource(R.string.reader_title)
    val name = chapter.name.takeIf { it.isNotBlank() }
    val chapterLabel = stringResource(R.string.reader_chapter_number, formatChapterNumber(chapter.number))
    return if (name != null) "$chapterLabel — $name" else chapterLabel
}
