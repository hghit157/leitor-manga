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
}
