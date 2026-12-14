// Contratos das fontes, usados pela UI (Home/Search/Details/Anime/Reader).
package com.multifontes.leitor.data.api

import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.Episode
import com.multifontes.leitor.model.Work

/** Fonte de mangá/manhwa (MangaFlix, Manhastro). */
interface MangaSource {
    /** Populares (page ignorado quando a API não pagina — devolve a lista toda). */
    suspend fun popular(page: Int): List<Work>

    /** Últimos lançamentos. */
    suspend fun latest(page: Int): List<Work>

    /** Busca por texto; sem texto, cai para os últimos lançamentos. */
    suspend fun search(query: String, page: Int): List<Work>

    /** Obra completa + lista de capítulos (ordenada por número). */
    suspend fun details(work: Work): Pair<Work, List<Chapter>>

    /** URLs das imagens das páginas de um capítulo, na ordem de leitura. */
    suspend fun pages(chapter: Chapter): List<String>
}

/** Fonte de anime (Animes Online): só listagem — o vídeo roda no WebView do player. */
interface AnimeSource {
    suspend fun popular(page: Int): List<Work>
    suspend fun latest(page: Int): List<Work>
    suspend fun search(query: String, page: Int): List<Work>

    /** Anime completo + lista de episódios (ordenada por número). */
    suspend fun details(work: Work): Pair<Work, List<Episode>>
}

/** As fontes do app, já instanciadas. */
object Sources {
    val mangaFlix: MangaSource = MangaFlixApi()
    val manhastro: MangaSource = ManhastroApi()
    val vegitoons: MangaSource = VegitoonsApi()
    val imperioBritannia: MangaSource = ImperioBritanniaApi()
    val mangaFire: MangaSource = MangaFireApi()
    val goldenManga: MangaSource = GoldenMangaApi()
    val anime: AnimeSource = AnimesOnlineApi()
    val animeFire: AnimeSource = AnimeFireApi()

    /** Fontes de mangá/manhwa (para a busca em "Todas"). */
    val mangaSources: List<MangaSource> =
        listOf(mangaFlix, manhastro, vegitoons, imperioBritannia, mangaFire, goldenManga)
}
