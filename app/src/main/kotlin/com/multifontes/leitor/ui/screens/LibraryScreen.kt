package com.multifontes.leitor.ui.screens

import android.content.Context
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.db.FavoriteEntity
import com.multifontes.leitor.db.HistoryEntity
import com.multifontes.leitor.db.ProgressEntity
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.nav.Routes
import com.multifontes.leitor.ui.nav.WorkStore

private const val LIBRARY_PREFS = "library_prefs"
private const val KEY_SORT = "sort"
private const val KEY_FILTER = "filter"
private const val KEY_GRID = "grid"
private const val KEY_KIND = "kind"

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
 * Regra: source == ANIME → Animes; todas as outras fontes → Mangás.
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

    fun savePrefs() {
        prefs.edit()
            .putString(KEY_SORT, sort.name)
            .putString(KEY_FILTER, filter.name)
            .putBoolean(KEY_GRID, gridMode)
            .putString(KEY_KIND, kind.name)
            .apply()
    }

    fun openWork(work: Work) {
        WorkStore.work = work
        WorkStore.chapters = emptyList()
        WorkStore.episodes = emptyList()
        navController.navigate(Routes.DETAILS)
    }

    // Lista filtrada/ordenada da aba Favoritos, calculada uma vez e reaproveitada
    // pelo cabeçalho (contagem) e pela grade/lista. A separação Mangás/Animes
    // (kind) aplica-se primeiro e combina com o filtro, a ordenação e a vista.
    val kindFavorites = favorites.filterKind(kind)
    val visibleFavorites = kindFavorites
        .filterFavorites(filter, progress, downloadedWorkKeys.toSet())
        .sortFavorites(sort, history, progress)
    // O Histórico respeita a mesma separação Mangás/Animes (1.3.1).
    val visibleHistory = history.filterHistoryKind(kind)
    // Contagem do cabeçalho: reflete a seleção ativa (kind + filtro).
    // Sem filtro mostra o total da seleção; com filtro mostra quantas o
    // filtro atual apanhou de quantas há na seleção.
    val countText = when (selectedTab) {
        0 -> if (filter == LibraryFilter.ALL) {
            countLabel(kindFavorites.size)
        } else {
            "${visibleFavorites.size} de ${countLabel(kindFavorites.size)}"
        }
        else -> countLabel(visibleHistory.size, "item no histórico", "itens no histórico")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Biblioteca",
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )
        Text(
            text = countText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
        )
        // Seletor Mangás | Animes (1.3.1): fica acima das tabs Favoritos/
        // Histórico e vale para as duas — é uma linha de chips, como os
        // filtros que já existem, sem mexer no layout atual.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryKind.values().forEach { option ->
                FilterChip(
                    selected = kind == option,
                    onClick = { kind = option; savePrefs() },
                    label = { Text(option.label) }
                )
            }
        }
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Favoritos") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Histórico") }
            )
        }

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
                    LibraryControls(
                        sort = sort,
                        onSortChange = { sort = it; savePrefs() },
                        filter = filter,
                        onFilterChange = { filter = it; savePrefs() },
                        gridMode = gridMode,
                        onGridModeChange = { gridMode = it; savePrefs() }
                    )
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
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(visible, key = { it.workKey }) { fav ->
                                FavoriteCard(fav) { openWork(fav.toWork()) }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(visible, key = { it.workKey }) { fav ->
                                FavoriteCard(fav) { openWork(fav.toWork()) }
                            }
                        }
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
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(visibleHistory) { item ->
                            HistoryRow(item) { openWork(item.toWork()) }
                            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}

/** Barra de ordenação, filtro e alternância grade/lista da aba Favoritos. */
@Composable
private fun LibraryControls(
    sort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit,
    filter: LibraryFilter,
    onFilterChange: (LibraryFilter) -> Unit,
    gridMode: Boolean,
    onGridModeChange: (Boolean) -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(onClick = { sortMenuExpanded = true }) {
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
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { onGridModeChange(!gridMode) }) {
                Icon(
                    imageVector = if (gridMode) Icons.Filled.ViewList else Icons.Filled.GridView,
                    contentDescription = if (gridMode) "Ver como lista" else "Ver como grade"
                )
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
    }
}

/** Texto de contagem com singular/plural ("1 obra" / "261 obras"). */
private fun countLabel(count: Int, singular: String = "obra", plural: String = "obras"): String =
    if (count == 1) "1 $singular" else "$count $plural"

/** Anime = fonte ANIME; tudo o resto (MangaFlix, Manhastro, Vegitoons, ...) é mangá. */
private fun FavoriteEntity.isAnime(): Boolean = SourceId.fromName(source) == SourceId.ANIME

private fun HistoryEntity.isAnime(): Boolean = SourceId.fromName(source) == SourceId.ANIME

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

/** Cartão de favorito com o total de capítulos por baixo (1.3.0); sem total conhecido, nada a mostrar. */
@Composable
private fun FavoriteCard(fav: FavoriteEntity, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        WorkCard(work = fav.toWork(), onClick = onClick)
        if (fav.totalChapters > 0) {
            Text(
                text = if (fav.totalChapters == 1) "1 cap." else "${fav.totalChapters} caps.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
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
