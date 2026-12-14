package com.multifontes.leitor.data.repo

import com.multifontes.leitor.db.FavoriteEntity
import com.multifontes.leitor.db.HistoryEntity
import com.multifontes.leitor.db.LibraryDao
import com.multifontes.leitor.db.ProgressEntity
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.Work
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Repositório da biblioteca local: favoritos, progresso de leitura e histórico.
 * Converte os modelos da camada de dados ([Work], [Chapter]) para as entidades do Room.
 */
class LibraryRepository(private val dao: LibraryDao) {

    /** Favoritos, do mais recente ao mais antigo. */
    fun favorites(): Flow<List<FavoriteEntity>> = dao.favorites()

    /** true quando a obra já está nos favoritos. */
    fun isFavorite(workKey: String): Flow<Boolean> = dao.isFavorite(workKey)

    /**
     * Alterna o favorito: insere se a obra não está favoritada e devolve true,
     * ou remove se já está e devolve false.
     */
    suspend fun toggleFavorite(work: Work): Boolean {
        val workKey = "${work.source.name}:${work.id}"
        return if (dao.isFavorite(workKey).first()) {
            dao.deleteFavorite(workKey)
            false
        } else {
            dao.insertFavorite(
                FavoriteEntity(
                    workKey = workKey,
                    source = work.source.name,
                    title = work.title,
                    coverUrl = work.coverUrl,
                    addedAt = System.currentTimeMillis()
                )
            )
            true
        }
    }

    /** Todo o progresso salvo, do mais recente ao mais antigo (só leitura). */
    fun progress(): Flow<List<ProgressEntity>> = dao.progress()

    /** Progresso mais recente, limitado a [limit] itens (padrão: 10). */
    fun recentProgress(limit: Int = 10): Flow<List<ProgressEntity>> =
        dao.progress().map { it.take(limit) }

    /**
     * Salva a posição de leitura de um capítulo e atualiza o histórico
     * da obra com o nome do último capítulo lido.
     */
    suspend fun saveProgress(work: Work, chapter: Chapter, pageIndex: Int, totalPages: Int) {
        val workKey = "${work.source.name}:${work.id}"
        val chapterKey = "$workKey:${chapter.id}"
        val now = System.currentTimeMillis()
        dao.upsertProgress(
            ProgressEntity(
                chapterKey = chapterKey,
                workKey = workKey,
                source = work.source.name,
                chapterId = chapter.id,
                chapterNumber = chapter.number,
                chapterName = chapter.name,
                pageIndex = pageIndex,
                totalPages = totalPages,
                updatedAt = now
            )
        )
        dao.upsertHistory(
            HistoryEntity(
                workKey = workKey,
                source = work.source.name,
                title = work.title,
                coverUrl = work.coverUrl,
                lastChapterName = chapter.name,
                updatedAt = now
            )
        )
    }

    /** Progresso mais recente de uma obra, ou null se ela nunca foi lida. */
    suspend fun getProgress(workKey: String): ProgressEntity? = dao.getProgress(workKey)

    /** Histórico de leitura, da obra lida mais recentemente à mais antiga. */
    fun history(): Flow<List<HistoryEntity>> = dao.history()
}
