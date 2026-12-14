package com.multifontes.leitor.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Banco de dados local do app (Room), versão 6.
 * Tabelas: favorites, progress, history, downloads e categories.
 *
 * v2 (1.2.0): history.detailUrl — a URL da página de detalhes, para o
 * tracker de animes e o "Continuar lendo" reabrirem a obra. Migração sem
 * perda de dados (a coluna nova nasce vazia para as linhas antigas).
 * v3 (1.2.0): tabela downloads — registo dos capítulos baixados para
 * leitura offline (as imagens ficam em files/downloads/...).
 * v4 (1.3.0): favorites.totalChapters — total de capítulos conhecido, para
 * os cartões da Biblioteca mostrarem "N caps.". Nasce 0 (desconhecido)
 * para os favoritos antigos e é preenchido na importação do backup ou
 * quando a obra é aberta nos detalhes.
 * v5 (1.3.2): tabela categories + favorites.categoryId — categorias próprias
 * da Biblioteca (criar/renomear/apagar, como no Komikku). Os favoritos
 * antigos nascem sem categoria (null); apagar uma categoria só limpa a
 * ligação, nunca apaga obras.
 * v6 (1.3.3): favorites.genres — géneros da obra guardados para a grade
 * "Categorias" da Biblioteca. Nasce vazio para os favoritos antigos e é
 * preenchido quando a obra é favoritada, quando os detalhes são abertos
 * ou pelo preenchimento em segundo plano da Biblioteca.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE history ADD COLUMN detailUrl TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `downloads` (" +
                "`chapterKey` TEXT NOT NULL, " +
                "`workKey` TEXT NOT NULL, " +
                "`source` TEXT NOT NULL, " +
                "`workId` TEXT NOT NULL, " +
                "`workTitle` TEXT NOT NULL, " +
                "`chapterId` TEXT NOT NULL, " +
                "`chapterNumber` REAL NOT NULL, " +
                "`chapterName` TEXT NOT NULL, " +
                "`pageCount` INTEGER NOT NULL, " +
                "`sizeBytes` INTEGER NOT NULL, " +
                "`downloadedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`chapterKey`))"
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE favorites ADD COLUMN totalChapters INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `categories` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)")
        // Os favoritos antigos nascem sem categoria (null = "Sem categoria").
        db.execSQL("ALTER TABLE favorites ADD COLUMN categoryId INTEGER")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE favorites ADD COLUMN genres TEXT NOT NULL DEFAULT ''")
    }
}

@Database(
    entities = [FavoriteEntity::class, ProgressEntity::class, HistoryEntity::class, DownloadedChapterEntity::class, CategoryEntity::class],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun libraryDao(): LibraryDao
}
