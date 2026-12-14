// MangaFire — https://mangafire.to
// API PRÓPRIA DO SITE, VERIFICADA AO VIVO em 14/12/2026 (sem login,
// MAS com parâmetro `vrf` anti-bot em TODA chamada — sem ele:
// {"message": "Missing token."}):
//   Base: https://mangafire.to/api
//   Popular:  GET /titles?order[views_30d]=desc&languages[]=pt-br&page=1&limit=50
//   Últimos:  GET /titles?order[chapter_updated_at]=desc&languages[]=pt-br&page=1&limit=50
//   Busca:    GET /titles?keyword={q}&languages[]=pt-br&page=1&limit=50
//   Detalhe:  GET /titles/{hid}
//   Capítulos: GET /titles/{hid}/chapters?language=pt-br&sort=number&order=desc&page=1&limit=200
//   Páginas:  GET /chapters/{chapterId} -> pages[].url (URLs diretas)
//   Sempre filtrar pt-br. O `hid` (ex.: "5kq") vem do fim da URL do
//   backup (/manga/{slug}.{hid}).
//   Os capítulos vêm por idioma e por scanlator; se houver duplicados
//   por número, fica o oficial.
//   O conteúdo é em inglês na origem — o pt-BR filtra obras com
//   capítulos em português.
package com.multifontes.leitor.data.api

import com.multifontes.leitor.data.dto.MangaFireChapterDetailResponseDto
import com.multifontes.leitor.data.dto.MangaFireChaptersResponseDto
import com.multifontes.leitor.data.dto.MangaFireDetailResponseDto
import com.multifontes.leitor.data.dto.MangaFireListResponseDto
import com.multifontes.leitor.data.dto.MangaFireTitleDto
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.Locale

class MangaFireApi : MangaSource {

    private val apiUrl = "https://mangafire.to/api"
    private val siteUrl = "https://mangafire.to"
    private val vrfSigner = VrfSigner()

    override suspend fun popular(page: Int): List<Work> {
        val result = ApiClient.json.decodeFromString<MangaFireListResponseDto>(
            getSigned(
                "/titles",
                listOf(
                    "order[views_30d]" to "desc",
                    "languages[]" to "pt-br",
                    "page" to page.toString(),
                    "limit" to "50",
                ),
            ),
        )
        return result.items.map { it.toWork() }
    }

    override suspend fun latest(page: Int): List<Work> {
        val result = ApiClient.json.decodeFromString<MangaFireListResponseDto>(
            getSigned(
                "/titles",
                listOf(
                    "order[chapter_updated_at]" to "desc",
                    "languages[]" to "pt-br",
                    "page" to page.toString(),
                    "limit" to "50",
                ),
            ),
        )
        return result.items.map { it.toWork() }
    }

    override suspend fun search(query: String, page: Int): List<Work> {
        if (query.isBlank()) return latest(page)
        val result = ApiClient.json.decodeFromString<MangaFireListResponseDto>(
            getSigned(
                "/titles",
                listOf(
                    "keyword" to query,
                    "languages[]" to "pt-br",
                    "page" to page.toString(),
                    "limit" to "50",
                ),
            ),
        )
        return result.items.map { it.toWork() }
    }

    override suspend fun details(work: Work): Pair<Work, List<Chapter>> {
        val details = ApiClient.json.decodeFromString<MangaFireDetailResponseDto>(
            getSigned("/titles/${work.id}", emptyList()),
        ).data ?: return work to emptyList()
        val fullWork = work.copy(
            title = details.title.ifBlank { work.title },
            coverUrl = details.poster?.large ?: details.poster?.medium
                ?: details.poster?.small ?: work.coverUrl,
            description = stripHtml(details.synopsisHtml),
            genres = details.genres.map { it.title },
            status = mapStatus(details.status),
            extraInfo = details.latestChapter?.let { "Cap. ${formatChapterNumber(it)}" } ?: "",
        )
        val chapters = fetchAllChapters(work.id)
            // Duplicados por número (vários scanlators): fica o oficial.
            .groupBy { it.number }
            .values.map { group -> group.firstOrNull { it.type == "official" } ?: group.first() }
            .map { chapter ->
                Chapter(
                    id = chapter.id.toString(),
                    workId = work.id,
                    source = SourceId.MANGAFIRE,
                    number = chapter.number.toFloat(),
                    name = chapter.name?.ifBlank { null }
                        ?: "Capítulo ${formatChapterNumber(chapter.number)}",
                    // createdAt é epoch em segundos.
                    dateMillis = chapter.createdAt * 1000L,
                )
            }
            .sortedBy { it.number }
        return fullWork to chapters
    }

    override suspend fun pages(chapter: Chapter): List<String> {
        val result = ApiClient.json.decodeFromString<MangaFireChapterDetailResponseDto>(
            getSigned("/chapters/${chapter.id}", emptyList()),
        )
        val data = result.data
            ?: throw Exception("MangaFire: capítulo sem dados (capítulo ${chapter.id})")
        if (data.pages.isEmpty()) {
            throw Exception("MangaFire: capítulo sem páginas (capítulo ${chapter.id})")
        }
        return data.pages.map { it.url }
    }

    /** Capítulos pt-br, todas as páginas (limit 200 por chamada). */
    private suspend fun fetchAllChapters(hid: String): List<com.multifontes.leitor.data.dto.MangaFireChapterDto> {
        val all = mutableListOf<com.multifontes.leitor.data.dto.MangaFireChapterDto>()
        var page = 1
        while (page <= 10) {
            val result = ApiClient.json.decodeFromString<MangaFireChaptersResponseDto>(
                getSigned(
                    "/titles/$hid/chapters",
                    listOf(
                        "language" to "pt-br",
                        "sort" to "number",
                        "order" to "desc",
                        "page" to page.toString(),
                        "limit" to "200",
                    ),
                ),
            )
            all.addAll(result.items)
            if (result.meta?.hasNext != true) break
            page++
        }
        return all
    }

    // ---------- Chamada assinada com `vrf` ----------

    /**
     * GET com o parâmetro `vrf`: ordenam-se os parâmetros por chave,
     * `[]` vira `[0]`, `[1]`…, monta-se "/caminho?k=v&..." (sem o
     * prefixo /api, valores em bruto) e assina-se — igual ao interceptor
     * oficial (VrfSigner.kt). A URL real leva os parâmetros codificados
     * + o `vrf` no fim.
     */
    private suspend fun getSigned(path: String, params: List<Pair<String, String>>): String =
        withContext(Dispatchers.IO) {
            val signedPath = buildSignedPath(path, params)
            val vrf = vrfSigner.sign(signedPath)
            val urlBuilder = "$apiUrl$path".toHttpUrl().newBuilder()
            params.sortedBy { it.first }.forEach { (key, value) ->
                urlBuilder.addQueryParameter(key, value)
            }
            urlBuilder.addQueryParameter("vrf", vrf)
            val request = Request.Builder()
                .url(urlBuilder.build())
                .header("User-Agent", ApiClient.USER_AGENT)
                .header("Accept", "application/json")
                .build()
            ApiClient.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("HTTP ${response.code} em $apiUrl$path")
                }
                response.body?.string().orEmpty()
            }
        }

    /**
     * Monta a string assinada. `sortedBy` é estável (o oficial usa
     * sortedBy na lista de pares, que preserva a ordem entre chaves
     * iguais — aqui só há uma chave `[]`, languages[]).
     */
    fun buildSignedPath(path: String, params: List<Pair<String, String>>): String {
        val sorted = params.sortedBy { it.first }
        return buildString {
            append(path)
            if (sorted.isNotEmpty()) {
                append('?')
                var lastKey = ""
                var index = 0
                append(
                    sorted.joinToString("&") { (key, value) ->
                        val newKey = if (key.endsWith("[]")) {
                            if (lastKey != key) index = 0
                            lastKey = key
                            key.replace("[]", "[${index++}]")
                        } else {
                            key
                        }
                        "$newKey=$value"
                    },
                )
            }
        }
    }

    // ---------- Mapeamento ----------

    private fun MangaFireTitleDto.toWork() = Work(
        id = hid,
        source = SourceId.MANGAFIRE,
        title = title,
        coverUrl = poster?.large ?: poster?.medium ?: poster?.small,
        description = stripHtml(synopsisHtml),
        genres = genres.map { it.title },
        status = mapStatus(status),
        detailUrl = "$siteUrl/manga/$slug.$hid",
        extraInfo = latestChapter?.let { "Cap. ${formatChapterNumber(it)}" } ?: "",
    )

    /** 1201.0 -> "1201"; 371.5 -> "371.5" (números de capítulo decimais). */
    private fun formatChapterNumber(number: Double): String =
        if (number == kotlin.math.floor(number)) number.toInt().toString() else number.toString()

    private fun mapStatus(raw: String?): String = when (raw?.lowercase(Locale.ENGLISH)) {
        "releasing", "ongoing", "em andamento" -> "Em andamento"
        "completed", "concluído", "finalizado" -> "Concluído"
        "hiatus", "hiato", "pausado" -> "Em hiato"
        null, "" -> ""
        else -> raw
    }

    /** Tira tags HTML e descodifica entidades (sinopse do MangaFire). */
    private fun stripHtml(html: String?): String {
        if (html.isNullOrBlank()) return ""
        var text = html.replace(Regex("<[^>]+>"), " ")
        text = text.replace(Regex("&#(\\d+);")) { match ->
            val code = match.groupValues[1].toIntOrNull() ?: return@replace match.value
            code.toChar().toString()
        }
        text = text.replace("&amp;", "&")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        return text.replace(Regex("\\s+"), " ").trim()
    }
}
