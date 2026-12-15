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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import com.multifontes.leitor.data.api.AnimeFireApi
import com.multifontes.leitor.data.api.AnimeFireStream
import com.multifontes.leitor.data.api.AnimeFireVariant
import com.multifontes.leitor.data.api.ApiClient
import com.multifontes.leitor.data.downloads.VideoDownload
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.model.Episode
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.ui.nav.WorkStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Player de anime do AnimeFire com ExoPlayer próprio (Media3) +
// WebView SÓ como fallback (1.3.6; o Animes Online foi removido).
//
// Fluxo: resolveStream(episódio, dubbed) -> ExoPlayer (HLS, mimeType
// explícito, Referer/Origin animefire.one + cookies do WebView) ->
// se resolver null OU o ExoPlayer falhar de vez, cai para o WebView
// com a página do episódio (pageUrl). Durante a resolução (primeira
// carga ou troca de episódio/idioma) o player fica montado e um
// carregamento cobre a área do vídeo — o WebView nunca aparece
// durante a resolução, só como fallback.
// Controlos próprios em Compose por cima do PlayerView
// (useController = false): play/pausa, -10s/+10s, seek bar com
// tempos, tela cheia, "Pular abertura" (só dentro da abertura, quando
// a API devolve introStartSec/introEndSec), "Baixar" (só com mp4Url),
// seletor de idioma (Legendado/Dublado, quando a API traz os dois
// áudios) e seletor de qualidade (sempre visível com stream AnimeFire:
// Auto + alturas das faixas de vídeo do próprio ExoPlayer, com as
// variantes do manifest HLS como fallback).
// Trocar de episódio, idioma ou qualidade mantém o ponto do vídeo
// (idioma/qualidade) ou recomeça do zero (episódio novo).
// Sem Cast: não há Cast SDK no app e não dá para testar sem um
// dispositivo Cast — um botão que não funciona é pior que nenhum.
// O Arc Player continua descartado (decisão do utilizador, 1.3.1).
//
// DIAGNÓSTICO 1.3.6 — por que o pular episódio ia para o externo:
// ao trocar de episódio o LaunchedEffect(episode?.id) punha
// streamUrl = null ANTES de resolver o novo stream: o showExoPlayer
// caía, o ExoPlayer era desmontado e o WebView (recriado, a carregar
// a página do episódio) ficava visível durante toda a resolução —
// era a página do site que o utilizador via. Agora o streamUrl
// antigo é preservado durante a resolução, o player antigo fica
// montado em pausa e um carregamento cobre a área do vídeo até o
// novo stream estar pronto.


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
    // URL do stream HLS do AnimeFire a tocar (null = ainda por resolver
    // ou sem stream — nesse caso o WebView com a página do episódio é
    // o fallback). Preservada durante a troca de episódio/idioma para
    // o player não ser desmontado a meio da resolução (ver 1.3.6).
    var streamUrl by remember { mutableStateOf<String?>(null) }
    // URL que o WebView está a tentar carregar agora (a página do
    // episódio). É ela que "Tentar de novo" recarrega.
    var currentUrl by remember { mutableStateOf(episode?.pageUrl ?: "") }
    // Mensagem de erro da última falha do frame principal (null = sem erro).
    var loadError by remember { mutableStateOf<String?>(null) }
    // URL que falhou por último; impede o onPageFinished da página de
    // erro de apagar o estado de erro antes da hora.
    var failedUrl by remember { mutableStateOf<String?>(null) }
    // Mensagem do último erro do ExoPlayer (null = sem erro). Com erro,
    // o ExoPlayer desmonta e o WebView (página do episódio) é o fallback.
    var playerError by remember { mutableStateOf<String?>(null) }
    // Tela cheia do ExoPlayer (botão de tela cheia do PlayerView).
    var playerFullscreen by remember { mutableStateOf(false) }
    // true quando o ExoPlayer chegou a READY (vídeo a tocar ou pronto).
    var exoReady by remember { mutableStateOf(false) }

    // ---------- AnimeFire (1.3.5, revisto na 1.3.6) ----------
    // true quando a obra é do AnimeFire (o fluxo resolve -> ExoPlayer
    // -> WebView só se aplica a ela).
    val isAnimeFire = work?.source == SourceId.ANIMEFIRE
    // Stream resolvido pelo AnimeFireApi (null = ainda por resolver ou
    // sem stream — nesse caso o WebView com a página do episódio é o
    // fallback).
    var animeFireStream by remember { mutableStateOf<AnimeFireStream?>(null) }
    // true enquanto o resolveStream está a correr (primeira carga, troca
    // de episódio ou troca de idioma). Enquanto está true, um
    // carregamento cobre a área do vídeo e o WebView não aparece.
    var resolvingAnimeFire by remember { mutableStateOf(false) }
    // true quando o stream atual veio do resolve do AnimeFire: o mimeType
    // HLS é forçado (as URLs assinadas muitas vezes não têm extensão).
    var streamForceHls by remember { mutableStateOf(false) }
    // Posição a retomar quando o player é recriado por trocar de idioma
    // ou qualidade (0 = sem retoma pendente; consumida no LaunchedEffect
    // do player).
    var resumePositionMs by remember { mutableStateOf(0L) }
    // Índice da opção de qualidade ativa (0 = Auto, a URL-mestra HLS).
    // Só vale para o caminho de fallback (variantes da playlist); com
    // faixas do ExoPlayer, a altura ativa é fireQualityHeight.
    var fireOptionIndex by remember { mutableStateOf(0) }
    // Alturas de vídeo (ex. 480/720/1080) expostas pelo próprio
    // ExoPlayer (player.currentTracks) — a fonte da verdade para a
    // qualidade. Vazia até o player expor as faixas.
    var fireTrackHeights by remember { mutableStateOf<List<Int>>(emptyList()) }
    // Altura de qualidade escolhida (null = Auto). Com faixas do
    // ExoPlayer, aplica-se no track selector; sem elas, resolve-se
    // para a variante da playlist com essa altura.
    var fireQualityHeight by remember { mutableStateOf<Int?>(null) }
    // true quando o áudio ativo é o dublado (false = legendado). Só
    // muda quando a API traz os dois áudios (ver availableAudios).
    var audioDubbed by remember { mutableStateOf(false) }
    // Contador de trocas de idioma: a resolução mais recente é a única
    // que pode aplicar o resultado (a anterior fica obsoleta).
    var audioRequestSeq by remember { mutableStateOf(0) }
    // Menu de qualidade aberto (Auto + variantes do manifest HLS).
    var qualityMenuExpanded by remember { mutableStateOf(false) }
    // ---------- Controlos próprios (Compose, por cima do PlayerView) ----------
    // Posição/duração atuais do ExoPlayer, atualizadas por sondagem.
    var positionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    // Controlos visíveis (tocar no vídeo alterna; escondem sozinhos a
    // tocar, ao fim de 4s).
    var controlsVisible by remember { mutableStateOf(true) }
    // Arrastar da seek bar (enquanto arrasta, a sondagem não a move).
    var sliderDragging by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableStateOf(0L) }
    // Mudo (ícone de volume da barra de controlos).
    var muted by remember { mutableStateOf(false) }
    // Download do MP4 do AnimeFire (só com mp4Url).
    val scope = rememberCoroutineScope()
    var videoDownloading by remember { mutableStateOf(false) }
    var videoDownloadProgress by remember { mutableStateOf(-1f) }

    // Opções de qualidade do AnimeFire: Auto (a URL-mestra HLS, com o
    // ExoPlayer adaptativo) + as variantes da API (rótulo real do
    // manifest, ex. "720p (H.264)"). O idioma é outra coisa (ver os
    // chips Legendado/Dublado) — "Legendado" não é uma qualidade.
    // Caminho de fallback: só usado quando o ExoPlayer ainda não
    // expôs as faixas de vídeo (ver fireQualityOptions).
    val fireStreamOptions: List<AnimeFireVariant> = run {
        val fire = animeFireStream
        if (fire == null) emptyList()
        else listOf(AnimeFireVariant("Auto", fire.hlsUrl)) + fire.variants
    }

    // Opções de qualidade efetivas do menu: (altura, rótulo) — null =
    // Auto. Fonte da verdade: as alturas das faixas de vídeo do
    // ExoPlayer (fireTrackHeights); sem elas (player ainda sem faixas),
    // as alturas das variantes da playlist-mestra. O botão nunca some:
    // sem faixas nem variantes, o menu mostra só "Auto".
    val fireQualityOptions: List<Pair<Int?, String>> = run {
        val heights = fireTrackHeights
        if (heights.isNotEmpty()) {
            listOf(null to "Auto") + heights.map { it to "${it}p" }
        } else {
            val fire = animeFireStream
            if (fire == null) listOf(null to "Auto")
            else listOf(null to "Auto") + fire.variants.mapNotNull { variant ->
                parseQualityHeight(variant.label)?.let { it to variant.label }
            }.distinctBy { it.first }
        }
    }

    // ExoPlayer próprio: criado quando há stream do AnimeFire, com os
    // cabeçalhos do site (Referer + Origin + cookies do player E do
    // stream) para os links assinados do host não serem recusados, e
    // com o mimeType explícito quando a URL tem extensão. Libertado
    // quando o stream muda (outro episódio) ou ao sair da tela.
    val exoPlayer = remember(streamUrl, streamForceHls) {
        val url = streamUrl ?: return@remember null
        // AnimeFire: HLS forçado (a URL pode não ter extensão), por
        // isso o mimeType nunca é null para estes streams.
        val forceHls = streamForceHls
        val headers = mutableMapOf<String, String>()
        val referer = episode?.pageUrl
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
            .setUserAgent(ApiClient.USER_AGENT)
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
                        playerError = describePlaybackError(error)
                        // O ExoPlayer desmonta (ver showExoPlayer) e o
                        // WebView com a página do episódio é o fallback;
                        // o utilizador pode tentar de novo no player do
                        // app pelo botão abaixo do vídeo.
                    }
                })
                setMediaItem(buildStreamMediaItem(url, forceHls))
                prepare()
                playWhenReady = true
            }
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer?.release() }
    }

    // Sondagem do ExoPlayer para os controlos próprios: posição,
    // duração e a tocar/pausado, a cada 500ms. Também consome a retoma
    // pendente de uma troca de variante (seek para a posição guardada)
    // e lê as alturas das faixas de vídeo (fonte da verdade da
    // qualidade — ver fireQualityOptions).
    LaunchedEffect(exoPlayer) {
        val player = exoPlayer ?: return@LaunchedEffect
        if (resumePositionMs > 0L) {
            player.seekTo(resumePositionMs)
            resumePositionMs = 0L
        }
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            isPlaying = player.isPlaying
            val heights = player.currentTracks.groups
                .filter { it.type == C.TRACK_TYPE_VIDEO }
                .flatMap { group ->
                    (0 until group.length).map { group.getTrackFormat(it).height }
                }
                .filter { it > 0 }
                .distinct()
                .sortedDescending()
            if (heights != fireTrackHeights) fireTrackHeights = heights
            delay(500)
        }
    }

    // Esconde os controlos sozinhos ao fim de 4s a tocar; em pausa ficam.
    LaunchedEffect(isPlaying, controlsVisible) {
        if (isPlaying && controlsVisible) {
            delay(4000)
            controlsVisible = false
        }
    }

    // ExoPlayer visível = stream do AnimeFire resolvido e sem erro
    // definitivo. Sem stream ou com erro, o WebView (página do
    // episódio) é o fallback.
    val showExoPlayer = streamUrl != null && playerError == null

    // Quando o ExoPlayer está visível, o WebView fica em pausa para a
    // página do episódio não tocar por cima (som em duplicado); quando
    // o ExoPlayer sai, o WebView retoma.
    LaunchedEffect(showExoPlayer) {
        if (showExoPlayer) webView?.onPause() else webView?.onResume()
    }

    // Grava o episódio assistido (alimenta o tracker "Meus animes" da aba Anime).
    // Troca de episódio (1.3.6): o streamUrl antigo é PRESERVADO durante
    // a resolução do novo — o player antigo fica montado em pausa, com
    // um carregamento por cima, e o WebView nunca aparece a meio. Só
    // quando o novo stream resolve é que o streamUrl muda (e o player
    // é recriado); se resolver null, o streamUrl cai para null e o
    // WebView com a página do episódio é o fallback.
    LaunchedEffect(episode?.id) {
        val ep = episode
        val w = work
        val fire = ep != null && w?.source == SourceId.ANIMEFIRE
        if (fire) {
            // Pausa o vídeo antigo (fica montado, em pausa, por baixo
            // do carregamento) e marca a resolução em curso.
            exoPlayer?.playWhenReady = false
            resolvingAnimeFire = true
        } else {
            streamUrl = null
            animeFireStream = null
            streamForceHls = false
            resolvingAnimeFire = false
        }
        loadError = null
        failedUrl = null
        playerError = null
        playerFullscreen = false
        exoReady = false
        resumePositionMs = 0L
        fireOptionIndex = 0
        fireTrackHeights = emptyList()
        fireQualityHeight = null
        audioDubbed = false
        positionMs = 0L
        durationMs = 0L
        isPlaying = false
        controlsVisible = true
        sliderDragging = false
        muted = false
        videoDownloading = false
        videoDownloadProgress = -1f
        currentUrl = episode?.pageUrl ?: ""
        if (ep != null && w != null) {
            runCatching { repository.saveEpisodeProgress(w, ep, WorkStore.episodes.size) }
        }
        // AnimeFire: resolve o stream na hora de tocar. Com HLS, toca
        // no ExoPlayer (mimeType HLS forçado, Referer/Origin
        // animefire.one + cookies do WebView). Sem stream (null ou
        // exceção), fica o WebView com a página do episódio — nunca uma
        // tela parada sem explicar.
        if (fire && ep != null) {
            val resolved = runCatching { AnimeFireApi().resolveStream(ep) }.getOrNull()
            if (resolved != null && resolved.hlsUrl.isNotBlank()) {
                animeFireStream = resolved
                streamForceHls = true
                streamUrl = resolved.hlsUrl
            } else {
                animeFireStream = null
                streamForceHls = false
                streamUrl = null
            }
            resolvingAnimeFire = false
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

    // Controlos próprios (AnimeFire): avanço/recuo com clamp à duração.
    fun seekBy(deltaMs: Long) {
        val player = exoPlayer ?: return
        val end = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = (player.currentPosition + deltaMs).coerceIn(0L, end)
        player.seekTo(target)
        positionMs = target
        controlsVisible = true
    }

    // Troca de qualidade do AnimeFire (menu Auto + qualidades): altura
    // null = Auto, senão a altura em p (ex. 720). Dois caminhos:
    //   1. Faixas do ExoPlayer expostas (fonte da verdade) e o stream
    //      atual é a URL-mestra: impõe a altura máxima no track
    //      selector — sem recriar o player, sem perder o ponto. Auto
    //      limpa o limite (adaptativo livre).
    //   2. Fallback (sem faixas): troca a URL para a variante da
    //      playlist com essa altura, mantendo o ponto do vídeo — o
    //      player é recriado e retoma no LaunchedEffect do player
    //      (comportamento da 1.3.6).
    fun switchFireQuality(height: Int?) {
        val player = exoPlayer ?: return
        if (height == fireQualityHeight) return
        val selector = player.trackSelector as? DefaultTrackSelector
        if (fireTrackHeights.isNotEmpty() && fireOptionIndex == 0 && selector != null) {
            selector.setParameters(
                selector.buildUponParameters().apply {
                    if (height == null) {
                        clearVideoSizeConstraints()
                    } else {
                        setMaxVideoSize(Int.MAX_VALUE, height)
                    }
                }.build(),
            )
            fireQualityHeight = height
            playerError = null
            controlsVisible = true
            return
        }
        val options = fireStreamOptions
        val index = if (height == null) {
            0
        } else {
            options.indexOfFirst { parseQualityHeight(it.label) == height }
                .takeIf { it > 0 } ?: return
        }
        if (index == fireOptionIndex) {
            // Mesma URL de antes (ex. voltar a Auto com o player
            // recriado): só sincroniza o rótulo.
            fireQualityHeight = height
            return
        }
        resumePositionMs = player.currentPosition
        fireOptionIndex = index
        fireQualityHeight = height
        fireTrackHeights = emptyList()
        playerError = null
        exoReady = false
        controlsVisible = true
        streamUrl = options[index].streamUrl
    }

    // Troca de idioma do AnimeFire (Legendado/Dublado): resolve o
    // stream do outro áudio e recomeça NO MESMO PONTO. A qualidade
    // volta a Auto (as variantes são da playlist-mestra do novo
    // áudio). Se a resolução falhar, fica o áudio atual e avisa.
    // Só a resolução mais recente aplica (ver audioRequestSeq).
    fun switchFireAudio(dubbed: Boolean) {
        val ep = episode ?: return
        if (dubbed == audioDubbed || resolvingAnimeFire) return
        val player = exoPlayer
        val resumeAt = player?.currentPosition ?: positionMs
        audioRequestSeq += 1
        val seq = audioRequestSeq
        resolvingAnimeFire = true
        scope.launch {
            val resolved = runCatching {
                AnimeFireApi().resolveStream(ep, dubbed = dubbed)
            }.getOrNull()
            // Episódio mudou ou houve outra troca entretanto: o
            // resultado já não vale (o LaunchedEffect do episódio ou
            // a troca mais recente é que manda no resolvingAnimeFire).
            if (seq != audioRequestSeq) return@launch
            if (WorkStore.currentEpisode?.id != ep.id) return@launch
            resolvingAnimeFire = false
            if (resolved == null || resolved.hlsUrl.isBlank()) {
                Toast.makeText(
                    context,
                    "Não foi possível trocar o áudio.",
                    Toast.LENGTH_SHORT,
                ).show()
                return@launch
            }
            resumePositionMs = resumeAt
            audioDubbed = dubbed
            animeFireStream = resolved
            streamForceHls = true
            fireOptionIndex = 0
            fireTrackHeights = emptyList()
            fireQualityHeight = null
            playerError = null
            exoReady = false
            controlsVisible = true
            streamUrl = resolved.hlsUrl
        }
    }

    // Download do MP4 do AnimeFire para files/videos/<obra>/ep<N>.mp4,
    // com progresso e Toast no fim/erro.
    fun startVideoDownload() {
        val ep = episode ?: return
        val mp4 = animeFireStream?.mp4Url ?: return
        if (videoDownloading) return
        val workId = ep.workId
        val epNumber = ep.number
        videoDownloading = true
        videoDownloadProgress = 0f
        scope.launch {
            val result = VideoDownload.downloadVideo(
                context = context,
                workId = workId,
                episodeNumber = epNumber,
                url = mp4,
            ) { done, total ->
                videoDownloadProgress =
                    if (total > 0L) done.toFloat() / total.toFloat() else -1f
            }
            videoDownloading = false
            videoDownloadProgress = -1f
            result
                .onSuccess { file ->
                    Toast.makeText(
                        context,
                        "Vídeo guardado: ${file.name}",
                        Toast.LENGTH_LONG,
                    ).show()
                }
                .onFailure { error ->
                    Toast.makeText(
                        context,
                        "Falha ao baixar: ${error.message ?: "erro desconhecido"}",
                        Toast.LENGTH_LONG,
                    ).show()
                }
        }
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
                        text = "Episódio ${formatChapterNumber(episode.number)}" +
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
                    isAnimeFire && resolvingAnimeFire -> "A resolver o vídeo no AnimeFire…"
                    showExoPlayer && !exoReady ->
                        if (isAnimeFire) {
                            "A carregar o vídeo no player do app (AnimeFire)…"
                        } else {
                            "A carregar o vídeo no player do app…"
                        }
                    showExoPlayer ->
                        if (isAnimeFire) {
                            "A tocar no player do app (AnimeFire)."
                        } else {
                            "A tocar no player do app."
                        }
                    streamUrl != null -> "O player do app falhou — a mostrar a página do episódio."
                    isAnimeFire -> "AnimeFire sem stream direto — a mostrar a página do episódio."
                    else -> "A mostrar a página do episódio — se pedir para abrir algo fora, volte."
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
                            // 1.3.1: sem isto, recursos HTTP dentro da
                            // página HTTPS eram bloqueados em silêncio.
                            settings.mixedContentMode =
                                WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.userAgentString = ApiClient.USER_AGENT
                            // 1.3.1: a página do episódio pode precisar de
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

                                // onPageFinished: só limpa o erro quando a
                                // página que terminou não é a que falhou
                                // (a página de erro também dispara isto).
                                override fun onPageFinished(view: WebView, url: String) {
                                    // A página de erro também dispara
                                    // onPageFinished: só limpa o erro quando a
                                    // página que terminou não é a que falhou.
                                    if (url != failedUrl) {
                                        loadError = null
                                        failedUrl = null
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
                                    handleMainFrameError(request.url.toString(), message)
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

                                // Falha do frame principal: não há
                                // fallback automático (a página do
                                // episódio É a única URL); só regista o
                                // erro e mostra o estado de erro — volta
                                // a tentar por ação do utilizador.
                                private fun handleMainFrameError(
                                    url: String,
                                    message: String,
                                ) {
                                    failedUrl = url
                                    currentUrl = url
                                    loadError = message
                                }
                            }
                            // Suporte a vídeo em tela cheia (página do
                            // episódio, fallback).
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
                            // Carrega a página do episódio (fallback do
                            // AnimeFire quando não há stream). Carrega em
                            // segundo plano mesmo quando o ExoPlayer toca,
                            // para os cookies da página estarem prontos.
                            currentUrl = episode.pageUrl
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
            // há stream do AnimeFire. Controlos próprios em Compose por
            // cima (useController = false) — ver o overlay abaixo.
            if (showExoPlayer && exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                        }
                    },
                    update = { view ->
                        view.player = exoPlayer
                    },
                    onRelease = { view ->
                        view.player = null
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Controlos próprios em Compose por cima do PlayerView
            // (AnimeFire): tocar no vídeo mostra/esconde; escondem
            // sozinhos ao fim de 4s a tocar. Sem Cast (ver o cabeçalho).
            if (showExoPlayer && exoPlayer != null) {
                val player = exoPlayer
                val fire = animeFireStream
                val introStart = fire?.introStartSec
                val introEnd = fire?.introEndSec
                val inIntro = introStart != null && introEnd != null &&
                    positionMs >= (introStart * 1000).toLong() &&
                    positionMs < (introEnd * 1000).toLong()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { controlsVisible = !controlsVisible },
                ) {
                    // A carregar: spinner ao centro (antes de READY).
                    if (!exoReady && playerError == null) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else if (controlsVisible) {
                        // Play/pausa ao centro, como no mockup.
                        IconButton(
                            onClick = {
                                if (player.isPlaying) player.pause() else player.play()
                            },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(72.dp),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Tocar",
                                tint = Color.White,
                                modifier = Modifier.size(64.dp),
                            )
                        }
                    }

                    // "Pular abertura": só dentro da abertura, quando a
                    // API devolve os tempos. Fica visível mesmo com os
                    // controlos escondidos — é o motivo de existir.
                    if (inIntro && introEnd != null) {
                        Button(
                            onClick = {
                                player.seekTo((introEnd * 1000).toLong())
                                positionMs = (introEnd * 1000).toLong()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 76.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = null,
                            )
                            Text(
                                text = "Pular abertura",
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }

                    // Barra de controlos inferior.
                    if (controlsVisible) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { seekBy(-10_000L) }) {
                                Icon(
                                    imageVector = Icons.Filled.Replay10,
                                    contentDescription = "Voltar 10 segundos",
                                    tint = Color.White,
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (player.isPlaying) player.pause() else player.play()
                                },
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pausar" else "Tocar",
                                    tint = Color.White,
                                )
                            }
                            IconButton(onClick = { seekBy(10_000L) }) {
                                Icon(
                                    imageVector = Icons.Filled.Forward10,
                                    contentDescription = "Avançar 10 segundos",
                                    tint = Color.White,
                                )
                            }
                            IconButton(
                                onClick = {
                                    muted = !muted
                                    player.volume = if (muted) 0f else 1f
                                },
                            ) {
                                Icon(
                                    imageVector = if (muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                    contentDescription = if (muted) "Ativar som" else "Silenciar",
                                    tint = Color.White,
                                )
                            }
                            Slider(
                                value = (if (sliderDragging) {
                                    sliderPos
                                } else {
                                    positionMs
                                }).toFloat().coerceIn(
                                    0f,
                                    durationMs.coerceAtLeast(1L).toFloat(),
                                ),
                                onValueChange = {
                                    sliderDragging = true
                                    sliderPos = it.toLong()
                                },
                                onValueChangeFinished = {
                                    player.seekTo(sliderPos)
                                    positionMs = sliderPos
                                    sliderDragging = false
                                },
                                valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                            IconButton(
                                onClick = { playerFullscreen = !playerFullscreen },
                            ) {
                                Icon(
                                    imageVector = if (playerFullscreen) {
                                        Icons.Filled.FullscreenExit
                                    } else {
                                        Icons.Filled.Fullscreen
                                    },
                                    contentDescription = if (playerFullscreen) {
                                        "Sair da tela cheia"
                                    } else {
                                        "Tela cheia"
                                    },
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            // Estado de erro: cobre a área do WebView quando a página
            // do episódio falhou. O WebView fica por baixo; "Tentar de
            // novo" recarrega a URL atual. Não cobre o ExoPlayer: a
            // página do episódio carrega em segundo plano e pode falhar
            // enquanto o vídeo já toca no player do app.
            if (loadError != null && !showExoPlayer) {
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

            // A resolver (1.3.6): cobre TUDO na área do vídeo — WebView,
            // player antigo em pausa e controlos — enquanto o novo stream
            // resolve (primeira carga, troca de episódio ou de idioma).
            // É isto que impede o WebView de aparecer a meio da troca.
            if (resolvingAnimeFire) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = Color.White)
                    Text(
                        text = "A resolver o vídeo no AnimeFire…",
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        }

        // Seletores do AnimeFire (só com o ExoPlayer a tocar, fora da
        // tela cheia): idioma (Legendado/Dublado, só quando a API traz
        // os dois áudios), qualidade (SEMPRE com stream AnimeFire — Auto
        // + qualidades das faixas do ExoPlayer, ou das variantes da
        // playlist como fallback) e "Baixar" (só com mp4Url). Sem nada
        // disto, a linha fica escondida.
        if (!playerFullscreen && showExoPlayer) {
            val fire = animeFireStream
            val mp4 = fire?.mp4Url
            val audios = fire?.availableAudios.orEmpty()
            val showAudio = audios.any { it == "dublado" } &&
                audios.any { it != "dublado" }
            if (showAudio || fire != null || mp4 != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showAudio) {
                        // Idioma ativo em destaque (botão cheio); o
                        // outro é contorno. Trocar recomeça no mesmo
                        // ponto (ver switchFireAudio).
                        if (!audioDubbed) {
                            Button(onClick = { /* já ativo */ }) {
                                Text(text = "Legendado")
                            }
                            OutlinedButton(onClick = { switchFireAudio(true) }) {
                                Text(text = "Dublado")
                            }
                        } else {
                            OutlinedButton(onClick = { switchFireAudio(false) }) {
                                Text(text = "Legendado")
                            }
                            Button(onClick = { /* já ativo */ }) {
                                Text(text = "Dublado")
                            }
                        }
                    }
                    // Qualidade (1.3.7): SEMPRE visível com stream
                    // AnimeFire — mesmo com 0–1 variantes, o menu
                    // mostra pelo menos "Auto". As opções vêm das
                    // faixas do ExoPlayer (fonte da verdade) ou, sem
                    // elas, das variantes da playlist (ver
                    // fireQualityOptions). Rótulo "Qualidade" com
                    // ícone próprio (Tune) — o ícone de legenda
                    // (ClosedCaption) saía confundido com legendas.
                    if (fire != null) {
                        val currentLabel = fireQualityHeight?.let { "${it}p" } ?: "Auto"
                        Box {
                            OutlinedButton(onClick = { qualityMenuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                )
                                Text(
                                    text = "Qualidade: $currentLabel",
                                    modifier = Modifier.padding(start = 4.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = qualityMenuExpanded,
                                onDismissRequest = { qualityMenuExpanded = false },
                            ) {
                                fireQualityOptions.forEach { (height, label) ->
                                    DropdownMenuItem(
                                        text = { Text(text = label) },
                                        onClick = {
                                            qualityMenuExpanded = false
                                            switchFireQuality(height)
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (mp4 != null) {
                        OutlinedButton(
                            onClick = { startVideoDownload() },
                            enabled = !videoDownloading,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                            )
                            Text(
                                text = if (videoDownloading) {
                                    if (videoDownloadProgress >= 0f) {
                                        "A baixar… ${(videoDownloadProgress * 100).toInt()}%"
                                    } else {
                                        "A baixar…"
                                    }
                                } else {
                                    "Baixar"
                                },
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Erro do ExoPlayer: mostra a mensagem real e um botão para
        // tentar de novo no player do app (o WebView com a página do
        // episódio fica como fallback enquanto isso).
        if (!playerFullscreen && playerError != null && streamUrl != null) {
            playerError?.let { error ->
                Text(
                    text = "O player do app falhou: $error",
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            Button(
                onClick = {
                    playerError = null
                    exoReady = false
                    exoPlayer?.let { player ->
                        streamUrl?.let { url ->
                            player.setMediaItem(
                                buildStreamMediaItem(url, streamForceHls),
                            )
                            player.prepare()
                            player.playWhenReady = true
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(text = "Tentar no player do app")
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
                    text = "Episódio ${formatChapterNumber(episode.number)}",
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

/** "52.0" → "52"; "52.5" fica "52.5" (mesma regra das outras telas). */
private fun formatChapterNumber(number: Float): String =
    if (number == number.toInt().toFloat()) number.toInt().toString() else number.toString()

/**
 * Altura em p de um rótulo de variante ("720p (H.264)" -> 720;
 * "Auto" -> null). Usado para mapear as variantes da playlist para
 * as opções do menu de qualidade e para a escolha no fallback.
 */
private fun parseQualityHeight(label: String): Int? =
    Regex("""(\d+)p""").find(label)?.groupValues?.get(1)?.toIntOrNull()

/**
 * "754000" -> "12:34"; com horas, "1:02:03". Tempos dos controlos
 * próprios (AnimeFire).
 */
private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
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
