// Downloads de capítulos para leitura offline (1.2.0) — só mangá/manhwa.
// As imagens ficam no armazenamento interno privado do app, em
//   files/downloads/<fonte>/<obraId>/<capituloId>/001.jpg, 002.jpg...
// e o registo fica na tabela Room `downloads` (ver db/Entities.kt).
//
// Limites:
// - Sem WorkManager: o download corre numa coroutine da UI (viewModelScope
//   da DetailsScreen) e pára se o app for fechado a meio — o capítulo fica
//   por baixar e pode ser retomado com um toque. Não foi preciso mexer no
//   build.gradle (sem nova dependência).
// - Capítulos de novel do Manhastro (`text: true`) não têm imagens: a fonte
//   lança erro em pages() e o download devolve NoImages — a UI mostra
//   "Sem imagens" em vez do botão.
// - Anime não entra aqui: episódios são vídeo, não há download de vídeo.
package com.multifontes.leitor.data.downloads

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.multifontes.leitor.data.api.ApiClient
import com.multifontes.leitor.data.api.Sources
import com.multifontes.leitor.data.settings.SettingsStore
import com.multifontes.leitor.db.DatabaseProvider
import com.multifontes.leitor.db.DownloadedChapterEntity
import com.multifontes.leitor.db.LibraryDao
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

/** Resultado de um download de capítulo. */
sealed interface DownloadResult {
    /** Capítulo guardado no disco e registado no Room. */
    data class Success(val download: DownloadedChapterEntity) : DownloadResult

    /** O capítulo não tem imagens para baixar (novel do Manhastro). */
    data object NoImages : DownloadResult

    /** Falha (rede, HTTP de erro, disco cheio...). */
    data class Error(val message: String) : DownloadResult
}

/** Fornece a instância única do [DownloadManager], como o DatabaseProvider. */
object DownloadProvider {

    @Volatile
    private var instance: DownloadManager? = null

    fun get(context: Context): DownloadManager =
        instance ?: synchronized(this) {
            instance ?: DownloadManager(
                context.applicationContext,
                DatabaseProvider.get(context).libraryDao(),
                SettingsStore(context.applicationContext)
            ).also { instance = it }
        }
}

class DownloadManager internal constructor(
    private val context: Context,
    private val dao: LibraryDao,
    private val settingsStore: SettingsStore
) {

    /** Pasta raiz dos downloads: files/downloads/. */
    internal fun downloadsRoot(): File = File(context.filesDir, "downloads")

    /** Pasta de um capítulo: files/downloads/<fonte>/<obraId>/<capituloId>/. */
    fun chapterDir(work: Work, chapter: Chapter): File =
        File(
            File(File(downloadsRoot(), sanitize(work.source.name)), sanitize(work.id)),
            sanitize(chapter.id)
        )

    /** Chave do capítulo no Room: "$workKey:${chapter.id}". */
    fun chapterKey(work: Work, chapter: Chapter): String =
        "${work.source.name}:${work.id}:${chapter.id}"

    // ---------- Leituras (para a UI) ----------

    /** Todos os capítulos baixados, do mais recente ao mais antigo. */
    fun downloads(): Flow<List<DownloadedChapterEntity>> = dao.downloads()

    /** Chaves dos capítulos baixados de uma obra. */
    fun downloadedChapterKeys(workKey: String): Flow<List<String>> =
        dao.downloadedChapterKeys(workKey)

    /** Obras com pelo menos um capítulo baixado. */
    fun downloadedWorkKeys(): Flow<List<String>> = dao.downloadedWorkKeys()

    /** Espaço total ocupado pelos downloads, em bytes. */
    fun totalDownloadSize(): Flow<Long> = dao.totalDownloadSize()

    /**
     * Páginas locais de um capítulo baixado, como URIs `file://` prontas para
     * o Coil, na ordem de leitura; null quando o capítulo não está baixado
     * (ou o registo/ficheros estão incompletos — nesse caso o leitor vai à rede).
     */
    suspend fun localPages(work: Work, chapter: Chapter): List<String>? = withContext(Dispatchers.IO) {
        val record = dao.getDownload(chapterKey(work, chapter)) ?: return@withContext null
        val dir = chapterDir(work, chapter)
        if (!dir.isDirectory) return@withContext null
        val files = dir.listFiles()
            ?.filter { it.isFile }
            ?.sortedBy { it.name }
            .orEmpty()
        if (files.size != record.pageCount || files.isEmpty()) return@withContext null
        files.map { "file://${it.absolutePath}" }
    }

    // ---------- Download ----------

    /**
     * Baixa um capítulo: busca as URLs das páginas na fonte e grava as imagens
     * em files/downloads/.../001.jpg, 002.jpg... Primeiro grava numa pasta
     * temporária e só no fim move para o destino — se falhar a meio, não fica
     * um capítulo incompleto no disco. [onProgress] recebe (baixadas, total).
     */
    suspend fun downloadChapter(
        work: Work,
        chapter: Chapter,
        onProgress: (downloaded: Int, total: Int) -> Unit = { _, _ -> }
    ): DownloadResult = withContext(Dispatchers.IO) {
        try {
            // Só Wi-Fi (1.3.5): com a preferência ligada e sem Wi-Fi ativo,
            // nem começa o download — poupa os dados móveis.
            if (settingsStore.wifiOnlyDownloads && !isWifiConnected()) {
                return@withContext DownloadResult.Error("Só Wi-Fi ativado — liga o Wi-Fi para baixar.")
            }
            val source = when (chapter.source) {
                SourceId.MANGAFLIX -> Sources.mangaFlix
                SourceId.MANHASTRO -> Sources.manhastro
                SourceId.VEGITOONS -> Sources.vegitoons
                SourceId.IMPERIO_BRITANNIA -> Sources.imperioBritannia
                SourceId.MANGAFIRE -> Sources.mangaFire
                SourceId.GOLDENMANGA -> Sources.goldenManga
                SourceId.ANIME -> return@withContext DownloadResult.Error("Anime não tem download de capítulo.")
                SourceId.ANIMEFIRE -> return@withContext DownloadResult.Error("Anime não tem download de capítulo.")
            }
            val pageUrls = try {
                source.pages(chapter)
            } catch (e: Exception) {
                // Novel do Manhastro (text: true) ou capítulo sem imagens.
                if (isNoImagesError(e)) return@withContext DownloadResult.NoImages
                throw e
            }
            if (pageUrls.isEmpty()) return@withContext DownloadResult.NoImages

            val destDir = chapterDir(work, chapter)
            val tempDir = File(destDir.parentFile, "${sanitize(chapter.id)}.tmp")
            tempDir.deleteRecursively()
            tempDir.mkdirs()
            var totalBytes = 0L
            try {
                pageUrls.forEachIndexed { index, url ->
                    val file = File(tempDir, pageFileName(index, url))
                    downloadImage(url, file)
                    totalBytes += file.length()
                    onProgress(index + 1, pageUrls.size)
                }
            } catch (e: Exception) {
                tempDir.deleteRecursively()
                return@withContext DownloadResult.Error(e.message ?: "erro desconhecido")
            }
            // Troca atómica: apaga um download antigo do mesmo capítulo e move a pasta.
            destDir.deleteRecursively()
            if (!tempDir.renameTo(destDir)) {
                tempDir.deleteRecursively()
                return@withContext DownloadResult.Error("Não foi possível guardar o capítulo.")
            }
            val entity = DownloadedChapterEntity(
                chapterKey = chapterKey(work, chapter),
                workKey = "${work.source.name}:${work.id}",
                source = work.source.name,
                workId = work.id,
                workTitle = work.title,
                chapterId = chapter.id,
                chapterNumber = chapter.number,
                chapterName = chapter.name,
                pageCount = pageUrls.size,
                sizeBytes = totalBytes,
                downloadedAt = System.currentTimeMillis()
            )
            dao.insertDownload(entity)
            DownloadResult.Success(entity)
        } catch (e: Exception) {
            DownloadResult.Error(e.message ?: "erro desconhecido")
        }
    }

    /** Baixa uma imagem com o cliente partilhado (mesmo User-Agent das fontes). */
    private fun downloadImage(url: String, dest: File) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", ApiClient.USER_AGENT)
            .build()
        ApiClient.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP ${response.code} em $url")
            val body = response.body ?: throw Exception("Resposta vazia em $url")
            body.byteStream().use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
        }
    }

    // ---------- Apagar ----------

    /** Apaga um capítulo baixado (ficheiros + registo). */
    suspend fun deleteChapter(work: Work, chapter: Chapter) = withContext(Dispatchers.IO) {
        chapterDir(work, chapter).deleteRecursively()
        dao.deleteDownload(chapterKey(work, chapter))
    }

    /** Apaga todos os capítulos baixados de uma obra. */
    suspend fun deleteWorkDownloads(workKey: String) = withContext(Dispatchers.IO) {
        val source = workKey.substringBefore(":")
        val workId = workKey.substringAfter(":")
        File(File(downloadsRoot(), sanitize(source)), sanitize(workId)).deleteRecursively()
        dao.deleteDownloadsForWork(workKey)
    }

    /** Apaga todos os downloads (ficheiros + registos). */
    suspend fun deleteAllDownloads() = withContext(Dispatchers.IO) {
        downloadsRoot().deleteRecursively()
        dao.deleteAllDownloads()
    }

    // ---------- Utilidades ----------

    /** True quando a rede ativa é Wi-Fi (ConnectivityManager + NetworkCapabilities). */
    internal fun isWifiConnected(): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    /** A API do Manhastro lança erro quando o capítulo é novel (só texto, sem imagens). */
    internal fun isNoImagesError(e: Exception): Boolean {
        val message = e.message.orEmpty()
        return message.contains("novel", ignoreCase = true) ||
            message.contains("sem imagens", ignoreCase = true)
    }

    /** "001.jpg", "002.png"... — extensão tirada da URL, .jpg quando não dá para saber. */
    internal fun pageFileName(index: Int, url: String): String {
        val ext = url.substringBefore("?").substringAfterLast(".", "")
            .lowercase()
            .takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif") }
            ?: "jpg"
        return "%03d.$ext".format(index + 1)
    }

    /** Tira caracteres que não podem ir para nome de pasta/ficheiro. */
    internal fun sanitize(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]"), "_").takeIf { it.isNotBlank() } ?: "_"
}
