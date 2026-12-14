package com.multifontes.leitor.data

/**
 * Registo de alterações do Leitor, mostrado na secção "Novidades" dos Ajustes.
 * A lista vai da versão mais recente para a mais antiga.
 */
data class ChangelogEntry(
    /** Número da versão, ex.: "1.2.0". */
    val version: String,
    /** Pontos curtos, em português simples, do que mudou nessa versão. */
    val points: List<String>,
    /**
     * Nota extra da versão. Usado na 1.2.0: a lista ainda vai ser completada
     * pelo coordenador na integração (novas fontes, player externo, downloads
     * offline); esta nota marca isso de forma explícita.
     */
    val note: String? = null
)

val CHANGELOG: List<ChangelogEntry> = listOf(
    ChangelogEntry(
        version = "1.3.1",
        points = listOf(
            "Player próprio no app (ExoPlayer/Media3): quando o vídeo é detetado, toca dentro do app com play/pausa, seek e tela cheia; Arc Player removido",
            "Se o player do app falhar, volta ao player do site; WebView corrigido (conteúdo misto, cookies de terceiros, base de dados)",
            "Biblioteca: separação Mangás × Animes com chips Todas | Mangás | Animes, válidos para Favoritos e Histórico"
        )
    ),
    ChangelogEntry(
        version = "1.3.0",
        points = listOf(
            "Corrigido o \"Nenhum capítulo encontrado\": os favoritos do backup agora abrem os capítulos (o id guardado era o caminho do site, não o id da API)",
            "Fonte nova: GoldenManga — mas o site morreu, por isso as obras dela mostram \"site fora do ar\" em vez de lista vazia",
            "Player: quando o vídeo dá 404, tenta a página do episódio; se falhar, mostra o erro com \"Tentar de novo\" e \"Abrir no navegador\"",
            "Biblioteca: cada cartão mostra o total de capítulos (\"53 caps.\") e os detalhes mostram quantos faltam ler",
            "Importar o backup agora traz 499 obras (antes 365)",
            "Sem conteúdo +18: as fontes adultas ficam fora do app por decisão do usuário"
        )
    ),
    ChangelogEntry(
        version = "1.2.0",
        points = listOf(
            "3 fontes novas de mangá: Vegitoons, Império da Britânia e MangaFire",
            "Importar o backup do Komikku agora traz 365 obras (antes 261)",
            "Player com botão \"Assistir no Arc Player\" quando o vídeo é detetado",
            "Baixar capítulos para ler offline, com gestão dos downloads",
            "Aba Anime com tracker \"Meus animes\", chips de tema e grade de categorias",
            "Contagem de obras na Biblioteca e secção Novidades nos Ajustes"
        )
    ),
    ChangelogEntry(
        version = "1.1.0",
        points = listOf(
            "Configurações: tema claro/escuro, cor de destaque, idioma PT/EN, " +
                "layout vertical ou paginado, direção de leitura e manter a tela ligada",
            "Backup e restaurar, incluindo importar o backup .tachibk do Komikku",
            "Capa do app com a imagem da Alice",
            "Imagem de fundo personalizada",
            "Biblioteca com ordenar, filtrar e vista em grade ou lista"
        )
    ),
    ChangelogEntry(
        version = "1.0.0",
        points = listOf(
            "Primeira versão do app",
            "Ler mangá e manhwa no MangaFlix e no Manhastro",
            "Ver a lista de animes no Animes Online",
            "Biblioteca com favoritos e continuar de onde parou",
            "Leitor vertical com zoom"
        )
    )
)
