// Império da Britânia — DTOs da API própria do site
// (https://api.imperiodabritannia.net/api, tema MangoTheme).
// Campos observados ao vivo em 14/12/2026 nas respostas reais da API
// (top10, recentes, busca, detalhe da obra 1404, /obras/1404/capitulos/948).
// Atenção: o top10 usa `title`/`coverImage`; as outras rotas usam
// `nome`/`imagem`. Os números de capítulo são strings decimais
// ("948.00", "0.10") e as capas são caminhos relativos ao CDN
// https://cdn.imperiodabritannia.net/ .
package com.multifontes.leitor.data.dto

import kotlinx.serialization.Serializable

@Serializable
class ImperioTop10ResponseDto(
    val sucesso: Boolean = false,
    val obras: List<ImperioObraDto> = emptyList(),
)

@Serializable
class ImperioObrasResponseDto(
    val sucesso: Boolean = false,
    val obras: List<ImperioObraDto> = emptyList(),
    val pagination: ImperioPaginationDto? = null,
)

@Serializable
class ImperioPaginationDto(
    val pagina: Int = 1,
    val limite: Int = 0,
    val total: Int = 0,
    val totalPaginas: Int = 1,
    val hasNextPage: Boolean = false,
    val hasPreviousPage: Boolean = false,
)

@Serializable
class ImperioDetalheResponseDto(
    val sucesso: Boolean = false,
    val obra: ImperioObraDto? = null,
)

@Serializable
class ImperioObraDto(
    val id: Int,
    val slug: String? = null,
    /** Nome — nas listas/detalhe. O top10 usa `title` em vez disto. */
    val nome: String? = null,
    /** Nome — só no top10. */
    val title: String? = null,
    val descricao: String? = null,
    /** Capa, caminho relativo ao CDN — nas listas/detalhe. */
    val imagem: String? = null,
    /** Capa, caminho relativo ao CDN — só no top10. */
    val coverImage: String? = null,
    val formato_nome: String? = null,
    val status_nome: String? = null,
    val total_capitulos: Int = 0,
    val views_total: Int = 0,
    val views: Int = 0,
    val vip: Boolean = false,
    val tags: List<ImperioTagDto> = emptyList(),
    /** No detalhe: a lista completa de capítulos. */
    val capitulos: List<ImperioCapituloDto> = emptyList(),
)

@Serializable
class ImperioTagDto(
    val id: Int = 0,
    val nome: String = "",
)

@Serializable
class ImperioCapituloDto(
    val id: Int,
    val obra_id: Int? = null,
    /** Número decimal como texto ("948.00", "0.10") — nunca converter para Int. */
    val numero: String = "",
    val nome: String? = null,
    val paywall: Boolean = false,
    val paywall_bloqueado: Boolean = false,
    val criado_em: String? = null,
    val total_paginas: Int? = null,
)

@Serializable
class ImperioPaginasResponseDto(
    val sucesso: Boolean = false,
    val capitulo: ImperioCapituloPaginasDto? = null,
)

@Serializable
class ImperioCapituloPaginasDto(
    val id: Int,
    val obra_id: Int? = null,
    val numero: String = "",
    val nome: String? = null,
    val paywall: Boolean = false,
    val paywall_bloqueado: Boolean = false,
    val paginas: List<ImperioPaginaDto> = emptyList(),
)

@Serializable
class ImperioPaginaDto(
    val kind: String? = null,
    /** URL completa da imagem no CDN. */
    val cdn_id: String = "",
    val numero: Int = 0,
)
