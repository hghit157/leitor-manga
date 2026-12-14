package com.multifontes.leitor.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.model.Episode
import com.multifontes.leitor.ui.nav.WorkStore

// Player de anime com WebView + Arc Player (1.2.0).
//
// Como o vídeo chega: o Animes Online guarda o embed em
// meta_box.ero_embed — uma página do host anidrive.click/token/<token>.
// Essa página NÃO é o ficheiro de vídeo, e o host não tem API pública
// para resolver o token num link direto: o stream (.m3u8/.mp4) só aparece
// em runtime, dentro do player do host. Por isso o app:
//   1. abre a página do player do host (embedUrl) direto no WebView —
//      sem passar pela página do episódio, que às vezes nem carrega;
//      se falhar, volta para a página do episódio (pageUrl);
//   2. observa as requisições do WebView (shouldInterceptRequest) e,
//      quando aparece o stream de vídeo, mostra o botão
//      "Assistir no Arc Player", que manda o link por ACTION_VIEW;
//   3. sem stream detectado, o WebView continua como antes — nada de
//      player falso: o botão só existe quando há link real.
//
// O Arc Player (com.videoplayer.arcplayer) tem de estar instalado; sem
// ele, o botão abre o seletor de players do sistema. O link pode ser
// assinado e expirar — é capturado na hora, para o episódio aberto.

/** User-Agent de celular para o site servir o player móvel. */
private const val MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

@Composable
fun PlayerScreen(navController: NavController, repository: LibraryRepository) {
    val work = WorkStore.work
    val episode = WorkStore.currentEpisode
    val context = LocalContext.current
    val activity = context as? Activity

    // Referências do WebView e da view de tela cheia, para o botão voltar.
    var webView by remember { mutableStateOf<WebView?>(null) }
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    // Link direto do vídeo capturado do player do host (null = ainda não detectado).
    var streamUrl by remember { mutableStateOf<String?>(null) }
    // true quando a página do player falhou e já voltámos para a página do episódio.
    var triedFallback by remember { mutableStateOf(false) }

    // Grava o episódio assistido (alimenta o tracker "Meus animes" da aba Anime).
    LaunchedEffect(episode?.id) {
        streamUrl = null
        triedFallback = false
        val ep = episode
        val w = work
        if (ep != null && w != null) {
            runCatching { repository.saveEpisodeProgress(w, ep, WorkStore.episodes.size) }
        }
    }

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
            text = if (streamUrl != null) {
                "Vídeo detectado — dá para assistir no Arc Player abaixo."
            } else {
                "O vídeo roda no player do site — se pedir para abrir algo fora, volte."
            },
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // Botão do Arc Player: só aparece quando há um link real de vídeo capturado.
        if (streamUrl != null) {
            Button(
                onClick = { openInArcPlayer(context, streamUrl!!) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Text(text = "Assistir no Arc Player", modifier = Modifier.padding(start = 8.dp))
            }
        }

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

                                // Captura o stream de vídeo: qualquer requisição
                                // .m3u8/.mp4 feita pelo player do host é o link
                                // direto do episódio. Roda fora da UI thread —
                                // por isso o post para atualizar o estado.
                                override fun shouldInterceptRequest(
                                    view: WebView,
                                    request: WebResourceRequest,
                                ): WebResourceResponse? {
                                    val url = request.url.toString()
                                    if (isStreamUrl(url)) {
                                        view.post { if (streamUrl == null) streamUrl = url }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                // Sonda barata: um <video> no documento principal
                                // (o do iframe é cross-origin e não dá para ler).
                                override fun onPageFinished(view: WebView, url: String) {
                                    view.evaluateJavascript(
                                        "(function(){var v=document.querySelector('video');" +
                                            "return v?(v.currentSrc||v.src||''):''})()",
                                    ) { result ->
                                        val src = result?.trim('"').orEmpty()
                                        if (isStreamUrl(src)) {
                                            if (streamUrl == null) streamUrl = src
                                        }
                                    }
                                }

                                // Se a página do player do host falhar, volta
                                // para a página do episódio (só uma vez).
                                override fun onReceivedError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    error: android.webkit.WebResourceError,
                                ) {
                                    if (request.isForMainFrame && !triedFallback &&
                                        episode.embedUrl != null
                                    ) {
                                        triedFallback = true
                                        view.loadUrl(episode.pageUrl)
                                    }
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
                            // Carrega a página do player do host quando há
                            // embed; senão, a página do episódio como antes.
                            loadUrl(episode.embedUrl ?: episode.pageUrl)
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

/** true quando a URL parece ser o ficheiro/playlist do vídeo (e não a página do player). */
private fun isStreamUrl(url: String): Boolean {
    if (url.isBlank()) return false
    val lower = url.lowercase()
    return lower.contains(".m3u8") || lower.contains(".mp4")
}

/**
 * Abre o vídeo no Arc Player (com.videoplayer.arcplayer) por ACTION_VIEW.
 * Sem o Arc instalado, tenta o seletor de players do sistema; sem player
 * nenhum, avisa com Toast. Não inventa link: só recebe o capturado.
 */
private fun openInArcPlayer(context: Context, url: String) {
    val uri = Uri.parse(url)
    val arcIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "video/*")
        setPackage("com.videoplayer.arcplayer")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(arcIntent)
        return
    } catch (_: ActivityNotFoundException) {
        // Arc Player não instalado: deixa o sistema escolher outro player.
    }
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/*")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "Instale o Arc Player para assistir fora do app.",
            Toast.LENGTH_LONG,
        ).show()
    }
}
