// Normalização dos ids de obra entre o backup .tachibk e as APIs.
//
// O backup guarda a URL/caminho da obra no site (campo 2 da obra), mas cada
// details() espera o id próprio da fonte — e cada fonte usa um formato
// diferente (confirmado no código e ao vivo em 14/12/2026, contra o backup
// "teste ia_sem_duplicados_2026-12-12.tachibk", 272 obras):
//   MangaFlix:        /br/manga/<hex 24>              -> <hex>
//   Manhastro:        /manga/<num>                    -> <num>
//   Vegitoons:        /obra/<num>                     -> <num>
//   MangaFire:        /manga/<slug>.<hid>             -> <hid>
//                     /title/<hid>-<slug> (backup antigo) -> <hid>
//   Império Britânia: /obra/<num>?slug=...            -> <num>
//                     /manga/<slug>/ (só slug, sem id numérico)
//                       -> fica o slug; o details() resolve por busca
//                       de título (ver ImperioBritanniaApi).
//   GoldenManga:      /mangabr/<slug>                 -> <slug>
//                     (site morto — goldenmanga.top está à venda —
//                     sem API viva para testar; formato definido para
//                     quando/quando houver cliente GoldenManga.)
//
// Há dois lados da correção e os dois usam isto:
//  - importação (BackupManager): o Work importado já nasce com o id da API
//    e detailUrl = caminho do backup (preservado);
//  - favoritos JÁ importados (272 obras com o id errado guardado): a chave
//    guardada ("FONTE:id") NÃO muda — a normalização acontece só no
//    momento da chamada à API (DetailsScreen), para não duplicar favoritos
//    nem precisar de migração de banco.
package com.multifontes.leitor.data.api

import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work

object WorkIdNormalizer {

    /**
     * Id da API a partir do id guardado (id nu ou caminho/URL do site).
     * Quando o formato não é reconhecido, devolve o valor como está —
     * nunca inventa um id.
     */
    fun normalizeId(source: SourceId, rawId: String): String {
        val raw = rawId.trim()
        if (raw.isEmpty()) return raw
        val path = pathOf(raw)
        if (path.isEmpty()) return raw
        return when (source) {
            // /br/manga/<hex> — o último segmento já é o id da API.
            SourceId.MANGAFLIX -> lastSegment(path)
            // /manga/<num> — só vale quando o segmento é numérico.
            SourceId.MANHASTRO -> lastSegment(path).takeIf { it.all(Char::isDigit) } ?: raw
            // /obra/<num> — só vale quando o segmento é numérico.
            SourceId.VEGITOONS -> lastSegment(path).takeIf { it.all(Char::isDigit) } ?: raw
            SourceId.MANGAFIRE -> {
                val segment = lastSegment(path)
                when {
                    // /manga/<slug>.<hid> — o hid vem depois do último ponto.
                    path.contains("/manga/") && segment.contains(".") ->
                        segment.substringAfterLast(".")
                    // /title/<hid>-<slug> (formato do backup antigo).
                    path.contains("/title/") ->
                        segment.substringBefore("-").ifEmpty { raw }
                    else -> raw
                }
            }
            SourceId.IMPERIO_BRITANNIA -> {
                // /obra/<num>?slug=... — a query já foi tirada em pathOf.
                Regex("""/obra/(\d+)""").find(path)?.groupValues?.get(1)
                    // /manga/<slug>/ — sem id numérico no caminho; fica o
                    // slug e o details() resolve por busca de título.
                    ?: lastSegment(path)
            }
            // GoldenManga: o id É o caminho (/mangabr/<slug>); o cliente
            // resolve-o contra o baseUrl. Não cortar o prefixo.
            SourceId.GOLDENMANGA -> path
            // Anime não vem do backup .tachibk; não mexer.
            SourceId.ANIME -> raw
            // AnimeFire: o id opaco já é o id da API.
            SourceId.ANIMEFIRE -> raw
        }
    }

    /** Work com o id normalizado para a API; detailUrl e o resto intactos. */
    fun normalizeWork(work: Work): Work {
        val normalized = normalizeId(work.source, work.id)
        return if (normalized == work.id) work else work.copy(id = normalized)
    }

    /**
     * Capa utilizável a partir da do backup, ou null quando não dá para usar.
     * Verificado ao vivo em 14/12/2026 nas 272 capas do backup limpo: 261
     * devolvem HTTP 200 e passam como estão (URLs absolutas https). As 11
     * restantes são do Império da Britânia no domínio antigo
     * `imperiodabritannia.com` — morto (nem a home responde) — e trocar o
     * host pelo CDN dá 404 (os caminhos antigos não existem lá). A capa
     * certa dessas obras vem da API (`obras/<id>/cover.jpg` no CDN) quando
     * a obra é aberta — ver ImperioBritanniaApi.details().
     */
    fun normalizeCoverUrl(source: SourceId, coverUrl: String?): String? {
        if (coverUrl.isNullOrBlank()) return null
        val url = coverUrl.trim()
        if (source == SourceId.IMPERIO_BRITANNIA && url.contains("imperiodabritannia.com/")) {
            return null
        }
        return url
    }

    /** URL completa -> caminho (sem query/fragmento nem "/" final); caminho nu passa como está. */
    private fun pathOf(raw: String): String {
        var path = raw
        val schemeIdx = path.indexOf("://")
        if (schemeIdx >= 0) {
            val afterHost = path.substring(schemeIdx + 3).substringAfter("/", "")
            if (afterHost.isEmpty()) return ""
            path = "/$afterHost"
        }
        return path.substringBefore("?").substringBefore("#").trimEnd('/')
    }

    private fun lastSegment(path: String): String =
        path.substringAfterLast("/")
}
