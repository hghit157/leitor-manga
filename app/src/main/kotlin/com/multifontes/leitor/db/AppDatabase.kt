package com.multifontes.leitor.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Banco de dados local do app (Room), versão 1.
 * Tabelas: favorites, progress e history.
 */
@Database(
    entities = [FavoriteEntity::class, ProgressEntity::class, HistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun libraryDao(): LibraryDao
}
