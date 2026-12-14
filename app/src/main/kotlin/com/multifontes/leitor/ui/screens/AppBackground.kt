package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.multifontes.leitor.data.settings.BackgroundStore

/**
 * Desenha o fundo personalizado do usuário atrás do [content], com um véu
 * da cor de fundo do tema por cima para o texto continuar legível (no
 * tema claro o véu é claro, no escuro é escuro). Sem imagem salva, só
 * mostra o conteúdo sobre o fundo do tema, sem mudar nada.
 *
 * NOTA 1.3.2: o fundo do tema é desenhado aqui como base porque o
 * Scaffold do NavGraph passou a ser transparente (antes ele tapava a
 * imagem com um fundo opaco); sem esta base, sem imagem o app ficaria
 * com o fundo da janela em vez do fundo do tema.
 * A imagem é re-lida sempre que [BackgroundStore.version] muda, por
 * isso aparece logo que é escolhida, sem reiniciar o app. Se a imagem
 * falhar a carregar (ficheiro corrompido), esconde-se em silêncio e
 * fica só o fundo do tema.
 */
@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val version by BackgroundStore.version.collectAsState()
    val backgroundFile = remember(version) { BackgroundStore.getBackgroundFile(context) }
    var loadFailed by remember(version) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (backgroundFile != null && !loadFailed) {
            AsyncImage(
                model = backgroundFile,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
            // Véu com a cor de fundo do tema (~55%) para manter a leitura.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
            )
        }
        content()
    }
}
