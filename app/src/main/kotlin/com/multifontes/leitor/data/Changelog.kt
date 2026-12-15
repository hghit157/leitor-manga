package com.multifontes.leitor.data

/**
 * Registo de alterações do Otaku Life, mostrado na secção "Novidades" dos Ajustes.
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
        version = "1.3.7",
        points = listOf(
            "Layouts novos nas 7 telas, como nos mockups aprovados: Início, Buscar, Biblioteca, Anime, Detalhes, Leitor e Ajustes",
            "Início: destaque em banner grande, Continuar lendo em cartões com barra de progresso, Populares, Em andamento e Recomendados",
            "Buscar: Em alta agora em cartões, géneros em grade, resultados em 2 colunas e filtros num painel aberto pelo botão flutuante",
            "Biblioteca: 303 obras com as contas certas (185 lendo, 10 concluídos, 108 não iniciados), abas Favoritos/Histórico e grade de 4 colunas",
            "Anime: carrossel em destaque com play, abas Assistindo/Concluídos/Quero ver, Temas em português e Atualizados hoje",
            "Detalhes: arte em ecrã cheio no topo, botão Ler agora em largura total e capítulos em cartões",
            "Leitor: barra lateral no topo direito e lista rápida de capítulos",
            "Ajustes: tema em cartões grandes, cor de destaque em círculos e espaço de downloads real do aparelho",
            "Player: botão Qualidade aparece sempre (legendado e dublado), com as qualidades do próprio vídeo; \"Episódio 2\" sem \".0\"",
            "Aba ativa da barra inferior agora em verde-água"
        )
    ),
    ChangelogEntry(
        version = "1.3.6",
        points = listOf(
            "Animes Online removido: a fonte saiu do app e o rastreamento e os favoritos dela foram apagados — o AnimeFire é agora a única fonte de anime",
            "AnimeFire visível: secção própria na aba Anime com o nome da fonte, selo da fonte nos cartões e erro visível quando a API falha (antes a falha sumia em silêncio)",
            "Player: pular episódio fica dentro do player do app; seletores de idioma (legendado/dublado) e de qualidade (Auto + variantes do HLS), mantendo o ponto do vídeo",
            "Biblioteca: chips de género com ordem estável e rótulos completos; estatísticas fecham (lendo + concluídos + não iniciados); painel de Filtros recolhido por defeito; contagem de Animes inclui os rastreados",
            "Detalhes: capítulos sem \".0\" (\"Cap. 457\" em vez de \"457.0\"); \"Continuar\" abre o próximo capítulo/episódio por ver, não o já lido",
            "Géneros de anime em português na aba Anime"
        )
    ),
    ChangelogEntry(
        version = "1.3.5",
        points = listOf(
            "Nome novo: o app agora é Otaku Life (o pacote continua com.multifontes.leitor e a capa/ícone não mudam)",
            "Fonte nova de anime: AnimeFire — catálogo, busca e episódios; o player do app toca o stream HLS direto (ExoPlayer) com -10s/+10s e troca de qualidade; se o stream não for detetado, cai para o player do site (baixar episódio e pular abertura ficam escondidos — a API não expõe MP4 nem tempos de abertura)",
            "Layouts novos e mais detalhados nas 7 telas: Início, Buscar, Biblioteca, Anime, Detalhes, Leitor e Ajustes",
            "Corrigido o texto escuro: os textos sem cor explícita agora usam a cor do tema em todas as telas — nada mais fica preto no tema escuro",
            "Início: Continuar lendo com barra de progresso e tempo restante, atalhos rápidos, atualizações com selo NOVO e Recomendados",
            "Biblioteca: estatísticas (total, a ler, concluídos, baixados), selo de capítulos novos e modo selecionar (remover dos favoritos / atribuir categoria)",
            "Detalhes: partilhar a obra, busca de capítulo/episódio e Sugestões da mesma fonte",
            "Leitor: barra lateral de ferramentas (brilho, direção, zoom, ajustes), lista rápida de capítulos e pílula do próximo capítulo",
            "Buscar: buscas recentes, \"Em alta\" e filtros avançados; Anime: Continuar assistindo, filtro por estado e Atualizados hoje",
            "Ajustes: só baixar em Wi-Fi, último backup, atualizar metadados e buscar capítulos ao favoritar"
        )
    ),
    ChangelogEntry(
        version = "1.3.4",
        points = listOf(
            "Biblioteca: as categorias próprias agora são uma linha compacta de abas com contagem, estilo Komikku — a grade de mangás começa logo abaixo do cabeçalho",
            "Biblioteca: ordenação, filtro de estado e géneros passam para uma secção \"Filtros\" recolhível (recolhida por defeito); o botão mostra o filtro ativo, ex. \"Filtros · Ação\"",
            "Corrigido o filtro invisível: o género selecionado na grade agora fica marcado, a linha \"Temas\" rola até ele e ele aparece sempre na lista — nunca mais \"10 a mostrar\" sem nenhum chip marcado",
            "Detalhes: os chips de género agora abrem a Biblioteca filtrada por esse género",
            "Histórico agrupado por dia (\"Hoje\", \"Ontem\" ou a data), como no Komikku",
            "Ajustes: \"Preto absoluto\" (fundo totalmente preto no tema escuro) e espaço livre no aparelho em Downloads"
        )
    ),
    ChangelogEntry(
        version = "1.3.3",
        points = listOf(
            "Biblioteca: grade de géneros nos mangás (\"Temas\" e \"Categorias\"), igual à da aba Anime; tocar num género filtra os favoritos e tocar outra vez volta a \"Todos\"",
            "Os géneros dos favoritos do backup vão sendo preenchidos sozinhos em segundo plano — a grade aparece aos poucos, sem apagar nada"
        )
    ),
    ChangelogEntry(
        version = "1.3.2",
        points = listOf(
            "Player: o player do app agora deteta o stream de verdade (sondas no player do site); se o vídeo não for detetável, só aparece o player do site — sem tela preta nem opção quebrada; erro real visível quando falha",
            "Imagem de fundo personalizada corrigida: aparece logo que é escolhida e continua lá depois de fechar e reabrir o app",
            "Biblioteca: categorias próprias editáveis (criar, renomear e apagar), como no Komikku; segura o dedo numa obra para pôr numa categoria",
            "Biblioteca: cada cartão mostra por cima da capa o capítulo em que paraste (\"Cap. 52\") ou o total de capítulos (\"352 caps\")",
            "Biblioteca: o total de obras aparece sempre no cabeçalho (\"272 obras\") e a contagem aparece nos chips de Mangás/Animes e de categoria"
        )
    ),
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
