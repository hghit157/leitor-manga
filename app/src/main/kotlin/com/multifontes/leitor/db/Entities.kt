package com.multifontes.leitor.db

import androidx.room.Entity
import androidx.room.PrimaryKey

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
    /** Última leitura, em milissegundos desde a época Unix. */
    val updatedAt: Long
)
