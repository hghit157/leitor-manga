package com.multifontes.leitor.ui.screens

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.multifontes.leitor.model.Episode
import com.multifontes.leitor.ui.nav.WorkStore

// Player de anime com WebView.
//
// O vídeo toca DENTRO do WebView, na página do episódio (ex. Animes Online).
// Nenhuma URL de vídeo é inventada e nenhum mp4 é extraído do embed.
//
// Limite conhecido: o player depende do embed do site. Se a Cloudflare
// desafiar a requisição ou o embed mudar, o vídeo pode não tocar — nesse
// caso a tela ainda mostra a página do episódio e o usuário pode tentar
// recarregar ou abrir a página no navegador do celular.
// A tela cheia usa um FrameLayout sobre a janela da Activity; ao sair do
// vídeo em tela cheia (ou ao voltar), a view é removida e a tela volta.

/** User-Agent de celular para o site servir o player móvel. */
private const val MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

@Composable
fun PlayerScreen(navController: NavController) {
    val work = WorkStore.work
    val episode = WorkStore.currentEpisode
    val context = LocalContext.current
    val activity = context as? Activity

    // Referências do WebView e da view de tela cheia, para o botão voltar.
    var webView by remember { mutableStateOf<WebView?>(null) }
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Sair da tela cheia antes de voltar da tela (ou do WebView).
    fun exitFullscreen() {
        val view = customView ?: return
        val callback = customViewCallback
        (activity?.window?.decorView as? ViewGroup)?.removeView(view)
        callback?.onCustomViewHidden()
        customView = null
        customViewCallback = null
    }

    BackHandler(enabled = customView != null || webView?.canGoBack() == true) {
        when {
            customView != null -> exitFullscreen()
            webView?.canGoBack() == true -> webView?.goBack()
            else -> navController.popBackStack()
        }
    }

    // Sem episódio selecionado: estado vazio com botão Voltar.
    if (episode == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(text = "Nenhum episódio selecionado.", color = Color.White)
            Button(
                onClick = { navController.popBackStack() },
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Text(text = "Voltar")
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Header: voltar + título do anime + "Episódio N".
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = work?.title ?: "Anime",
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Episódio ${episode.number}" +
                        episode.name.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty(),
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Aviso discreto sobre o player do site.
        Text(
            text = "O vídeo roda no player do site — se pedir para abrir algo fora, volte.",
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // WebView do episódio. Recriado quando o episódio muda (key).
        Box(modifier = Modifier.weight(1f)) {
            androidx.compose.runtime.key(episode.id) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.userAgentString = MOBILE_USER_AGENT
                            // Mantém a navegação dentro do WebView.
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    url: String,
                                ): Boolean {
                                    view.loadUrl(url)
                                    return true
                                }
                            }
                            // Suporte a vídeo em tela cheia.
                            webChromeClient = object : WebChromeClient() {
                                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                                    val decor = activity?.window?.decorView as? ViewGroup ?: return
                                    val fullscreenLayout = FrameLayout(ctx).apply {
                                        setBackgroundColor(android.graphics.Color.BLACK)
                                        addView(
                                            view,
                                            ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                            ),
                                        )
                                    }
                                    decor.addView(
                                        fullscreenLayout,
                                        ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                        ),
                                    )
                                    customView = fullscreenLayout
                                    customViewCallback = callback
                                }

                                override fun onHideCustomView() {
                                    exitFullscreen()
                                }
                            }
                            // Carrega a página do episódio (o player embed fica nela).
                            loadUrl(episode.pageUrl)
                        }
                    },
                    update = { view ->
                        webView = view
                    },
                    onRelease = { view ->
                        // Sai da tela cheia, se estiver nela, e destrói o WebView.
                        exitFullscreen()
                        view.stopLoading()
                        view.destroy()
                        if (webView === view) webView = null
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Anterior / próximo episódio, por número.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val prev = previousEpisode(episode)
            val next = nextEpisode(episode)
            IconButton(
                onClick = { prev?.let { WorkStore.currentEpisode = it } },
                enabled = prev != null,
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = "Episódio anterior",
                    tint = Color.White,
                )
            }
            Text(
                text = "Episódio ${episode.number}",
                color = Color.White,
            )
            IconButton(
                onClick = { next?.let { WorkStore.currentEpisode = it } },
                enabled = next != null,
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Próximo episódio",
                    tint = Color.White,
                )
            }
        }
    }
}

/** Episódio anterior na lista (por número), se existir. */
private fun previousEpisode(current: Episode): Episode? =
    WorkStore.episodes.sortedBy { it.number }.lastOrNull { it.number < current.number }

/** Próximo episódio na lista (por número), se existir. */
private fun nextEpisode(current: Episode): Episode? =
    WorkStore.episodes.sortedBy { it.number }.firstOrNull { it.number > current.number }
