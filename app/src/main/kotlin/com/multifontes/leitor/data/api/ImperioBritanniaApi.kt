// Império da Britânia — https://imperiodabritannia.net
// API PRÓPRIA DO SITE (tema MangoTheme), VERIFICADA AO VIVO em 14/12/2026
// (sem login, MAS com headers obrigatórios):
//   Base: https://api.imperiodabritannia.net/api
//   Popular:  GET /obras/top10/views?periodo=total
//   Últimos:  GET /capitulos/recentes?pagina=1&limite=5
//   Busca:    GET /obras?pagina=1&limite=3&busca={q}
//   Detalhe:  GET /obras/{id} (já traz a lista completa de capítulos)
//   Páginas:  GET /obras/{obraId}/capitulos/{numero} (aceita "948" e "948.00")
//   Capas: `imagem`/`coverImage` são caminhos relativos ao CDN
//          https://cdn.imperiodabritannia.net/ .
//   Números de capítulo são strings decimais ("948.00", "0.10") — o
//   Chapter.id guarda o número original como texto e pages() usa-o
//   direto no caminho; ordenar por valor numérico.
//   Capítulos com paywall (paywall: true) são tratados como
//   indisponíveis (erro claro), sem falhar a lista toda.
//
// Autenticação: TODAS as chamadas levam `X-API-Token` (token público
// escrito no bundle JS do site) + `X-Noencryptionbritta: 1` +
// `X-Brit-Cache: true`. O token NÃO é fixado: é extraído em runtime
// da home do site — acha-se o chunk `env-*.js` (hoje listado no
// manifesto de assets do index.js) e extrai-se com a regex
// `apiToken:` + backtick (hoje `bunker_api_token_secreto_2025`, mas
// roda a cada deploy). O token fica em memória com expiração curta
// (10 min) e é buscado de novo se der 401/403.
//
// Ressalva: sem `X-Noencryptionbritta: 1` as respostas podem vir
// cifradas (AES-CBC, header `X-Encrypted: true` — ver MangoThemeDecrypt
// no código oficial). Se o servidor passar a ignorar esse header, a
// fonte falha com erro claro — a desencriptação NÃO foi portada.
package com.multifontes.leitor.data.api

import com.multifontes.leitor.data.dto.ImperioDetalheResponseDto
import com.multifontes.leitor.data.dto.ImperioObraDto
import com.multifontes.leitor.data.dto.ImperioObrasResponseDto
import com.multifontes.leitor.data.dto.ImperioPaginasResponseDto
import com.multifontes.leitor.data.dto.ImperioTop10ResponseDto
import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale

class ImperioBritanniaApi : MangaSource {

    private val apiUrl = "https://api.imperiodabritannia.net/api"
    private val siteUrl = "https://imperiodabritannia.net"
    private val cdnUrl = "https://cdn.imperiodabritannia.net/"

    /** Token em memória + quando foi buscado (expira em 10 min). */
    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var tokenFetchedAt: Long = 0L

    override suspend fun popular(page: Int): List<Work> {
        val result = ApiClient.json.decodeFromString<ImperioTop10ResponseDto>(
            getApiJson("/obras/top10/views?periodo=total"),
        )
        return result.obras.map { it.toWork() }
    }

    override suspend fun latest(page: Int): List<Work> {
        val result = ApiClient.json.decodeFromString<ImperioObrasResponseDto>(
            getApiJson("/capitulos/recentes?pagina=$page&limite=20"),
        )
        return result.obras.map { it.toWork() }
    }

    override suspend fun search(query: String, page: Int): List<Work> {
        if (query.isBlank()) return latest(page)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val result = ApiClient.json.decodeFromString<ImperioObrasResponseDto>(
            getApiJson("/obras?pagina=$page&limite=20&busca=$encoded"),
        )
        return result.obras.map { it.toWork() }
    }

    override suspend fun details(work: Work): Pair<Work, List<Chapter>> {
        // Obras importadas do backup antigo guardam o slug no id
        // ("/manga/<slug>/") e a API só aceita o id numérico — resolve o
        // slug por busca de título (1º resultado). Obras com id numérico
        // (busca, ou importação nova) não passam por aqui.
        val numericId = work.id.toIntOrNull() ?: resolveIdByTitle(work.title)
            ?: return work to emptyList()
        val obra = ApiClient.json.decodeFromString<ImperioDetalheResponseDto>(
            getApiJson("/obras/$numericId"),
        ).obra ?: return work to emptyList()
        val fullWork = work.copy(
            id = numericId.toString(),
            title = obra.displayName().ifBlank { work.title },
            coverUrl = coverUrl(obra.imagem ?: obra.coverImage) ?: work.coverUrl,
            description = obra.descricao.orEmpty(),
            genres = obra.tags.map { it.nome },
            status = mapStatus(obra.status_nome),
            extraInfo = if (obra.capitulos.isNotEmpty()) {
                "${obra.capitulos.size} capítulos"
            } else {
                ""
            },
        )
        val chapters = obra.capitulos.map { chapter ->
            Chapter(
                // O número original como texto ("948.00") — pages() usa-o no caminho.
                id = chapter.numero.ifBlank { chapter.id.toString() },
                // O id numérico da API — o pages() usa-o no caminho
                // (o id guardado pode ser o slug do backup).
                workId = numericId.toString(),
                source = SourceId.IMPERIO_BRITANNIA,
                number = chapter.numero.toFloatOrNull() ?: 0f,
                name = chapter.nome?.ifBlank { null } ?: "Capítulo ${chapter.numero}",
                dateMillis = ApiClient.parseIsoDate(chapter.criado_em),
            )
        }.sortedBy { it.number }
        return fullWork to chapters
    }

    /** Primeiro id da busca por título, ou null quando não há resultado. */
    private suspend fun resolveIdByTitle(title: String): Int? {
        if (title.isBlank()) return null
        val encoded = URLEncoder.encode(title, "UTF-8")
        val result = ApiClient.json.decodeFromString<ImperioObrasResponseDto>(
            getApiJson("/obras?pagina=1&limite=3&busca=$encoded"),
        )
        return result.obras.firstOrNull()?.id
    }

    override suspend fun pages(chapter: Chapter): List<String> {
        val result = ApiClient.json.decodeFromString<ImperioPaginasResponseDto>(
            getApiJson("/obras/${chapter.workId}/capitulos/${chapter.id}"),
        )
        val data = result.capitulo
            ?: throw Exception("Império da Britânia: capítulo sem dados (capítulo ${chapter.id})")
        if (data.paywall || data.paywall_bloqueado) {
            throw Exception("Império da Britânia: capítulo com paywall — indisponível sem pagar")
        }
        if (data.paginas.isEmpty()) {
            throw Exception("Império da Britânia: capítulo sem páginas (capítulo ${chapter.id})")
        }
        return data.paginas.sortedBy { it.numero }.map { it.cdn_id }
    }

    // ---------- HTTP com headers + token ----------

    /**
     * GET à API com os 3 headers. Se der 401/403, busca o token de novo
     * uma vez e repete. Se a resposta vier cifrada (header X-Encrypted),
     * falha com erro claro — ver o cabeçalho do ficheiro.
     */
    private suspend fun getApiJson(path: String): String {
        val first = requestApi(path, getToken())
        if (first.code != 401 && first.code != 403) return first.body
        // Token pode ter rodado: busca de novo e repete uma vez.
        val second = requestApi(path, refreshToken())
        if (second.code == 401 || second.code == 403) {
            throw Exception("Império da Britânia: HTTP ${second.code} em $path (token rejeitado)")
        }
        return second.body
    }

    private data class ApiResult(val code: Int, val body: String)

    private suspend fun requestApi(path: String, token: String): ApiResult =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$apiUrl$path")
                .header("User-Agent", ApiClient.USER_AGENT)
                .header("Accept", "application/json")
                .header("X-API-Token", token)
                .header("X-Noencryptionbritta", "1")
                .header("X-Brit-Cache", "true")
                .build()
            ApiClient.client.newCall(request).execute().use { response ->
                if (response.header("X-Encrypted") == "true") {
                    throw Exception(
                        "Império da Britânia: resposta cifrada — o servidor ignorou " +
                            "X-Noencryptionbritta; é preciso portar a desencriptação AES-CBC",
                    )
                }
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    // Devolve o código para o retry de token; outros erros lançam já.
                    if (response.code == 401 || response.code == 403) {
                        return@withContext ApiResult(response.code, body)
                    }
                    throw Exception("HTTP ${response.code} em $apiUrl$path")
                }
                ApiResult(response.code, body)
            }
        }

    private suspend fun getToken(): String {
        val token = cachedToken
        if (token != null && System.currentTimeMillis() - tokenFetchedAt < TOKEN_TTL_MS) {
            return token
        }
        return refreshToken()
    }

    private suspend fun refreshToken(): String {
        val token = fetchTokenFromSite()
        cachedToken = token
        tokenFetchedAt = System.currentTimeMillis()
        return token
    }

    /**
     * Busca o token público no site: acha o chunk `env-*.js` na home
     * (ou, se a home só listar o index.js, dentro do manifesto de
     * assets dele) e extrai `apiToken:` + backtick.
     */
    private suspend fun fetchTokenFromSite(): String = withContext(Dispatchers.IO) {
        val home = getText(siteUrl)
        val envFile = Regex("""env-[A-Za-z0-9_-]+\.js""").find(home)?.value
            ?: run {
                val indexFile = Regex("""/assets/index-[A-Za-z0-9_-]+\.js""")
                    .find(home)?.value
                    ?: throw Exception("Império da Britânia: index.js não achado na home")
                val indexJs = getText("$siteUrl$indexFile")
                Regex("""env-[A-Za-z0-9_-]+\.js""").find(indexJs)?.value
                    ?: throw Exception("Império da Britânia: chunk env-*.js não achado")
            }
        val envJs = getText("$siteUrl/assets/$envFile")
        Regex("""apiToken:`([^`]+)`""").find(envJs)?.groupValues?.get(1)
            ?: throw Exception("Império da Britânia: apiToken não achado em $envFile")
    }

    private fun getText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", ApiClient.USER_AGENT)
            .header("Accept", "*/*")
            .build()
        ApiClient.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP ${response.code} em $url")
            return response.body?.string().orEmpty()
        }
    }

    // ---------- Mapeamento ----------

    private fun ImperioObraDto.displayName(): String = nome?.ifBlank { null } ?: title.orEmpty()

    private fun ImperioObraDto.toWork() = Work(
        id = id.toString(),
        source = SourceId.IMPERIO_BRITANNIA,
        title = displayName(),
        coverUrl = coverUrl(imagem ?: coverImage),
        description = descricao.orEmpty(),
        genres = tags.map { it.nome },
        status = mapStatus(status_nome),
        detailUrl = "$siteUrl/manga/${slug ?: id}/",
        extraInfo = if (total_capitulos > 0) "$total_capitulos capítulos" else "",
    )

    /** "obras/1404/cover.gif" -> CDN; URL completa passa como está. */
    private fun coverUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val url = raw.trim()
        if (url.startsWith("http://") || url.startsWith("https://")) return url
        return cdnUrl + url.removePrefix("/")
    }

    private fun mapStatus(raw: String?): String = when (raw?.lowercase(Locale.ENGLISH)) {
        "ativo", "em andamento", "ongoing" -> "Em andamento"
        "concluído", "concluido", "finalizado", "completo", "completed" -> "Concluído"
        "hiato", "pausado", "hiatus" -> "Em hiato"
        null, "" -> ""
        else -> raw
    }

    companion object {
        /** O token é público e roda a cada deploy — 10 min é suficiente. */
        private const val TOKEN_TTL_MS = 10L * 60L * 1000L
    }
}
