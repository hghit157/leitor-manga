package com.multifontes.leitor.ui.screens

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.multifontes.leitor.R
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

        // Fundo personalizado
        BackgroundSettingsSection()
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
