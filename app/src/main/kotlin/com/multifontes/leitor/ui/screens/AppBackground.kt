package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.multifontes.leitor.data.settings.BackgroundStore

/**
 * Desenha o fundo personalizado do usuário atrás do [content], com um véu
 * escuro por cima para o texto continuar legível. Sem imagem salva, só
 * mostra o conteúdo, sem mudar nada.
 */
@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val backgroundFile = BackgroundStore.getBackgroundFile(context)

    Box(modifier = Modifier.fillMaxSize()) {
        if (backgroundFile != null) {
            AsyncImage(
                model = backgroundFile,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Véu escuro (~60%) para manter a leitura.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
            )
        }
        content()
    }
}
