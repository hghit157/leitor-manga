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
import androidx.media3.common.MimeTypes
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
//   2. observa as requisições do WebView (shouldInterceptRequest) e
//      sonda o documento por JS (ver STREAM_PROBE_JS: <video>, as
//      entradas de performance — que listam até os fetches XHR do
//      player — e as URLs no HTML, ex. setup do jwplayer) para achar
//      o stream de vídeo, e entrega-o ao ExoPlayer (Media3), que toca
//      dentro do app com controlos nativos (play/pausa, seek, tela
//      cheia). O WebView fica por baixo, em pausa, só como mecanismo
//      que disparou o carregamento;
//   3. sem stream detectado, o WebView continua visível e bem
//      configurado para o player do site tocar — é o fallback.
//      Se o ExoPlayer falhar (erro de reprodução), volta sozinho
//      ao player do site e avisa com a mensagem real do erro; o
//      utilizador pode tentar de novo no player do app pelo botão
//      abaixo do vídeo.
//   4. se a página do episódio também falhar, mostra um estado de
//      erro visível com "Tentar de novo" e "Abrir no navegador" —
//      nunca fica numa tela branca/parada sem explicar nada.
//
// DIAGNÓSTICO 1.3.2 — por que o player do app falhava (1.3.1):
// CONFIRMADO NO CÓDIGO (a 1.3.2 corrige):
//   a. A captura SÓ via shouldInterceptRequest + <video> do documento
//      principal era fraca demais. O player do host carrega o stream
//      por JS (fetch/XHR ou MSE): o <video> do documento principal
//      muitas vezes nem existe (o player vive num iframe) ou tem
//      currentSrc "blob:" — blob/MSE nunca tem URL para capturar, e
//      a playlist (.m3u8) pedida por fetch só aparecia se o WebView
//      a expusesse via shouldInterceptRequest, o que nem sempre
//      acontece. Resultado: streamUrl ficava null e o player do app
//      nunca aparecia — ou aparecia com a URL errada. Agora há sondas
//      JS repetidas (onPageFinished + 2s/5s/10s) a ler <video>,
//      performance.getEntriesByType('resource') e o HTML.
//   b. isStreamUrl aceitava o PRIMEIRO .mp4/.m3u8 que aparecesse,
//      sem distinguir: um segmento (.ts), um .mp4 de anúncio/prévia
//      ou a playlist de uma qualidade baixa envenenava o streamUrl
//      para sempre (só entrava se fosse null). Agora há
//      classificação: segmentos/anúncios são rejeitados e uma .m3u8
//      (playlist mestra) substitui um .mp4 capturado antes.
//   c. Os cabeçalhos iam incompletos: só os cookies do host do
//      STREAM eram enviados — mas a sessão/token (ex. Cloudflare)
//      vive nos cookies do host do PLAYER (anidrive.click), e o
//      Referer era o único extra. Sem eles, o CDN recusa o link
//      assinado (403). Agora vão Referer + Origin do player e os
//      cookies dos DOIS hosts, fundidos.
//   d. MediaItem.fromUri(url) sem mimeType: o ExoPlayer adivinha o
//      formato pela extensão da URL — e os links assinados muitas
//      vezes NÃO têm extensão (.m3u8/.mp4 escondidos atrás de token).
//      Sem extensão, falha com formato não reconhecido. Agora o
//      mimeType é explícito quando a extensão existe, e sem extensão
//      há uma segunda tentativa automática como HLS antes de
//      desistir.
//   e. O erro do ExoPlayer era mostrado, mas a tela do player do
//      app não distinguia "a carregar" de "travado": sem estado de
//      READY, um stream lento parecia tela preta. Agora há estado de
//      carregamento ("A carregar o vídeo no player do app…") e a
//      mensagem de erro traz o código real (errorCodeName + causa).
// HIPÓTESE, NÃO TESTÁVEL DA VM (só no celular):
//   - Cloudflare a desafiar o WebView no anidrive.click /
//     animesonline.io (da VM os dois dão 403; o fluxo do player
//     NÃO dá para testar aqui).
//   - Se o host servir o vídeo SÓ por blob/MSE (sem nenhuma URL
//     .m3u8/.mp4/.mpd em fetch, performance ou HTML), o stream não
//     é capturável de jeito nenhum: nesse caso o player do app
//     simplesmente não aparece e o player do site toca — nunca uma
//     opção quebrada.
//   - O stream pode vir por HTTP (ver AndroidManifest:
//     usesCleartextTraffic=true, por isso o ExoPlayer também pode
//     buscar HTTP).
// O Arc Player foi descartado por decisão do utilizador (1.3.1):
// nenhuma referência a ele resta neste ficheiro.

/** User-Agent de celular para o site servir o player móvel. */
private const val MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

/**
 * Sonda JS que procura o stream dentro da página do player. Devolve
 * JSON.stringify de uma lista de URLs candidatas, vindas de 3 lados:
 *   - <video>/<source> do documento (currentSrc/src);
 *   - performance.getEntriesByType('resource'): lista TODOS os recursos
 *     que a página já buscou, incluindo os fetches XHR do player — é
 *     aqui que a playlist .m3u8 aparece mesmo quando o HTML não a tem;
 *   - o HTML cru (setup do jwplayer / sources:[{file:...}] / JSON nos
 *     <script>), com regex de URLs .m3u8/.mp4/.mpd.
 * Roda várias vezes (onPageFinished + 2s/5s/10s) porque o player do
 * host busca a playlist de forma assíncrona, depois do carregamento.
 * URLs blob: nunca entram aqui (o regex só casa http(s)) — blob/MSE
 * não tem URL capturável, e é o player do site que toca nesses casos.
 */
private const val STREAM_PROBE_JS = """
    (function(){var out=[];
    var push=function(u){if(u)out.push(u);};
    document.querySelectorAll('video,source').forEach(function(e){push(e.currentSrc);push(e.src);});
    try{performance.getEntriesByType('resource').forEach(function(r){push(r.name);});}catch(e){}
    var html=document.documentElement?document.documentElement.outerHTML:'';
    var re=/https?:\/\/[^\s"'\\<>]+?\.(m3u8|mp4|mpd)(\?[^\s"'\\<>]*)?/gi;
    var m;while((m=re.exec(html))!==null){push(m[0]);}
    return JSON.stringify(out);})()
""".trimIndent()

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
    // true quando o ExoPlayer já está a tentar o stream como HLS por a
    // URL não ter extensão para adivinhar o formato (ver mimeForStreamUrl).
    var exoHlsFallback by remember { mutableStateOf(false) }
    // true quando o ExoPlayer chegou a READY (vídeo a tocar ou pronto).
    var exoReady by remember { mutableStateOf(false) }
    // Token da página atual: invalida as sondas JS agendadas quando o
    // episódio ou a página muda (a sonda velha não pode trocar o stream).
    var probeToken by remember { mutableStateOf(0) }

    // Avalia uma URL candidata a stream e, se for melhor que a atual,
    // torna-a o stream do episódio. Roda na UI thread (quem chama a
    // partir do shouldInterceptRequest usa view.post).
    // Regras: segmentos (.ts/.m4s) e anúncios nunca são o stream; uma
    // .m3u8 (playlist mestra) vale mais que um .mp4 capturado antes
    // (muitas vezes anúncio/prévia); sem stream, aceita o primeiro.
    fun considerStreamUrl(rawUrl: String) {
        val resolved = resolveStreamUrl(rawUrl, currentUrl) ?: return
        val kind = classifyStreamUrl(resolved) ?: return
        val current = streamUrl
        val currentKind = current?.let { classifyStreamUrl(it) }
        val better = current == null ||
            (kind == StreamKind.HLS && currentKind != StreamKind.HLS) ||
            (kind == StreamKind.DASH && currentKind == StreamKind.MP4)
        if (better) streamUrl = resolved
    }

    // Sonda JS (ver STREAM_PROBE_JS) numa página ainda atual: extrai as
    // URLs candidatas e avalia cada uma. Sem .m3u8 ainda, as sondas
    // agendadas continuam — um .mp4 isolado pode ser só anúncio.
    fun probeStreamUrls(view: WebView, token: Int) {
        if (token != probeToken) return
        if (classifyStreamUrl(streamUrl ?: "") == StreamKind.HLS) return
        runCatching {
            view.evaluateJavascript(STREAM_PROBE_JS) { result ->
                if (token != probeToken) return@evaluateJavascript
                extractStreamUrlsFromJsResult(result).forEach { considerStreamUrl(it) }
            }
        }
    }

    // ExoPlayer próprio: criado quando o stream é capturado, com os
    // cabeçalhos do site (Referer + Origin + cookies do player E do
    // stream) para os links assinados do host não serem recusados, e
    // com o mimeType explícito quando a URL tem extensão. Libertado
    // quando o stream muda (outro episódio) ou ao sair da tela.
    val exoPlayer = remember(streamUrl, exoHlsFallback) {
        val url = streamUrl ?: return@remember null
        val mime = mimeForStreamUrl(url, exoHlsFallback)
        val headers = mutableMapOf<String, String>()
        val referer = episode?.embedUrl ?: episode?.pageUrl
        if (!referer.isNullOrBlank()) {
            headers["Referer"] = referer
            // Origin do player, como o fetch do navegador a enviaria.
            runCatching {
                val origin = java.net.URL(referer)
                headers["Origin"] = "${origin.protocol}://${origin.host}"
            }
        }
        // Cookies dos DOIS lados, fundidos por nome (o do stream ganha
        // em caso de colisão): os do player trazem a sessão/token (ex.
        // Cloudflare) e os do stream os do CDN. Só os do stream não
        // chegam — o cookie do player é o que autentica o link.
        CookieManager.getInstance().flush()
        val cookies = linkedMapOf<String, String>()
        listOfNotNull(referer, url).forEach { cookieUrl ->
            CookieManager.getInstance().getCookie(cookieUrl)
                ?.split(";")
                ?.map { it.trim() }
                ?.filter { it.contains("=") }
                ?.forEach { pair -> cookies[pair.substringBefore("=")] = pair }
        }
        if (cookies.isNotEmpty()) headers["Cookie"] = cookies.values.joinToString("; ")
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(MOBILE_USER_AGENT)
            .setDefaultRequestProperties(headers)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build().apply {
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        exoReady = state == Player.STATE_READY
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        playWhenReady = false
                        // Sem extensão na URL o ExoPlayer pode não
                        // adivinhar o formato: uma tentativa como HLS
                        // antes de desistir e voltar ao player do site.
                        if (mime == null && !exoHlsFallback) {
                            exoHlsFallback = true
                            return
                        }
                        playerError = describePlaybackError(error)
                        // Volta sozinho ao player do site; o utilizador
                        // pode tentar de novo no player do app abaixo.
                        useSitePlayer = true
                    }
                })
                setMediaItem(buildStreamMediaItem(url, exoHlsFallback))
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
        exoHlsFallback = false
        exoReady = false
        probeToken = 0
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
                    showExoPlayer && !exoReady -> "A carregar o vídeo no player do app…"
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
                                // de stream feita pelo player do host é avaliada
                                // (ver considerStreamUrl: segmentos e anúncios
                                // são rejeitados, .m3u8 vale mais que .mp4).
                                // Roda fora da UI thread — por isso o post
                                // para atualizar o estado.
                                override fun shouldInterceptRequest(
                                    view: WebView,
                                    request: WebResourceRequest,
                                ): WebResourceResponse? {
                                    val url = request.url.toString()
                                    if (classifyStreamUrl(url) != null) {
                                        view.post { considerStreamUrl(url) }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                // Sonda JS do documento principal (o do iframe
                                // é cross-origin e não dá para ler): <video>,
                                // recursos buscados e URLs no HTML. Repetida
                                // aos 2s/5s/10s porque o player busca a
                                // playlist de forma assíncrona.
                                override fun onPageFinished(view: WebView, url: String) {
                                    // A página de erro também dispara
                                    // onPageFinished: só limpa o erro quando a
                                    // página que terminou não é a que falhou.
                                    if (url != failedUrl) {
                                        loadError = null
                                        failedUrl = null
                                    }
                                    val token = ++probeToken
                                    probeStreamUrls(view, token)
                                    listOf(2000L, 5000L, 10000L).forEach { delay ->
                                        view.postDelayed(
                                            { probeStreamUrls(view, token) },
                                            delay,
                                        )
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
            playerError?.let { error ->
                Text(
                    text = "O player do app falhou: $error",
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
                        exoReady = false
                        exoPlayer?.let { player ->
                            streamUrl?.let { url ->
                                player.setMediaItem(buildStreamMediaItem(url, exoHlsFallback))
                                player.prepare()
                                player.playWhenReady = true
                            }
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

/** Tipo de stream detectado numa URL candidata. */
private enum class StreamKind { HLS, MP4, DASH }

/**
 * Classifica uma URL como stream de vídeo (playlist HLS, ficheiro
 * progressivo ou DASH) ou null quando não é.
 * Rejeita: blob:/data: (MSE — sem URL capturável), anúncios e
 * rastreadores, e tudo sem extensão de stream — segmentos HLS
 * (.ts/.m4s), miniaturas e afins não são o vídeo. Um .mp4 de anúncio
 * no host de anúncios também cai aqui pelo domínio.
 */
private fun classifyStreamUrl(rawUrl: String): StreamKind? {
    if (rawUrl.isBlank()) return null
    val lower = rawUrl.lowercase()
    if (lower.startsWith("blob:") || lower.startsWith("data:")) return null
    if (lower.contains("doubleclick") || lower.contains("googlesyndication") ||
        lower.contains("popads") || lower.contains("adserver") ||
        lower.contains("/ads/") || lower.contains("adsystem")
    ) return null
    return when {
        lower.contains(".m3u8") -> StreamKind.HLS
        lower.contains(".mpd") -> StreamKind.DASH
        lower.contains(".mp4") || lower.contains(".webm") || lower.contains(".mkv") -> StreamKind.MP4
        else -> null
    }
}

/** MimeType do ExoPlayer para a URL do stream, ou null quando a URL não tem extensão. */
private fun mimeForStreamUrl(url: String, forceHls: Boolean): String? {
    val lower = url.lowercase()
    return when {
        lower.contains(".m3u8") -> MimeTypes.APPLICATION_M3U8
        lower.contains(".mpd") -> MimeTypes.APPLICATION_MPD
        lower.contains(".mp4") -> MimeTypes.VIDEO_MP4
        lower.contains(".webm") -> MimeTypes.VIDEO_WEBM
        forceHls -> MimeTypes.APPLICATION_M3U8
        else -> null
    }
}

/** MediaItem do stream com o mimeType explícito (ver mimeForStreamUrl). */
private fun buildStreamMediaItem(url: String, forceHls: Boolean): MediaItem =
    MediaItem.Builder().setUri(url).apply {
        mimeForStreamUrl(url, forceHls)?.let { setMimeType(it) }
    }.build()

/**
 * Resolve uma URL de stream possivelmente relativa contra a URL da
 * página do player. URLs absolutas passam como estão.
 */
private fun resolveStreamUrl(rawUrl: String, pageUrl: String?): String? {
    val url = rawUrl.trim()
    if (url.isBlank()) return null
    if (url.startsWith("http://") || url.startsWith("https://")) return url
    if (url.startsWith("//")) return "https:$url"
    if (pageUrl.isNullOrBlank()) return null
    return runCatching { java.net.URL(java.net.URL(pageUrl), url).toString() }.getOrNull()
}

/**
 * Descarta o resultado do evaluateJavascript da sonda (ver
 * STREAM_PROBE_JS): o callback devolve a string JS codificada em
 * JSON, por isso é preciso descodificar os escapes antes de ler o
 * array JSON de URLs.
 */
private fun extractStreamUrlsFromJsResult(result: String?): List<String> {
    val raw = result?.trim().orEmpty()
    if (raw.length < 2 || raw == "null") return emptyList()
    val decoded = runCatching {
        org.json.JSONObject("{\"v\":$raw}").getString("v")
    }.getOrNull() ?: raw.trim('"')
    return runCatching {
        val array = org.json.JSONArray(decoded)
        List(array.length()) { i -> array.optString(i).orEmpty() }
    }.getOrNull()?.filter { it.isNotBlank() } ?: emptyList()
}

/**
 * Mensagem de erro real do ExoPlayer: nome do código
 * (ex. ERROR_CODE_IO_NETWORK_CONNECTION_FAILED) + causa, quando há.
 * Sem isto o utilizador só via "Erro ao reproduzir" sem saber se era
 * rede, 403, formato ou outra coisa.
 */
private fun describePlaybackError(error: PlaybackException): String {
    val code = runCatching { error.errorCodeName }.getOrNull()
        ?.takeIf { it.isNotBlank() } ?: "código ${error.errorCode}"
    val cause = error.cause?.message?.takeIf { it.isNotBlank() }
    return listOfNotNull(code, cause).joinToString(": ")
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
