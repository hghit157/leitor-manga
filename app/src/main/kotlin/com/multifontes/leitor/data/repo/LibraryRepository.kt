package com.multifontes.leitor.data.repo

import com.multifontes.leitor.db.CategoryEntity
import com.multifontes.leitor.db.DownloadedChapterEntity
import com.multifontes.leitor.db.FavoriteEntity
import com.multifontes.leitor.db.HistoryEntity
import com.multifontes.leitor.db.LibraryDao
import com.multifontes.leitor.db.ProgressEntity
import com.multifontes.leitor.db.toGenreString
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.Episode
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
                    totalChapters = work.totalChapters,
                    genres = work.genres.toGenreString(),
                    addedAt = System.currentTimeMillis()
                )
            )
            true
        }
    }

    /**
     * Atualiza o total de capítulos, a capa e os géneros de um favorito
     * (1.3.0/1.3.3): o total vem da lista buscada nos detalhes, a capa só
     * é preenchida quando a guardada está vazia e os géneros só são
     * gravados quando a lista não está vazia. Não faz nada quando a obra
     * não é favorita.
     */
    suspend fun updateFavoriteDetails(
        workKey: String,
        totalChapters: Int,
        coverUrl: String?,
        genres: List<String> = emptyList()
    ) {
        dao.updateFavoriteTotal(workKey, totalChapters)
        if (!coverUrl.isNullOrBlank()) dao.updateFavoriteCover(workKey, coverUrl)
        if (genres.isNotEmpty()) dao.updateFavoriteGenres(workKey, genres.toGenreString())
    }

    /** Grava os géneros de um favorito; ignora listas vazias (ver DAO). */
    suspend fun updateFavoriteGenres(workKey: String, genres: List<String>) {
        if (genres.isNotEmpty()) dao.updateFavoriteGenres(workKey, genres.toGenreString())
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
                detailUrl = work.detailUrl,
                updatedAt = now
            )
        )
    }

    /** Progresso mais recente de uma obra, ou null se ela nunca foi lida. */
    suspend fun getProgress(workKey: String): ProgressEntity? = dao.getProgress(workKey)

    /**
     * Salva o progresso de anime: o episódio assistido (chave única por obra,
     * "$workKey:ep", para o tracker de episódios com +/− não duplicar linhas).
     * pageIndex fica 0 — para anime o que conta é chapterNumber (episódio)
     * e totalPages (total de episódios conhecido).
     */
    suspend fun saveEpisodeProgress(work: Work, episode: Episode, totalEpisodes: Int) {
        saveEpisodeNumber(work, episode, episode.number, totalEpisodes)
    }

    /**
     * Ajusta o episódio assistido de um anime (botões +/− do tracker), sem
     * precisar da lista de episódios: guarda só o número do episódio.
     */
    suspend fun setEpisodeNumber(work: Work, episodeNumber: Float, totalEpisodes: Int) {
        val episode = Episode(
            id = "ep:${episodeNumber.toInt()}",
            workId = work.id,
            number = episodeNumber,
            name = "Episódio ${episodeNumber.toInt()}",
            dateMillis = 0L,
            pageUrl = "",
        )
        saveEpisodeNumber(work, episode, episodeNumber, totalEpisodes)
    }

    private suspend fun saveEpisodeNumber(
        work: Work,
        episode: Episode,
        episodeNumber: Float,
        totalEpisodes: Int,
    ) {
        val workKey = "${work.source.name}:${work.id}"
        val now = System.currentTimeMillis()
        dao.upsertProgress(
            ProgressEntity(
                chapterKey = "$workKey:ep",
                workKey = workKey,
                source = work.source.name,
                chapterId = episode.id,
                chapterNumber = episodeNumber,
                chapterName = episode.name.ifBlank { "Episódio ${episodeNumber.toInt()}" },
                pageIndex = 0,
                totalPages = totalEpisodes.coerceAtLeast(0),
                updatedAt = now
            )
        )
        dao.upsertHistory(
            HistoryEntity(
                workKey = workKey,
                source = work.source.name,
                title = work.title,
                coverUrl = work.coverUrl,
                lastChapterName = "Episódio ${episodeNumber.toInt()}",
                detailUrl = work.detailUrl,
                updatedAt = now
            )
        )
    }

    /** Histórico de leitura, da obra lida mais recentemente à mais antiga. */
    fun history(): Flow<List<HistoryEntity>> = dao.history()

    // ---------- Categorias próprias da Biblioteca (1.3.2) ----------

    /** Todas as categorias criadas pelo usuário, por ordem alfabética. */
    fun categories(): Flow<List<CategoryEntity>> = dao.categories()

    /**
     * Cria uma categoria com o nome dado (sem espaços nas pontas) e devolve
     * o id; devolve -1 quando o nome está vazio ou já existe uma categoria
     * com esse nome.
     */
    suspend fun createCategory(name: String): Long {
        val clean = name.trim()
        if (clean.isEmpty()) return -1
        return dao.insertCategory(
            CategoryEntity(name = clean, createdAt = System.currentTimeMillis())
        )
    }

    /** Renomeia uma categoria; ignora nomes vazios. */
    suspend fun renameCategory(id: Long, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        runCatching { dao.renameCategory(id, clean) }
    }

    /**
     * Apaga uma categoria: primeiro tira a categoria das obras que a tinham
     * (ficam em "Sem categoria") e só depois apaga a categoria. Nunca apaga obras.
     */
    suspend fun deleteCategory(id: Long) {
        dao.clearCategoryFromFavorites(id)
        dao.deleteCategoryRow(id)
    }

    /** Atribui (ou tira, com null) a categoria de um favorito. */
    suspend fun setWorkCategory(workKey: String, categoryId: Long?) {
        dao.setFavoriteCategory(workKey, categoryId)
    }

    // ---------- Downloads offline (1.2.0) ----------

    /** Todos os capítulos baixados, do mais recente ao mais antigo. */
    fun downloads(): Flow<List<DownloadedChapterEntity>> = dao.downloads()

    /** Chaves dos capítulos baixados de uma obra (selo "Baixado" na DetailsScreen). */
    fun downloadedChapterKeys(workKey: String): Flow<List<String>> =
        dao.downloadedChapterKeys(workKey)

    /** Obras com pelo menos um capítulo baixado (filtro "Só baixados" da Biblioteca). */
    fun downloadedWorkKeys(): Flow<List<String>> = dao.downloadedWorkKeys()

    /** Espaço total ocupado pelos downloads, em bytes (gestão em Ajustes). */
    fun totalDownloadSize(): Flow<Long> = dao.totalDownloadSize()
}
