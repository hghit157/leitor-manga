package com.multifontes.leitor.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Categoria própria da Biblioteca, criada pelo usuário (1.3.2, como as
 * categorias do Komikku). Uma obra tem no máximo uma categoria; sem
 * categoria, o favorito fica em "Sem categoria" (categoryId null).
 */
@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Momento da criação, em milissegundos desde a época Unix. */
    val createdAt: Long
)

/**
 * Obra marcada como favorita pelo usuário.
 * A chave primária é o workKey: "${source.name}:${work.id}" (ex.: "MANGAFLIX:6513a5c4...").
 */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val workKey: String,
    val source: String,
    val title: String,
    val coverUrl: String?,
    /** Total de capítulos conhecido (0 = desconhecido). 1.3.0. */
    val totalChapters: Int = 0,
    /** Categoria própria da Biblioteca (1.3.2): id em `categories`, null = "Sem categoria". */
    val categoryId: Long? = null,
    /** Momento em que a obra foi favoritada, em milissegundos desde a época Unix. */
    val addedAt: Long
)

/**
 * Posição de leitura em um capítulo.
 * A chave primária é o chapterKey: "$workKey:${chapter.id}".
 */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val chapterKey: String,
    val workKey: String,
    val source: String,
    val chapterId: String,
    val chapterNumber: Float,
    val chapterName: String,
    /** Índice da página atual (base zero). */
    val pageIndex: Int,
    val totalPages: Int,
    /** Última atualização da posição, em milissegundos desde a época Unix. */
    val updatedAt: Long
)

/**
 * Última obra lida, para o histórico de leitura.
 * Guarda apenas o capítulo mais recente lido de cada obra.
 */
@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val workKey: String,
    val source: String,
    val title: String,
    val coverUrl: String?,
    val lastChapterName: String?,
    /** URL da página de detalhes (para reabrir a obra a partir do histórico/tracker). 1.2.0. */
    val detailUrl: String = "",
    /** Última leitura, em milissegundos desde a época Unix. */
    val updatedAt: Long
)

/**
 * Capítulo baixado para leitura offline (1.2.0).
 * As imagens ficam no armazenamento interno privado do app, em
 * `files/downloads/<fonte>/<obraId>/<capituloId>/001.jpg, 002.jpg...`
 * (ver [com.multifontes.leitor.data.downloads.DownloadManager]); esta
 * tabela só guarda o registo — sem ela o leitor não sabe que o capítulo
 * está completo no disco.
 * A chave primária é o chapterKey: "$workKey:${chapter.id}".
 */
@Entity(tableName = "downloads")
data class DownloadedChapterEntity(
    @PrimaryKey val chapterKey: String,
    val workKey: String,
    val source: String,
    val workId: String,
    /** Título da obra (desnormalizado, para a gestão de downloads mostrar o nome sem ir à rede). */
    val workTitle: String,
    val chapterId: String,
    val chapterNumber: Float,
    val chapterName: String,
    /** Nº de páginas guardadas no disco. */
    val pageCount: Int,
    /** Tamanho total das imagens, em bytes. */
    val sizeBytes: Long,
    /** Momento do download, em milissegundos desde a época Unix. */
    val downloadedAt: Long
)
