package com.multifontes.leitor.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.multifontes.leitor.data.settings.BackgroundStore

/** Secção de fundo personalizado para a tela de configurações. */
@Composable
fun BackgroundSettingsSection() {
    val context = LocalContext.current
    var hasBackground by remember {
        mutableStateOf(BackgroundStore.getBackgroundFile(context) != null)
    }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && BackgroundStore.saveBackground(context, uri)) {
            hasBackground = true
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = "Fundo personalizado",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Escolha uma imagem da galeria para usar como fundo do app.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = { picker.launch("image/*") }) {
            Text("Escolher imagem da galeria")
        }
        if (hasBackground) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    BackgroundStore.removeBackground(context)
                    hasBackground = false
                }
            ) {
                Text("Remover fundo personalizado")
            }
        }
    }
}
