package com.multifontes.leitor.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.multifontes.leitor.data.api.Sources
import com.multifontes.leitor.data.api.WorkIdNormalizer
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.data.settings.SettingsStore
import com.multifontes.leitor.db.CategoryEntity
import com.multifontes.leitor.db.FavoriteEntity
import com.multifontes.leitor.db.HistoryEntity
import com.multifontes.leitor.db.ProgressEntity
import com.multifontes.leitor.db.genreList
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.Routes
import com.multifontes.leitor.ui.nav.WorkStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Preferências da Biblioteca. Públicas (não private): a DetailsScreen
 * (1.3.4) grava o género aqui quando se toca num chip de género nos
 * detalhes, para a Biblioteca abrir já filtrada por ele.
 */
const val LIBRARY_PREFS = "library_prefs"
private const val KEY_SORT = "sort"
private const val KEY_FILTER = "filter"
private const val KEY_GRID = "grid"
private const val KEY_KIND = "kind"
private const val KEY_CATEGORY = "category"
/** Género selecionado na grade "Categorias" (1.3.3); null = "Todos". */
const val KEY_GENRE = "genre"
/** Secção "Filtros" da Biblioteca expandida (1.3.4); recolhida por defeito. */
const val KEY_FILTERS_EXPANDED = "filters_expanded"

/**
 * Identidade da variante B (1.3.7, mockup biblioteca-b): azul-marinho
 * escuro + teal. São `val` (não `const val`): Color(...) não é
 * constante de compilação.
 */
private val LibraryTeal = Color(0xFF14B8A6)

/** Filtro de categoria própria: todas as categorias. */
private const val CATEGORY_ALL = -2L

/** Filtro de categoria própria: obras sem categoria atribuída. */
private const val CATEGORY_NONE = -1L

/** Ordenação da biblioteca. */
private enum class LibrarySort(val label: String) {
    TITLE("Título A-Z"),
    RECENT("Recentes"),
    MOST_READ("Mais lidos")
}

/** Filtro da biblioteca. A biblioteca já são os favoritos, por isso não há filtro "Favoritas". */
private enum class LibraryFilter(val label: String) {
    ALL("Todas"),
    UNREAD("Não lidas"),
    IN_PROGRESS("Em andamento"),
    DOWNLOADED("Só baixados")
}

/**
 * Separação Mangás × Animes da Biblioteca (1.3.1).
 * Regra (1.3.6): source == ANIMEFIRE → Animes; todas as outras fontes
 * → Mangás. A fonte Animes Online (ANIME) foi removida.
 * Usa o campo `source` que já existe em FavoriteEntity/HistoryEntity
 * (nome do SourceId) — sem migração de banco.
 */
private enum class LibraryKind(val label: String) {
    ALL("Todas"),
    MANGA("Mangás"),
    ANIME("Animes")
}

@Composable
fun LibraryScreen(navController: NavController, repository: LibraryRepository) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val favorites by repository.favorites().collectAsState(initial = emptyList())
    val history by repository.history().collectAsState(initial = emptyList())
    val progress by repository.progress().collectAsState(initial = emptyList())
    val downloadedWorkKeys by repository.downloadedWorkKeys().collectAsState(initial = emptyList())
    val categories by repository.categories().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    // Preenchimento dos géneros em segundo plano (1.3.3): os favoritos
    // importados do backup nascem sem géneros — o ViewModel busca os
    // detalhes de alguns por sessão e a grade vai aparecendo sozinha.
    val genreFactory = remember(repository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LibraryGenreViewModel(repository) as T
        }
    }
    val genreViewModel: LibraryGenreViewModel = viewModel(factory = genreFactory)
    // Preenchimento de géneros só quando a preferência o permite (1.3.5):
    // reativo — se o utilizador desligar "Atualizar metadados
    // automaticamente" nos Ajustes, o preenchimento pára na próxima
    // abertura da tela.
    val appContext = LocalContext.current
    val settingsStore = remember(appContext) { SettingsStore(appContext) }
    val librarySettings by settingsStore.settings.collectAsState()
    val autoUpdateMetadata = librarySettings.autoUpdateMetadata
    LaunchedEffect(favorites, autoUpdateMetadata) {
        genreViewModel.backfillGenres(favorites, autoUpdateMetadata)
    }

    // Género pedido a partir dos detalhes (1.3.4): a DetailsScreen
    // grava-o nas preferências e no WorkStore e navega para aqui;
    // aplica-se por cima do estado restaurado e abre-se a secção de
    // filtros, para o filtro ativo ficar visível logo.
    val pendingGenre = WorkStore.pendingLibraryGenre

    // Preferências da biblioteca (ordenação, filtro e grade/lista), sem nova dependência.
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(LIBRARY_PREFS, Context.MODE_PRIVATE) }
    var sort by remember {
        mutableStateOf(
            runCatching { LibrarySort.valueOf(prefs.getString(KEY_SORT, null) ?: "") }
                .getOrDefault(LibrarySort.RECENT)
        )
    }
    var filter by remember {
        mutableStateOf(
            runCatching { LibraryFilter.valueOf(prefs.getString(KEY_FILTER, null) ?: "") }
                .getOrDefault(LibraryFilter.ALL)
        )
    }
    var gridMode by remember { mutableStateOf(prefs.getBoolean(KEY_GRID, true)) }
    // Separação Mangás × Animes (1.3.1): por defeito Todas, para não
    // surpreender quem já usa a biblioteca.
    var kind by remember {
        mutableStateOf(
            runCatching { LibraryKind.valueOf(prefs.getString(KEY_KIND, null) ?: "") }
                .getOrDefault(LibraryKind.ALL)
        )
    }
    // Categoria própria selecionada (1.3.2): por defeito todas. -1 = "Sem
    // categoria"; >= 0 = id da categoria. Guardada nas preferências como
    // as outras seleções da Biblioteca.
    var categoryFilter by remember {
        mutableLongStateOf(prefs.getLong(KEY_CATEGORY, CATEGORY_ALL))
    }
    // Género selecionado na grade "Categorias" (1.3.3): null = "Todos".
    // Guardado nas preferências como os outros filtros da Biblioteca.
    var selectedGenre by remember { mutableStateOf(prefs.getString(KEY_GENRE, null)) }
    // Secção "Filtros" recolhível (1.3.4): recolhida por defeito — era
    // ela (Temas + grade Categorias + controlos) que ocupava a tela
    // quase toda antes da grade de mangás começar. Guardada nas
    // preferências, como os outros estados da Biblioteca.
    var filtersExpanded by remember { mutableStateOf(prefs.getBoolean(KEY_FILTERS_EXPANDED, false)) }

    // Diálogos de categorias (1.3.2): gerir (criar/renomear/apagar),
    // renomear, confirmar apagar e atribuir categoria a uma obra.
    var manageCategoriesOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var assignTarget by remember { mutableStateOf<FavoriteEntity?>(null) }
    var newCategoryName by remember { mutableStateOf("") }
    // Modo selecionar (1.3.5): entra por toque longo num cartão ou pelo
    // botão "Selecionar"; sai pelo "X" ou ao desmarcar tudo. As ações
    // (remover dos favoritos / atribuir categoria) vivem na barra inferior.
    var selectionMode by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    // Atribuir categoria a várias obras de uma vez (1.3.5): reaproveita
    // o diálogo de atribuição, com a lista das selecionadas.
    var assignSelectionOpen by remember { mutableStateOf(false) }

    fun toggleSelect(fav: FavoriteEntity) {
        selectedKeys =
            if (fav.workKey in selectedKeys) selectedKeys - fav.workKey else selectedKeys + fav.workKey
    }

    fun exitSelection() {
        selectionMode = false
        selectedKeys = emptySet()
    }

    fun savePrefs() {
        prefs.edit()
            .putString(KEY_SORT, sort.name)
            .putString(KEY_FILTER, filter.name)
            .putBoolean(KEY_GRID, gridMode)
            .putString(KEY_KIND, kind.name)
            .putLong(KEY_CATEGORY, categoryFilter)
            .putString(KEY_GENRE, selectedGenre)
            .putBoolean(KEY_FILTERS_EXPANDED, filtersExpanded)
            .apply()
    }

    // Aplica o género pedido (ver comentário em pendingGenre): tem de
    // ficar depois das declarações de selectedGenre, filtersExpanded
    // e savePrefs() — uma declaração local tem de vir antes do uso.
    LaunchedEffect(pendingGenre) {
        if (pendingGenre != null) {
            WorkStore.pendingLibraryGenre = null
            selectedGenre = pendingGenre
            filtersExpanded = true
            // (1.3.6) NÃO se chama savePrefs() aqui: gravar
            // filtersExpanded = true persistia o painel expandido e a
            // próxima abertura normal da Biblioteca abria expandida
            // (bug da 1.3.5). Só o género é persistido — o painel
            // expandido desta abertura é transitório e o pedido gravado
            // é consumido à entrada (ver LaunchedEffect(Unit) abaixo).
            prefs.edit().putString(KEY_GENRE, pendingGenre).apply()
        }
    }

    // (1.3.6) O painel de filtros é um pedido de "uma só abertura":
    // quem navega para aqui a pedir o painel expandido (atalhos da
    // Início, chip de género dos detalhes) grava-o nas preferências
    // antes de navegar; ao entrar, consome-se o pedido — a próxima
    // abertura normal já o encontra limpo e abre recolhida. Sem isto,
    // o true gravado pela navegação por género ficava persistido e
    // todas as aberturas seguintes abriam com o painel expandido
    // (bug da 1.3.5). O valor em memória (filtersExpanded) já foi
    // lido do pedido, por isso limpá-lo aqui não fecha o painel
    // desta abertura.
    LaunchedEffect(Unit) {
        prefs.edit().putBoolean(KEY_FILTERS_EXPANDED, false).apply()
    }

    fun openWork(work: Work) {
        WorkStore.work = work
        WorkStore.chapters = emptyList()
        WorkStore.episodes = emptyList()
        navController.navigate(Routes.DETAILS)
    }

    // Lista filtrada/ordenada da aba Favoritos, calculada uma vez e reaproveitada
    // pelo cabeçalho (contagem) e pela grade/lista. A separação Mangás/Animes
    // (kind) aplica-se primeiro e combina com o filtro, a ordenação, a
    // categoria própria, o género e a vista.
    val kindFavorites = favorites.filterKind(kind)
    val visibleFavorites = kindFavorites
        .filterCategory(categoryFilter)
        .filterGenre(selectedGenre)
        .filterFavorites(filter, progress, downloadedWorkKeys.toSet())
        .sortFavorites(sort, history, progress)
    // Géneros reais dos favoritos do tipo selecionado (1.3.3), por
    // frequência — igual à aba Anime: os chips e a grade usam só estes,
    // por isso a grade não encolhe quando se escolhe um género.
    // (1.3.6) Ordenação TOTALMENTE determinística — contagem desc,
    // depois nome asc: antes era só contagem desc e os empates ficavam
    // à mercê da ordem de inserção, que muda à medida que os géneros
    // são preenchidos em segundo plano (os chips "mudavam de ordem
    // sozinhos"). Com o desempate pelo nome, a mesma contagem dá
    // sempre a mesma ordem.
    val libraryGenres = remember(kindFavorites) {
        kindFavorites.flatMap { it.genreList() }
            .groupingBy { it }.eachCount()
            .entries.sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }
            )
            .take(12).map { it.key }
    }
    // O género selecionado aparece SEMPRE na lista (1.3.4, correção do
    // "filtro invisível" da 1.3.3): a lista dos 12 mais frequentes muda
    // à medida que os géneros são preenchidos em segundo plano, e o
    // género escolhido podia cair fora dela — a lista ficava filtrada
    // sem nenhum chip marcado. Sem isto, "10 a mostrar sem chip
    // selecionado" voltava a acontecer.
    val displayGenres = remember(libraryGenres, selectedGenre) {
        val genre = selectedGenre
        if (genre != null && genre !in libraryGenres) libraryGenres + genre else libraryGenres
    }
    // Estado da linha "Temas": quando a secção de filtros abre com um
    // género selecionado, rola até ele (1.3.4) — sem isto o chip
    // selecionado podia ficar fora da tela, à direita da linha.
    val genreRowState = rememberLazyListState()
    LaunchedEffect(filtersExpanded, selectedGenre) {
        if (filtersExpanded) {
            val genre = selectedGenre
            if (genre != null) {
                val index = displayGenres.indexOf(genre)
                if (index >= 0) genreRowState.scrollToItem(index + 1)
            }
        }
    }
    // O Histórico respeita a mesma separação Mangás/Animes (1.3.1).
    val visibleHistory = history.filterHistoryKind(kind)
    // Contagens por tipo e por categoria, para os chips (1.3.2).
    val mangaCount = favorites.count { !it.isAnime() }
    // (1.3.6) "Animes (N)": favoritos de anime + obras de anime
    // rastreadas (entradas de progresso), por workKey distinto — uma
    // obra rastreada sem ser favorita também conta. O progresso traz
    // a fonte no campo `source`, por isso não é preciso partir o workKey.
    val animeWorkKeys = favorites.filter { it.isAnime() }.map { it.workKey }.toSet() +
        progress.filter { SourceId.fromName(it.source) == SourceId.ANIMEFIRE }
            .map { it.workKey }.toSet()
    val animeCount = animeWorkKeys.size
    val categoryCounts = kindFavorites.groupBy { it.categoryId }.mapValues { it.value.size }
    val uncategorizedCount = kindFavorites.count { it.categoryId == null }
    // Último progresso de cada obra, para o selo do cartão (1.3.2).
    val lastProgressByWork = progress.groupBy { it.workKey }
        .mapValues { (_, entries) -> entries.maxByOrNull { it.updatedAt } }
    // Estatísticas da aba Favoritos (1.3.5, mockup v2): contagens reais
    // sobre o tipo selecionado (Mangás/Animes). "lendo" = com progresso
    // mas ainda não concluída; "concluído" = último capítulo lido >=
    // total conhecido; "não iniciados" = sem nenhuma entrada de
    // progresso; "baixados" = com capítulos guardados offline.
    // (1.3.6) Os números fecham: total = lendo + concluídos +
    // não iniciados. "baixados" continua à parte — é outra dimensão
    // (uma obra lida pode estar baixada ou não). Rótulo único "lendo"
    // nos dois sítios (linha e diálogo "Estatísticas").
    val readWorkKeys = progress.map { it.workKey }.toSet()
    fun isCompleted(fav: FavoriteEntity): Boolean {
        val last = lastProgressByWork[fav.workKey] ?: return false
        return fav.totalChapters > 0 && last.chapterNumber >= fav.totalChapters.toFloat()
    }
    val statsTotal = kindFavorites.size
    val statsReading = kindFavorites.count { it.workKey in readWorkKeys && !isCompleted(it) }
    val statsCompleted = kindFavorites.count { isCompleted(it) }
    val statsNotStarted = kindFavorites.count { it.workKey !in readWorkKeys }

    // Contagem do cabeçalho (1.3.2): o total da biblioteca aparece SEMPRE,
    // nas duas abas, mesmo sem filtro nenhum — era o que faltava na 1.3.1,
    // onde o número só mudava com a seleção e passava despercebido. Com
    // algum filtro ativo, mostra também quantas obras estão a mostrar.
    val anyFilterActive = kind != LibraryKind.ALL ||
        filter != LibraryFilter.ALL || categoryFilter != CATEGORY_ALL ||
        selectedGenre != null
    val countText = when (selectedTab) {
        0 -> if (anyFilterActive) {
            "${countLabel(favorites.size)} · ${visibleFavorites.size} a mostrar"
        } else {
            countLabel(favorites.size)
        }
        else -> "${countLabel(favorites.size)} · " +
            countLabel(visibleHistory.size, "item no histórico", "itens no histórico")
    }
    // Rótulo do botão "Filtros" (1.3.4): mostra sempre o filtro ativo
    // ("Filtros · Ação"), para um género selecionado nunca ficar
    // invisível — é a segunda rede de segurança do "filtro invisível".
    val activeGenre = selectedGenre
    val filtersLabel = when {
        activeGenre != null -> "Filtros · $activeGenre"
        filter != LibraryFilter.ALL -> "Filtros · ${filter.label}"
        else -> "Filtros"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Cabeçalho da variante B (1.3.7, mockup biblioteca-b): título
        // enorme + subtítulo com a contagem real da biblioteca.
        Text(
            text = "Biblioteca",
            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp)
        )
        Text(
            text = countText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)
        )
        // Pílulas Mangás | Animes (1.3.7, variante B): "Todas" cheia em
        // teal quando ativa, as outras só com contorno teal. Mesma
        // lógica de antes (kind + contagens reais) — só a apresentação
        // mudou de FilterChip para pílulas grandes.
        LibraryKindPills(
            kind = kind,
            totalCount = favorites.size,
            mangaCount = mangaCount,
            animeCount = animeCount,
            onKindChange = { kind = it; savePrefs() }
        )
        // Abas Favoritos / Histórico (1.3.7, variante B): a ativa fica
        // em teal com sublinhado teal; a inativa fica sobre uma
        // pastilha cinzenta. Mesma lógica de antes (selectedTab).
        LibraryTabsRow(
            selectedTab = selectedTab,
            onTabChange = { selectedTab = it }
        )

        when (selectedTab) {
            0 -> {
                if (favorites.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Nada por aqui ainda",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(32.dp)
                        )
                    }
                } else {
                    val visible = visibleFavorites
                    // Abas de categoria própria estilo Komikku (1.3.4):
                    // UMA linha compacta de abas com contagem, rolagem
                    // horizontal — substitui a linha de chips da 1.3.2. A
                    // categoria continua a ser um filtro adicional, que
                    // não substitui Mangás/Animes.
                    CategoryTabsRow(
                        categories = categories,
                        categoryCounts = categoryCounts,
                        uncategorizedCount = uncategorizedCount,
                        totalCount = kindFavorites.size,
                        categoryFilter = categoryFilter,
                        onCategoryChange = { categoryFilter = it; savePrefs() },
                        onManageClick = {
                            newCategoryName = ""
                            manageCategoriesOpen = true
                        }
                    )
                    // Linha de estatísticas (1.3.7, variante B): uma só
                    // linha centrada com as contagens reais — os números
                    // fecham (total = lendo + concluídos + não iniciados).
                    // Substitui os cinco cartões da 1.3.5; "baixados" sai
                    // daqui (é outra dimensão) mas continua a existir como
                    // filtro ("Só baixados") no painel de filtros.
                    Text(
                        text = "${countLabel(statsTotal)} · $statsReading lendo · " +
                            "$statsCompleted concluídos · $statsNotStarted não iniciados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    // Barra de ações (1.3.7, variante B): Ordenar
                    // (contorno) + Filtros (teal cheio) + Buscar
                    // (contorno, abre a tela de busca) + grade/lista.
                    LibraryToolbar(
                        sort = sort,
                        onSortChange = { sort = it; savePrefs() },
                        filtersLabel = filtersLabel,
                        filtersExpanded = filtersExpanded,
                        onFiltersToggle = { filtersExpanded = !filtersExpanded; savePrefs() },
                        gridMode = gridMode,
                        onGridModeChange = { gridMode = it; savePrefs() },
                        onSearchClick = { navController.navigate(Routes.SEARCH) }
                    )
                    // Linha "Selecionar" (1.3.5, mockup v2): entra no modo
                    // de seleção; em modo de seleção mostra o "X" para
                    // sair e quantas estão selecionadas; à direita, quantas
                    // obras estão a mostrar do total.
                    SelectionRow(
                        selectionMode = selectionMode,
                        selectedCount = selectedKeys.size,
                        visibleCount = visible.size,
                        totalCount = favorites.size,
                        onEnterSelection = { selectionMode = true },
                        onExitSelection = { exitSelection() }
                    )
                    // Secção de filtros recolhível (1.3.4): estado + géneros
                    // (Temas e grade Categorias). Recolhida por defeito —
                    // era esta pilha que ocupava a tela quase toda antes
                    // da grade de mangás começar.
                    if (filtersExpanded) {
                        LibraryFilterPanel(
                            sort = sort,
                            onSortChange = { sort = it; savePrefs() },
                            filter = filter,
                            onFilterChange = { filter = it; savePrefs() },
                            genres = displayGenres,
                            selectedGenre = selectedGenre,
                            onGenreToggle = { genre ->
                                selectedGenre =
                                    if (genre == null || selectedGenre == genre) null else genre
                                savePrefs()
                            },
                            genreListState = genreRowState,
                            showClear = selectedGenre != null || filter != LibraryFilter.ALL,
                            onClearFilters = {
                                selectedGenre = null
                                filter = LibraryFilter.ALL
                                savePrefs()
                            }
                        )
                    }
                    if (visible.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Nada com esse filtro",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(32.dp)
                            )
                        }
                    } else if (gridMode) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(visible, key = { it.workKey }) { fav ->
                                FavoriteCard(
                                    fav = fav,
                                    badgeText = combineBadges(
                                        badgeTextFor(fav, lastProgressByWork[fav.workKey]),
                                        newChaptersBadge(fav, lastProgressByWork[fav.workKey])
                                    ),
                                    selected = fav.workKey in selectedKeys,
                                    selectionMode = selectionMode,
                                    onClick = {
                                        if (selectionMode) toggleSelect(fav) else openWork(fav.toWork())
                                    },
                                    onLongClick = {
                                        if (!selectionMode) {
                                            selectionMode = true
                                            selectedKeys = setOf(fav.workKey)
                                        } else {
                                            toggleSelect(fav)
                                        }
                                    },
                                    onToggleSelect = { toggleSelect(fav) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(visible, key = { it.workKey }) { fav ->
                                FavoriteCard(
                                    fav = fav,
                                    badgeText = combineBadges(
                                        badgeTextFor(fav, lastProgressByWork[fav.workKey]),
                                        newChaptersBadge(fav, lastProgressByWork[fav.workKey])
                                    ),
                                    selected = fav.workKey in selectedKeys,
                                    selectionMode = selectionMode,
                                    onClick = {
                                        if (selectionMode) toggleSelect(fav) else openWork(fav.toWork())
                                    },
                                    onLongClick = {
                                        if (!selectionMode) {
                                            selectionMode = true
                                            selectedKeys = setOf(fav.workKey)
                                        } else {
                                            toggleSelect(fav)
                                        }
                                    },
                                    onToggleSelect = { toggleSelect(fav) }
                                )
                            }
                        }
                    }
                    // Barra inferior do modo selecionar (1.3.5): contagem
                    // + as duas ações reais. "Remover dos favoritos" usa
                    // o toggleFavorite do repositório (as selecionadas já
                    // são favoritas, por isso o toggle remove); "Atribuir
                    // categoria" abre o diálogo de atribuição em lote.
                    if (selectionMode) {
                        SelectionBottomBar(
                            selectedCount = selectedKeys.size,
                            onRemoveFavorites = {
                                val toRemove = visible.filter { it.workKey in selectedKeys }
                                scope.launch {
                                    toRemove.forEach { repository.toggleFavorite(it.toWork()) }
                                }
                                exitSelection()
                            },
                            onAssignCategory = { assignSelectionOpen = true }
                        )
                    }
                }
            }
            1 -> {
                if (history.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Nada por aqui ainda",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(32.dp)
                        )
                    }
                } else if (visibleHistory.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Nada nessa categoria",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(32.dp)
                        )
                    }
                } else {
                    // Agrupado por dia, estilo Komikku (1.3.4): "Hoje",
                    // "Ontem" ou a data. A ordem dentro de cada grupo é
                    // a mesma de antes (mais recente primeiro).
                    val historyGroups = remember(visibleHistory) {
                        visibleHistory.groupBy { historyDayLabel(it.updatedAt) }
                    }
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        historyGroups.forEach { (label, groupItems) ->
                            // Cabeçalho de dia normal (1.3.4, rev. build):
                            // stickyHeader não resolveu no build do Actions,
                            // por isso usa-se item — o agrupamento mantém-se,
                            // só se perde o cabeçalho "fixo" ao rolar.
                            item {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            items(groupItems) { item ->
                                HistoryRow(item) { openWork(item.toWork()) }
                                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------- Diálogos das categorias (1.3.2) ----------

    if (manageCategoriesOpen) {
        var name by remember { mutableStateOf(newCategoryName) }
        AlertDialog(
            onDismissRequest = { manageCategoriesOpen = false },
            title = { Text("Categorias") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    if (categories.isEmpty()) {
                        Text(
                            text = "Ainda não tens categorias. Cria uma abaixo e depois segura o dedo numa obra para a pôr nela.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    categories.forEach { category ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${category.name} (${categoryCounts[category.id] ?: 0})",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { renameTarget = category }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Renomear ${category.name}")
                            }
                            IconButton(onClick = { deleteTarget = category }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Apagar ${category.name}")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nova categoria") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    TextButton(
                        onClick = {
                            scope.launch {
                                if (repository.createCategory(name) != -1L) {
                                    newCategoryName = ""
                                    name = ""
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Criar")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { manageCategoriesOpen = false }) { Text("Fechar") }
            }
        )
    }

    renameTarget?.let { category ->
        var name by remember(category.id) { mutableStateOf(category.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Renomear categoria") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repository.renameCategory(category.id, name) }
                    renameTarget = null
                }) { Text("Renomear") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancelar") }
            }
        )
    }

    deleteTarget?.let { category ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Apagar categoria?") },
            text = {
                Text("A categoria \"${category.name}\" é apagada, mas as obras dela ficam na biblioteca, em \"Sem categoria\".")
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repository.deleteCategory(category.id) }
                    if (categoryFilter == category.id) {
                        categoryFilter = CATEGORY_ALL
                        savePrefs()
                    }
                    deleteTarget = null
                }) { Text("Apagar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
            }
        )
    }

    assignTarget?.let { fav ->
        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text("Categoria") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = fav.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    CategoryOption(
                        label = "Sem categoria",
                        selected = fav.categoryId == null,
                        onClick = {
                            scope.launch { repository.setWorkCategory(fav.workKey, null) }
                            assignTarget = null
                        }
                    )
                    categories.forEach { category ->
                        CategoryOption(
                            label = category.name,
                            selected = fav.categoryId == category.id,
                            onClick = {
                                scope.launch { repository.setWorkCategory(fav.workKey, category.id) }
                                assignTarget = null
                            }
                        )
                    }
                    TextButton(onClick = {
                        assignTarget = null
                        newCategoryName = ""
                        manageCategoriesOpen = true
                    }) {
                        Text("Gerir categorias…")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assignTarget = null }) { Text("Fechar") }
            }
        )
    }

    // Atribuir categoria às obras selecionadas (1.3.5): o mesmo diálogo
    // de atribuição, mas aplica setWorkCategory a cada selecionada e sai
    // do modo de seleção ao confirmar.
    if (assignSelectionOpen) {
        val selectedFavs = visibleFavorites.filter { it.workKey in selectedKeys }
        AlertDialog(
            onDismissRequest = { assignSelectionOpen = false },
            title = { Text("Categoria") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = if (selectedFavs.size == 1) {
                            "1 obra selecionada"
                        } else {
                            "${selectedFavs.size} obras selecionadas"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    CategoryOption(
                        label = "Sem categoria",
                        selected = selectedFavs.isNotEmpty() &&
                            selectedFavs.all { it.categoryId == null },
                        onClick = {
                            scope.launch {
                                selectedFavs.forEach {
                                    repository.setWorkCategory(it.workKey, null)
                                }
                            }
                            assignSelectionOpen = false
                            exitSelection()
                        }
                    )
                    categories.forEach { category ->
                        CategoryOption(
                            label = category.name,
                            selected = selectedFavs.isNotEmpty() &&
                                selectedFavs.all { it.categoryId == category.id },
                            onClick = {
                                scope.launch {
                                    selectedFavs.forEach {
                                        repository.setWorkCategory(it.workKey, category.id)
                                    }
                                }
                                assignSelectionOpen = false
                                exitSelection()
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assignSelectionOpen = false }) { Text("Fechar") }
            }
        )
    }
}

/**
 * Pílulas Mangás × Animes da variante B (1.3.7): três pílulas grandes
 * numa linha — a ativa cheia em teal com texto branco, as outras só
 * com contorno teal. Cada uma mostra a contagem real.
 */
@Composable
private fun LibraryKindPills(
    kind: LibraryKind,
    totalCount: Int,
    mangaCount: Int,
    animeCount: Int,
    onKindChange: (LibraryKind) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LibraryKind.values().forEach { option ->
            val count = when (option) {
                LibraryKind.ALL -> totalCount
                LibraryKind.MANGA -> mangaCount
                LibraryKind.ANIME -> animeCount
            }
            val selected = kind == option
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        if (selected) LibraryTeal else Color.Transparent
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (selected) LibraryTeal else LibraryTeal.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .clickable { onKindChange(option) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${option.label} ($count)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Abas Favoritos / Histórico da variante B (1.3.7): a ativa fica em
 * teal com sublinhado teal de 4 dp; a inativa fica sobre uma pastilha
 * cinzenta (surfaceVariant) com texto apagado.
 */
@Composable
private fun LibraryTabsRow(selectedTab: Int, onTabChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LibraryTab(
            label = "Favoritos",
            selected = selectedTab == 0,
            onClick = { onTabChange(0) },
            modifier = Modifier.weight(1f)
        )
        LibraryTab(
            label = "Histórico",
            selected = selectedTab == 1,
            onClick = { onTabChange(1) },
            modifier = Modifier.weight(1f)
        )
    }
}

/** Uma aba da variante B: pastilha cinzenta quando inativa, texto teal + sublinhado teal quando ativa. */
@Composable
private fun LibraryTab(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (selected) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) {
                    LibraryTeal
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(
                    if (selected) LibraryTeal else Color.Transparent,
                    RoundedCornerShape(2.dp)
                )
        )
    }
}

/**
 * Linha "Selecionar" da Biblioteca (1.3.5, mockup v2): fora do modo de
 * seleção mostra o botão "Selecionar"; em modo de seleção mostra o "X"
 * para sair e quantas estão selecionadas. À direita, quantas obras
 * estão a mostrar do total.
 */
@Composable
private fun SelectionRow(
    selectionMode: Boolean,
    selectedCount: Int,
    visibleCount: Int,
    totalCount: Int,
    onEnterSelection: () -> Unit,
    onExitSelection: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            IconButton(onClick = onExitSelection) {
                Icon(Icons.Filled.Close, contentDescription = "Sair da seleção")
            }
            Text(
                text = if (selectedCount == 1) "1 selecionado" else "$selectedCount selecionados",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            TextButton(onClick = onEnterSelection) { Text("Selecionar") }
            Text(
                text = "· $selectedCount selecionados",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "$visibleCount de $totalCount itens",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Barra inferior do modo selecionar (1.3.5): contagem + as duas ações
 * reais. Sem seleção, os botões ficam desativados — nada de ação
 * decorativa.
 */
@Composable
private fun SelectionBottomBar(
    selectedCount: Int,
    onRemoveFavorites: () -> Unit,
    onAssignCategory: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (selectedCount == 1) "1 selecionado" else "$selectedCount selecionados",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(
            onClick = onRemoveFavorites,
            enabled = selectedCount > 0
        ) { Text("Remover dos favoritos") }
        OutlinedButton(
            onClick = onAssignCategory,
            enabled = selectedCount > 0
        ) { Text("Atribuir categoria") }
    }
}

/** Linha de opção do diálogo "Categoria": rádio + nome, a ocupar a largura toda. */
@Composable
private fun CategoryOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Abas de categoria própria estilo Komikku (1.3.4): uma linha compacta
 * de abas com contagem ("Todas (272)", "Lendo (12)", ...), rolagem
 * horizontal. Substitui a linha de chips da 1.3.2 — as abas ocupam
 * menos altura e a grade de mangás começa logo abaixo. O "+" abre a
 * gestão de categorias (criar/renomear/apagar, igual a antes).
 */
@Composable
private fun CategoryTabsRow(
    categories: List<CategoryEntity>,
    categoryCounts: Map<Long?, Int>,
    uncategorizedCount: Int,
    totalCount: Int,
    categoryFilter: Long,
    onCategoryChange: (Long) -> Unit,
    onManageClick: () -> Unit
) {
    val selectedIndex = when (categoryFilter) {
        CATEGORY_ALL -> 0
        CATEGORY_NONE -> categories.size + 1
        else -> {
            val index = categories.indexOfFirst { it.id == categoryFilter }
            if (index >= 0) index + 1 else 0
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedIndex,
            edgePadding = 16.dp,
            modifier = Modifier.weight(1f)
        ) {
            CategoryTab(
                label = "Todas ($totalCount)",
                selected = categoryFilter == CATEGORY_ALL,
                onClick = { onCategoryChange(CATEGORY_ALL) }
            )
            categories.forEach { category ->
                CategoryTab(
                    label = "${category.name} (${categoryCounts[category.id] ?: 0})",
                    selected = categoryFilter == category.id,
                    onClick = { onCategoryChange(category.id) }
                )
            }
            CategoryTab(
                label = "Sem categoria ($uncategorizedCount)",
                selected = categoryFilter == CATEGORY_NONE,
                onClick = { onCategoryChange(CATEGORY_NONE) }
            )
        }
        IconButton(onClick = onManageClick) {
            Icon(Icons.Filled.Add, contentDescription = "Gerir categorias")
        }
    }
}

/** Uma aba da linha de categorias: texto com contagem, negrito quando selecionada. */
@Composable
private fun CategoryTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Tab(
        selected = selected,
        onClick = onClick,
        text = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    )
}

/**
 * Barra de ações da Biblioteca, variante B (1.3.7): Ordenar (contorno,
 * com menu) + Filtros (teal cheio, com o filtro ativo no rótulo) +
 * Buscar (contorno, abre a tela de busca) + grade/lista (teal quando
 * está em grade). O resto dos filtros vive na secção recolhível
 * ([LibraryFilterPanel]).
 */
@Composable
private fun LibraryToolbar(
    sort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit,
    filtersLabel: String,
    filtersExpanded: Boolean,
    onFiltersToggle: () -> Unit,
    gridMode: Boolean,
    onGridModeChange: (Boolean) -> Unit,
    onSearchClick: () -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box {
            OutlinedButton(onClick = { sortMenuExpanded = true }) {
                Icon(Icons.Filled.Sort, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(sort.label)
            }
            DropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false }
            ) {
                LibrarySort.values().forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            onSortChange(option)
                            sortMenuExpanded = false
                        }
                    )
                }
            }
        }
        Button(
            onClick = onFiltersToggle,
            colors = ButtonDefaults.buttonColors(
                containerColor = LibraryTeal,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.FilterList, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = filtersLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = if (filtersExpanded) "▾" else "▸")
        }
        OutlinedButton(onClick = onSearchClick) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Buscar")
        }
        IconButton(onClick = { onGridModeChange(!gridMode) }) {
            Icon(
                imageVector = if (gridMode) Icons.Filled.ViewList else Icons.Filled.GridView,
                contentDescription = if (gridMode) "Ver como lista" else "Ver como grade",
                tint = if (gridMode) LibraryTeal else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Secção de filtros recolhível da Biblioteca (1.3.4): filtro de estado
 * + géneros ("Temas" e grade "Categorias"). Antes ficava sempre
 * visível e ocupava a tela quase toda; agora só abre quando se toca
 * em "Filtros" na barra.
 *
 * Correção do "filtro invisível" da 1.3.3: os botões da grade mostram
 * o estado selecionado (fundo destacado) e a linha "Temas" rola até
 * ao género selecionado (via [genreListState], controlado pela tela);
 * o género selecionado está sempre na lista (a tela acrescenta-o aos
 * 12 mais frequentes quando cai fora), por isso um filtro ativo sem
 * nenhum chip marcado é impossível.
 *
 * (1.3.5, mockup v2): quando aberta, a secção mostra também a
 * ordenação ("Ordenar por"), para o painel aberto corresponder ao
 * mockup — ordenação, status, temas e categorias.
 */
@Composable
private fun LibraryFilterPanel(
    sort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit,
    filter: LibraryFilter,
    onFilterChange: (LibraryFilter) -> Unit,
    genres: List<String>,
    selectedGenre: String?,
    onGenreToggle: (String?) -> Unit,
    genreListState: LazyListState,
    showClear: Boolean,
    onClearFilters: () -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        // Ordenar por (1.3.5, mockup v2): o mesmo menu da barra, agora
        // também dentro do painel aberto.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ordenar por:",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Box {
                OutlinedButton(onClick = { sortMenuExpanded = true }) {
                    Text(sort.label)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("▾")
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    LibrarySort.values().forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                onSortChange(option)
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryFilter.values().forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { onFilterChange(option) },
                    label = { Text(option.label) }
                )
            }
        }
        // Chips de tema e grade de categorias (1.3.3, agora dentro da
        // secção recolhível): espelho da aba Anime — os géneros mais
        // frequentes dos favoritos do tipo selecionado; a grade mostra
        // os 9 primeiros, 3 por linha. Tocar num género filtra a lista
        // por baixo; tocar no género já selecionado (ou em "Todos")
        // volta a "Todos". Só aparece quando já há géneros guardados.
        if (genres.isNotEmpty()) {
            SectionHeader(title = "Temas")
            LazyRow(
                state = genreListState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedGenre == null,
                        onClick = { onGenreToggle(null) },
                        label = { Text("Todos") }
                    )
                }
                items(genres) { genre ->
                    FilterChip(
                        selected = selectedGenre == genre,
                        onClick = { onGenreToggle(genre) },
                        label = { Text(genre) }
                    )
                }
            }
            SectionHeader(title = "Categorias")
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
                            val genreSelected = selectedGenre == genre
                            OutlinedButton(
                                onClick = { onGenreToggle(genre) },
                                modifier = Modifier.weight(1f),
                                // (1.3.6) Rótulos completos: o botão tinha
                                // o padding por defeito e o texto cortado
                                // com reticências ("Sobrenat…",
                                // "Artes Mar…"). Texto mais pequeno, duas
                                // linhas sem corte e padding horizontal
                                // reduzido — "Sobrenatural" e
                                // "Artes Marciais" cabem inteiros.
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (genreSelected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        Color.Transparent
                                    },
                                    contentColor = if (genreSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Visible
                                )
                            }
                        }
                        // Completa a linha quando não há 3 géneros.
                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (showClear) {
            TextButton(
                onClick = onClearFilters,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("Limpar filtros")
            }
        }
    }
}

/** Texto de contagem com singular/plural ("1 obra" / "261 obras"). */
private fun countLabel(count: Int, singular: String = "obra", plural: String = "obras"): String =
    if (count == 1) "1 $singular" else "$count $plural"

/**
 * Rótulo do dia do histórico (1.3.4, modelo do Komikku): "Hoje",
 * "Ontem" ou a data em dd/MM/yyyy.
 */
private fun historyDayLabel(millis: Long): String {
    if (millis <= 0L) return "Sem data"
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    return when (date) {
        today -> "Hoje"
        today.minusDays(1) -> "Ontem"
        else -> formatDateBr(millis)
    }
}

/**
 * Anime = fonte ANIMEFIRE (1.3.6): a fonte Animes Online (ANIME) foi
 * removida; tudo o resto (MangaFlix, Manhastro, Vegitoons, ...) é mangá.
 */
private fun FavoriteEntity.isAnime(): Boolean =
    SourceId.fromName(source) == SourceId.ANIMEFIRE

private fun HistoryEntity.isAnime(): Boolean =
    SourceId.fromName(source) == SourceId.ANIMEFIRE

/** Separação Mangás × Animes (1.3.1), antes de qualquer outro filtro. */
private fun List<FavoriteEntity>.filterKind(kind: LibraryKind): List<FavoriteEntity> =
    when (kind) {
        LibraryKind.ALL -> this
        LibraryKind.MANGA -> filter { !it.isAnime() }
        LibraryKind.ANIME -> filter { it.isAnime() }
    }

private fun List<HistoryEntity>.filterHistoryKind(kind: LibraryKind): List<HistoryEntity> =
    when (kind) {
        LibraryKind.ALL -> this
        LibraryKind.MANGA -> filter { !it.isAnime() }
        LibraryKind.ANIME -> filter { it.isAnime() }
    }

/** Filtro de categoria própria (1.3.2): combina com Mangás/Animes e com o filtro. */
private fun List<FavoriteEntity>.filterCategory(categoryFilter: Long): List<FavoriteEntity> =
    when (categoryFilter) {
        CATEGORY_ALL -> this
        CATEGORY_NONE -> filter { it.categoryId == null }
        else -> filter { it.categoryId == categoryFilter }
    }

/** Filtro de género (1.3.3): combina com Mangás/Animes, a categoria própria e o filtro. */
private fun List<FavoriteEntity>.filterGenre(genre: String?): List<FavoriteEntity> =
    if (genre == null) this else filter { genre in it.genreList() }

/**
 * Preenchimento dos géneros dos favoritos em segundo plano (1.3.3).
 *
 * Porquê: o backup .tachibk não guarda géneros e os favoritos importados
 * dele nascem com a coluna vazia — sem isto a grade "Categorias" ficaria
 * vazia para quem importou a biblioteca. O ViewModel busca os detalhes
 * (a mesma chamada da DetailsScreen, que já devolve os géneros reais da
 * fonte) de até 50 favoritos de mangá sem géneros por sessão, um de cada
 * vez e com uma pausa curta, e grava-os no banco — a grade vai crescendo
 * sozinha a cada abertura da Biblioteca, sem apagar nada. Cada favorito
 * só é buscado uma vez: depois de gravado, sai da lista de pendentes.
 * Animes ficam fora (o details() de anime precisa do detailUrl, que o
 * favorito não guarda) e GoldenManga também (site morto); os animes
 * ganham géneros ao serem favoritados a partir das listas, que já os trazem.
 */
class LibraryGenreViewModel(private val repository: LibraryRepository) : ViewModel() {

    private var backfillStarted = false

    /**
     * Preenchimento em segundo plano (1.3.5): só arranca quando
     * [autoUpdateMetadata] é true — a preferência é lida pela tela
     * (SettingsStore.autoUpdateMetadata, com fallback true enquanto a
     * propriedade não existir). Com a preferência desligada, os géneros
     * só chegam quando a obra é favoritada ou os detalhes são abertos.
     */
    fun backfillGenres(favorites: List<FavoriteEntity>, autoUpdateMetadata: Boolean = true) {
        if (!autoUpdateMetadata) return
        if (backfillStarted) return
        val pending = favorites.filter {
            !it.isAnime() && it.genreList().isEmpty() &&
                SourceId.fromName(it.source) != SourceId.GOLDENMANGA
        }.take(50)
        if (pending.isEmpty()) return
        backfillStarted = true
        viewModelScope.launch {
            for (fav in pending) {
                runCatching {
                    val work = fav.toWork()
                    val mangaSource = when (work.source) {
                        SourceId.MANGAFLIX -> Sources.mangaFlix
                        SourceId.MANHASTRO -> Sources.manhastro
                        SourceId.VEGITOONS -> Sources.vegitoons
                        SourceId.IMPERIO_BRITANNIA -> Sources.imperioBritannia
                        SourceId.MANGAFIRE -> Sources.mangaFire
                        else -> null
                    }
                    val source = mangaSource ?: return@runCatching
                    val apiWork = WorkIdNormalizer.normalizeWork(work)
                    val (fullWork, _) = source.details(apiWork)
                    if (fullWork.genres.isNotEmpty()) {
                        repository.updateFavoriteGenres(fav.workKey, fullWork.genres)
                    }
                }
                delay(300)
            }
        }
    }
}

/** "Não lidas" = sem nenhum progresso salvo; "Em andamento" = já começou a ler; "Só baixados" = com capítulos guardados para ler offline. */
private fun List<FavoriteEntity>.filterFavorites(
    filter: LibraryFilter,
    progress: List<ProgressEntity>,
    downloadedWorkKeys: Set<String> = emptySet()
): List<FavoriteEntity> {
    val readKeys = progress.map { it.workKey }.toSet()
    return when (filter) {
        LibraryFilter.ALL -> this
        LibraryFilter.UNREAD -> filter { it.workKey !in readKeys }
        LibraryFilter.IN_PROGRESS -> filter { it.workKey in readKeys }
        LibraryFilter.DOWNLOADED -> filter { it.workKey in downloadedWorkKeys }
    }
}

private fun List<FavoriteEntity>.sortFavorites(
    sort: LibrarySort,
    history: List<HistoryEntity>,
    progress: List<ProgressEntity>
): List<FavoriteEntity> {
    val lastReadAt = history.associate { it.workKey to it.updatedAt }
    val lastProgressAt = progress
        .groupBy { it.workKey }
        .mapValues { (_, entries) -> entries.maxOf { it.updatedAt } }
    // Última atividade: progresso mais recente, senão histórico, senão data de favorito.
    fun recentAt(fav: FavoriteEntity): Long =
        maxOf(lastProgressAt[fav.workKey] ?: 0L, lastReadAt[fav.workKey] ?: 0L, fav.addedAt)
    // "Mais lidos": nº de capítulos com posição salva; desempate pela leitura mais recente.
    val readCount = progress.groupBy { it.workKey }.mapValues { (_, entries) -> entries.size }
    return when (sort) {
        LibrarySort.TITLE -> sortedBy { it.title.lowercase() }
        LibrarySort.RECENT -> sortedByDescending { recentAt(it) }
        LibrarySort.MOST_READ -> sortedWith(
            compareByDescending<FavoriteEntity> { readCount[it.workKey] ?: 0 }
                .thenByDescending { recentAt(it) }
        )
    }
}

/** "52.0" → "52"; "52.5" fica "52.5". */
private fun formatChapterNumber(number: Float): String =
    if (number == number.toInt().toFloat()) number.toInt().toString() else number.toString()

/**
 * Selo do cartão da Biblioteca (1.3.2): se a obra já foi lida, o capítulo/
 * episódio em que o usuário parou ("Cap. 52" / "Ep. 12"); se ainda não leu
 * nada, o total de capítulos conhecido ("352 caps"); sem nenhum dos dois, null.
 */
private fun badgeTextFor(fav: FavoriteEntity, lastProgress: ProgressEntity?): String? =
    when {
        lastProgress != null -> if (fav.isAnime()) {
            "Ep. ${formatChapterNumber(lastProgress.chapterNumber)}"
        } else {
            "Cap. ${formatChapterNumber(lastProgress.chapterNumber)}"
        }
        fav.totalChapters > 0 -> "${fav.totalChapters} caps"
        else -> null
    }

/**
 * Selo de capítulos novos (1.3.5, mockup v2): "N novos" quando o total
 * de capítulos conhecido é maior que o último capítulo lido. Só existe
 * quando os dois valores são conhecidos — sem último capítulo lido não
 * dá para saber o que é novo, por isso não se inventa.
 */
private fun newChaptersBadge(fav: FavoriteEntity, lastProgress: ProgressEntity?): String? {
    val last = lastProgress ?: return null
    if (fav.totalChapters <= 0) return null
    val newCount = fav.totalChapters - last.chapterNumber.toInt()
    if (newCount <= 0) return null
    return if (newCount == 1) "1 novo" else "$newCount novos"
}

/**
 * Junta o selo de progresso/total com o selo de capítulos novos num só
 * texto: o WorkCard só tem um selo por cima da capa, por isso os dois
 * vão juntos ("3 novos · Cap. 52") em vez de um tapar o outro.
 */
private fun combineBadges(mainBadge: String?, newBadge: String?): String? = when {
    mainBadge != null && newBadge != null -> "$newBadge · $mainBadge"
    mainBadge != null -> mainBadge
    else -> newBadge
}

/** Reconstrói um Work a partir do favorito salvo; os detalhes são recarregados na tela de detalhes. */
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
 * Cartão de favorito (1.3.7, variante B): só o título por baixo da
 * capa, como no mockup — o total de capítulos continua no selo da capa
 * (via badgeText) e nos detalhes da obra. Selo de progresso/total por
 * cima da capa (1.3.2); toque longo entra no modo selecionar (1.3.5).
 * Em modo de seleção mostra uma checkbox no canto da capa e o toque
 * alterna a seleção.
 */
@Composable
private fun FavoriteCard(
    fav: FavoriteEntity,
    badgeText: String?,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSelect: () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        WorkCard(
            work = fav.toWork(),
            onClick = onClick,
            badgeText = badgeText,
            onLongClick = onLongClick
        )
        if (selectionMode) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggleSelect() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
            )
        }
    }
}

private fun HistoryEntity.toWork(): Work = Work(
    id = workKey.substringAfter(":"),
    source = SourceId.fromName(source),
    title = title,
    coverUrl = coverUrl,
    description = "",
    genres = emptyList(),
    status = "",
    detailUrl = "",
    extraInfo = ""
)

@Composable
private fun HistoryRow(item: HistoryEntity, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.coverUrl,
            contentDescription = "Capa de ${item.title}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 48.dp, height = 68.dp)
                .clip(RoundedCornerShape(8.dp))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val lastChapter = item.lastChapterName
            if (!lastChapter.isNullOrBlank()) {
                Text(
                    text = lastChapter,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val date = formatDateBr(item.updatedAt)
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
