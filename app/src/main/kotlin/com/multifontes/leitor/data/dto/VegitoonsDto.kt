// Vegitoons — DTOs da API própria do site (https://api.vegitoons.black).
// Campos observados ao vivo em 14/12/2026 nas respostas reais da API
// (detalhe da obra 871, ranking, atualizações, busca, /capitulos/405299).
// Adaptado dos DTOs da extensão (mesma API, mesmos nomes de campo).
package com.multifontes.leitor.data.dto

import kotlinx.serialization.Serializable

@Serializable
class VegitoonsListResponseDto(
    val obras: List<VegitoonsObraDto> = emptyList(),
    val total: Int = 0,
    val pagina: Int = 1,
    val totalPaginas: Int = 1,
    val limite: Int = 0,
)

@Serializable
class VegitoonsObraDto(
    val obr_id: Int,
    val obr_nome: String = "",
    val obr_slug: String? = null,
    val obr_descricao: String? = null,
    /** URL completa da capa (ex.: https://api.vegitoons.black/cdn/obra/871/capa?tst=...). */
    val obr_imagem: String? = null,
    val obr_status: String? = null,
    val obr_vip: Boolean = false,
    val obr_views_geral: Int = 0,
    val genero: VegitoonsGeneroDto? = null,
    val tags: List<VegitoonsTagDto> = emptyList(),
    val status: VegitoonsStatusDto? = null,
    val formato: VegitoonsFormatoDto? = null,
    val total_capitulos: Int = 0,
    val media_rating: Double = 0.0,
    /** No detalhe: a lista completa de capítulos. Nas listas: só os mais recentes. */
    val capitulos: List<VegitoonsCapituloDto> = emptyList(),
)

@Serializable
class VegitoonsGeneroDto(
    val gen_id: Int = 0,
    val gen_nome: String = "",
    val gen_slug: String? = null,
    val gen_color: String? = null,
)

@Serializable
class VegitoonsTagDto(
    val tag_id: Int = 0,
    val tag_nome: String = "",
)

@Serializable
class VegitoonsStatusDto(
    val stt_id: Int = 0,
    val stt_nome: String = "",
    val stt_cor: String? = null,
)

@Serializable
class VegitoonsFormatoDto(
    val formt_id: Int = 0,
    val formt_nome: String = "",
)

@Serializable
class VegitoonsCapituloDto(
    val cap_id: Int,
    /** Número do capítulo (inteiro na API, mas tratado como Double por segurança). */
    val cap_numero: Double = 0.0,
    val cap_nome: String = "",
    val cap_criado_em: String? = null,
    /** false = capítulo VIP (só com login); as páginas dão 403 sem login. */
    val cap_liberado: Boolean = true,
    val cap_liberar_em: String? = null,
    val cap_imagem: String? = null,
    val cap_volume: Int? = null,
)

@Serializable
class VegitoonsCapituloDetalheDto(
    val cap_id: Int,
    val cap_numero: Double = 0.0,
    val cap_nome: String = "",
    val cap_liberado: Boolean = true,
    val cap_tipo: String? = null,
    val obr_id: Int = 0,
    /** URLs das páginas; cada uma devolve 302 para o CDN (OkHttp segue por omissão). */
    val cap_paginas: List<String> = emptyList(),
)
