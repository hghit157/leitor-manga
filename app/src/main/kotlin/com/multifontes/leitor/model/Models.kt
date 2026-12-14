// Modelos da camada de dados do app Leitor.
// Contratos usados pela UI (Home/Search/Details/Library/Anime/Reader/Player),
// pelo WorkStore e pelo LibraryRepository — não mudar nomes nem tipos
// sem atualizar esses arquivos.
package com.multifontes.leitor.model

/** Fonte de uma obra. O nome é a chave guardada no Room (workKey "FONTE:id"). */
enum class SourceId {
    MANGAFLIX,
    MANHASTRO,
    ANIME,
    VEGITOONS,
    IMPERIO_BRITANNIA,
    MANGAFIRE;

    companion object {
        /** Converte o nome guardado no Room; cai para MANGAFLIX se for inválido. */
        fun fromName(name: String): SourceId =
            runCatching { valueOf(name) }.getOrDefault(MANGAFLIX)
    }
}

/** Obra (mangá, manhwa ou anime) listada ou detalhada. */
data class Work(
    val id: String,
    val source: SourceId,
    val title: String,
    val coverUrl: String?,
    val description: String,
    val genres: List<String>,
    val status: String,
    val detailUrl: String,
    val extraInfo: String,
)

/** Capítulo de mangá/manhwa. */
data class Chapter(
    val id: String,
    val workId: String,
    val source: SourceId,
    val number: Float,
    val name: String,
    val dateMillis: Long,
)

/** Episódio de anime. A página do episódio (pageUrl) é o que o player abre no WebView. */
data class Episode(
    val id: String,
    val workId: String,
    val number: Float,
    val name: String,
    val dateMillis: Long,
    val pageUrl: String,
    /** URL da página do player (embed anidrive.click/token/...) vinda do meta_box.ero_embed; null quando o site não a devolve. */
    val embedUrl: String? = null,
)
