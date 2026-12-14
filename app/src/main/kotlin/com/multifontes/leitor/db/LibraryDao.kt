package com.multifontes.leitor.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Acesso ao banco local da biblioteca: favoritos, progresso de leitura e histórico.
 */
@Dao
interface LibraryDao {

    // ---------- Favoritos ----------

    /** Todos os favoritos, do mais recente ao mais antigo. */
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun favorites(): Flow<List<FavoriteEntity>>

    /** true quando a obra já está nos favoritos. */
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE workKey = :workKey)")
    fun isFavorite(workKey: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE workKey = :workKey")
    suspend fun deleteFavorite(workKey: String)

    /** Total de capítulos de um favorito (1.3.0): só grava quando o total é conhecido. */
    @Query("UPDATE favorites SET totalChapters = :total WHERE workKey = :workKey AND :total > 0")
    suspend fun updateFavoriteTotal(workKey: String, total: Int)

    /** Capa de um favorito (1.3.0): só preenche quando a guardada está vazia. */
    @Query("UPDATE favorites SET coverUrl = :coverUrl WHERE workKey = :workKey AND coverUrl IS NULL")
    suspend fun updateFavoriteCover(workKey: String, coverUrl: String)

    /**
     * Géneros de um favorito (1.3.3): só grava quando a lista não está
     * vazia — nunca apaga géneros já guardados com uma lista vazia
     * (ex.: GoldenManga devolve sempre lista vazia).
     */
    @Query("UPDATE favorites SET genres = :genres WHERE workKey = :workKey AND :genres <> ''")
    suspend fun updateFavoriteGenres(workKey: String, genres: String)

    // ---------- Categorias próprias da Biblioteca (1.3.2) ----------

    /** Todas as categorias criadas pelo usuário, por ordem alfabética. */
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE ASC")
    fun categories(): Flow<List<CategoryEntity>>

    /** Cria uma categoria e devolve o id; -1 se já existir uma com esse nome. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CategoryEntity): Long

    /** Renomeia uma categoria (o nome é único; nomes repetidos falham). */
    @Query("UPDATE categories SET name = :name WHERE id = :id")
    suspend fun renameCategory(id: Long, name: String)

    /** Apaga a categoria; as obras dela ficam em "Sem categoria" (ver deleteCategory). */
    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryRow(id: Long)

    /** Tira a categoria das obras que a tinham, sem apagar nenhuma obra. */
    @Query("UPDATE favorites SET categoryId = NULL WHERE categoryId = :id")
    suspend fun clearCategoryFromFavorites(id: Long)

    /** Atribui (ou tira, com null) a categoria de um favorito. */
    @Query("UPDATE favorites SET categoryId = :categoryId WHERE workKey = :workKey")
    suspend fun setFavoriteCategory(workKey: String, categoryId: Long?)

    // ---------- Progresso de leitura ----------

    /** Todo o progresso salvo, do mais recente ao mais antigo. */
    @Query("SELECT * FROM progress ORDER BY updatedAt DESC")
    fun progress(): Flow<List<ProgressEntity>>

    /** Progresso mais recente de uma obra, ou null se ela nunca foi lida. */
    @Query("SELECT * FROM progress WHERE workKey = :workKey ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getProgress(workKey: String): ProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ProgressEntity)

    // ---------- Histórico ----------

    /** Histórico de leitura, da obra lida mais recentemente à mais antiga. */
    @Query("SELECT * FROM history ORDER BY updatedAt DESC")
    fun history(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE workKey = :workKey")
    suspend fun deleteHistory(workKey: String)

    // ---------- Downloads offline (1.2.0) ----------

    /** Todos os capítulos baixados, do mais recente ao mais antigo. */
    @Query("SELECT * FROM downloads ORDER BY downloadedAt DESC")
    fun downloads(): Flow<List<DownloadedChapterEntity>>

    /** Chaves dos capítulos baixados de uma obra (para o selo "Baixado" e o filtro "Só baixados"). */
    @Query("SELECT chapterKey FROM downloads WHERE workKey = :workKey")
    fun downloadedChapterKeys(workKey: String): Flow<List<String>>

    /** Obras com pelo menos um capítulo baixado (para o filtro "Só baixados" da Biblioteca). */
    @Query("SELECT DISTINCT workKey FROM downloads")
    fun downloadedWorkKeys(): Flow<List<String>>

    /** true quando o capítulo já está baixado. */
    @Query("SELECT EXISTS(SELECT 1 FROM downloads WHERE chapterKey = :chapterKey)")
    suspend fun isDownloaded(chapterKey: String): Boolean

    /** Registo de um capítulo baixado, ou null se não estiver baixado. */
    @Query("SELECT * FROM downloads WHERE chapterKey = :chapterKey")
    suspend fun getDownload(chapterKey: String): DownloadedChapterEntity?

    /** Espaço total ocupado pelos downloads, em bytes. */
    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM downloads")
    fun totalDownloadSize(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(download: DownloadedChapterEntity)

    @Query("DELETE FROM downloads WHERE chapterKey = :chapterKey")
    suspend fun deleteDownload(chapterKey: String)

    @Query("DELETE FROM downloads WHERE workKey = :workKey")
    suspend fun deleteDownloadsForWork(workKey: String)

    @Query("DELETE FROM downloads")
    suspend fun deleteAllDownloads()
}
