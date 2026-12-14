// Backup próprio do app em JSON + importação de .tachibk do Komikku/Tachiyomi.
//
// O backup JSON guarda favoritos, progresso de leitura, histórico e
// configurações. A restauração faz merge: o que já existe na biblioteca
// não é apagado, e um item do backup só sobrescreve o local quando é
// mais recente (comparado por updatedAt).
//
// As configurações chegam como Map<String, String> porque o app ainda
// não tem uma tela de configurações com chaves fixas; quando ela existir,
// o coordenador passa o mapa com as chaves reais (valores já em String).
package com.multifontes.leitor.data.backup

import android.content.Context
import android.net.Uri
import com.multifontes.leitor.data.api.WorkIdNormalizer
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Formato do backup JSON próprio. version = 1. */
@Serializable
data class LeitorBackup(
    val version: Int = 1,
    /** Quando o backup foi exportado, em milissegundos desde a época Unix. */
    val exportedAt: Long,
    val favorites: List<BackupFavorite> = emptyList(),
    val progress: List<BackupProgress> = emptyList(),
    val history: List<BackupHistory> = emptyList(),
    /** Configurações do app (chave -> valor em String). */
    val settings: Map<String, String> = emptyMap()
)

@Serializable
data class BackupFavorite(
    val workKey: String,
    val source: String,
    val title: String,
    val coverUrl: String?,
    val addedAt: Long
)

@Serializable
data class BackupProgress(
    val chapterKey: String,
    val workKey: String,
    val source: String,
    val chapterId: String,
    val chapterNumber: Float,
    val chapterName: String,
    val pageIndex: Int,
    val totalPages: Int,
    val updatedAt: Long
)

@Serializable
data class BackupHistory(
    val workKey: String,
    val source: String,
    val title: String,
    val coverUrl: String?,
    val lastChapterName: String?,
    val updatedAt: Long,
    // 1.2.0: URL da página de detalhes (tracker/histórico reabrirem a obra).
    // Tem default para backups antigos (1.1.0) continuarem a ler.
    val detailUrl: String = ""
)

/** Resumo de uma restauração de backup JSON (merge). */
data class RestoreSummary(
    val favoritesAdded: Int,
    val favoritesAlreadyThere: Int,
    val progressRestored: Int,
    val progressKept: Int,
    val historyRestored: Int,
    val historyKept: Int
)

/** Resumo de uma importação de .tachibk. */
data class TachibkImportSummary(
    val totalEntries: Int,
    /** Obras de MangaFlix/Manhastro que entraram na biblioteca. */
    val imported: Int,
    /** Obras de outras fontes (título + nome da fonte, se conhecido). */
    val skipped: List<SkippedWork>,
    /** Mensagem de erro quando o arquivo não pôde ser lido. */
    val error: String?
)

class BackupManager(private val repository: LibraryRepository) {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    // ---------- Backup JSON próprio ----------

    /** Monta o JSON do backup com o estado atual da biblioteca. */
    suspend fun exportJson(settings: Map<String, String> = emptyMap()): String {
        val favorites = repository.favorites().first().map {
            BackupFavorite(it.workKey, it.source, it.title, it.coverUrl, it.addedAt)
        }
        val progress = repository.recentProgress(Int.MAX_VALUE).first().map {
            BackupProgress(
                it.chapterKey, it.workKey, it.source, it.chapterId,
                it.chapterNumber, it.chapterName, it.pageIndex, it.totalPages, it.updatedAt
            )
        }
        val history = repository.history().first().map {
            BackupHistory(it.workKey, it.source, it.title, it.coverUrl, it.lastChapterName, it.updatedAt, it.detailUrl)
        }
        return json.encodeToString(
            LeitorBackup(
                exportedAt = System.currentTimeMillis(),
                favorites = favorites,
                progress = progress,
                history = history,
                settings = settings
            )
        )
    }

    /** Escreve o JSON do backup no Uri escolhido pelo usuário (SAF). */
    suspend fun writeToUri(context: Context, uri: Uri, backupJson: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(backupJson.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("não foi possível abrir o arquivo para escrita")
    }

    /** Lê e parseia um backup JSON a partir do Uri escolhido pelo usuário (SAF). */
    suspend fun readFromUri(context: Context, uri: Uri): LeitorBackup = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("não foi possível abrir o arquivo para leitura")
        json.decodeFromString<LeitorBackup>(bytes.toString(Charsets.UTF_8))
    }

    /**
     * Restaura um backup JSON fazendo merge: favoritos que já existem são
     * mantidos, e progresso/histórico do backup só sobrescrevem o local
     * quando são mais recentes. Nada do que já existe é apagado.
     */
    suspend fun restore(backup: LeitorBackup): RestoreSummary {
        var favoritesAdded = 0
        var favoritesAlreadyThere = 0
        for (fav in backup.favorites) {
            if (repository.isFavorite(fav.workKey).first()) {
                favoritesAlreadyThere++
            } else {
                repository.toggleFavorite(fav.toWork())
                favoritesAdded++
            }
        }

        var progressRestored = 0
        var progressKept = 0
        val progressWorkKeys = mutableSetOf<String>()
        // O progresso não guarda o título; usa o do favorito do backup quando houver,
        // para o histórico gravado junto não ficar com o título vazio.
        val titlesByWorkKey = backup.favorites.associate { it.workKey to it.title }
        for (item in backup.progress) {
            progressWorkKeys.add(item.workKey)
            val existing = repository.getProgress(item.workKey)
            if (existing == null || item.updatedAt > existing.updatedAt) {
                val work = item.toWork(titlesByWorkKey[item.workKey] ?: "")
                val chapter = Chapter(
                    id = item.chapterId,
                    workId = work.id,
                    source = SourceId.fromName(item.source),
                    number = item.chapterNumber,
                    name = item.chapterName,
                    dateMillis = 0L
                )
                repository.saveProgress(work, chapter, item.pageIndex, item.totalPages)
                progressRestored++
            } else {
                progressKept++
            }
        }

        var historyRestored = 0
        var historyKept = 0
        val currentHistory = repository.history().first().associateBy { it.workKey }
        for (item in backup.history) {
            // O saveProgress do progresso já atualizou o histórico dessa obra.
            if (item.workKey in progressWorkKeys) continue
            val existing = currentHistory[item.workKey]
            if (existing != null && existing.updatedAt >= item.updatedAt) {
                historyKept++
            } else {
                // Sem acesso direto ao DAO de histórico, o histórico é
                // restaurado via saveProgress com o último capítulo lido.
                val work = item.toWork()
                val chapter = Chapter(
                    id = item.lastChapterName ?: "",
                    workId = work.id,
                    source = SourceId.fromName(item.source),
                    number = 0f,
                    name = item.lastChapterName ?: "",
                    dateMillis = 0L
                )
                repository.saveProgress(work, chapter, pageIndex = 0, totalPages = 0)
                historyRestored++
            }
        }

        return RestoreSummary(
            favoritesAdded, favoritesAlreadyThere,
            progressRestored, progressKept,
            historyRestored, historyKept
        )
    }

    // ---------- Importação de .tachibk ----------

    /** Lê os bytes de um arquivo escolhido pelo usuário (SAF). */
    suspend fun readBytes(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("não foi possível abrir o arquivo para leitura")
    }

    /**
     * Importa um .tachibk: obras de MangaFlix, Manhastro, Vegitoons,
     * Império da Britânia, MangaFire e GoldenManga entram como favoritos + progresso
     * (último capítulo lido); obras de outras fontes vão para
     * [TachibkImportSummary.skipped]. Merge: obras que já são favoritas
     * não são duplicadas.
     */
    suspend fun importTachibk(bytes: ByteArray): TachibkImportSummary {
        val parsed = TachibkImporter.parse(bytes)
        if (parsed.error != null) {
            return TachibkImportSummary(0, 0, emptyList(), parsed.error)
        }
        var imported = 0
        for (work in parsed.works) {
            val source = when (work.sourceId) {
                MANGAFLIX_SOURCE_ID -> SourceId.MANGAFLIX
                MANHASTRO_SOURCE_ID -> SourceId.MANHASTRO
                VEGITOONS_SOURCE_ID -> SourceId.VEGITOONS
                IMPERIO_BRITANNIA_SOURCE_ID -> SourceId.IMPERIO_BRITANNIA
                MANGAFIRE_SOURCE_ID -> SourceId.MANGAFIRE
                GOLDENMANGA_SOURCE_ID -> SourceId.GOLDENMANGA
                else -> continue
            }
            // O backup guarda o caminho do site no url (ex.:
            // "/br/manga/<hex>") e cada details() espera o id da API —
            // extrai-se o id aqui; o caminho fica guardado em detailUrl.
            // Ver WorkIdNormalizer.
            val appWork = Work(
                id = WorkIdNormalizer.normalizeId(source, work.url)
                    .ifBlank { work.url.ifBlank { work.title } },
                source = source,
                title = work.title,
                coverUrl = WorkIdNormalizer.normalizeCoverUrl(source, work.coverUrl),
                description = "",
                genres = emptyList(),
                status = "",
                detailUrl = work.url,
                extraInfo = "",
                // Total de capítulos do backup (1.3.0): alimenta o contador
                // dos cartões da Biblioteca.
                totalChapters = work.totalChapters
            )
            val workKey = "${source.name}:${appWork.id}"
            if (!repository.isFavorite(workKey).first()) {
                repository.toggleFavorite(appWork)
            }
            val last = work.lastReadChapter
            if (last != null) {
                val chapter = Chapter(
                    id = last.url.ifBlank { last.name },
                    workId = appWork.id,
                    source = source,
                    number = last.number,
                    name = last.name,
                    dateMillis = 0L
                )
                repository.saveProgress(appWork, chapter, pageIndex = 0, totalPages = 0)
            }
            imported++
        }
        return TachibkImportSummary(parsed.totalEntries, imported, parsed.skipped, null)
    }

    // ---------- Conversões ----------

    private fun BackupFavorite.toWork(): Work = Work(
        id = workKey.substringAfter(":"),
        source = SourceId.fromName(source),
        title = title,
        coverUrl = coverUrl,
        description = "",
        genres = emptyList(),
        status = "",
        detailUrl = "",
        extraInfo = ""
    )

    private fun BackupProgress.toWork(title: String): Work = Work(
        id = workKey.substringAfter(":"),
        source = SourceId.fromName(source),
        title = title,
        coverUrl = null,
        description = "",
        genres = emptyList(),
        status = "",
        detailUrl = "",
        extraInfo = ""
    )

    private fun BackupHistory.toWork(): Work = Work(
        id = workKey.substringAfter(":"),
        source = SourceId.fromName(source),
        title = title,
        coverUrl = coverUrl,
        description = "",
        genres = emptyList(),
        status = "",
        detailUrl = detailUrl,
        extraInfo = ""
    )
}
