// Vegitoons — https://vegitoons.black
// API PRÓPRIA DO SITE, VERIFICADA AO VIVO em 14/12/2026 (sem login, sem token):
//   Base: https://api.vegitoons.black
//   Popular:  GET /obras/ranking?tipo=visualizacoes_geral&limite=26&pagina=1&gen_id=1
//   Últimos:  GET /obras/atualizacoes?limite=24
//   Busca:    GET /obras/buscar?pagina=1&limite=5&busca={q}&gen_id=0
//   Detalhe:  GET /obras/{id} (já traz a lista completa de capítulos)
//   Páginas:  GET /capitulos/{capId} -> cap_paginas[] (cada URL devolve
//             302 para o CDN — o OkHttp segue redirects por omissão).
//   Capas: obr_imagem já é URL completa.
//   Capítulos VIP (cap_liberado: false) dão 403 sem login — a fonte
//   lança erro claro nesses casos em vez de devolver lista vazia.
package com.multifontes.leitor.data.api

import com.multifontes.leitor.data.dto.VegitoonsCapituloDetalheDto
import com.multifontes.leitor.data.dto.VegitoonsListResponseDto
import com.multifontes.leitor.data.dto.VegitoonsObraDto
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import java.net.URLEncoder
import java.util.Locale

class VegitoonsApi : MangaSource {

    private val apiUrl = "https://api.vegitoons.black"
    private val siteUrl = "https://vegitoons.black"

    override suspend fun popular(page: Int): List<Work> {
        val result = ApiClient.json.decodeFromString<VegitoonsListResponseDto>(
            ApiClient.getJson(
                "$apiUrl/obras/ranking?tipo=visualizacoes_geral&limite=26&pagina=$page&gen_id=1",
            ),
        )
        return result.obras.map { it.toWork() }
    }

    override suspend fun latest(page: Int): List<Work> {
        val result = ApiClient.json.decodeFromString<VegitoonsListResponseDto>(
            ApiClient.getJson("$apiUrl/obras/atualizacoes?limite=24"),
        )
        return result.obras.map { it.toWork() }
    }

    override suspend fun search(query: String, page: Int): List<Work> {
        if (query.isBlank()) return latest(page)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val result = ApiClient.json.decodeFromString<VegitoonsListResponseDto>(
            ApiClient.getJson("$apiUrl/obras/buscar?pagina=$page&limite=20&busca=$encoded&gen_id=0"),
        )
        return result.obras.map { it.toWork() }
    }

    override suspend fun details(work: Work): Pair<Work, List<Chapter>> {
        val details = ApiClient.json.decodeFromString<VegitoonsObraDto>(
            ApiClient.getJson("$apiUrl/obras/${work.id}"),
        )
        val fullWork = work.copy(
            title = details.obr_nome.ifBlank { work.title },
            coverUrl = details.obr_imagem ?: work.coverUrl,
            description = details.obr_descricao.orEmpty(),
            genres = details.genres(),
            status = mapStatus(details),
            extraInfo = if (details.capitulos.isNotEmpty()) {
                "${details.capitulos.size} capítulos"
            } else {
                ""
            },
        )
        val chapters = details.capitulos.map { chapter ->
            Chapter(
                id = chapter.cap_id.toString(),
                workId = work.id,
                source = SourceId.VEGITOONS,
                number = chapter.cap_numero.toFloat(),
                name = chapter.cap_nome.ifBlank { "Capítulo ${chapter.cap_numero.toInt()}" },
                dateMillis = ApiClient.parseIsoOffsetDateTime(chapter.cap_criado_em),
            )
        }.sortedBy { it.number }
        return fullWork to chapters
    }

    override suspend fun pages(chapter: Chapter): List<String> {
        val result = ApiClient.json.decodeFromString<VegitoonsCapituloDetalheDto>(
            ApiClient.getJson("$apiUrl/capitulos/${chapter.id}"),
        )
        if (!result.cap_liberado) {
            throw Exception("Vegitoons: capítulo VIP — é preciso login no site para ler")
        }
        if (result.cap_paginas.isEmpty()) {
            throw Exception("Vegitoons: capítulo sem páginas (capítulo ${chapter.id})")
        }
        return result.cap_paginas
    }

    private fun VegitoonsObraDto.toWork() = Work(
        id = obr_id.toString(),
        source = SourceId.VEGITOONS,
        title = obr_nome,
        coverUrl = obr_imagem,
        description = obr_descricao.orEmpty(),
        genres = genres(),
        status = mapStatus(this),
        detailUrl = "$siteUrl/obra/$obr_id",
        extraInfo = if (total_capitulos > 0) "$total_capitulos capítulos" else "",
    )

    private fun VegitoonsObraDto.genres(): List<String> {
        val genres = mutableListOf<String>()
        genero?.gen_nome?.ifBlank { null }?.let { genres.add(it) }
        genres.addAll(tags.map { it.tag_nome })
        return genres
    }

    private fun mapStatus(obra: VegitoonsObraDto): String {
        val raw = obra.status?.stt_nome?.ifBlank { null } ?: obra.obr_status ?: return ""
        return when (raw.lowercase(Locale.ENGLISH)) {
            "ativo", "em andamento", "ongoing" -> "Em andamento"
            "concluído", "concluido", "finalizado", "completo", "completed" -> "Concluído"
            "hiato", "pausado", "hiatus" -> "Em hiato"
            else -> raw
        }
    }
}
