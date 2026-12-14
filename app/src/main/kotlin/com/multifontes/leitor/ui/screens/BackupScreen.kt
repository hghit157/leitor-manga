// Tela de backup e restauração: exporta/importa o backup JSON próprio
// do app e importa .tachibk do Komikku/Tachiyomi.
//
// Ligação (para o coordenador — esta tela não se registra sozinha):
// ver o trecho no relatório final.
package com.multifontes.leitor.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.multifontes.leitor.data.backup.BackupManager
import com.multifontes.leitor.data.backup.TachibkImportSummary
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.data.settings.SettingsStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupScreen(
    navController: NavHostController,
    repository: LibraryRepository,
    settingsStore: SettingsStore? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember(repository) { BackupManager(repository) }

    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var lastImport by remember { mutableStateOf<TachibkImportSummary?>(null) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    fun runJob(block: suspend () -> Unit) {
        busy = true
        status = null
        scope.launch {
            try {
                block()
            } catch (e: Exception) {
                status = "Erro: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingExportJson ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        runJob {
            manager.writeToUri(context, uri, json)
            settingsStore?.markBackupDone()
            status = "Backup exportado."
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runJob {
            val backup = manager.readFromUri(context, uri)
            val summary = manager.restore(backup)
            settingsStore?.markBackupDone()
            lastImport = null
            status = "Backup restaurado: ${summary.favoritesAdded} favoritos novos " +
                "(${summary.favoritesAlreadyThere} já estavam aqui), " +
                "${summary.progressRestored} progressos e " +
                "${summary.historyRestored} itens de histórico."
        }
    }

    val importTachibkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runJob {
            val bytes = withContext(Dispatchers.IO) {
                manager.readBytes(context, uri)
            }
            val summary = manager.importTachibk(bytes)
            lastImport = summary
            if (summary.error == null) settingsStore?.markBackupDone()
            status = if (summary.error != null) {
                "Não foi possível importar: ${summary.error}"
            } else {
                "${summary.imported} obras importadas de ${summary.totalEntries} no backup."
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onClick = { navController.popBackStack() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
        }
        Text(
            text = "Backup e restauração",
            style = MaterialTheme.typography.displayMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Exporte sua biblioteca em JSON ou traga de volta um backup " +
                "do Komikku/Tachiyomi (.tachibk). A importação não apaga o que " +
                "já está na biblioteca.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                runJob {
                    val json = manager.exportJson(settingsStore?.toMap() ?: emptyMap())
                    pendingExportJson = json
                    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    exportLauncher.launch("leitor-backup-$date.json")
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Exportar backup (JSON)") }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { importJsonLauncher.launch(arrayOf("application/json")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Importar backup (JSON)") }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { importTachibkLauncher.launch("*/*") },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Importar .tachibk (Komikku)") }

        status?.let {
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = it, style = MaterialTheme.typography.bodyLarge)
        }

        lastImport?.let { summary ->
            if (summary.error == null && summary.skipped.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "${summary.skipped.size} obras não reconhecidas " +
                        "(de outras fontes, não entraram na biblioteca):",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(summary.skipped) { skipped ->
                        val source = skipped.sourceName ?: "fonte ${skipped.sourceId}"
                        Text(
                            text = "• ${skipped.title} ($source)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
