// MangaFire — DTOs da API própria do site (https://mangafire.to/api).
// Campos observados ao vivo em 14/12/2026 nas respostas reais da API
// (listas, detalhe /titles/5kq, capítulos, /chapters/9639501).
// Atenção: as listas devolvem `{items, meta}`; o detalhe e as páginas
// devolvem `{data}`. Os capítulos vêm por idioma e por scanlator
// (`type`: "official" vs "unofficial").
package com.multifontes.leitor.data.dto

import kotlinx.serialization.Serializable

@Serializable
class MangaFireListResponseDto(
    val items: List<MangaFireTitleDto> = emptyList(),
    val meta: MangaFireMetaDto? = null,
)

@Serializable
class MangaFireMetaDto(
    val total: Int = 0,
    val perPage: Int = 0,
    val page: Int = 1,
    val lastPage: Int = 1,
    val hasNext: Boolean = false,
    val hasPrev: Boolean = false,
)

@Serializable
class MangaFireTitleDto(
    val id: Int,
    /** Chave da obra na API (ex.: "5kq") — vem do fim da URL do backup. */
    val hid: String = "",
    val slug: String = "",
    val title: String = "",
    val type: String? = null,
    val status: String? = null,
    val poster: MangaFirePosterDto? = null,
    /** Último capítulo — pode ser decimal (ex.: 371.5). */
    val latestChapter: Double? = null,
    val year: Int? = null,
    val rank: Int? = null,
    val chapterUpdatedAt: String? = null,
    val url: String? = null,
    // Só no detalhe:
    val synopsisHtml: String? = null,
    val genres: List<MangaFireGenreDto> = emptyList(),
    val authors: List<MangaFirePersonDto> = emptyList(),
    val altTitles: List<String> = emptyList(),
)

@Serializable
class MangaFirePosterDto(
    val small: String? = null,
    val medium: String? = null,
    val large: String? = null,
)

@Serializable
class MangaFireGenreDto(
    val id: Int = 0,
    val title: String = "",
)

@Serializable
class MangaFirePersonDto(
    val id: Int = 0,
    val title: String = "",
)

@Serializable
class MangaFireDetailResponseDto(
    val data: MangaFireTitleDto? = null,
)

@Serializable
class MangaFireChaptersResponseDto(
    val items: List<MangaFireChapterDto> = emptyList(),
    val meta: MangaFireMetaDto? = null,
)

@Serializable
class MangaFireChapterDto(
    val id: Long,
    val number: Double = 0.0,
    val name: String? = null,
    val language: String? = null,
    /** "official" ou "unofficial" — em duplicados por número, preferir o oficial. */
    val type: String? = null,
    /** Epoch em segundos. */
    val createdAt: Long = 0,
)

@Serializable
class MangaFireChapterDetailResponseDto(
    val data: MangaFireChapterPagesDto? = null,
)

@Serializable
class MangaFireChapterPagesDto(
    val id: Long,
    val number: Double = 0.0,
    val name: String? = null,
    val language: String? = null,
    val type: String? = null,
    val pages: List<MangaFirePageDto> = emptyList(),
)

@Serializable
class MangaFirePageDto(
    val url: String = "",
    val width: Int = 0,
    val height: Int = 0,
)
