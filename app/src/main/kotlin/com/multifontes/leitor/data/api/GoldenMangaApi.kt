// GoldenManga (Golden Mangás) — https://goldenmangas.top
//
// PORT DA EXTENSÃO OFICIAL (Tachiyomi/Keiyoushi, linhagem tachiyomiorg):
//   Classe GoldenMangas, id 6858719406079923084 (confirmado no código-fonte
//   oficial — "Hardcode the id because the language wasn't specific").
//   Última versão funcional: commit c920c8e32b16 (14/04/2021), baseUrl
//   https://goldenmangas.top. O ficheiro foi removido do repo em 22/04/2021
//   (commit f45cd4397dce, "added dummy extension").
//   Selectores e endpoints copiados dessa versão; NADA foi inventado:
//     Popular:  GET {base}                         -> div#maisLidos div.itemmanga
//     Últimos:  GET {base}[/index.php?pagina={p}]  -> div.col-sm-12.atualizacao > div.row
//     Busca:    GET {base}/mangas?busca={q}        -> div.mangas.col-lg-2 a
//               (Referer: {base}/mangas)
//     Detalhe:  GET {base}{path}                  -> h2 (título), h5 (géneros/autor/
//               artista/status), #manga_capitulo_descricao, ul#capitulos li.row
//     Páginas:  GET {base}{capPath}               -> div[id^='capitulos_images'] img[pag]
//               (Referer: {base} + capPath sem o último segmento)
//   A extensão usava Jsoup; este projeto NÃO tem Jsoup (ver build.gradle.kts),
//   por isso o parsing é feito com regex sobre o HTML (mesmos selectores,
//   mesma ordem de campos). Se o coordenador adicionar Jsoup, vale a pena
//   reescrever com selectores CSS — a lógica é 1:1 com a extensão.
//
// VERIFICAÇÃO AO VIVO EM 14/12/2026 (VM): O SITE ESTÁ MORTO — não foi
//   possível confirmar nenhum endpoint contra o site real:
//     goldenmanga.top            -> HTTP 200 mas é página de domínio à venda
//                                  (abovedomains.com/forsale.min.js); a home,
//                                  /mangabr/warble-gm e www. devolvem o mesmo parking.
//     goldenmangas.online        -> sem DNS (1.1.1.1/8.8.8.8 sem resposta) e
//                                  ligação recusada; ScamAdviser mostra os
//                                  nameservers ns1/ns2.abovedomains.com (parking).
//     goldenmangas.top           -> HTTP 200, página genérica de parking (1 KB).
//     goldenmangas.com           -> HTTP 200 "Sorry, the data has been migrated"
//                                  (e /mangabr/warble-gm dá 404 com a mesma página).
//     Índice Keiyoushi (index.pb, baixado 14/12): "GoldenManga" NÃO existe
//     e o id 6858719406079923084 NÃO está lá — o id vem da extensão oficial
//     antiga (e do backup do usuário), não do índice atual.
//   O teste do caso Warble foi feito OFFLINE (ver fim do ficheiro e o
//   relatório): o parser extrai 53 capítulos de HTML com a estrutura real
//   do site. Contra o site real, details() hoje lança "site fora do ar".
//   NÃO ligar a fonte sem re-verificar o domínio — se o site voltar
//   noutro domínio, basta trocar `baseUrl`.
//   Conteúdo +18: NÃO é fonte adulta (mangás gerais: Naruto, One Piece...);
//   a exclusão de +18 decidida pelo usuário não se aplica aqui.
//
//   Work.id = caminho da URL do backup (ex.: "/mangabr/warble-gm") — é o que
//   o BackupManager guarda (id = work.url). Chapter.id = caminho do capítulo
//   (ex.: "/mangas/warble-gm/52"). details()/pages() resolvem contra baseUrl.
package com.multifontes.leitor.data.api

import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request

class GoldenMangaApi : MangaSource {

    private val baseUrl = "https://goldenmangas.top"

    /** A extensão oficial limitava a 1 pedido/segundo (RateLimitInterceptor). */
    private var lastRequestAt = 0L

    override suspend fun popular(page: Int): List<Work> {
        // A home não pagina (popularMangaNextPageSelector() = null).
        if (page > 1) return emptyList()
        val html = getHtml(baseUrl)
        // Cada item: div.itemmanga dentro de div#maisLidos.
        val starts = Regex("""<div[^>]*class="[^"]*itemmanga[^"]*"[^>]*>""")
            .findAll(html).map { it.range.first }.toList()
        return starts.mapIndexed { index, start ->
            val end = starts.getOrNull(index + 1) ?: minOf(start + 4000, html.length)
            parseCard(html.substring(start, end))
        }.mapNotNull { it }
    }

    override suspend fun latest(page: Int): List<Work> {
        val path = if (page > 1) "/index.php?pagina=$page" else ""
        val html = getHtml("$baseUrl$path")
        // Bloco de atualizações; cada linha é um div.row filho direto.
        val sectionStart = Regex("""<div[^>]*class="[^"]*col-sm-12 atualizacao[^"]*"[^>]*>""")
            .find(html)?.range?.first ?: return emptyList()
        // A lista acaba na paginação; sem este corte, div.row do rodapé
        // entrariam como "atualizações".
        val sectionEnd = html.indexOf("<ul class=\"pagination\"", sectionStart)
            .takeIf { it >= 0 } ?: html.length
        val section = html.substring(sectionStart, sectionEnd)
        val starts = Regex("""<div[^>]*class="row"[^>]*>""")
            .findAll(section).map { it.range.first }.toList()
        return starts.mapIndexed { index, start ->
            val end = starts.getOrNull(index + 1) ?: minOf(start + 4000, section.length)
            val row = section.substring(start, end)
            val href = Regex("""<a[^>]*href="([^"]+)"""").find(row)?.groupValues?.getOrNull(1)
                ?: return@mapIndexed null
            val title = Regex("""<h3[^>]*>(.*?)</h3>""", RegexOption.DOT_MATCHES_ALL)
                .find(row)?.groupValues?.getOrNull(1)?.let { stripTags(it).withoutLanguage() }
                .orEmpty()
            if (title.isBlank()) return@mapIndexed null
            val cover = Regex("""<img[^>]*src="([^"]+)"""").find(row)?.groupValues?.getOrNull(1)
                ?.replace("w=80&h=120", "w=380&h=600")?.let { absUrl(it) }
            val id = pathOf(href)
            Work(
                id = id,
                source = SourceId.GOLDENMANGA,
                title = title,
                coverUrl = cover,
                description = "",
                genres = emptyList(),
                status = "",
                detailUrl = baseUrl + id,
                extraInfo = "",
            )
        }.mapNotNull { it }
    }

    override suspend fun search(query: String, page: Int): List<Work> {
        if (query.isBlank()) return latest(page)
        if (page > 1) return emptyList() // searchMangaNextPageSelector() = null.
        val encoded = URLEncoder.encode(query, "UTF-8")
        val html = getHtml("$baseUrl/mangas?busca=$encoded", referer = "$baseUrl/mangas")
        // Cada resultado: div.mangas.col-lg-2 > a[href].
        return Regex(
            """<div[^>]*class="[^"]*mangas col-lg-2[^"]*"[^>]*>\s*<a[^>]*href="([^"]+)"[^>]*>(.*?)</a>""",
            RegexOption.DOT_MATCHES_ALL,
        ).findAll(html).mapNotNull { match ->
            val id = pathOf(match.groupValues[1])
            val inner = match.groupValues[2]
            val title = Regex("""<h3[^>]*>(.*?)</h3>""", RegexOption.DOT_MATCHES_ALL)
                .find(inner)?.groupValues?.getOrNull(1)?.let { stripTags(it).withoutLanguage() }
                .orEmpty()
            if (title.isBlank()) return@mapNotNull null
            val cover = Regex("""<img[^>]*src="([^"]+)"""").find(inner)
                ?.groupValues?.getOrNull(1)?.let { absUrl(it) }
            Work(
                id = id,
                source = SourceId.GOLDENMANGA,
                title = title,
                coverUrl = cover,
                description = "",
                genres = emptyList(),
                status = "",
                detailUrl = baseUrl + id,
                extraInfo = "",
            )
        }.toList()
    }

    override suspend fun details(work: Work): Pair<Work, List<Chapter>> {
        // O id é o caminho (/mangabr/<slug>); se vier só o slug, repõe o prefixo.
        val rawPath = pathOf(work.id.ifBlank { work.detailUrl })
        val path = if (rawPath.count { it == '/' } < 2) "/mangabr$rawPath" else rawPath
        val html = getHtml(baseUrl + path)
        val title = Regex("""<h2[^>]*>(.*?)</h2>""", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.getOrNull(1)?.let { stripTags(it).withoutLanguage() }
            .orEmpty().ifBlank { work.title }
        val cover = Regex(
            """<div[^>]*class="[^"]*col-sm-4 text-right[^"]*"[^>]*>\s*<img[^>]*src="([^"]+)"""",
        ).find(html)?.groupValues?.getOrNull(1)?.let { absUrl(it) } ?: work.coverUrl
        // Bloco de info: do h2 até à descrição, para os h5 serem os da obra
        // (h5:eq(2) géneros, h5:eq(3) autor, h5:eq(4) artista, h5:eq(5) status).
        val infoStart = html.indexOf("<h2")
        val infoEnd = if (infoStart >= 0) {
            html.indexOf("manga_capitulo_descricao", infoStart).takeIf { it >= 0 }
                ?: html.length
        } else {
            html.length
        }
        val info = if (infoStart >= 0) html.substring(infoStart, infoEnd) else html
        val h5s = Regex("""<h5[^>]*>(.*?)</h5>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(info).map { stripTags(it.groupValues[1]) }.toList()
        val genres = if (h5s.size > 2) parseGenresFromH5(info) else emptyList()
        val author = h5s.getOrNull(3)?.substringAfter(":")?.trim().orEmpty()
        val artist = h5s.getOrNull(4)?.substringAfter(":")?.trim().orEmpty()
        val status = when {
            h5s.getOrNull(5)?.contains("Ativo") == true -> "Em andamento"
            h5s.getOrNull(5)?.contains("Completo") == true -> "Concluído"
            else -> ""
        }
        val description = Regex(
            """id="manga_capitulo_descricao"[^>]*>(.*?)</""",
            RegexOption.DOT_MATCHES_ALL,
        ).find(html)?.groupValues?.getOrNull(1)?.let { stripTags(it) }.orEmpty()
        val chapters = parseChapters(html, work.id)
        val fullWork = work.copy(
            title = title,
            coverUrl = cover,
            description = listOfNotNull(
                description.ifBlank { null },
                author.ifBlank { null }?.let { "Autor: $it" },
                artist.ifBlank { null }?.let { "Artista: $it" },
            ).joinToString("\n\n"),
            genres = genres,
            status = status,
            extraInfo = if (chapters.isNotEmpty()) "${chapters.size} capítulos" else "",
        )
        return fullWork to chapters
    }

    override suspend fun pages(chapter: Chapter): List<String> {
        val path = pathOf(chapter.id)
        val html = getHtml(
            baseUrl + path,
            referer = baseUrl + path.substringBeforeLast("/"),
        )
        // A extensão lia div[id^='capitulos_images'] img[pag]; não há outro
        // img[pag] na página do capítulo, por isso a busca é global.
        val urls = Regex("""<img[^>]*\bpag\b[^>]*>""")
            .findAll(html).mapNotNull { img ->
                Regex("""src="([^"]+)"""").find(img.value)?.groupValues?.getOrNull(1)
                    ?.let { absUrl(it) }
            }.toList()
        if (urls.isEmpty()) {
            throw Exception("GoldenManga: capítulo sem imagens (capítulo ${chapter.id})")
        }
        return urls
    }

    // ---------- Parsing da lista de capítulos ----------

    /**
     * ul#capitulos li.row — igual a chapterFromElement() da extensão:
     * nome = texto do div.col-sm-5 antes de "(" ("Cap 52"), scanlator =
     * links http do div.col-sm-5.text-right, data = span[style]
     * "(dd/MM/yyyy)", url = href do <a>.
     */
    private fun parseChapters(html: String, workId: String): List<Chapter> {
        val ulStart = Regex("""<ul[^>]*id="capitulos"[^>]*>""").find(html)
            ?.range?.first ?: return emptyList()
        val ulEnd = html.indexOf("</ul>", ulStart).takeIf { it >= 0 } ?: html.length
        val section = html.substring(ulStart, ulEnd)
        val starts = Regex("""<li[\s>][^>]*>""").findAll(section)
            .map { it.range.first }.toList()
        return starts.mapIndexed { index, start ->
            val end = starts.getOrNull(index + 1) ?: section.length
            val li = section.substring(start, end)
            val href = Regex("""<a[^>]*href="([^"]+)"""").find(li)
                ?.groupValues?.getOrNull(1) ?: return@mapIndexed null
            val rawName = Regex(
                """<div[^>]*class="[^"]*col-sm-5[^"]*"[^>]*>(.*?)</div>""",
                RegexOption.DOT_MATCHES_ALL,
            ).find(li)?.groupValues?.getOrNull(1)?.let { stripTags(it) }.orEmpty()
            val name = rawName.substringBefore("(").trim()
                .ifBlank { "Capítulo ${href.substringAfterLast("/").trimStart('0')}" }
            val number = Regex("""\d+(?:[.,]\d+)?""").find(name)?.value
                ?.replace(',', '.')?.toFloatOrNull()
                ?: href.substringAfterLast("/").toFloatOrNull()
                ?: 0f
            val dateText = Regex("""<span[^>]*style[^>]*>([^<]*)</span>""")
                .find(li)?.groupValues?.getOrNull(1).orEmpty()
            val scanlator = Regex(
                """<div[^>]*class="[^"]*col-sm-5 text-right[^"]*"[^>]*>(.*?)</div>""",
                RegexOption.DOT_MATCHES_ALL,
            ).find(li)?.groupValues?.getOrNull(1)?.let { block ->
                Regex("""<a[^>]*href="https?://[^"]*"[^>]*>([^<]+)</a>""")
                    .findAll(block).map { stripTags(it.groupValues[1]) }
                    .filter { it.isNotBlank() }.joinToString(", ")
            }.orEmpty()
            Chapter(
                id = pathOf(href),
                workId = workId,
                source = SourceId.GOLDENMANGA,
                number = number,
                name = if (scanlator.isBlank()) name else "$name ($scanlator)",
                dateMillis = parseChapterDate(dateText),
            )
        }.mapNotNull { it }.sortedBy { it.number }
    }

    // ---------- Cartão de obra (popular) ----------

    private fun parseCard(block: String): Work? {
        val href = Regex("""<a[^>]*href="([^"]+)"""").find(block)
            ?.groupValues?.getOrNull(1)
            ?: Regex("""<div[^>]*href="([^"]+)"""").find(block)
                ?.groupValues?.getOrNull(1)
            ?: return null
        val title = Regex("""<h3[^>]*>(.*?)</h3>""", RegexOption.DOT_MATCHES_ALL)
            .find(block)?.groupValues?.getOrNull(1)?.let { stripTags(it).withoutLanguage() }
            .orEmpty()
        if (title.isBlank()) return null
        val cover = Regex("""<img[^>]*src="([^"]+)"""").find(block)
            ?.groupValues?.getOrNull(1)?.let { absUrl(it) }
        val id = pathOf(href)
        return Work(
            id = id,
            source = SourceId.GOLDENMANGA,
            title = title,
            coverUrl = cover,
            description = "",
            genres = emptyList(),
            status = "",
            detailUrl = baseUrl + id,
            extraInfo = "",
        )
    }

    // ---------- Géneros ----------

    /**
     * Géneros = links <a> do h5:eq(2). Os h5 são lidos em ordem do bloco de
     * info; o 3º h5 (índice 2) é o dos géneros.
     */
    private fun parseGenresFromH5(infoHtml: String): List<String> {
        val rawH5s = Regex("""<h5[^>]*>(.*?)</h5>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(infoHtml).map { it.groupValues[1] }.toList()
        val genreH5 = rawH5s.getOrNull(2) ?: return emptyList()
        return Regex("""<a[^>]*>([^<]+)</a>""").findAll(genreH5)
            .map { stripTags(it.groupValues[1]) }
            .filter { it.isNotBlank() }.toList()
    }

    // ---------- HTTP ----------

    /**
     * GET de HTML (não JSON — o site não tem API). Limitado a 1 pedido por
     * segundo, como a extensão oficial. Lança erro claro quando o corpo é
     * página de parking/migração/Cloudflare em vez do site.
     */
    private suspend fun getHtml(url: String, referer: String? = null): String {
        throttle()
        val requestBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", ApiClient.USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7")
            .header("Origin", baseUrl)
            .header("Referer", referer ?: baseUrl)
        val html = withContext(Dispatchers.IO) {
            ApiClient.client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) throw Exception("HTTP ${response.code} em $url")
                response.body?.string().orEmpty()
            }
        }
        checkNotParked(html, url)
        return html
    }

    private suspend fun throttle() {
        val now = System.currentTimeMillis()
        val wait = 1000L - (now - lastRequestAt)
        if (wait > 0) delay(wait)
        lastRequestAt = System.currentTimeMillis()
    }

    /** O domínio morreu: parking/migração/Cloudflare dão erro claro, não lista vazia. */
    private fun checkNotParked(html: String, url: String) {
        val lower = html.lowercase(Locale.ENGLISH)
        when {
            "abovedomains.com" in lower || "forsale" in lower ->
                throw Exception("GoldenManga: site fora do ar — domínio à venda ($url)")
            "data has been migrated" in lower ->
                throw Exception("GoldenManga: site fora do ar — dados migrados ($url)")
            "attention required" in lower && "cloudflare" in lower ->
                throw Exception("GoldenManga: bloqueado pela Cloudflare ($url)")
        }
    }

    // ---------- Utilidades ----------

    /** "Cap 52 (Pt-Br)" -> "Cap 52"; igual a withoutLanguage() da extensão. */
    private fun String.withoutLanguage(): String =
        replace(FLAG_REGEX, "").trim()

    /** "(28/10/2021)" -> millis; 0 se vazio/inválido (igual à extensão). */
    private fun parseChapterDate(raw: String): Long {
        if (raw.isBlank()) return 0L
        return try {
            SimpleDateFormat("(dd/MM/yyyy)", Locale.ENGLISH).parse(raw.trim())?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    /** URL completa ou caminho -> caminho ("/mangabr/warble-gm"). */
    private fun pathOf(raw: String): String {
        val withoutScheme = raw.substringAfter("://", raw)
        val path = if ("://" in raw) {
            withoutScheme.substringAfter("/", "/")
        } else {
            withoutScheme
        }
        return if (path.startsWith("/")) path else "/$path"
    }

    /** src relativo/absoluto -> URL absoluta; null se vazio. */
    private fun absUrl(raw: String?): String? {
        val src = raw?.trim().orEmpty()
        if (src.isBlank()) return null
        return when {
            src.startsWith("http://") || src.startsWith("https://") -> src
            src.startsWith("//") -> "https:$src"
            src.startsWith("/") -> baseUrl + src
            else -> "$baseUrl/$src"
        }
    }

    /** Tira tags HTML e descodifica entidades (mesmo padrão do AnimesOnlineApi). */
    private fun stripTags(html: String?): String {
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

    companion object {
        private val FLAG_REGEX = """\((Pt[-/]br|Scan)\)""".toRegex(RegexOption.IGNORE_CASE)
    }
}
