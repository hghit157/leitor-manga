package com.multifontes.leitor.db

import android.content.Context
import androidx.room.Room

/**
 * Fornece a instância única (singleton) do [AppDatabase].
 * Usa o contexto da aplicação para não vazar referência de Activity.
 */
object DatabaseProvider {

    @Volatile
    private var instance: AppDatabase? = null

    fun get(context: Context): AppDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "leitor.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
}
