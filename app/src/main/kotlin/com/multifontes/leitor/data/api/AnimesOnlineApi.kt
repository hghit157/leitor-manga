// Animes Online — https://animesonline.io
// API REST do WordPress do site, VERIFICADA AO VIVO em 13/12/2026:
//   Base: https://animesonline.io/wp-json/wp/v2
//   Popular:  GET /anime?per_page=20&orderby=date&order=desc&page={p}
//             (sem métrica real de popularidade — séries mais recentes
//             primeiro, como aproximação documentada).
//   Últimos:  GET /anime?per_page=20&orderby=modified&order=desc&page={p}
//   Busca:    GET /anime?search={q}&per_page=20&page={p}
//   Detalhe:  GET /anime?slug={slug} (1 item: sinopse, capa, géneros, nota)
//   Episódios: GET /categories?slug={slug} -> id da categoria
//              GET /posts?categories={id}&per_page=100&orderby=date&order=asc
//              (cada episódio tem link para a página com o player).
// MODELO "só listagem": o vídeo roda no player embutido do app (WebView
// com a página do episódio). Nada de mp4 extraído.
// Adaptado da fonte da extensão (mesmos endpoints e campos).
package com.multifontes.leitor.data.api

import com.multifontes.leitor.data.dto.WpAnimeDto
import com.multifontes.leitor.data.dto.WpCategoryDto
import com.multifontes.leitor.data.dto.WpEpisodeDto
import com.multifontes.leitor.model.Episode
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import java.net.URLEncoder
import java.util.Locale

class AnimesOnlineApi : AnimeSource {

    private val baseUrl = "https://animesonline.io"
    private val apiUrl = "$baseUrl/wp-json/wp/v2"

    // Campos pedidos à REST (a lista completa é pesada: yoast_head,
    // cast-group, _links). O detalhe usa o objeto completo.
    private val listFields = "id,slug,link,title,featured_media,class_list," +
        "meta_box.ero_image,meta_box.ero_status,meta_box.ero_episode," +
        "meta_box.ero_skor,meta_box.ero_type,meta_box.ero_tayang," +
        "meta_box.ero_japanese,meta_box.ero_sub,meta_box.ero_durasi"

    override suspend fun popular(page: Int): List<Work> {
        val result = ApiClient.json.decodeFromString<List<WpAnimeDto>>(
            ApiClient.getJson("$apiUrl/anime?per_page=20&orderby=date&order=desc&page=$page&_fields=$listFields"),
        )
        return result.map { it.toWork() }
    }

    override suspend fun latest(page: Int): List<Work> {
        val result = ApiClient.json.decodeFromString<List<WpAnimeDto>>(
            ApiClient.getJson("$apiUrl/anime?per_page=20&orderby=modified&order=desc&page=$page&_fields=$listFields"),
        )
        return result.map { it.toWork() }
    }

    override suspend fun search(query: String, page: Int): List<Work> {
        if (query.isBlank()) return latest(page)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val result = ApiClient.json.decodeFromString<List<WpAnimeDto>>(
            ApiClient.getJson("$apiUrl/anime?search=$encoded&per_page=20&page=$page&_fields=$listFields"),
        )
        return result.map { it.toWork() }
    }

    override suspend fun details(work: Work): Pair<Work, List<Episode>> {
        val slug = work.detailUrl.substringAfter("/anime/").trim('/')
        val details = ApiClient.json.decodeFromString<List<WpAnimeDto>>(
            ApiClient.getJson("$apiUrl/anime?slug=${URLEncoder.encode(slug, "UTF-8")}"),
        ).firstOrNull()
        val meta = details?.meta_box
        val synopsis = stripHtml(details?.content?.rendered)
        val fullWork = if (details != null) {
            work.copy(
                title = stripHtml(details.title.rendered),
                coverUrl = meta?.ero_image ?: work.coverUrl,
                description = listOfNotNull(
                    synopsis.ifBlank { null },
                    altTitles(meta?.ero_japanese),
                    "Tipo: ${meta?.ero_type ?: "-"} · Áudio: ${meta?.ero_sub ?: "-"} · " +
                        "Duração: ${meta?.ero_durasi ?: "-"} · Ano: ${meta?.ero_tayang ?: "-"} · " +
                        "Nota: ${meta?.ero_skor ?: "-"}",
                    "Os episódios abrem no player embutido do app.",
                ).joinToString("\n\n"),
                genres = details.class_list
                    .filter { it.startsWith("genres-") }
                    .map { it.removePrefix("genres-").split("-").joinToString(" ") { word -> word.replaceFirstChar { c -> c.uppercaseChar() } } },
                status = when (meta?.ero_status?.lowercase(Locale.ENGLISH)) {
                    "completed", "completo", "finalizado" -> "Concluído"
                    "ongoing", "em andamento" -> "Em andamento"
                    else -> ""
                },
                extraInfo = meta?.ero_tayang ?: "",
            )
        } else {
            work
        }
        val episodes = fetchEpisodes(slug, work.id)
        return fullWork to episodes
    }

    /** Episódios do anime: categoria com o mesmo slug -> posts da categoria. */
    private suspend fun fetchEpisodes(slug: String, workId: String): List<Episode> {
        val categories = ApiClient.json.decodeFromString<List<WpCategoryDto>>(
            ApiClient.getJson("$apiUrl/categories?slug=${URLEncoder.encode(slug, "UTF-8")}"),
        )
        val categoryId = categories.firstOrNull()?.id ?: return emptyList()

        val episodes = mutableListOf<WpEpisodeDto>()
        var page = 1
        while (page <= 20) {
            val batch = ApiClient.json.decodeFromString<List<WpEpisodeDto>>(
                ApiClient.getJson(
                    "$apiUrl/posts?categories=$categoryId&per_page=100" +
                        "&orderby=date&order=asc&page=$page" +
                        "&_fields=id,date,link,title,meta_box.ero_episodebaru," +
                        "meta_box.ero_episodetitle,meta_box.ero_seri,meta_box.ero_subepisode," +
                        "meta_box.ero_embed",
                ),
            )
            episodes.addAll(batch)
            if (batch.size < 100) break
            page++
        }

        return episodes.map { episode ->
            val number = episode.meta_box?.ero_episodebaru?.toFloatOrNull()
                ?: episodeNumberFrom(episode.title.rendered)
            Episode(
                id = episode.id.toString(),
                workId = workId,
                number = number,
                name = "Episódio ${episode.meta_box?.ero_episodebaru ?: number.toInt()}" +
                    (episode.meta_box?.ero_subepisode?.let { " ($it)" } ?: ""),
                dateMillis = ApiClient.parseWpDate(episode.date),
                pageUrl = episode.link,
                embedUrl = extractEmbedUrl(episode.meta_box?.ero_embed),
            )
        }.sortedBy { it.number }
    }

    /**
     * Extrai a URL do player dos shortcodes do embed, ex.:
     * "[prime id='https://anidrive.click/token/t1zaw747sap7w48?prime']" ou
     * "[embed id='https://anidrive.click/token/t1zaw747sap7w48']".
     * Prefere o embed sem "?prime"; sem URL, devolve null. A URL é a página
     * do player do host, não o ficheiro de vídeo — o stream direto só
     * aparece em runtime e é capturado no PlayerScreen.
     */
    private fun extractEmbedUrl(embeds: List<String>?): String? {
        if (embeds.isNullOrEmpty()) return null
        val urls = embeds.mapNotNull { raw ->
            Regex("""https?://[^\s'"]+""").find(raw)?.value
        }
        return urls.firstOrNull { !it.contains("?prime") } ?: urls.firstOrNull()
    }

    private fun WpAnimeDto.toWork() = Work(
        id = id.toString(),
        source = SourceId.ANIME,
        title = stripHtml(title.rendered),
        coverUrl = meta_box?.ero_image,
        description = "Tipo: ${meta_box?.ero_type ?: "-"} · " +
            "Áudio: ${meta_box?.ero_sub ?: "-"} · " +
            "Episódios: ${meta_box?.ero_episode ?: "-"} · " +
            "Nota: ${meta_box?.ero_skor ?: "-"}",
        genres = class_list
            .filter { it.startsWith("genres-") }
            .map { it.removePrefix("genres-").split("-").joinToString(" ") { word -> word.replaceFirstChar { c -> c.uppercaseChar() } } },
        status = "",
        detailUrl = "$baseUrl/anime/$slug/",
        extraInfo = meta_box?.ero_tayang ?: "",
    )

    private fun altTitles(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return "Títulos alternativos: $raw"
    }

    /** "Sousou no Frieren 28" -> 28f; sem número -> 0f. */
    private fun episodeNumberFrom(title: String): Float {
        val match = Regex("""\d+(?:[.,]\d+)?""").findAll(stripHtml(title)).lastOrNull()?.value
            ?.replace(',', '.')
            ?: return 0f
        return match.toFloatOrNull() ?: 0f
    }

    /** Tira tags HTML e descodifica entidades (títulos/sinopse do WordPress). */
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
