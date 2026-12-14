package com.multifontes.leitor.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.model.Episode
import com.multifontes.leitor.ui.nav.WorkStore

// Player de anime com ExoPlayer próprio (Media3) + WebView (1.3.1).
//
// Como o vídeo chega: o Animes Online guarda o embed em
// meta_box.ero_embed — uma página do host anidrive.click/token/<token>.
// Essa página NÃO é o ficheiro de vídeo, e o host não tem API pública
// para resolver o token num link direto: o stream (.m3u8/.mp4) só aparece
// em runtime, dentro do player do host. Por isso o app:
//   1. abre a página do player do host (embedUrl) direto no WebView —
//      sem passar pela página do episódio, que às vezes nem carrega;
//      se falhar (erro de rede ou HTTP, ex. 404), volta UMA vez para
//      a página do episódio (pageUrl);
//   2. observa as requisições do WebView (shouldInterceptRequest) e,
//      quando aparece o stream de vídeo, entrega-o ao ExoPlayer
//      (Media3), que toca dentro do app com controlos nativos
//      (play/pausa, seek, tela cheia). O WebView fica por baixo,
//      em pausa, só como mecanismo que disparou o carregamento;
//   3. sem stream detectado, o WebView continua visível e bem
//      configurado para o player do site tocar — é o fallback.
//      Se o ExoPlayer falhar (erro de reprodução), volta sozinho
//      ao player do site e avisa; o utilizador pode tentar de novo
//      no player do app pelo botão abaixo do vídeo.
//   4. se a página do episódio também falhar, mostra um estado de
//      erro visível com "Tentar de novo" e "Abrir no navegador" —
//      nunca fica numa tela branca/parada sem explicar nada.
//
// DIAGNÓSTICO 1.3.1 — por que o WebView sozinho falhava (1.3.0):
// CONFIRMADO NO CÓDIGO (a 1.3.1 corrige):
//   - mixedContentMode NÃO estava definido: o defeito é
//     MIXED_CONTENT_NEVER_ALLOW, por isso qualquer recurso HTTP
//     (o stream ou scripts do player do host) dentro da página
//     HTTPS era bloqueado em silêncio. Agora é
//     MIXED_CONTENT_ALWAYS_ALLOW.
//   - Cookies de terceiros NÃO estavam aceites: o player do host
//     pode precisar deles (sessão/token). Agora
//     CookieManager.setAcceptThirdPartyCookies(webView, true).
//   - databaseEnabled NÃO estava definido: alguns players usam
//     IndexedDB/WebSQL. Agora é true.
//   - shouldOverrideUrlLoading engolia TODAS as navegações
//     (view.loadUrl(url) + return true), incluindo esquemas que o
//     WebView não sabe tratar (intent://, market://) — falhavam
//     sem explicação. Agora só http(s) fica no WebView; o resto
//     vai para o sistema por ACTION_VIEW.
// HIPÓTESE, NÃO TESTÁVEL DA VM (só no celular):
//   - Cloudflare a desafiar o WebView no anidrive.click /
//     animesonline.io (da VM os dois dão 403; o fluxo do player
//     NÃO dá para testar aqui). Se for isto, o sintoma é a página
//     do embed a falhar ou a ficar parada, e o fallback para a
//     página do episódio também pode falhar — o estado de erro
//     mostra o código e "Abrir no navegador" resolve.
//   - O stream pode vir por HTTP (ver AndroidManifest: sem
//     usesCleartextTraffic, o Android 9+ bloqueia tráfego HTTP
//     fora do WebView — o ExoPlayer também falharia). Se o
//     ExoPlayer der erro num stream HTTP, é o próximo passo.
// O Arc Player foi descartado por decisão do utilizador (1.3.1):
// nenhuma referência a ele resta neste ficheiro.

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
    // URL que o WebView está a tentar carregar agora (embedUrl ou, após
    // o fallback, pageUrl). É ela que "Tentar de novo" recarrega.
    var currentUrl by remember { mutableStateOf(episode?.embedUrl ?: episode?.pageUrl ?: "") }
    // Mensagem de erro da última falha do frame principal (null = sem erro).
    var loadError by remember { mutableStateOf<String?>(null) }
    // URL que falhou por último; impede o onPageFinished da página de
    // erro de apagar o estado de erro antes da hora.
    var failedUrl by remember { mutableStateOf<String?>(null) }
    // true quando o utilizador escolheu o player do site (ou o ExoPlayer
    // falhou): o WebView fica visível mesmo com stream capturado.
    var useSitePlayer by remember { mutableStateOf(false) }
    // Mensagem do último erro do ExoPlayer (null = sem erro).
    var playerError by remember { mutableStateOf<String?>(null) }
    // Tela cheia do ExoPlayer (botão de tela cheia do PlayerView).
    var playerFullscreen by remember { mutableStateOf(false) }

    // ExoPlayer próprio: criado quando o stream é capturado, com os
    // cabeçalhos do site (Referer + cookies do WebView) para os links
    // assinados do host não serem recusados. Libertado quando o stream
    // muda (outro episódio) ou ao sair da tela.
    val exoPlayer = remember(streamUrl) {
        val url = streamUrl ?: return@remember null
        val headers = mutableMapOf<String, String>()
        val referer = episode?.embedUrl ?: episode?.pageUrl
        if (!referer.isNullOrBlank()) headers["Referer"] = referer
        CookieManager.getInstance().getCookie(url)
            ?.takeIf { it.isNotBlank() }
            ?.let { headers["Cookie"] = it }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(MOBILE_USER_AGENT)
            .setDefaultRequestProperties(headers)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build().apply {
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        playWhenReady = false
                        playerError = error.message?.takeIf { it.isNotBlank() }
                            ?: "Erro ao reproduzir (código ${error.errorCode})"
                        // Volta sozinho ao player do site; o utilizador
                        // pode tentar de novo no player do app abaixo.
                        useSitePlayer = true
                    }
                })
                setMediaItem(MediaItem.fromUri(url))
                prepare()
                playWhenReady = true
            }
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer?.release() }
    }

    // ExoPlayer visível = stream capturado, sem erro e sem o utilizador
    // ter escolhido o player do site.
    val showExoPlayer = streamUrl != null && !useSitePlayer && playerError == null

    // Quando o ExoPlayer está visível, o WebView fica em pausa para o
    // player do site não tocar por cima (som em duplicado); quando
    // volta ao site, o WebView retoma.
    LaunchedEffect(showExoPlayer) {
        if (showExoPlayer) webView?.onPause() else webView?.onResume()
    }

    // Grava o episódio assistido (alimenta o tracker "Meus animes" da aba Anime).
    LaunchedEffect(episode?.id) {
        streamUrl = null
        triedFallback = false
        loadError = null
        failedUrl = null
        useSitePlayer = false
        playerError = null
        playerFullscreen = false
        currentUrl = episode?.embedUrl ?: episode?.pageUrl ?: ""
        val ep = episode
        val w = work
        if (ep != null && w != null) {
            runCatching { repository.saveEpisodeProgress(w, ep, WorkStore.episodes.size) }
        }
    }

    // Sair da tela cheia antes de voltar da tela (ou do WebView).
    // Trata os dois modos: tela cheia do ExoPlayer e custom view do WebView.
    fun exitFullscreen() {
        playerFullscreen = false
        val view = customView ?: return
        val callback = customViewCallback
        (activity?.window?.decorView as? ViewGroup)?.removeView(view)
        callback?.onCustomViewHidden()
        customView = null
        customViewCallback = null
    }

    BackHandler(enabled = playerFullscreen || customView != null || webView?.canGoBack() == true) {
        when {
            playerFullscreen -> playerFullscreen = false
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
        // Escondido em tela cheia do ExoPlayer.
        if (!playerFullscreen) {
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

            // Aviso discreto sobre o player.
            Text(
                text = when {
                    showExoPlayer -> "A tocar no player do app."
                    streamUrl != null -> "Vídeo detectado — a tocar no player do site."
                    else -> "O vídeo roda no player do site — se pedir para abrir algo fora, volte."
                },
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        // Área do vídeo: WebView por baixo, ExoPlayer por cima quando há
        // stream. Em tela cheia do ExoPlayer ocupa a tela toda.
        Box(
            modifier = if (playerFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier.weight(1f)
            },
        ) {
            // WebView do episódio. Recriado quando o episódio muda (key).
            androidx.compose.runtime.key(episode.id) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            // 1.3.1: sem isto, recursos HTTP (stream/scripts
                            // do host) dentro da página HTTPS eram
                            // bloqueados em silêncio.
                            settings.mixedContentMode =
                                WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.userAgentString = MOBILE_USER_AGENT
                            // 1.3.1: o player do host pode precisar de
                            // cookies de terceiros (sessão/token).
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance()
                                .setAcceptThirdPartyCookies(this, true)
                            // Mantém a navegação http(s) dentro do WebView;
                            // outros esquemas vão para o sistema.
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    url: String,
                                ): Boolean {
                                    if (url.startsWith("http://") || url.startsWith("https://")) {
                                        view.loadUrl(url)
                                        return true
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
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
                                    // A página de erro também dispara
                                    // onPageFinished: só limpa o erro quando a
                                    // página que terminou não é a que falhou.
                                    if (url != failedUrl) {
                                        loadError = null
                                        failedUrl = null
                                    }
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

                                // Erro de rede no frame principal (ex. sem
                                // ligação, host fora do ar). Um 404 NÃO cai
                                // aqui — cai no onReceivedHttpError abaixo.
                                override fun onReceivedError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    error: android.webkit.WebResourceError,
                                ) {
                                    if (!request.isForMainFrame) return
                                    val message = error.description?.toString()
                                        ?.takeIf { it.isNotBlank() }
                                        ?: "Falha de rede (${error.errorCode})"
                                    handleMainFrameError(view, request.url.toString(), message)
                                }

                                // Erro HTTP no frame principal — inclui o 404
                                // (nginx) que antes deixava a tela parada sem
                                // cair no fallback nem mostrar nada.
                                override fun onReceivedHttpError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    errorResponse: WebResourceResponse,
                                ) {
                                    if (!request.isForMainFrame) return
                                    handleMainFrameError(
                                        view,
                                        request.url.toString(),
                                        "Erro ${errorResponse.statusCode}",
                                    )
                                }

                                // Uma navegação nova para outra URL limpa um
                                // erro antigo (ex. o utilizador tocou num link
                                // dentro da página do episódio).
                                override fun onPageStarted(
                                    view: WebView,
                                    url: String,
                                    favicon: Bitmap?,
                                ) {
                                    if (url != failedUrl) {
                                        loadError = null
                                        failedUrl = null
                                    }
                                }

                                // Falha do frame principal: no máximo UM
                                // fallback automático embedUrl -> pageUrl.
                                // Depois disso (ou se a URL que falhou já for
                                // a pageUrl), mostra o estado de erro e só
                                // volta a tentar por ação do utilizador.
                                private fun handleMainFrameError(
                                    view: WebView,
                                    url: String,
                                    message: String,
                                ) {
                                    val embed = episode.embedUrl
                                    if (url == embed && embed != null && !triedFallback) {
                                        triedFallback = true
                                        loadError = null
                                        failedUrl = null
                                        currentUrl = episode.pageUrl
                                        view.loadUrl(episode.pageUrl)
                                        return
                                    }
                                    // O fallback já aconteceu (ou a falha foi
                                    // noutra URL): não insiste, só regista.
                                    // Se o embed voltar a falhar enquanto o
                                    // fallback já está a carregar, ignora — é
                                    // o mesmo falhanço, não um novo.
                                    if (url == embed && triedFallback) return
                                    failedUrl = url
                                    currentUrl = url
                                    loadError = message
                                }
                            }
                            // Suporte a vídeo em tela cheia (player do site).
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
                            currentUrl = episode.embedUrl ?: episode.pageUrl
                            loadUrl(currentUrl)
                        }
                    },
                    update = { view ->
                        webView = view
                        // Mantém o estado de pausa do WebView coerente
                        // quando a visibilidade do ExoPlayer muda.
                        if (showExoPlayer) view.onPause() else view.onResume()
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

            // Player próprio (ExoPlayer/Media3) por cima do WebView quando
            // há stream capturado. Controlos nativos do PlayerView
            // (play/pausa, seek, tela cheia).
            if (showExoPlayer && exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            setFullscreenButtonClickListener {
                                playerFullscreen = !playerFullscreen
                                setFullscreenButtonState(playerFullscreen)
                            }
                        }
                    },
                    update = { view ->
                        view.player = exoPlayer
                        view.setFullscreenButtonState(playerFullscreen)
                    },
                    onRelease = { view ->
                        view.player = null
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Estado de erro: cobre a área do WebView quando a página
            // atual falhou (embed e episódio, ou só o episódio). O
            // WebView fica por baixo; "Tentar de novo" recarrega a URL
            // atual, sem novo fallback automático.
            if (loadError != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Não foi possível carregar o vídeo.",
                        color = Color.White,
                    )
                    Text(
                        text = loadError ?: "",
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Button(
                        onClick = {
                            loadError = null
                            failedUrl = null
                            webView?.loadUrl(currentUrl)
                        },
                        modifier = Modifier.padding(top = 16.dp),
                    ) {
                        Text(text = "Tentar de novo")
                    }
                    Button(
                        onClick = { openInBrowser(context, currentUrl) },
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Text(text = "Abrir no navegador")
                    }
                }
            }
        }

        // Alternar entre o player do app e o do site (só com stream
        // capturado). Também mostra o erro do ExoPlayer, quando houve.
        if (!playerFullscreen && streamUrl != null) {
            if (playerError != null) {
                Text(
                    text = "O player do app falhou: ${playerError ?: ""}",
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            TextButton(
                onClick = {
                    if (useSitePlayer) {
                        // Tentar de novo no player do app.
                        playerError = null
                        useSitePlayer = false
                        exoPlayer?.let {
                            it.setMediaItem(MediaItem.fromUri(streamUrl!!))
                            it.prepare()
                            it.playWhenReady = true
                        }
                    } else {
                        useSitePlayer = true
                        exoPlayer?.playWhenReady = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Text(
                    text = if (useSitePlayer) {
                        "Tentar no player do app"
                    } else {
                        "Assistir no player do site"
                    },
                    color = Color.White,
                )
            }
        }

        // Anterior / próximo episódio, por número.
        // Escondido em tela cheia do ExoPlayer.
        if (!playerFullscreen) {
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
 * Abre uma URL no navegador do sistema por ACTION_VIEW. Sem navegador,
 * avisa com Toast. Não inventa URL: só recebe a que o player tentou.
 */
private fun openInBrowser(context: Context, url: String) {
    if (url.isBlank()) return
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Nenhum navegador disponível.", Toast.LENGTH_LONG).show()
    }
}
