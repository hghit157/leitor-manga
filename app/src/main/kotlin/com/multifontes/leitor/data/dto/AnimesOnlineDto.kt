// Animes Online — DTOs da API REST do WordPress do site
// (https://animesonline.io/wp-json/wp/v2).
// Campos observados ao vivo em 13/12/2026 nas respostas reais.
// Adaptado dos DTOs da extensão (mesma API, mesmos nomes de campo).
package com.multifontes.leitor.data.dto

import kotlinx.serialization.Serializable

@Serializable
class WpRenderedDto(
    val rendered: String = "",
)

@Serializable
class WpAnimeMetaBoxDto(
    val ero_image: String? = null,
    val ero_status: String? = null,
    val ero_type: String? = null,
    val ero_skor: String? = null,
    val ero_tayang: String? = null,
    val ero_episode: String? = null,
    val ero_japanese: String? = null,
    val ero_sub: String? = null,
    val ero_durasi: String? = null,
)

@Serializable
class WpAnimeDto(
    val id: Int,
    val slug: String = "",
    val link: String = "",
    val title: WpRenderedDto = WpRenderedDto(),
    val content: WpRenderedDto? = null,
    val featured_media: Int = 0,
    val class_list: List<String> = emptyList(),
    val meta_box: WpAnimeMetaBoxDto? = null,
)

@Serializable
class WpCategoryDto(
    val id: Int,
    val count: Int = 0,
    val slug: String = "",
    val name: String = "",
)

@Serializable
class WpEpisodeMetaBoxDto(
    val ero_episodebaru: String? = null,
    val ero_episodetitle: String? = null,
    val ero_seri: String? = null,
    val ero_subepisode: String? = null,
    // Embeds do player ([prime id='...'] / [embed id='...']).
    // Verificado ao vivo em 14/12/2026 (ep. 62512): URLs anidrive.click/token/<token>,
    // a página do player — não é o ficheiro de vídeo direto. O link direto
    // (.m3u8/.mp4) só aparece em runtime, dentro do player, e é capturado
    // no PlayerScreen via shouldInterceptRequest do WebView.
    val ero_embed: List<String> = emptyList(),
)

@Serializable
class WpEpisodeDto(
    val id: Int,
    val date: String? = null,
    val link: String = "",
    val title: WpRenderedDto = WpRenderedDto(),
    val meta_box: WpEpisodeMetaBoxDto? = null,
)
