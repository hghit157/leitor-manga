package com.multifontes.leitor.ui.screens

import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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

// Tela de configurações: aparência (tema + cor de destaque), idioma e leitura.
@Composable
fun SettingsScreen(navController: NavHostController, settingsStore: SettingsStore) {
    val settings by settingsStore.settings.collectAsState()
    val scrollState = rememberScrollState()
    var showChangelog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(vertical = 8.dp),
        )

        // Aparência
        SectionTitle(stringResource(R.string.settings_appearance))

        SectionLabel(stringResource(R.string.settings_theme))
        OptionRow(
            label = stringResource(R.string.settings_theme_system),
            selected = settings.themeMode == ThemeMode.SYSTEM,
            onClick = { settingsStore.setThemeMode(ThemeMode.SYSTEM) },
        )
        OptionRow(
            label = stringResource(R.string.settings_theme_dark),
            selected = settings.themeMode == ThemeMode.DARK,
            onClick = { settingsStore.setThemeMode(ThemeMode.DARK) },
        )
        OptionRow(
            label = stringResource(R.string.settings_theme_light),
            selected = settings.themeMode == ThemeMode.LIGHT,
            onClick = { settingsStore.setThemeMode(ThemeMode.LIGHT) },
        )

        // Preto absoluto (1.3.4, ideia do Komikku): fundo totalmente preto
        // no tema escuro; poupa bateria em telas AMOLED.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Preto absoluto")
                Text(
                    text = "Fundo totalmente preto no tema escuro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.pureBlack,
                onCheckedChange = { settingsStore.setPureBlack(it) },
            )
        }

        SectionLabel(stringResource(R.string.settings_accent))
        Accent.values().forEach { accent ->
            val label = when (accent) {
                Accent.VIOLET -> stringResource(R.string.settings_accent_violet)
                Accent.PINK -> stringResource(R.string.settings_accent_pink)
                Accent.TEAL -> stringResource(R.string.settings_accent_teal)
                Accent.AMBER -> stringResource(R.string.settings_accent_amber)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { settingsStore.setAccent(accent) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = settings.accent == accent,
                    onClick = { settingsStore.setAccent(accent) },
                )
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accentColors(accent).primary),
                )
                Text(
                    text = label,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }

        // Idioma
        SectionTitle(stringResource(R.string.settings_language))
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

        // Leitura
        SectionTitle(stringResource(R.string.settings_reading))

        SectionLabel(stringResource(R.string.settings_reading_direction))
        OptionRow(
            label = stringResource(R.string.settings_reading_direction_ltr),
            selected = settings.readingDirection == ReadingDirection.LTR,
            onClick = { settingsStore.setReadingDirection(ReadingDirection.LTR) },
        )
        OptionRow(
            label = stringResource(R.string.settings_reading_direction_rtl),
            selected = settings.readingDirection == ReadingDirection.RTL,
            onClick = { settingsStore.setReadingDirection(ReadingDirection.RTL) },
        )

        SectionLabel(stringResource(R.string.settings_reading_layout))
        OptionRow(
            label = stringResource(R.string.settings_reading_layout_vertical),
            selected = settings.readingLayout == ReadingLayout.VERTICAL,
            onClick = { settingsStore.setReadingLayout(ReadingLayout.VERTICAL) },
        )
        OptionRow(
            label = stringResource(R.string.settings_reading_layout_paged),
            selected = settings.readingLayout == ReadingLayout.PAGED,
            onClick = { settingsStore.setReadingLayout(ReadingLayout.PAGED) },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.settings_keep_screen_on))
                Text(
                    text = stringResource(R.string.settings_keep_screen_on_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.keepScreenOn,
                onCheckedChange = { settingsStore.setKeepScreenOn(it) },
            )
        }

        // Downloads offline
        DownloadsSection(settingsStore)

        // Fundo personalizado
        BackgroundSettingsSection()

        // Backup e restauração
        SectionTitle(stringResource(R.string.settings_backup))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { navController.navigate(Routes.BACKUP) }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = stringResource(R.string.settings_backup_desc))
        }
        Text(
            text = "Último backup: ${formatLastBackup(settings.lastBackupAtMillis)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp),
        )

        // Sobre
        SectionTitle("Sobre")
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

/** Gestão dos downloads offline: Wi-Fi, espaço ocupado, apagar por obra e apagar todos. */
@Composable
private fun DownloadsSection(settingsStore: SettingsStore) {
    val context = LocalContext.current
    val settings by settingsStore.settings.collectAsState()
    val downloadManager = remember(context) { DownloadProvider.get(context) }
    val scope = rememberCoroutineScope()
    val downloads by downloadManager.downloads().collectAsState(initial = emptyList())
    val totalSize by downloadManager.totalDownloadSize().collectAsState(initial = 0L)
    val byWork = downloads.groupBy { it.workKey }

    SectionTitle("Downloads")
    // Só baixar em Wi-Fi (1.3.5): com isto ligado, o DownloadManager recusa
    // downloads sem Wi-Fi — poupa os dados móveis.
    SwitchRow(
        title = "Baixar só no Wi-Fi",
        desc = "Economiza dados móveis baixando apenas em Wi-Fi.",
        checked = settings.wifiOnlyDownloads,
        onCheckedChange = { settingsStore.setWifiOnlyDownloads(it) },
    )
    // Espaço livre no aparelho (1.3.4, ideia do Komikku — "Dados e
    // armazenamento"): lê a partição de dados internos.
    val storageInfo = remember(context) {
        runCatching {
            val stat = StatFs(context.filesDir.path)
            "Espaço livre no aparelho: ${formatDownloadSize(stat.availableBytes)} de ${formatDownloadSize(stat.totalBytes)}"
        }.getOrNull()
    }
    if (storageInfo != null) {
        Text(
            text = storageInfo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
    // Atualizar metadados automaticamente (1.3.5): capas e descrições
    // atualizadas periodicamente — a ligação é feita na LibraryScreen.
    SwitchRow(
        title = "Atualizar metadados automaticamente",
        desc = "Busca capas e descrições atualizadas periodicamente.",
        checked = settings.autoUpdateMetadata,
        onCheckedChange = { settingsStore.setAutoUpdateMetadata(it) },
    )
    // Buscar capítulos ao adicionar aos favoritos (1.3.5): procura novos
    // capítulos ao adicionar à biblioteca — a ligação é feita na DetailsScreen.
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

/** "1,5 MB" / "340 KB" / "128 B". */
private fun formatDownloadSize(bytes: Long): String = when {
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

/** "Nunca" quando nunca houve backup; senão "há X min/horas/dias". */
private fun formatLastBackup(millis: Long): String {
    if (millis <= 0L) return "Nunca"
    val minutes = (System.currentTimeMillis() - millis) / 60_000
    return when {
        minutes < 1 -> "agora mesmo"
        minutes < 60 -> "há $minutes min"
        minutes < 60 * 24 -> "há ${minutes / 60} h"
        else -> "há ${minutes / (60 * 24)} dias"
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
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
        )
    }
}
