// Download de vídeo do AnimeFire (1.3.5) — só MP4, via mp4Url do
// AnimeFireStream. O vídeo fica no armazenamento interno privado do
// app, em
//   files/videos/<obraId>/ep<N>.mp4
// (não entra na tabela Room `downloads`: essa é só de capítulos de
// mangá/manhwa, ver DownloadManager).
//
// Limites:
// - Sem WorkManager: o download corre numa coroutine da UI e pára se o
//   app for fechado a meio — o ficheiro temporário fica no disco e é
//   apagado na próxima tentativa. Não foi preciso mexer no build.gradle
//   (usa o OkHttpClient partilhado, sem nova dependência).
// - Só MP4: HLS (.m3u8) não é um ficheiro único e não dá para baixar
//   assim — o botão "Baixar" só aparece quando há mp4Url.
// - Os cabeçalhos são os do player (Referer/Origin animefire.one +
//   cookies do WebView para o host do vídeo), para o CDN não recusar
//   o link.
package com.multifontes.leitor.data.downloads

import android.content.Context
import android.webkit.CookieManager
import com.multifontes.leitor.data.api.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

object VideoDownload {

    /**
     * Baixa o MP4 de um episódio do AnimeFire. Primeiro grava num
     * ficheiro temporário e só no fim o move para o destino — se falhar
     * a meio, não fica um vídeo incompleto no disco. [onProgress]
     * recebe (baixados, total); total = -1 quando o servidor não o
     * devolve.
     */
    suspend fun downloadVideo(
        context: Context,
        workId: String,
        episodeNumber: Float,
        url: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(File(context.filesDir, "videos"), sanitize(workId))
            if (!dir.mkdirs() && !dir.isDirectory) {
                throw Exception("Não foi possível criar a pasta de vídeos.")
            }
            val epLabel = if (episodeNumber % 1f == 0f) {
                episodeNumber.toInt().toString()
            } else {
                episodeNumber.toString()
            }
            val dest = File(dir, "ep$epLabel.mp4")
            val temp = File(dir, "ep$epLabel.mp4.tmp")
            temp.delete()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", ApiClient.USER_AGENT)
                .header("Referer", "https://animefire.one/")
                .header("Origin", "https://animefire.one")
                .apply {
                    // Cookies do WebView para o host do vídeo, quando há
                    // (mesma lógica do player: a sessão pode autenticar
                    // o link).
                    CookieManager.getInstance().getCookie(url)
                        ?.takeIf { it.isNotBlank() }
                        ?.let { header("Cookie", it) }
                }
                .build()
            ApiClient.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw Exception("HTTP ${response.code}")
                val body = response.body ?: throw Exception("Resposta vazia")
                val total = body.contentLength()
                var downloaded = 0L
                body.byteStream().use { input ->
                    FileOutputStream(temp).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress(downloaded, total)
                        }
                    }
                }
            }
            // Troca atómica: apaga um download antigo do mesmo episódio
            // e move o temporário para o destino.
            dest.delete()
            if (!temp.renameTo(dest)) {
                temp.delete()
                throw Exception("Não foi possível guardar o vídeo.")
            }
            dest
        }
    }

    /** Tira caracteres que não podem ir para nome de pasta/ficheiro. */
    private fun sanitize(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]"), "_").takeIf { it.isNotBlank() } ?: "_"
}
