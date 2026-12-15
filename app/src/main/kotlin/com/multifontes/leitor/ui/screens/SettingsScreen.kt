package com.multifontes.leitor.ui.screens

import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.multifontes.leitor.data.downloads.DownloadProvider
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.multifontes.leitor.R
import com.multifontes.leitor.data.CHANGELOG
import com.multifontes.leitor.data.ChangelogEntry
import com.multifontes.leitor.data.settings.Accent
import com.multifontes.leitor.data.settings.AppLanguage
import com.multifontes.leitor.data.settings.ReadingDirection
import com.multifontes.leitor.data.settings.ReadingLayout
import com.multifontes.leitor.data.settings.SettingsStore
import com.multifontes.leitor.data.settings.ThemeMode
import com.multifontes.leitor.ui.nav.Routes
import com.multifontes.leitor.ui.theme.accentColors

// Tela de configurações (variante C — Ousada, mockup aprovado, 1.3.7):
// título enorme, cartão hero em gradiente teal, cartões grandes de tema,
// círculos de cor de destaque e as secções como cartões expansíveis com
// ícone teal, título, subtítulo e chevron. A versão mostrada é sempre a
// atual (CHANGELOG.first().version = "1.3.7") — o mockup trazia "1.3.6",
// número antigo, e não foi copiado.
@Composable
fun SettingsScreen(navController: NavHostController, settingsStore: SettingsStore) {
    val settings by settingsStore.settings.collectAsState()
    val scrollState = rememberScrollState()
    var showDirectionDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )

        HeroCard()

        // Tema: 3 cartões grandes (Sistema / Escuro / Claro). O "Preto
        // absoluto" vive dentro do cartão Escuro, como no mockup.
        SectionTitle(stringResource(R.string.settings_theme))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ThemeCard(
                label = stringResource(R.string.settings_theme_system),
                selected = settings.themeMode == ThemeMode.SYSTEM,
                onClick = { settingsStore.setThemeMode(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f),
            ) {
                ThemePreviewSystem()
            }
            ThemeCard(
                label = stringResource(R.string.settings_theme_dark),
                selected = settings.themeMode == ThemeMode.DARK,
                onClick = { settingsStore.setThemeMode(ThemeMode.DARK) },
                modifier = Modifier.weight(1f),
            ) {
                ThemePreviewSolid(Color(0xFF0F172A))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Preto absoluto",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = settings.pureBlack,
                        onCheckedChange = { settingsStore.setPureBlack(it) },
                    )
                }
            }
            ThemeCard(
                label = stringResource(R.string.settings_theme_light),
                selected = settings.themeMode == ThemeMode.LIGHT,
                onClick = { settingsStore.setThemeMode(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
            ) {
                ThemePreviewSolid(Color.White)
            }
        }

        // Cor de destaque: 4 círculos grandes; o ativo leva o anel.
        SectionTitle(stringResource(R.string.settings_accent))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Accent.values().forEach { accent ->
                val color = accentColors(accent).primary
                val selected = settings.accent == accent
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable { settingsStore.setAccent(accent) }
                        .then(
                            if (selected) Modifier.border(3.dp, color, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
        }

        // Leitura: direção, layout e tela ligada.
        SettingCard(
            icon = Icons.Filled.MenuBook,
            title = stringResource(R.string.settings_reading),
            subtitle = "Direção, layout e tela ligada",
        ) {
            // Direção de leitura: linha com ">" que abre o diálogo de
            // escolha, em vez das duas opções diretas na tela.
            NavRow(
                title = stringResource(R.string.settings_reading_direction),
                desc = "Como as páginas avançam ao ler",
                onClick = { showDirectionDialog = true },
            )
            // Layout: interruptor — ligado é vertical (rolagem contínua),
            // desligado é paginado (uma página por vez).
            SwitchRow(
                title = "Layout",
                desc = "Layout vertical ou paginado",
                checked = settings.readingLayout == ReadingLayout.VERTICAL,
                onCheckedChange = {
                    settingsStore.setReadingLayout(
                        if (it) ReadingLayout.VERTICAL else ReadingLayout.PAGED
                    )
                },
            )
            SwitchRow(
                title = stringResource(R.string.settings_keep_screen_on),
                desc = "Evita que a tela desligue durante a leitura",
                checked = settings.keepScreenOn,
                onCheckedChange = { settingsStore.setKeepScreenOn(it) },
            )
        }

        // Downloads offline: Wi-Fi, espaço, apagar por obra e apagar todos.
        DownloadsCard(settingsStore)

        // Backup: criar e restaurar abrem a tela de backup.
        SettingCard(
            icon = Icons.Filled.CloudUpload,
            title = "Backup",
            subtitle = "Último backup: ${formatLastBackup(settings.lastBackupAtMillis)}",
        ) {
            NavRow(
                title = "Criar backup",
                desc = "Exportar dados e progresso para arquivo",
                onClick = { navController.navigate(Routes.BACKUP) },
            )
            NavRow(
                title = "Restaurar backup",
                desc = "Importar dados de um backup anterior",
                onClick = { navController.navigate(Routes.BACKUP) },
            )
        }

        // Sobre: versão atual + changelog expansível.
        AboutCard()

        // Idioma — o mockup C não mostra, mas PT/EN é funcionalidade real
        // e fica: o cartão mostra o idioma atual e abre as opções.
        SettingCard(
            icon = Icons.Filled.Language,
            title = stringResource(R.string.settings_language),
            subtitle = if (settings.language == AppLanguage.PT) {
                stringResource(R.string.settings_language_pt)
            } else {
                stringResource(R.string.settings_language_en)
            },
        ) {
            OptionRow(
                label = stringResource(R.string.settings_language_pt),
                selected = settings.language == AppLanguage.PT,
                onClick = { settingsStore.setLanguage(AppLanguage.PT) },
            )
            OptionRow(
                label = stringResource(R.string.settings_language_en),
                selected = settings.language == AppLanguage.EN,
                onClick = { settingsStore.setLanguage(AppLanguage.EN) },
            )
            Text(
                text = stringResource(R.string.settings_language_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        // Fundo personalizado (secção própria, noutro ficheiro).
        BackgroundSettingsSection()

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Diálogo da direção de leitura: esquerda para direita ou direita
    // para esquerda; a escolha fecha o diálogo logo que é tocada.
    if (showDirectionDialog) {
        AlertDialog(
            onDismissRequest = { showDirectionDialog = false },
            title = { Text(stringResource(R.string.settings_reading_direction)) },
            text = {
                Column {
                    OptionRow(
                        label = stringResource(R.string.settings_reading_direction_ltr),
                        selected = settings.readingDirection == ReadingDirection.LTR,
                        onClick = {
                            settingsStore.setReadingDirection(ReadingDirection.LTR)
                            showDirectionDialog = false
                        },
                    )
                    OptionRow(
                        label = stringResource(R.string.settings_reading_direction_rtl),
                        selected = settings.readingDirection == ReadingDirection.RTL,
                        onClick = {
                            settingsStore.setReadingDirection(ReadingDirection.RTL)
                            showDirectionDialog = false
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDirectionDialog = false }) {
                    Text("Fechar")
                }
            },
        )
    }
}

/** Cartão hero do mockup C: gradiente teal, 3 capas sobrepostas e o lema. */
@Composable
private fun HeroCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF0FA98A), Color(0xFF0B2B3A))
                )
            )
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .height(96.dp),
            ) {
                MiniCover(
                    top = Color(0xFF7C5CFF),
                    bottom = Color(0xFF3B2A7A),
                    offsetX = 0.dp,
                    offsetY = 6.dp,
                    rotation = -8f,
                )
                MiniCover(
                    top = Color(0xFFFF5C8A),
                    bottom = Color(0xFF7A2A4A),
                    offsetX = 34.dp,
                    offsetY = 0.dp,
                    rotation = 0f,
                )
                MiniCover(
                    top = Color(0xFFFF9F1C),
                    bottom = Color(0xFF7A3A00),
                    offsetX = 68.dp,
                    offsetY = 8.dp,
                    rotation = 8f,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Sua biblioteca, do seu jeito",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                lineHeight = 28.sp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Uma "capa" estilizada do hero: sem capas reais no projeto, usa um
 * gradiente e o ícone de livro — o mockup mostra capas de mangá, que o
 * app não tem como drawable.
 */
@Composable
private fun MiniCover(
    top: Color,
    bottom: Color,
    offsetX: androidx.compose.ui.unit.Dp,
    offsetY: androidx.compose.ui.unit.Dp,
    rotation: Float,
) {
    Box(
        modifier = Modifier
            .offset(x = offsetX, y = offsetY)
            .size(width = 64.dp, height = 88.dp)
            .rotate(rotation)
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(listOf(top, bottom))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.MenuBook,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(28.dp),
        )
    }
}

/** Um dos 3 cartões grandes de tema (Sistema / Escuro / Claro). */
@Composable
private fun ThemeCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(
                if (selected) {
                    Modifier.border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(16.dp),
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Pré-visualização do tema Sistema: metade clara, metade escura. */
@Composable
private fun ThemePreviewSystem() {
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 76.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(
                1.dp,
                MaterialTheme.colorScheme.onSurfaceVariant,
                RoundedCornerShape(8.dp),
            ),
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color.White),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color(0xFF0F172A)),
            )
        }
    }
}

/** Pré-visualização de um tema sólido (Escuro / Claro). */
@Composable
private fun ThemePreviewSolid(color: Color) {
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 76.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .border(
                1.dp,
                MaterialTheme.colorScheme.onSurfaceVariant,
                RoundedCornerShape(8.dp),
            ),
    )
}

/**
 * Cartão de secção do mockup C: ícone teal, título, subtítulo e chevron;
 * toca para expandir e mostrar os ajustes da secção.
 */
@Composable
private fun SettingCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(if (expanded) 90f else 0f),
            )
        }
        if (expanded) {
            content()
        }
    }
}

/** Gestão dos downloads offline: Wi-Fi, espaço ocupado, apagar por obra e apagar todos. */
@Composable
private fun DownloadsCard(settingsStore: SettingsStore) {
    val context = LocalContext.current
    val settings by settingsStore.settings.collectAsState()
    val downloadManager = remember(context) { DownloadProvider.get(context) }
    val scope = rememberCoroutineScope()
    val downloads by downloadManager.downloads().collectAsState(initial = emptyList())
    val totalSize by downloadManager.totalDownloadSize().collectAsState(initial = 0L)
    val byWork = downloads.groupBy { it.workKey }

    // Espaço no aparelho (ideia do Komikku — "Dados e armazenamento"):
    // lê a partição de dados internos. O mockup mostra "4.2 GB de 123 GB"
    // — aqui são os valores reais: ocupado de total do aparelho.
    val storage = remember(context) {
        runCatching {
            val statFs = StatFs(context.filesDir.path)
            statFs.totalBytes to statFs.availableBytes
        }.getOrNull()
    }
    val totalBytes = storage?.first ?: 0L
    val freeBytes = storage?.second
    val usedBytes = if (totalBytes > 0L && freeBytes != null) totalBytes - freeBytes else 0L
    val usedFraction = if (totalBytes > 0L) {
        (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
            ) {
                Text(
                    text = "Downloads",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Wi-Fi, espaço e atualizações",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (totalBytes > 0L) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { usedFraction },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = "${formatDownloadSize(usedBytes)} de ${formatDownloadSize(totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(if (expanded) 90f else 0f),
            )
        }
        if (expanded) {
            // Só baixar em Wi-Fi (1.3.5): com isto ligado, o
            // DownloadManager recusa downloads sem Wi-Fi — poupa os dados móveis.
            SwitchRow(
                title = "Baixar só no Wi-Fi",
                desc = "Economiza dados móveis baixando apenas em Wi-Fi.",
                checked = settings.wifiOnlyDownloads,
                onCheckedChange = { settingsStore.setWifiOnlyDownloads(it) },
            )
            if (freeBytes != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Espaço livre no aparelho:")
                        Text(
                            text = "${formatDownloadSize(freeBytes)} livres • " +
                                "${formatDownloadSize(totalSize)} usados para downloads",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            // Atualizar metadados automaticamente (1.3.5): capas e
            // descrições atualizadas periodicamente — a ligação é feita na
            // LibraryScreen.
            SwitchRow(
                title = "Atualizar metadados automaticamente",
                desc = "Busca capas e descrições atualizadas periodicamente.",
                checked = settings.autoUpdateMetadata,
                onCheckedChange = { settingsStore.setAutoUpdateMetadata(it) },
            )
            // Buscar capítulos ao adicionar aos favoritos (1.3.5): procura
            // novos capítulos ao adicionar à biblioteca — a ligação é feita
            // na DetailsScreen.
            SwitchRow(
                title = "Buscar capítulos ao adicionar",
                desc = "Procura novos capítulos ao adicionar à biblioteca.",
                checked = settings.fetchDetailsOnFavorite,
                onCheckedChange = { settingsStore.setFetchDetailsOnFavorite(it) },
            )
            if (downloads.isEmpty()) {
                Text(
                    text = "Nenhum capítulo baixado para ler offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "${downloads.size} capítulo(s) baixado(s) • ${formatDownloadSize(totalSize)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                byWork.forEach { (workKey, chapters) ->
                    val size = chapters.sumOf { it.sizeBytes }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = chapters.first().workTitle,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = "${chapters.size} capítulo(s) • ${formatDownloadSize(size)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { scope.launch { downloadManager.deleteWorkDownloads(workKey) } }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Apagar downloads desta obra"
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { scope.launch { downloadManager.deleteAllDownloads() } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text("Apagar todos os downloads")
                }
            }
        }
    }
}

/** Cartão Sobre: versão atual + "Ver novidades" com o changelog. */
@Composable
private fun AboutCard() {
    var showChangelog by remember { mutableStateOf(false) }
    SettingCard(
        icon = Icons.Filled.Info,
        title = "Sobre",
        subtitle = "Versão ${CHANGELOG.first().version}",
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Versão")
                Text(
                    text = "Versão ${CHANGELOG.first().version}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showChangelog = !showChangelog }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Ver novidades")
                Text(
                    text = "Notas de atualização e changelog",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (showChangelog) "▾" else "▸",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Novidades: o que mudou em cada versão (só quando "Ver novidades" está aberto).
        if (showChangelog) {
            SectionTitle("Novidades")
            CHANGELOG.forEach { entry ->
                ChangelogEntryView(entry)
            }
        }
    }
}

/** "123 GB" / "4,2 GB" / "1,5 MB" / "340 KB" / "128 B". */
private fun formatDownloadSize(bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        if (gb >= 10) "%.0f GB".format(gb) else "%.1f GB".format(gb)
    }
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

/** Uma versão do registo de alterações, expansível; a versão mais recente começa aberta. */
@Composable
private fun ChangelogEntryView(entry: ChangelogEntry) {
    var expanded by remember { mutableStateOf(entry == CHANGELOG.first()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Versão ${entry.version}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (expanded) "▾" else "▸",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (expanded) {
            entry.points.forEach { point ->
                Text(
                    text = "• $point",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                )
            }
            entry.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title)
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

/** Linha de navegação: título + descrição e ">" à direita. */
@Composable
private fun NavRow(
    title: String,
    desc: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title)
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Nunca" quando nunca houve backup; senão "há X minutos/horas/dias". */
private fun formatLastBackup(millis: Long): String {
    if (millis <= 0L) return "Nunca"
    val minutes = (System.currentTimeMillis() - millis) / 60_000
    return when {
        minutes < 1 -> "agora mesmo"
        minutes < 60 -> if (minutes == 1L) "há 1 minuto" else "há $minutes minutos"
        minutes < 60 * 24 -> {
            val hours = minutes / 60
            if (hours == 1L) "há 1 hora" else "há $hours horas"
        }
        else -> {
            val days = minutes / (60 * 24)
            if (days == 1L) "há 1 dia" else "há $days dias"
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = label,
            modifier = Modifier.padding(start = 8.dp),
            // A opção ativa fica na cor de destaque, como no mockup.
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Unspecified,
        )
    }
}
