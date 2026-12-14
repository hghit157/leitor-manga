package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
 * NOTA 1.3.5 — CORREÇÃO DO TEXTO ESCURO (bug da 1.3.4): no Material3 o
 * tema não define uma cor de conteúdo por defeito (fica preto) e o
 * Scaffold transparente não a fornece, por isso os textos sem cor
 * explícita ficavam pretos no tema escuro ("Ajustes", "Tema", "Preto
 * absoluto", títulos da Biblioteca...). O content() agora corre dentro
 * de um CompositionLocalProvider que força LocalContentColor para a cor
 * de texto do tema (onBackground: quase branco no escuro, quase preto
 * no claro) — resolve todas as telas de uma vez. Textos com cor
 * explícita (ex.: Color.White do player, onSurfaceVariant das
 * descrições) não mudam, porque a cor explícita ganha sempre.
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
        // 1.3.5: força a cor do texto do tema para todo o conteúdo
        // (ver NOTA 1.3.5 no cabeçalho deste ficheiro).
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
        ) {
            content()
        }
    }
}
