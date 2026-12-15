# Leitor — app Android standalone (mangá/manhwa + anime) — STATUS

## Novidades da 1.3.7 (15/12/2026) — ENTREGUE

> **Build 161 FALHOU (15/12 ~00:52, run 49466318316, head a62d00f,
> 57 s, "1 error"):** `PlayerScreen.kt:329` — `group.getFormat(it)`
> não existe em `Tracks.Group` (Media3 1.6.1); o certo é
> `group.getTrackFormat(it)` (confirmado por `javap` no
> `media3-common-1.6.1-classes.jar`). **Corrigido em 15/12 ~01:15
> (1 linha).** Republicar SÓ `PlayerScreen.kt` + este `STATUS.md`;
> o build novo é a run a acompanhar (a 161 fica como falhada).
> O compile-check local continua inconclusivo por cascata, mas o
> diff dos logs prova que a correção não cria erro novo (os 70
> erros a mais no re-check são cascata do `contentResolver` no
> `BackupManager.kt`, artefacto da invocação local).
>
> Estado: **código pronto localmente, versionCode 11, versionName
> "1.3.7".** Layouts aprovados pelo usuário em 15/12 ~00:34
> (método dele: mockup aprovado primeiro, depois implementa):
> Início C, Buscar C, Biblioteca B, Anime C, Detalhes C, Leitor A,
> Ajustes C — imagens em `~/workspace/leitor-imagens/`.
> Ficheiros: `HomeScreen.kt`, `SearchScreen.kt`,
> `LibraryScreen.kt`, `AnimeScreen.kt`, `DetailsScreen.kt`,
> `ReaderScreen.kt`, `SettingsScreen.kt`, `PlayerScreen.kt`,
> `NavGraph.kt` (aba ativa teal), `Changelog.kt` (entrada 1.3.7),
> `app/build.gradle.kts` (versionCode 11, "1.3.7"), `STATUS.md`.
> **ENTREGUE em 15/12 ~06:48: build 164 passou (head e13250b), APK
> verificada com androguard (1.3.7/vc11, "Otaku Life", cert
> B7731E47…F7484F, 24.164.335 bytes, md5 c2997b74ddc935f526690458f93b0a71).**
>
> **Início — variante C (HomeScreen.kt, reescrita).** Hero "EM
> DESTAQUE" com arte grande, título + géneros e botão teal
> "Continuar lendo"; "Continuar lendo" em cartões horizontais de
> largura total (capa, título, "Cap. N, X%", barra teal) com "Ver
> tudo ›"; "Populares no MangaFlix" com 3 capas grandes; "Em
> andamento" em 3 mini-cartões (título, %, barra); "Recomendados
> para você" com 3 capas grandes e título sobre a capa. Saíram as
> secções "Atalhos rápidos" e "Atualizações" (não existem na
> variante C) — com elas saiu o diálogo de Estatísticas, que ficou
> sem ponto de entrada. Sem selo de nota nos Recomendados (o `Work`
> não tem avaliação). Topo, sino e avatar mantidos.
>
> **Buscar — variante C (SearchScreen.kt, reescrita).** Título
> "Buscar" enorme + campo em pílula na mesma linha; chips de fonte
> em rolagem horizontal (Todas teal cheio, resto contorno teal —
> mantidas as 8 fontes do enum); "Em alta agora" em fila de 4
> cartões de capa; "Gêneros" em grade 3×2 com ícone; "Resultados"
> em grade de 2 colunas com `WorkCard`; filtros avançados num bottom
> sheet aberto por FAB circular teal com funil. Sem selos ★ (o
> `Work` não tem nota); "Cap. 52" do mockup vira o selo real de
> total de capítulos quando conhecido.
>
> **Biblioteca — variante B (LibraryScreen.kt, reescrita).**
> Título "Biblioteca" enorme + "303 obras"; pílulas Todas (303) /
> Mangás / Animes; abas Favoritos (teal, sublinhado) / Histórico;
> estatísticas numa só linha: "303 obras · 185 lendo · 10
> concluídos · 108 não iniciados"; ações Ordenar / Filtros (teal) /
> Buscar (novo, abre a Buscar) / grade-lista; grade de 4 colunas.
> Os 5 cartões de estatísticas da 1.3.5 saíram; "Baixados" continua
> como filtro no painel. Selos combinados "3 novos · Cap. 52"
> (o `WorkCard` partilhado só aceita um `badgeText`).
>
> **Anime — variante C (AnimeScreen.kt, reescrita).** Título
> "Animes" + busca + avatar; hero em carrossel (`HorizontalPager`,
> 5 primeiros de "Em alta") com título, legenda e botão circular
> teal de play + bolinhas; abas Assistindo / Concluídos / Quero ver;
> "Meus animes" com capa, título, barra e "EP x/y" com −/+;
> faixa da semana "Esta semana · N lançamentos"; chips "Temas" com
> géneros em pt-BR; "Atualizados hoje" em grade de 2 colunas com
> selo NOVO. Fonte só AnimeFire, zero "Animes Online"; estados de
> erro mantidos (ecrã inteiro + faixa inline com retry). "Lança
> sábado" não existe na API — a legenda usa o próximo episódio
> real ou os géneros.
>
> **Detalhes — variante C (DetailsScreen.kt, reescrita).** Hero de
> 360 dp com a arte em ecrã cheio, voltar e coração por cima;
> título + "género · género · N capítulos"; miniatura + géneros +
> fonte + pílula "✓ <status real>"; botão teal "Ler agora" /
> "Assistir agora" em largura total (abre o próximo por ler/ver);
> ações Baixar / Compartilhar / Notificar; capítulos em cartões
> com faixa teal, miniatura, data e "Lido"/download; "Sugestões" +
> "Ver mais >". Sem estrelas (as fontes não devolvem nota).
> "Notificar" é só uma alternância local persistida por obra
> (`SharedPreferences`, não notifica de facto — não há sistema de
> notificações no app). "Baixar todos" saiu como botão separado —
> o "Baixar" faz o `downloadAll()`.
>
> **Leitor — variante A (ReaderScreen.kt, verificado + 3 retoques).**
> Já estava conforme o mockup; corrigido: barra lateral passa do
> centro vertical para o terço superior direito (abaixo do topo) e
> os ícones de direção/zoom passam a brancos (só brilho e ajustes
> são teal no mockup).
>
> **Ajustes — variante C (SettingsScreen.kt, reescrita).** Título
> "Ajustes" enorme; hero em gradiente teal com 3 capas + "Sua
> biblioteca, do seu jeito"; "Tema" em 3 cartões grandes (Sistema /
> Escuro com "Preto absoluto" + toggle / Claro); "Cor de destaque"
> em 4 círculos grandes; Leitura / Downloads / Backup / Sobre /
> Idioma como cartões expansíveis; Downloads com barra de espaço
> real do aparelho (`StatFs`); Sobre mostra "Versão 1.3.7" do
> changelog.
>
> **Player — 3 correções (PlayerScreen.kt).** (1) Botão de
> qualidade SEMPRE visível com stream AnimeFire: a linha de
> seletores agora mostra-se com `fire != null` (antes exigia
> `variants.size > 1`); as qualidades vêm das faixas do ExoPlayer
> (`player.currentTracks`, alturas de vídeo — fonte da verdade),
> com as variantes da playlist como fallback; menu Auto +
> qualidades; a escolha aplica-se via `DefaultTrackSelector`
> (`setMaxVideoSize`, sem recriar o player nem perder o ponto)
> ou, em fallback, pela troca de URL da variante como na 1.3.6.
> (2) Botão com rótulo "Qualidade: <atual>" e ícone `Tune` — o
> ícone de legenda (ClosedCaption) saiu. (3) "Episódio 2.0" →
> "Episódio 2": `formatChapterNumber` no título e na barra
> anterior/próximo.
>
> **NavGraph:** aba ativa da bottom nav passa de rosa
> (`Secondary`) para teal (`AccentTeal.primary`, indicador idem)
> — os mockups aprovados mostram a aba ativa em teal.
>
> **Auditoria dos 3 padrões que já falharam o build** (em cada
> ficheiro alterado): (a) nenhum `const val` com inicializador
> não-constante; (b) nenhum smart cast em propriedade delegada
> (`by`); (c) nenhuma sobrecarga com mesma assinatura JVM após
> type erasure. Compile-check local inconclusivo por cascata
> (Compose/AndroidX fora do classpath, como sempre) — a validação
> real continua a ser o GitHub Actions.
>
> **Por testar no celular:** layouts novos nas 7 telas; no player,
> abrir um anime LEGENDADO e confirmar que o botão "Qualidade"
> aparece e o menu traz Auto + alturas, e que trocar de qualidade
> não reinicia o vídeo; repetir no Dublado; confirmar "Episódio 2"
> sem ".0"; pular de episódio dentro do player; trocar o idioma.
>
## Novidades da 1.3.6 (14/12/2026, noite) — ENTREGUE

> Estado: **build passou e APK 1.3.6 verificada e entregue
> (14/12 ~21:15)**. versionCode 10, versionName "1.3.6". Build 155
> (run 49434529404, head 46c4dd3) — success (~4m 51s). A correção do
> build 153 (run 49432069443, head eaf3cbd — FALHOU em
> `:app:compileDebugKotlin`: `MOBILE_USER_AGENT` sem definição em
> PlayerScreen.kt:248 e :612, constante que vivia no código do Animes
> Online apagado; corrigido com `ApiClient.USER_AGENT`, commits
> 5041ddd e 46c4dd3) resolveu a falha de compilação. APK baixada do
> artefato `leitor-debug-apk` (24.082.411 bytes) e verificada com
> androguard: package `com.multifontes.leitor`, versionName 1.3.6,
> versionCode 10, app_name "Otaku Life", certificado SHA-256
> B7731E4722A547BB5B8327159E7C2307BBA084C2AA548D49C1CEB1EAF9F7484F
> (mesma keystore das versões anteriores). APK guardada em
> `~/workspace/leitor-1.3.6.apk` e entregue em 14/12 ~21:15.
> AnimeFire continua sem validação ao vivo (Cloudflare 403 a partir
> da VM); primeiro teste fica por conta do celular dele.

> Estado: **código pronto localmente (coordenador + 5 agentes), versionCode
> 10, versionName "1.3.6".** Correções do teste da 1.3.5 pelo usuário
> (vídeo 14/12 19:45) + AnimeFire visível + remoção total do Animes
> Online ("tira tudo junto": fonte, rastreamento do Fool Night e
> favoritos ANIME apagados; migração v6→v7). O caminho web de teste
> morreu (proxy 403 + CORS no AnimeFire) — os testes voltam a ser no
> app, no celular dele.
>
> **1. Biblioteca (LibraryScreen.kt).** (a) Géneros com ordem estável:
> `libraryGenres` passa a `sortedWith(compareByDescending { value
> }.thenBy { key })` — antes só contagem desc e os empates seguiam a
> ordem de inserção, que muda com o preenchimento em segundo plano
> (era o "chips a trocar de lugar sozinhos"); rótulos completos na
> grade Categorias (`maxLines = 2`, `overflow = Visible`, `bodySmall`)
> — "Sobrenatural"/"Artes Marciais" já não cortam. (b) Estatísticas a
> fechar: nova categoria "não iniciados" (favoritos sem progresso;
> 303 = 185 lendo + 10 concluídos + 108 não iniciados), 5 cartões na
> `LibraryStatsRow`; rótulo único "lendo" na linha E no diálogo
> Estatísticas (HomeScreen.kt: "A ler" → "Lendo" + linha
> "Não iniciados"). (c) Painel de Filtros recolhido por defeito:
> causa era o `LaunchedEffect(pendingGenre)` a gravar
> `KEY_FILTERS_EXPANDED=true` nas prefs — agora só persiste o género
> e um `LaunchedEffect(Unit)` consome o pedido à entrada (repõe
> `false`); o pedido de expansão vale uma só abertura. (d) Contagem de
> Animes = favoritos ANIMEFIRE + workKeys distintos do progresso
> ANIMEFIRE (antes 0 com o Fool Night rastreado).
>
> **2. Detalhes (DetailsScreen.kt).** Helper `formatChapterNumber`
> ("457.0" → "457", "52.5" fica "52.5") usado em "Lido até",
> "Continuar", listas de capítulos/episódios e `matchesQuery`.
> "Continuar" abre o próximo capítulo/episódio por ler (primeiro com
> número > último lido; fallback: último da lista), não o já lido.
> 470 vs 457: o "470" era quase de certeza o selo de total do
> cabeçalho (`work.totalChapters`, vindo do backup), não o "Lido até";
> o bug real era o botão reabrir o 457 e não fazer nada quando o
> progresso do backup ficava acima da lista da fonte. `Sources.anime`
> → `Sources.animeFire` no `load()`; `isAnimeSource()` só ANIMEFIRE.
>
> **3. Aba Anime (AnimeScreen.kt + WorkCard.kt).** `popular`/`latest`
> só do AnimeFire (antes `popular` era só Animes Online); estado
> `animeFireError` — falha parcial mostra a linha inline "AnimeFire:
> não foi possível carregar — tocar para tentar de novo" (retry),
> falha total mostra a tela de erro com retry; nunca mais silêncio.
> Secções "Em alta — AnimeFire" / "Atualizados hoje — AnimeFire";
> subtítulo "Animes Online — ..." → "AnimeFire — o vídeo toca no
> player do app". Selo da fonte nos cartões (`WorkCard`, chip
> discreto sobre a capa). Géneros em português: mapa `animeGenrePt`
> (69 entradas, ex.: Action→Ação, Fantasy→Fantasia, Isekai→Isekai);
> o filtro usa o valor original da API como chave, só a exibição
> traduz. "Continuar assistindo" abre o próximo episódio direto no
> player (`resolveNextEpisode` + `openNextEpisode`, com spinner e
> guarda contra toque duplo); sem próximo ou com falha, cai para os
> detalhes.
>
> **4. Remoção do Animes Online.** `SourceId.ANIME` removido do enum
> (Models.kt); `Sources.anime` removido; apagados `AnimesOnlineApi.kt`
> e `AnimesOnlineDto.kt`; migração v6→v7 (`MIGRATION_6_7`: 4× `DELETE
> ... WHERE source = 'ANIME'` em favorites/progress/history/
> downloads; **registada em DatabaseProvider.kt** — sem o registo o
> Room apagava o banco inteiro por `fallbackToDestructiveMigration`);
> `isAnimeSource`/`isAnime` só ANIMEFIRE (HomeScreen, LibraryScreen,
> SearchScreen sem o filtro ANIME, WorkIdNormalizer sem o ramo ANIME,
> DownloadManager/ReaderScreen sem o ramo ANIME). Varredura final:
> zero referências de código a `SourceId.ANIME`/`Sources.anime`
> (só comentários históricos e o SQL da migração). `Routes.ANIME` é o
> nome da rota da aba — fica.
>
> **5. Player (PlayerScreen.kt + AnimeFireApi.kt).** Diagnóstico do
> pular-episódio-para-o-externo: ao mudar o episódio, o
> `LaunchedEffect` punha `streamUrl = null` antes de resolver — o
> ExoPlayer desmontava e o WebView (página do episódio) ficava como
> única coisa visível durante a resolução. Agora o `streamUrl` antigo
> é preservado, o player fica em pausa e um overlay de carregamento
> cobre a área do vídeo até o novo stream resolver; só sem stream é
> que cai para o WebView (fallback). Seletores: idioma
> Legendado/Dublado (chips, só quando há áudio "dublado" +
> outro; `resolveStream(ep, dubbed)`, mantém o ponto via
> `resumePositionMs` + guarda `audioRequestSeq`) e qualidade
> (menu Auto + variantes com rótulo real, mantém o ponto);
> `AnimeFireStream.availableAudios` novo em AnimeFireApi.kt.
> Removido o fluxo do Animes Online (sondas JS, `shouldInterceptRequest`,
> `classifyStreamUrl`/`StreamKind`, `resolveStreamUrl`, `embedUrl`,
> `useSitePlayer`, botão "Assistir no player do site"); WebView só
> carrega `pageUrl` em segundo plano (cookies) e como fallback. Opção
> 0 passou de "Legendado" para "Auto".
>
> **Ressalvas 1.3.6.** Endpoints do AnimeFire NÃO validados ao vivo
> (Cloudflare 403 a partir da VM) — o seletor de idioma, o overlay de
> troca de episódio e o erro visível só podem ser testados no celular
> dele. O seletor de idioma assume o áudio dublado como `"dublado"`
> em `streams[].audio` (o que o `resolveStream` já usava); se a API
> devolver outro rótulo, o chip Dublado pode não aparecer. Se a API
> devolver géneros fora do mapa, aparecem em inglês por fallback. A
> contagem de Animes pode ser maior que a grade, porque a grade só
> mostra favoritos e o chip conta também rastreados sem favorito.

## Novidades da 1.3.5 (14/12/2026, noite) — ENTREGUE

> Estado: **build passou e APK 1.3.5 verificada e entregue
> (14/12 ~19:00)**. versionCode 9, versionName "1.3.5". Nome novo:
> **Otaku Life** (era "Leitor"; o pacote continua
> `com.multifontes.leitor`; a capa/ícone escolhidos pelo utilizador
> não mudam). Maior atualização até agora: layouts v2 das 7 telas +
> correção do texto escuro + AnimeFire no player + rename.
>
> **Build 1.3.5 — correção (14/12, ~18:36) e build final.** A run 128 tentativa #1
> falhou no Gradle (KSP 2.2.21-2.0.5 não resolvido, transitório); a
> tentativa #2 passou do Gradle e falhou na compilação Kotlin com 2
> erros: (1) `LibraryScreen.kt:921` — `.weight(1f)` dentro do Column
> de `StatCell`, fora de RowScope → o `weight` passou para as 4
> chamadas em `LibraryStatsRow` (`Modifier.weight(1f)` no Row) e o
> `StatCell` ganhou um parâmetro `modifier`; (2)
> `SearchScreen.kt:184` — `LocalContext.current` dentro de `remember`
> → lido fora (`val context = LocalContext.current`) e usado dentro.
> Compile-check local: 3.929 erros, todos cascata do Compose fora do
> classpath (0× "Unresolved reference 'weight'", 0× "@Composable
> invocations", 0 smart cast/redeclaração/sintaxe). Ficheiros
> republicados em 14/12 ~18:47 (3 commits, head 2430426): LibraryScreen.kt,
> SearchScreen.kt, STATUS.md. **Run nova 49412317312 (head 2430426) —
> success.** APK baixada do artefato `leitor-debug-apk` (24.082.411
> bytes) e verificada com androguard: package `com.multifontes.leitor`,
> versionName 1.3.5, versionCode 9, app_name "Otaku Life", certificado
> SHA-256 B7731E4722A547BB5B8327159E7C2307BBA084C2AA548D49C1CEB1EAF9F7484F
> (mesma keystore das versões anteriores). nightly.link estava com erro
> 500 na hora — o artefato foi baixado direto da página da run no navegador.
> APK guardada em `~/workspace/leitor-1.3.5.apk` e entregue em 14/12 ~19:00.
> AnimeFire continua sem validação ao vivo (Cloudflare 403 a partir da VM);
> primeiro teste fica por conta do celular dele.
>
> **A. Nome novo — Otaku Life.** O utilizador decidiu o nome
> ("otaku life ou algo assim"). `AndroidManifest.xml` passa a
> `android:label="@string/app_name"`; `app_name` = "Otaku Life" em
> `values/strings.xml` e `values-en/strings.xml`. A saudação da
> Início ("Leitor." → "Otaku Life.") e o AboutCard ("Versão 1.3.5")
> atualizados; o título da tela de leitura continua "Leitor"
> (`reader_title`, é o nome da tela, não do app). README e Changelog
> atualizados. O estilo `Theme.Leitor` e o nome `LeitorTheme` ficam
> como estão (só nomes internos, sem efeito visível).
>
> **B. AnimeFire — fonte nova de anime.** API interna descoberta a
> partir da extensão yuzuno CloudStream/Aniyomi (commit `6a16bf79`,
> 2026-10-05, domínio `animefire.one`), ficheiros
> `src/pt/animefire/AnimeFire.kt` + `dto/AnimeFireDto.kt`, lidos na
> íntegra via API do Gitea. Base `https://api.animefire.one`, todas
> as chamadas com `?v=3`, cabeçalhos `Referer`/`Origin`
> `https://animefire.one/`, `Accept-Language: pt-BR,pt;q=0.9,en;q=0.7`:
> Popular `GET /animes?v=3&page={p}`; Últimos `GET /home?v=3`
> (carrossel `key="new-episodes"`, ids de episódio; o anime-pai vem
> de `GET /episode/{id}`, de 3 em 3, como a extensão); Busca `GET
> /animes/pesquisar?v=3&q={q}&page={p}`; Detalhe `GET
> /anime/{id}?v=3` (hero, seasons, episodes); Playback `GET
> /episode/{episodeId}?v=3` → `streams[{audio,url,is_offline,
> is_mtl}]`, `url` = playlist-mestra HLS do CDN. O scraper
> arquivado `mestretm/anfireapi-anime-player` (`api.php`) só cobre o
> site antigo (`animefire.plus`, slugs legados) — não serve para o
> site atual. **Verificação ao vivo BLOQUEADA: da VM, com UA de
> Android/Chrome, `animefire.one`, `api.animefire.one` e
> `animefire.io` devolvem todos Cloudflare 403** ("Attention
> Required!"). Os endpoints são os da extensão em produção, mas NÃO
> foram validados ao vivo a partir daqui — têm de ser testados no
> celular/IP do Brasil. O código falha como as outras fontes
> (exceção → "tentar de novo") e o `resolveStream` devolve `null`
> em qualquer falha, caindo para o WebView. `Episode.id` = id opaco
> do episódio; `playbackRef` = mesmo id; `pageUrl` =
> `https://animefire.one/anime/<animeId>?episode=<episodeId>`
> (URL real do episódio, igual à extensão); `embedUrl = null`.
> `resolveStream(episode, dubbed=false)`: `GET
> /episode/{playbackRef}?v=3`, filtra `!isOffline && url != null`,
> escolhe `audio == "dublado"` se `dubbed=true`, senão o primeiro
> não-dublado; baixa a playlist-mestra e extrai as variantes
> `#EXT-X-STREAM-INF` (rótulos tipo `720p (H.264)` / `720p (AV1)`,
> URLs relativas resolvidas contra a mestra); se a playlist não
> baixar, devolve na mesma o stream com a URL-mestra e `variants`
> vazia — o ExoPlayer lê a mestra diretamente. **`mp4Url`,
> `introStartSec` e `introEndSec` são sempre `null`: a API não
> expõe link MP4 nem tempos de abertura** — por isso os botões
> "Baixar" e "Pular abertura" do player ficam escondidos até a API
> expor esses dados (o código deles já existe e está pronto).
> Goyabu e Animes Vision NÃO entram (Cloudflare / player atrás de
> propaganda). AniTube ficou fora (só faria sentido como fallback
> WebView e complicava sem necessidade).
>
> **C. Player v2 (AnimeFire).** Quando a fonte é ANIMEFIRE:
> `resolveStream` → HLS no ExoPlayer (mimeType HLS forçado, porque
> as URLs assinadas muitas vezes não têm extensão) + Referer/Origin
> (`animefire.one`) + cookies do WebView dos dois hosts → se
> `null` ou se o ExoPlayer falhar, cai para o WebView com a `pageUrl`
> (página do título/episódio) + sondas JS existentes (que já
> capturam HLS do WebView). O overlay de erro da página só aparece
> quando o ExoPlayer NÃO está a tocar (antes, a página do título a
> falhar em segundo plano tapava o vídeo já a tocar). Controlos
> próprios em Compose por cima do PlayerView (`useController =
> false`): play/pausa, -10s/+10s, seek bar com tempo atual/total,
> mudo, tela cheia, auto-esconder ao fim de 4 s, spinner enquanto
> não chega a READY. "Pular abertura" só com tempos da API (hoje
> sempre null → escondido). "Baixar" só com `mp4Url` (hoje sempre
> null → escondido; `VideoDownload.kt` baixa o MP4 com OkHttp para
> `files/videos/<obraId>/ep<N>.mp4`, temporário + rename atómico,
> progresso em % e Toast). "Legendado" só com mais de 1 variante —
> as variantes da API são QUALIDADES da playlist mestra (rótulos
> "720p"), não legendado/dublado; o chip mostra o rótulo do stream
> ativo e a opção inicial é o HLS principal (resolve com `dubbed =
> false`). **Cast NÃO implementado, de propósito:** não há Cast SDK
> no app, não dá para testar sem dispositivo Cast e um botão que não
> funciona é pior que nenhum. Arc Player continua fora (descartado
> na 1.3.1). O fluxo do Animes Online não muda.
>
> **D. Layouts v2 das 7 telas** (mockups em
> `~/workspace/leitor-mockups/`, ficheiros `*-v2-*.webp`).
> Adaptação com bom senso: o modelo `Work` NÃO tem nota/avaliação,
> ano nem visualizações — nada disso foi inventado; as secções sem
> dados ficaram escondidas ou usam dados reais.
> - Início: Continuar lendo com barra de progresso (capítulo/total
>   do favorito; sem total conhecido, só "Cap. X") e tempo restante
>   estimado (páginas restantes × 20 s; para anime, "Próximo: EP
>   n+1"); Atalhos rápidos reais (Downloads grava
>   `filter=DOWNLOADED` em `library_prefs` e abre a Biblioteca com
>   filtros expandidos; Categorias abre a Biblioteca com filtros
>   expandidos; Histórico abre a Biblioteca; Estatísticas abre um
>   diálogo com contagens reais); "Lançamentos" passou a
>   "Atualizações" com selo NOVO (listas `latest`); "Recomendados"
>   por géneros em comum com os favoritos, sem selo de nota.
> - Biblioteca: estatísticas reais (total, a ler, concluídos,
>   baixados); selo de capítulos novos (`"N novos"`, combinado com
>   o selo de capítulo existente: `"3 novos · Cap. 52"`); modo
>   selecionar (long-press ou botão "Selecionar", checkboxes,
>   "Remover dos favoritos" e "Atribuir categoria" em lote — o
>   long-press antes abria o diálogo individual de categoria, que
>   continua no código mas sem entrada pela UI); painel Filtros
>   continua recolhível e FECHADO por defeito (decisão da 1.3.4) e
>   ganhou a linha "Ordenar por"; a correção do filtro invisível
>   está intacta; o preenchimento de géneros em segundo plano só
>   arranca com `SettingsStore.autoUpdateMetadata` ligado
>   (reativo, via `settings` StateFlow).
> - Detalhes: avaliação com estrelas ESCONDIDA (sem dados); selos
>   só com o que existe (status, fonte, total de capítulos/
>   episódios); "Compartilhar" novo (ACTION_SEND com título +
>   detailUrl); busca de capítulo/episódio em tempo real (por
>   número ou nome); "Sugestões" (populares da mesma fonte com
>   géneros em comum, até 6, sem nota; escondida se vazia); ramo
>   ANIMEFIRE ligado (`Sources.animeFire`); `fetchDetailsOnFavorite`
>   ligado (só atualiza total/géneros do favorito quando a pref
>   está ligada).
> - Ajustes: secções Leitura / Downloads / Backup / Sobre /
>   Novidades; "Baixar só no Wi-Fi" (pref `wifiOnlyDownloads`,
>   default false; `DownloadManager.downloadChapter` verifica
>   `ConnectivityManager` + `TRANSPORT_WIFI` e devolve erro sem
>   tocar na rede); "Último backup" (timestamp em
>   `lastBackupAtMillis`, gravado na BackupScreen após exportar/
>   restaurar/importar com sucesso; "há X min/h/dias" ou "Nunca");
>   Sobre com `CHANGELOG.first().version` ("Ver novidades"
>   expande a secção); "Licenças e termos" fora (não existe esse
>   conteúdo); prefs novas `autoUpdateMetadata` e
>   `fetchDetailsOnFavorite` (default true), todas no `toMap()` do
>   backup JSON.
> - Buscar: buscas recentes persistidas (`SearchHistoryStore`,
>   SharedPreferences `leitor_search_history`, máx. 10, chips
>   tocáveis + limpar); "Em alta" = 5 primeiros populares reais
>   (MangaFlix + Manhastro); FAB com filtros avançados reais
>   (Estado por `Work.status`, Ordenar Título A–Z / Mais recentes;
>   Ano fora, sem dados); chip "AnimeFire" novo; "Todas" inclui
>   AnimeFire + Animes Online.
> - Anime: "Continuar assistindo" (primeiro do tracker com
>   progresso, "Próximo: EP n+1", barra de progresso); filtro por
>   estado (Assistindo / Concluídos / Quero ver — favoritos de
>   anime sem progresso); calendário da semana FORA (sem dados de
>   agenda); "Atualizados hoje" com selo NOVO (latest do Animes
>   Online + AnimeFire); tracker inclui ANIMEFIRE.
> - Leitor: barra lateral de ferramentas (Brilho — slider 0.1–1.0
>   via `window.attributes.screenBrightness`, só na janela do app,
>   reposto para o sistema ao sair da tela; Direção — alterna a
>   pref LTR/RTL; Zoom — mesmo estado do duplo toque, 1x↔2x;
>   Ajustes — diálogo com layout/direção/manter tela ligada, tudo
>   via SettingsStore); lista rápida de capítulos (diálogo com
>   `WorkStore.chapters`, atual destacado); slider de páginas
>   mantido; pílula "Próximo capítulo" (só quando há próximo).
>
> **E. Correção do texto escuro (o motivo original da 1.3.5).**
> `AppBackground.kt`: o `content()` agora corre dentro de
> `CompositionLocalProvider(LocalContentColor provides
> MaterialTheme.colorScheme.onBackground)` — no Material3 o tema
> não define cor de conteúdo por defeito (fica preto) e o Scaffold
> transparente não a fornece; forçar `onBackground` na raiz resolve
> todas as telas de uma vez (textos com cor explícita não mudam).
>
>   o enum ganhar o ANIMEFIRE, o nome guardado continua a ser "ANIMEFIRE"
>   e isto segue a funcionar sem tocar aqui).
>
>   o enum ganhar o ANIMEFIRE, o nome guardado continua a ser "ANIMEFIRE"
>   e isto segue a funcionar sem tocar aqui).
>
> **F. Integração (coordenador).** Ramos `when` exaustivos que
> precisavam do ANIMEFIRE, completados: `DownloadManager.kt:135`
> (ANIMEFIRE → erro "Anime não tem download de capítulo.", igual
> ao ANIME), `WorkIdNormalizer.kt:45` (ANIMEFIRE → `raw`, o id
> opaco já é o id da API), `ReaderScreen.kt:176` (ANIMEFIRE →
> erro igual ao ANIME). Verificações por string (`source ==
> "ANIMEFIRE"`) trocadas pelo enum em `LibraryScreen.isAnime()` e
> `HomeScreen.isAnimeSource()`; o TODO(1.3.5) da LibraryScreen
> (leitura direta da chave `auto_update_metadata`) trocado pela
> propriedade reativa `SettingsStore.autoUpdateMetadata`. O atalho
> Downloads da Início foi verificado: `LibraryFilter.valueOf
> ("DOWNLOADED")` existe e a LibraryScreen lê `KEY_FILTER` de
> `library_prefs` ao abrir. **Compile-check local (kotlinc 2.4.21,
> JDK 17 em `~/workspace/.compile-check/`, classpath de sempre +
> plugin de serialização, logs em `/tmp/check135-full.log` e
> `/tmp/check135-full2.log`): 3.923 erros contra 2.984 da baseline
> 1.3.4 — o aumento é todo cascata do Compose/Android fora do
> classpath (as 7 telas reescritas/expandidas + 3 ficheiros novos
> usam muito mais Compose); zero erros genuínos: `AnimeFireApi.kt`,
> `Models.kt`, `Sources.kt`, `VideoDownload.kt`,
> `SearchHistoryStore.kt`, `Changelog.kt` e `WorkIdNormalizer.kt`
> têm 0 erros; nenhum erro de sintaxe em lado nenhum; nenhum smart
> cast; nenhuma redeclaração/sobrecarga em conflito. Os "unresolved
> reference" aos símbolos novos (`autoUpdateMetadata`,
> `wifiOnlyDownloads`, `lastBackupAtMillis`,
> `fetchDetailsOnFavorite`) são a mesma cascata que o código 1.3.4
> já tinha (`settings.themeMode` dá o mesmo erro nas linhas
> 77/82/87 do SettingsScreen); os 4 erros do DownloadManager são
> APIs do Android SDK (`NetworkCapabilities`/`activeNetwork`) que
> o stub não tem; os 2 do SettingsStore são APIs de locale
> pré-existentes (`setLocale`/`createConfigurationContext`) também
> fora do stub; o erro "suspend só em coroutine" no `resolveStream`
> do PlayerScreen é idêntico ao da chamada pré-existente
> `saveEpisodeProgress` na mesma função (`LaunchedEffect` por
> resolver sem Compose). Os 3 "type mismatch" com tipos concretos
> (AnimeScreen:399, DetailsScreen:765, HomeScreen:324) foram
> verificados à mão contra as declarações (`genres` é
> `List<String>`, `downloading` é `Map<String, Pair<Int, Int>>`,
> `historyByKey` é `Map<String, HistoryEntity>`) — os tipos
> batem, são inferência do compilador sobre tipos-erro da cascata.
> Um único erro de exaustividade apareceu na 1ª passagem
> (`AnimeScreen.kt:346`, `when (state.trackerFilter)` com os 3
> valores cobertos — a cascata do `collectAsState` por resolver;
> reproduzido em isolado que um `when` limpo de 3 ramos compila
> com exit 0) e foi corrigido com um ramo `else -> ""` defensivo;
> **a 2ª passagem (pós-correção) tem 3.923 erros — exatamente −1 —
> e zero erros de exaustividade e zero de sintaxe.** Auditoria
> dos 3 padrões que já falharam o build: (a) `const val` só
> literais/constantes (novo: `LATEST_PAGE_SIZE`, `MAX_LATEST_
> BATCHES`, as chaves das prefs novas, `LIBRARY_FILTER_KEY`);
> (b) nenhum smart cast em propriedade delegada; (c) nenhuma
> sobrecarga nova com mesma assinatura JVM (o `AFAnime` duplicado
> no grep são duas extensões diferentes, `toWork()` e
> `preferredTitle()`; o `details`/`popular`/`search`/`latest` do
> Sources.kt são os métodos das duas interfaces).
>
> **G. Por testar no celular (só lá dá):** tudo o que é runtime —
> o resolve do AnimeFire contra o site real (incl. Cloudflare),
> o HLS a tocar no ExoPlayer, o fallback WebView, a troca de
> variante, os controlos em tela cheia, as 7 telas v2, o texto
> escuro no tema escuro, o Wi-Fi a bloquear downloads e o "Último
> backup". O player do Animes Online continua como antes.

## Novidades da 1.3.4 (14/12/2026, tarde)

> Estado em 14/12/2026 (~15:14): **1.3.4 BUILD PASSOU — APK ENTREGUE**
> Run 101 (id 49367236027, commit 4c439c7, "STATUS build fix"):
> `completed` / `success` (~3m18s). APK baixada e verificada com
> androguard: package `com.multifontes.leitor`, versionName `1.3.4`,
> versionCode 8, assinatura SHA-256
> `B7731E4722A547BB5B8327159E7C2307BBA084C2AA548D49C1CEB1EAF9F7484F`
> (igual à keystore fixa), 23.885.395 bytes (~22,8 MB). Guardada em
> `~/workspace/leitor-1.3.4.apk` e entregue ao usuário às ~15:14.
> Nota: o download via nightly.link falhou (erro 500 persistente);
> o artefato foi baixado pelo navegador logado como hghit157 na
> página da run. Os 12 ficheiros subiram ao `hghit157/leitor-manga`
> às ~14:38 (102 commits, versionCode 8). O primeiro build sobre o
> estado completo falhou: run 49362498102, commit 24faa2f, passo
> "Build debug APK" (3m05s), "Upload APK" skipped. Anotação pública
> genérica ("Process completed with exit code 1."); o erro exato
> está no log completo, que exige login no GitHub — o navegador
> desta sessão não conseguiu entrar com o login salvo. Auditoria
> local aos ficheiros 1.3.4 não achou erro óbvio
> (Theme/SettingsStore/LibraryScreen/ DetailsScreen/WorkStore:
> referências conferidas). Próximo passo: ler o log com login
> (navegador do celular, já logado como hghit157) e corrigir o que
> ele apontar. Pedido pelo usuário depois de testar a 1.3.3, com um
> vídeo do Komikku Stable 1.14.2 como referência de layout e
> configurações. Queixa principal: as secções da Biblioteca
> ocupavam a tela quase toda antes da grade de mangás começar.
> Ideia marcada por ele no fim do vídeo (seta vermelha): os chips
> de género nos detalhes de um mangá.
>
> **Correção do build (14/12/2026, ~15:00 — SEM APK AINDA):** o log
> do Actions (run 49362498102, lido ao vivo pelo navegador) mostra
> exatamente 4 erros, todos em `LibraryScreen.kt`:
> `27:41 Unresolved reference 'stickyHeader'` (o import
> `androidx.compose.foundation.lazy.stickyHeader` não resolve no
> build do Actions) e `178:13`/`179:13`/`180:13` (`selectedGenre`,
> `filtersExpanded`, `savePrefs` usados no `LaunchedEffect
> (pendingGenre)` antes de serem declarados — em Kotlin a declaração
> local tem de vir antes do uso). Corrigido só em `LibraryScreen.kt`:
> (1) o `LaunchedEffect(pendingGenre)` inteiro foi movido para
> depois de `savePrefs()` (agora linhas 237–246; `selectedGenre` na
> 207, `filtersExpanded` na 212, `savePrefs()` na 222 — lógica
> interna intocada); (2) o `stickyHeader` do Histórico agrupado por
> dia virou `item` normal (linha ~522; o agrupamento "Hoje"/"Ontem"/
> data mantém-se, só se perde o cabeçalho "fixo" ao rolar — `item`
> já é usado no `HomeScreen.kt`, que tem build verde) e o import
> `stickyHeader` foi removido. Compile-check (kotlinc 2.4.21, com o
> classpath de sempre — `deps/*.jar`, `aar/classes.jar`,
> `deps-media3/*-classes.jar`, `room-stubs`): **2.984 erros contra
> 2.988 do pré-publicação — exatamente −4**, todos em cascata
> (Compose fora do classpath); `LibraryScreen.kt` 504 → 500; os 4
> erros-alvo desapareceram do log e nenhum erro novo apareceu nas
> regiões tocadas. Auditoria dos 3 padrões que já falharam o build:
> (a) `const val` só literais, nenhum adicionado; (b) nenhum smart
> cast em propriedade delegada nem `!!` novo (o bloco movido só lê
> `pendingGenre`, `val` local, e atribui); (c) nenhuma sobrecarga
> nova. **Ficheiros a republicar: SÓ 2** —
> `app/src/main/kotlin/com/multifontes/leitor/ui/screens/
> LibraryScreen.kt` + `STATUS.md` (os outros 10 ficheiros da 1.3.4
> já estão certos no repo; versionCode continua 8 / "1.3.4"; nada
> mais mexido — sem .webp, sem player, sem versionCode).
>
> **A. Categorias compactas na Biblioteca:** as categorias próprias
> passam a ser UMA linha de abas estilo Komikku
> (`ScrollableTabRow`, "Todas (272)", cada categoria com contagem,
> "Sem categoria (272)", rolagem horizontal, "+" para Gerir) e a
> ordenação + filtro de estado + géneros passam para uma secção
> "Filtros" recolhível (recolhida por defeito, estado guardado em
> `KEY_FILTERS_EXPANDED`), aberta pelo botão "Filtros" numa barra
> compacta (ordenação + Filtros + grade/lista). Antes da grade só
> ficam: título + contagem, chips Mangás|Animes, tabs
> Favoritos/Histórico, abas de categoria e a barra — 5 linhas
> compactas em vez da pilha de ~9 blocos (chips de categoria + Temas
> + grade Categorias de 3 linhas + ordenação + filtros). Nenhuma
> capacidade de filtro se perde (tipo, categoria própria, género,
> estado, ordenação) e as categorias em si não mudam (criar/renomear/
> apagar/atribuir iguais à 1.3.2).
>
> **B. Filtro invisível corrigido (achado no vídeo de teste da
> 1.3.3):** a biblioteca ficava em "10 a mostrar" sem nenhum chip
> marcado. Três redes de segurança: (1) os botões da grade
> "Categorias" mostram o estado selecionado (fundo
> `secondaryContainer`); (2) o género selecionado está sempre na
> lista — `displayGenres` acrescenta-o aos 12 mais frequentes quando
> ele cai fora (a lista muda à medida que o backfill preenche
> géneros); (3) a linha "Temas" rola até ao género selecionado
> quando o painel abre (`LazyListState.scrollToItem`) e o botão da
> barra mostra o filtro ativo ("Filtros · Ação"). O estado "filtro
> ativo sem nenhum chip marcado" é agora impossível.
>
> **C. Chips de género tocáveis nos detalhes:** os `AssistChip`s dos
> detalhes (antes com `onClick = {}`, sem ação) abrem a Biblioteca
> filtrada por esse género — gravam o género nas preferências da
> Biblioteca (`KEY_GENRE`, `KEY_FILTERS_EXPANDED = true`) e em
> `WorkStore.pendingLibraryGenre`; a LibraryScreen aplica-o por cima
> do estado restaurado (`LaunchedEffect`) e abre a secção de filtros.
> A linha de chips passa a ter rolagem horizontal e mostra todos os
> géneros (antes só os 5 primeiros).
>
> **D. Outras ideias do Komikku, só as baratas:** Histórico agrupado
> por dia ("Hoje", "Ontem" ou dd/MM/yyyy, `stickyHeader`); "Preto
> absoluto" nas configurações (`SettingsStore.pureBlack`, esquema
> escuro com fundo/superfícies a preto puro — nota: a imagem de
> fundo personalizada continua por cima quando definida, o véu fica
> mais escuro); espaço livre no aparelho em Ajustes → Downloads
> (`StatFs` na partição de dados). Avaliado e NÃO feito nesta versão
> (fica para a próxima): ecrã "Atualizações" (precisa de buscar a
> lista de capítulos de cada favorito e comparar com o último
> conhecido — infraestrutura nova); ano, títulos alternativos,
> avaliação e "Sugestões" nos detalhes (o modelo `Work` e as fontes
> não devolvem esses campos — precisa de trabalho na API de cada
> fonte); tema baseado na capa (precisa de Palette); "Somente
> disponíveis offline" (já coberto pelo filtro "Só baixados" da
> Biblioteca, sem precisar de configuração nova).
>
> **Sem migração de banco** (nenhuma coluna nova — a biblioteca,
> o progresso e o histórico sobrevivem como estão). **Player
> intocado** por decisão do usuário. Sem fontes novas, sem +18.
> `HomeScreen.kt:388` atualizado para "Versão 1.3.4".
>
> **Compile-check (kotlinc 2.4.21, `~/workspace/.compile-check/`):**
> todos os ficheiros Kotlin: **2.988 erros, todos em cascata**
> (AndroidX/Compose/Room/Coil fora do classpath — +133 face aos 2.855
> da 1.3.3, das novas telas: abas, barra, painel, `stickyHeader`,
> chips dos detalhes, interruptor e linha de armazenamento);
> **zero erros de sintaxe, zero erros nos símbolos novos**
> (`displayGenres`, `filtersExpanded`, `CategoryTabsRow`,
> `LibraryToolbar`, `LibraryFilterPanel`, `historyDayLabel`,
> `pendingLibraryGenre`, `openLibraryWithGenre`, `pureBlack`,
> `pureBlackScheme`, `setPureBlack`, `KEY_FILTERS_EXPANDED`) — as
> poucas menções a `filtersExpanded`/`pureBlack` no log são a mesma
> cascata que atinge os símbolos antigos (`selectedGenre`,
> `keepScreenOn`, `themeMode`, `collectAsState`) quando o Compose
> falta no classpath. `java.time` (Histórico) e `StatFs`
> (armazenamento) resolvem — 0 erros. Camada de dados (model + data
> + db, com stubs Room): **55 erros, zero no código novo** — todos
> gaps conhecidos do stub (`contentResolver`, `filesDir`,
> `applicationContext`, `MODE_PRIVATE`,
> `resources`/`setLocale`/`createConfigurationContext`,
> `Index`/`autoGenerate` do Room; os da SettingsStore são os mesmos
> da 1.3.0, só com as linhas deslocadas). **O check apanhou um erro
> real e foi corrigido:** `CategoryTabsRow` declarava
> `categoryCounts: Map<Long, Int>`, mas o valor é `Map<Long?, Int>`
> (`categoryId` é `Long?`) — mudado para `Map<Long?, Int>`,
> re-check sem esse erro (2.989 → 2.988). Auditoria dos 3 padrões
> que já falharam o build: (a) `const val` — só literais
> (`KEY_FILTERS_EXPANDED`, `KEY_PURE_BLACK`, resto igual); (b) smart
> cast em propriedades delegadas — nenhum: `selectedGenre` e
> `filtersExpanded` só são lidos para variáveis locais
> (`activeGenre`, `genre`) ou comparados, e não há `!!` novo;
> (c) sobrecarga por type erasure — nenhuma: cada função nova existe
> uma só vez (`CategoryTabsRow`, `CategoryTab`, `LibraryToolbar`,
> `LibraryFilterPanel`, `historyDayLabel`, `openLibraryWithGenre`,
> `pureBlackScheme`, `setPureBlack`). **Zero erros reais por
> resolver.**
> `.webp` intactos (`alice_full.webp` f71bff42…,
> `ic_launcher_foreground.webp` 1cdb6d2c…) e fora da lista de upload;
> zero referências novas a `com.videoplayer.arcplayer`; sem +18 em
> lado nenhum; nada apagado; `PlayerScreen.kt` intocado.

## Passo a passo para publicar a 1.3.4

1. Subir o projeto ao `hghit157/leitor-manga` pelo navegador do
   celular, logado, sem aprovações por arquivo — o mesmo caminho usado
   na 1.0.0–1.3.3 (o navegador do celular pode estar indisponível; na
   1.3.1 o upload correu pelo navegador na nuvem, Environment 1, já
   logado como hghit157 — também serve). **Lista COMPLETA da 1.3.4
   (12 ficheiros):**
   `ui/screens/LibraryScreen.kt` (abas de categoria estilo Komikku,
   barra compacta, secção "Filtros" recolhível, correção do filtro
   invisível — `displayGenres`, seleção visível na grade, rolagem da
   linha "Temas", rótulo "Filtros · Género" —, Histórico agrupado por
   dia, `KEY_FILTERS_EXPANDED`, `LIBRARY_PREFS`/`KEY_GENRE`
   públicos), `ui/screens/DetailsScreen.kt` (chips de género
   tocáveis → Biblioteca filtrada), `ui/nav/WorkStore.kt`
   (`pendingLibraryGenre`), `ui/screens/HomeScreen.kt` ("Versão
   1.3.4"), `data/settings/SettingsStore.kt` (`pureBlack`),
   `ui/theme/Theme.kt` (`pureBlackScheme`), `MainActivity.kt` (passa
   `pureBlack` ao tema), `ui/screens/SettingsScreen.kt` (interruptor
   "Preto absoluto" + espaço livre em Downloads),
   `data/Changelog.kt` (entrada 1.3.4), `app/build.gradle.kts`
   (versionCode 8, versionName "1.3.4"), `README.md`, `STATUS.md`.
   Os `.kt` ficam em `app/src/main/kotlin/com/multifontes/leitor/`;
   `build.gradle.kts` existe na raiz E em `app/` — são ficheiros
   diferentes, subir só o de `app/`.
   **NÃO subir** `res/drawable/*.webp` (capa e ícone novos do usuário
   já estão certos no repo), `.local/` (SDK montado à mão, 1,3 GB) nem
   `STATUS-1.2.0-fontes.md` / `STATUS-1.2.0-player.md` (relatórios
   locais de pesquisa, ficam fora do repo). Nada apagado, keystore e
   workflow intactos.
2. Esperar o Actions ("Build APK") e baixar o artefacto
   `leitor-debug-apk` (nightly.link:
   `https://nightly.link/hghit157/leitor-manga/workflows/build-apk.yml/main/leitor-debug-apk.zip`).
3. Verificar a APK antes de instalar: package
   `com.multifontes.leitor`, versionName 1.3.4, versionCode 8,
   assinatura com SHA-256 `B7731E47...F7484F` (a da keystore fixa — usar
   androguard `APK.get_certificates_der_v2()`, nunca um parser v2
   manual), tamanho plausível (~20–25 MB). Guardar em
   `~/workspace/leitor-1.3.4.apk`.
4. Instalar por cima da 1.3.3 (mesma assinatura, atualiza direto) e
   testar: (a) confirmar que a biblioteca sobreviveu à atualização —
   os 272 favoritos, o progresso e o histórico continuam lá (sem
   migração nesta versão, nada a perder); (b) abrir a Biblioteca →
   Favoritos: a grade de mangás começa logo abaixo do cabeçalho (só
   título + contagem, chips Mangás|Animes, tabs, abas de categoria e
   a barra) — a secção "Filtros" começa recolhida; (c) tocar numa aba
   de categoria — filtra; tocar no "+" — abre Gerir categorias;
   (d) tocar em "Filtros" — o painel abre com o filtro de estado e
   os géneros (Temas + grade Categorias); tocar outra vez — fecha;
   fechar e reabrir o app — o estado recolhido/expandido continua;
   (e) tocar num género na grade — a lista filtra, o botão da grade
   fica marcado E a barra mostra "Filtros · <género>"; tocar no mesmo
   género outra vez — volta a "Todos"; (f) abrir os detalhes de uma
   obra e tocar num chip de género — a Biblioteca abre filtrada por
   esse género com o painel expandido; (g) abrir a aba Histórico —
   agrupado por "Hoje"/"Ontem"/data; (h) Ajustes → ligar "Preto
   absoluto" — o fundo do tema escuro fica preto puro; (i) Ajustes →
   Downloads — aparece a linha do espaço livre no aparelho.
5. Avisar o usuário com a APK e os passos de teste. O Arc Player já
   não é usado nem mencionado (só fica o histórico no Changelog da
   1.2.0/1.3.0 e um comentário no PlayerScreen).

## Novidades da 1.3.3 (14/12/2026, tarde)

> Estado em 14/12/2026 (~12:45): **1.3.3 ENTREGUE** — publicada no
> repo (12 ficheiros, 6 commits), build do Actions passou (run
> 49337960250, commit 1edcfac), APK verificada e entregue ao usuário
> (`~/workspace/leitor-1.3.3.apk`, 22,8 MB, versionCode 7,
> versionName 1.3.3, assinatura B7731E47…F7484F, drawables conferidos
> dentro da APK: capa e ícone são a imagem nova do usuário).
> Item único, pedido pelo usuário depois de testar a 1.3.2: a
> **grade de géneros (Temas + Categorias) na Biblioteca, aba
> Favoritos**, espelhando a aba Anime — os 12 géneros mais frequentes
> dos favoritos do tipo selecionado (chips "Temas" + grade "Categorias"
> com os 9 primeiros, 3 por linha); tocar num género filtra a lista por
> baixo, tocar no género já selecionado volta a "Todos". O filtro por
> género é persistido (`KEY_GENRE`, SharedPreferences da Biblioteca) e
> combina com Mangás/Animes, a categoria própria, o filtro e a
> ordenação. A grade só aparece quando já há géneros guardados e não
> encolhe quando se escolhe um género (é calculada a partir dos
> favoritos do tipo, antes do filtro por género).
>
> **Fonte dos géneros — opção (a), coluna nova no banco:** os géneros
> ficam guardados em `favorites.genres` (TEXT, nomes separados por
> U+001F) porque o backup .tachibk não os guarda e ir à rede de cada
> vez que a Biblioteca abre seria lento e gastaria dados; guardar no
> banco também deixa a grade funcionar offline e sem esperar. As
> alternativas (buscar os géneros na hora, ou guardar só em memória)
> foram descartadas por isso.
> **Migração v5→v6** (`MIGRATION_5_6`): `ALTER TABLE favorites ADD
> COLUMN genres TEXT NOT NULL DEFAULT ''` — sem perda: os 261 favoritos
> do backup nascem com a coluna vazia e vão sendo preenchidos.
> Preenchimento em 3 momentos: (1) ao favoritar, com os géneros que a
> lista já traz (`toggleFavorite`); (2) ao abrir os detalhes, com os
> géneros reais da fonte (`updateFavoriteDetails`, via
> `DetailsScreen` que passa `fullWork.genres`); (3) em segundo plano na
> Biblioteca (`LibraryGenreViewModel.backfillGenres`: até 50 favoritos
> de mangá sem géneros por sessão, um de cada vez, 300 ms de pausa,
> via `details()` da fonte — a mesma chamada da DetailsScreen).
> Animes e GoldenManga ficam fora do preenchimento em segundo plano
> (o details() de anime precisa do detailUrl, que o favorito não
> guarda; a GoldenManga está morta); os animes ganham géneros ao serem
> favoritados a partir das listas. **Nunca apaga géneros com lista
> vazia** — o UPDATE do DAO só grava quando a lista não está vazia e
> o repositório também ignora listas vazias.
>
> **Build local NÃO funciona nesta sandbox** (o Gradle não corre: o
> daemon falha no loopback e o sdkmanager não atravessa o proxy; o SDK
> montado à mão em `~/workspace/leitor-manga/.local/`, 1,3 GB, fica
> fora da lista de upload e não se apaga). **A validação real do build
> é o GitHub Actions**, como nas versões anteriores.
> **Compile-check (kotlinc 2.4.21, `~/workspace/.compile-check/`):**
> todos os 47 ficheiros Kotlin: **2.855 erros, todos em cascata**
> (AndroidX/Compose/Room/Coil fora do classpath — +44 face aos 2.811
> da 1.3.2, só da UI nova da grade: LazyRow, OutlinedButton,
> LaunchedEffect, ViewModel e amigos por resolver); **zero erros de
> sintaxe, zero erros nos símbolos novos** (`genres`,
> `GENRE_SEPARATOR`, `toGenreString`/`toGenreList`/`genreList`,
> `MIGRATION_5_6`, `updateFavoriteGenres`, `LibraryGenreViewModel`,
> `KEY_GENRE`, `filterGenre`, `libraryGenres`). Camada de dados
> (model + data + db, com stubs Room): **8 erros, todos gaps
> conhecidos do stub** — os 2 do `android-stub.jar`
> (SettingsStore 120–121) + 6 do stub Room mínimo (`Index` e
> `autoGenerate` não existem no stub; o Room real tem-nos). Auditoria
> dos 3 padrões que já falharam o build: (a) `const val` — só
> inicializadores constantes (`GENRE_SEPARATOR = "\u001f"`, resto
> literais; nenhum `.trimIndent()`); (b) smart cast em propriedades
> delegadas — nenhum: `selectedGenre` só é lido/passado como
> argumento e os `?.let` existentes cobrem os diálogos; (c) sobrecarga
> por type erasure — nenhuma: as funções novas têm nomes distintos e
> `updateFavoriteGenres` só existe uma vez por classe (DAO vs
> repositório, classes diferentes). **Zero erros reais encontrados —
> nada corrigido no código.**
> `.webp` intactos (`alice_full.webp` f71bff42…, `ic_launcher_foreground.webp`
> 1cdb6d2c…) e fora da lista de upload; zero referências a
> `com.videoplayer.arcplayer` fora de comentários intencionais
> (histórico do Changelog 1.2.0/1.3.1 + comentário no PlayerScreen);
> sem +18 em lado nenhum (só as menções intencionais à decisão do
> usuário); nada apagado; `PlayerScreen.kt` intocado (923 linhas,
> sondas da 1.3.2 intactas).

## Passo a passo para publicar a 1.3.3

1. Subir o projeto ao `hghit157/leitor-manga` pelo navegador do
   celular, logado, sem aprovações por arquivo — o mesmo caminho usado
   na 1.0.0–1.3.2 (o navegador do celular pode estar indisponível; na
   1.3.1 o upload correu pelo navegador na nuvem, Environment 1, já
   logado como hghit157 — também serve). **Lista COMPLETA da 1.3.3
   (11 ficheiros):**
   `db/Entities.kt` (coluna `genres` + `GENRE_SEPARATOR` +
   `toGenreString`/`toGenreList`/`genreList`), `db/AppDatabase.kt`
   (banco v6 + `MIGRATION_5_6`), `db/DatabaseProvider.kt`
   (regista `MIGRATION_5_6`), `db/LibraryDao.kt`
   (`updateFavoriteGenres`), `data/repo/LibraryRepository.kt`
   (géneros no `toggleFavorite`/`updateFavoriteDetails` +
   `updateFavoriteGenres`), `ui/screens/DetailsScreen.kt` (só passa
   `fullWork.genres` ao `updateFavoriteDetails`),
   `ui/screens/LibraryScreen.kt` (grade Temas/Categorias, filtro
   `KEY_GENRE`, `filterGenre`, `libraryGenres`,
   `LibraryGenreViewModel`), `data/Changelog.kt` (entrada 1.3.3),
   `app/build.gradle.kts` (versionCode 7, versionName "1.3.3"),
   `README.md`, `STATUS.md`. Os `.kt` ficam em
   `app/src/main/kotlin/com/multifontes/leitor/`; `build.gradle.kts`
   existe na raiz E em `app/` — são ficheiros diferentes, subir só o
   de `app/`.
   **NÃO subir** `res/drawable/*.webp` (capa e ícone novos do usuário
   já estão certos no repo), `.local/` (SDK montado à mão, 1,3 GB) nem
   `STATUS-1.2.0-fontes.md` / `STATUS-1.2.0-player.md` (relatórios
   locais de pesquisa, ficam fora do repo). Nada apagado, keystore e
   workflow intactos.
2. Esperar o Actions ("Build APK") e baixar o artefacto
   `leitor-debug-apk` (nightly.link:
   `https://nightly.link/hghit157/leitor-manga/workflows/build-apk.yml/main/leitor-debug-apk.zip`).
3. Verificar a APK antes de instalar: package
   `com.multifontes.leitor`, versionName 1.3.3, versionCode 7,
   assinatura com SHA-256 `B7731E47...F7484F` (a da keystore fixa — usar
   androguard `APK.get_certificates_der_v2()`, nunca um parser v2
   manual), tamanho plausível (~20–25 MB). Guardar em
   `~/workspace/leitor-1.3.3.apk`.
4. Instalar por cima da 1.3.2 (mesma assinatura, atualiza direto) e
   testar: (a) confirmar que a biblioteca sobreviveu à atualização —
   os 261 favoritos, o progresso e o histórico continuam lá (migração
   v5→v6 sem perda); (b) abrir a Biblioteca → Favoritos: na 1.ª
   abertura a grade "Temas"/"Categorias" pode estar vazia (os
   favoritos do backup nascem sem géneros) e vai enchendo sozinha a
   cada abertura, sem tocar em nada; (c) tocar num género — a lista
   filtra só pelas obras com esse género; tocar no mesmo género outra
   vez — volta a "Todos"; (d) combinar o género com uma categoria
   própria e com outro filtro (ex.: "Não lidas") e com a ordenação —
   tudo combina; (e) fechar o app por completo e reabrir — o género
   selecionado continua (persistido); (f) abrir os detalhes de uma
   obra e voltar — os géneros dela já ficam guardados e a grade cresce.
5. Avisar o usuário com a APK e os passos de teste. O Arc Player já
   não é usado nem mencionado (só fica o histórico no Changelog da
   1.2.0/1.3.0 e um comentário no PlayerScreen).

> Estado em 14/12/2026 (~11:19): **1.3.2 ENTREGUE** — publicada no
> repo (16 ficheiros, 9 commits + correção de compilação em
> PlayerScreen.kt, commit a7aaa01), build do Actions passou (run #81,
> commit a7aaa01, 3m 39s), APK verificada e entregue ao usuário
> (`~/workspace/leitor-1.3.2.apk`, 22,8 MB, versionCode 6,
> versionName 1.3.2, assinatura B7731E47…F7484F, drawables conferidos
> dentro da APK: capa e ícone são a imagem nova do usuário).
> Revisão pedida pelo usuário após testar a 1.3.1, 5 achados, todos
> corrigidos: (1) player do app — a captura da 1.3.1 era fraca (só
> shouldInterceptRequest + `<video>`; o host carrega o stream por
> JS/blob/MSE, o primeiro .mp4/.m3u8 envenenava o stream, faltavam os
> cookies do host do player e o mimeType) — agora sondas JS repetidas
> (vídeo, performance resources, HTML), classificação do link, cookies
> dos dois hosts + Referer/Origin, mimeType explícito (HLS/DASH/MP4/
> WebM) com 2ª tentativa como HLS, erro real visível, e sem stream
> detetável o player do app nem aparece (fica o do site); (2) imagem
> de fundo — o Scaffold opaco do NavGraph tapava a imagem em todas
> as telas — agora fundo transparente, releitura na hora de escolher,
> pré-visualização e erro visível; (3) categorias editáveis na
> Biblioteca (criar/renomear/apagar, atribuir com toque longo,
> "Sem categoria" por defeito); (4) selo do capítulo por cima da capa
> ("Cap. 52" / "Ep. 12" se já leu, "352 caps" se não); (5) total da
> biblioteca sempre no cabeçalho ("272 obras") + contagens nos chips.
> Banco v4→v5 (tabela `categories` + `favorites.categoryId`). O
> primeiro build da 1.3.2 falhou (run #80) por um const val com
> .trimIndent() em PlayerScreen.kt (linha 165) — corrigido para val.
> A 1.3.1 foi entregue ao usuário às ~10:41 de hoje
> (`~/workspace/leitor-1.3.1.apk`, run #71).
> (`~/workspace/leitor-1.3.2.apk`). Compile-check: 2.811 erros, todos
> em cascata (2.618 na 1.3.1), 0 de sintaxe, 0 smart cast, 0 em
> símbolos novos; 3 erros reais apanhados e corrigidos na integração
> (import de CategoryEntity em falta no LibraryRepository + 2 smart
> casts em PlayerScreen, mesmo padrão da 1.3.0); `setMediaItem`
> confirmado por javap (Player.setMediaItem existe na Media3 1.6.1 —
> o erro no check é cascata do `remember` fora do classpath).
>
> Diagnóstico do player (1.3.1, confirmado no código): o WebView não
> tinha `mixedContentMode` (defeito bloqueia HTTP dentro de HTTPS em
> silêncio), nem cookies de terceiros, nem `databaseEnabled`; o
> `shouldOverrideUrlLoading` engolia todas as navegações. Hipótese não
> testável da VM: Cloudflare a desafiar o WebView no anidrive/animesonline
> (403 daqui). O ExoPlayer usa o stream capturado (.m3u8/.mp4) com o
> mesmo User-Agent + Referer + cookies do WebView; se falhar, volta ao
> player do site. `AndroidManifest.xml` ganhou
> `usesCleartextTraffic="true"` (o stream pode vir por HTTP).
> Media3 1.6.1 confirmada ao vivo no Google Maven. Compile-check:
> 2.618 erros, todos em cascata (2.494 na 1.3.0), 0 de sintaxe, 0 em
> símbolos Media3; gaps do stub: SettingsStore 120–121,
> mixedContentMode, setAcceptThirdPartyCookies. Sem migração de banco
> (continua v4): a separação usa o campo `source` que já existia.
>
> Tentativa de upload às 08:14 (sessão privada da manhã) FALHOU sem
> enviar nada: o navegador dessa sessão estava em modo só de leitura,
> sem permissão de escrita, e o GitHub nem estava logado lá. Não
> repetir por esse caminho — o upload tem de correr no chat principal,
> onde o navegador do celular tem escrita e login. Plano pronto: 16
> ficheiros, pasta por pasta, commit "Leitor 1.2.0: Arc Player +
> tracker de anime", e depois esperar o Actions.
>
> Capa nova (14/12/2026 às 08:15): o usuário mandou uma imagem nova
> (personagem de cabelo laranja com máscara preta) e pediu para usar
> como capa do app — a da Alice "ficou muito simples". O ficheiro
> `res/drawable/alice_full.webp` foi substituído pela imagem dele
> (736×1313, WebP). Às 08:20 ele pediu o ícone também: o
> `ic_launcher_foreground.webp` agora é um recorte quadrado da mesma
> imagem (rosto + ombros, 432×432), no lugar do recorte da Alice.

## Novidades da 1.3.0 (14/12/2026, manhã)

O usuário testou a 1.2.0 no celular e achou 3 bugs (prints 09:02):
player com 404 nginx, detalhes do Warble com "Nenhum capítulo
encontrado", biblioteca com capas em branco. Investigando, o bug dos
capítulos era SISTÊMICO: TODOS os favoritos vindos do backup davam
"Nenhum capítulo encontrado", não só o Warble.

### Bug sistêmico dos ids — CAUSA E CORREÇÃO (prioridade máxima)
- **Causa:** o `BackupManager.importTachibk` guardava `Work(id =
  work.url)` — o caminho do site no backup — mas cada `details()`
  espera o id próprio da API. MangaFlix: `/br/manga/<hex>` vs
  `/mangas/<hex>` (404); Manhastro: `/manga/<num>` vs
  `/dados?manga_id=<num>` (devolvia OUTRA obra errada e 404 nos
  capítulos); Vegitoons: `/obra/<num>` vs `/obras/<num>` (404);
  MangaFire: `/manga/<slug>.<hid>` e `/title/<hid>-<slug>` vs
  `/titles/<hid>`; Império: `/obra/<num>?slug=...` e `/manga/<slug>/`
  (sem id numérico — 11 obras) vs `/obras/<num>`.
- **Correção, dois lados** (`data/api/WorkIdNormalizer.kt` novo):
  (a) na importação o id já nasce o da API e `detailUrl` guarda o
  caminho do backup; (b) nos favoritos JÁ importados (272 obras) a
  normalização acontece só no momento da chamada
  (`DetailsScreen.load()` normaliza para a API e repõe o id guardado
  na UI) — as chaves `"FONTE:id"` NÃO mudam, sem migração e sem
  duplicar favoritos. Formato desconhecido devolve o valor intacto,
  nunca inventa id. Manhastro e Império ganharam fallback por busca de
  título quando o id é slug (best-effort, 1º resultado).
- **Verificação ao vivo (VM, 14/12):** MangaFlix Warble `6514455a...`
  → 18 caps; Manhastro `24538` → 352 caps, `21171` → 23 caps; Vegitoons
  `5281` → 110 caps; MangaFire `kkq84` → 79 caps pt-br; Império `1491`
  → 127 caps. Lógica validada por porte em Python contra as 272 obras
  do backup limpo + 365 do 09-27.
- **Capas em branco:** só o Império — 11 capas no domínio antigo
  `imperiodabritannia.com` (morto); 261 das 272 capas do backup limpo
  devolvem 200 e passam como estão. `normalizeCoverUrl()` descarta as
  do domínio morto na importação; a capa certa vem da API quando a obra
  é aberta e agora é persistida no favorito (`LibraryDao`
  `updateFavoriteCover`, só quando a guardada está vazia).

### GoldenManga — site MORTO (a 1.2.0 estava certa)
- Verificado ao vivo de novo em 14/12 por três vias: `goldenmanga.top`
  devolve 200 mas é página de domínio à venda (abovedomains.com);
  `goldenmangas.online` sem DNS; `goldenmangas.top` parking;
  `goldenmangas.com` "data has been migrated". O id
  6858719406079923084 foi confirmado no código da extensão oficial
  antiga (commit 14/04/2021, baseUrl `goldenmangas.top`) — não está no
  índice Keiyoushi atual.
- **Cliente implementado mesmo assim** (`data/api/GoldenMangaApi.kt`,
  418 linhas, portado da extensão oficial, parsing por regex — o
  projeto não tem Jsoup): popular/últimos/busca/detalhe/capítulos/
  páginas, rate limit 1 req/s, e `checkNotParked()` que lança erro
  claro ("site fora do ar — domínio à venda") em vez de lista vazia.
  Testado OFFLINE com espelho em Python dos regexes + dados reais do
  Warble no backup (53 capítulos 0–52 OK). Se o site voltar noutro
  domínio, basta trocar o `baseUrl`.
- **O Warble do usuário é o da GoldenManga** (53 capítulos, lido até o
  52) — e o site morreu, por isso NÃO há como listar nem ler os
  capítulos dele hoje: as imagens também estavam no domínio morto. O
  app agora mostra "site fora do ar" em vez de "Nenhum capítulo
  encontrado." (há uma segunda Warble no backup, da MangaFlix, com 18
  caps — essa funciona depois da correção dos ids). Segundo id
  GoldenManga `7352666952210577708` (35 obras `/mangabr/`): não é o id
  da extensão oficial — fora, por resolver noutro lado.

### Player 404 (`PlayerScreen.kt`, 406 → 549 linhas)
- O `onReceivedError` antigo só cobre falha de rede; um 404 HTTP cai
  no `onReceivedHttpError`, que não existia — por isso o player ficava
  parado. Agora: deteta 404/outros erros HTTP só do frame principal;
  quando o `embedUrl` falha, carrega o `pageUrl` automaticamente
  (máximo 1 fallback); se falhar também, mostra painel de erro com o
  código ("Erro 404"), "Tentar de novo" e "Abrir no navegador".
  `shouldInterceptRequest` (captura do stream) e o botão "Assistir no
  Arc Player" intactos. Não dá para testar da VM (Cloudflare 403) — só
  no celular.

### Contagem de capítulos + banco v4
- Cartões da Biblioteca mostram "N caps." (`FavoriteCard`); detalhes
  mostram "53 capítulos · 12 não lidos" / "Em dia" (via lista buscada)
  e episódios "N episódios".
- **Banco v3 → v4** (`MIGRATION_3_4`): `favorites.totalChapters`
  (nasce 0 = desconhecido). Preenchido na importação
  (`TachibkWork.totalChapters`) e quando a obra é aberta nos detalhes
  (`updateFavoriteDetails`); a capa também é preenchida aí quando a
  guardada está vazia. `Work.totalChapters` (default 0) e
  `LibraryRepository.toggleFavorite` mapeiam o campo.
- **Vazio × erro nos detalhes** (modelo do Komikku): `DetailsUiState`
  ganhou `chaptersError`/`episodesError`. Falha de rede/fonte morta
  mostra a mensagem + "Tentar de novo"; "Nenhum capítulo encontrado."
  só aparece quando o carregamento teve sucesso e a lista veio vazia.
  Antes, o erro era engolido quando a obra já estava carregada — a
  mesma frase para falha de rede, fonte morta e obra sem capítulos.

### Re-checagem de fontes (ao vivo, 14/12 — nenhuma implementada)
| Fonte | Veredicto | Obras no backup |
|---|---|---|
| Roxinha | FORA — WAF 403 + login | 57 |
| Verdinha | FORA — login + VIP p/ capítulos | 39 |
| Nexus Toons | FORA — Cloudflare + detalhe cifrado | 28 |
| SlimeRead (id 8209406708962970454) | FORA — site em pré-lançamento, sem leitura | 103 |
| MangaBR (id 7274686836824763801) | FORA — morta (parking) | 92 |
| HentaiHere (id 7266624490370375187) | FORA — tecnicamente viável, mas +18 (decisão do usuário) | 124 |
| Manga Livre / ToonLivre | MORTAS (só registo) | 67 |

### Sem +18 — decisão do usuário
- O "H" foi erro de transcrição de áudio: ele disse "mangá" e a
  transcrição entendeu "H" ("quero +18 nn"). NENHUMA fonte +18 na
  1.3.0: E-Hentai e os clusters `/en/comic/`, `/albums/`, `/gallery/`
  ficam fora; os dois ficheiros que o worker de fontes H chegou a criar
  (`HentaiHereApi.kt`, `HentaiHereDto.kt`) foram apagados e não há
  nenhuma referência a +18 no código. As entradas H do backup continuam
  fora do app — comportamento certo, não bug. Registado em MEMORY.md.

### Komikku destrinchado (só leitura, `~/workspace/komikku-inspect/`)
- Modelo comparado: o Leitor não tinha estado por capítulo
  (`read`/`bookmark`/`lastPageRead` por capítulo), histórico por
  capítulo nem `scanlator`/`sourceOrder` — o maior gap é a tabela de
  estado por capítulo (NÃO implementada na 1.3.0; fica para depois).
- O ponto aplicado na 1.3.0: o Komikku separa erro de lista vazia
  (cache em BD + erro à parte) — o Leitor copiou a separação nos
  detalhes (ver acima). O Komikku NÃO guarda total de capítulos por
  obra — calcula por agregado; o Leitor guarda `totalChapters` no
  favorito, que é suficiente para os cartões.
- Leitor: retry por página e preload ficaram como ideias para depois
  (não entraram na 1.3.0).

### Importador — 499 obras
- Re-teste com o backup real (`komikku_2026-09-27.tachibk`, 2.664
  entradas): **499 importáveis** (MangaFlix 187, GoldenManga 134,
  Manhastro 74, Vegitoons 64, MangaFire 25, Império 15), 2.165 fora.
  Soma dos capítulos das importáveis: 76.335; nenhuma com 0 capítulos.
  Baseline 1.2.0: 365.

### Compile-check da 1.3.0 (kotlinc 2.4.21)
- Camada de dados completa (model + dto + api + settings + backup +
  repo + downloads + db, com stubs Room em
  `~/workspace/.compile-check/`): **só os 2 erros conhecidos do
  `android-stub.jar`** (`SettingsStore.kt:120-121`, APIs reais do
  Android). Zero erros no código novo.
- Todos os ficheiros Kotlin: 2.494 erros, todos em cascata de
  AndroidX/Compose/Room/Coil fora do classpath (2.411 na 1.2.0; +83
  dos ficheiros novos) — zero erros de sintaxe, zero erros reais no
  código novo (verificado linha a linha nas regiões novas).
- `.webp` da capa e do ícone NÃO mexidos (hashes `f71bff42...` e
  `1cdb6d2c...` — imagens novas do usuário) e NÃO entram na lista de
  upload (já estão certos no repo).

## Novidades da 1.2.0 (14/12/2026, manhã)

### Teste de extração do vídeo — RESULTADO (o ponto de risco)

Testado ao vivo em 14/12/2026 com o episódio real 62512
("Kimi no Koto ga Daidaidaidaidaisuki na 100-nin no Kanojo 3 Dublado
Episódio 3"):

- O post do episódio na WP REST (`/wp-json/wp/v2/posts/62512`,
  `content.rendered` vazio) guarda o player em
  `meta_box.ero_embed`:
  `[prime id='https://anidrive.click/token/t1zaw747sap7w48?prime']` e
  `[embed id='https://anidrive.click/token/t1zaw747sap7w48']`.
- Ou seja: **o embed é uma página do host anidrive.click
  (`/token/<token>`), não um ficheiro de vídeo.** Não há API pública
  do host para resolver o token num link direto; a página devolve 403
  a crawlers (Cloudflare) e o stream (.m3u8/.mp4) só aparece em
  runtime, dentro do player em JavaScript. Não há link direto
  estático para extrair — e nenhum foi inventado.
- Solução implementada (honesta): o app busca o `ero_embed` pela REST,
  abre a página do player do host direto no WebView (sem passar pela
  página do episódio, que às vezes nem carrega; se falhar, volta para
  a página do episódio) e **captura o stream em runtime** via
  `WebViewClient.shouldInterceptRequest` (qualquer requisição
  .m3u8/.mp4) + sonda a `<video>` no documento principal. Quando há
  link real, aparece o botão **"Assistir no Arc Player"** (ACTION_VIEW,
  `video/*`, package `com.videoplayer.arcplayer`; sem o Arc instalado,
  abre o seletor de players; sem player nenhum, Toast). **Sem stream
  detetado, o botão nem aparece e o WebView continua como antes.**
  O link pode ser assinado e expirar — é capturado na hora, por
  episódio. Não testado em runtime (só no celular do usuário dá para
  confirmar se o host serve o .m3u8 e se o Arc abre).

### Player (PlayerScreen.kt)

- Carrega `episode.embedUrl` (página do player) quando há embed, senão
  `pageUrl` como antes; `onReceivedError` na página principal volta
  para `pageUrl` (uma vez).
- Interceção do stream + botão Arc Player (acima). Grava o episódio
  assistido ao abrir (alimenta o tracker).
- Limite: se o host usar blob URL sem requisição .m3u8/.mp4 visível, ou
  DRM, o botão não aparece — o WebView continua a única opção.

### Layout estilo anime.com (aba Anime)

- **Tracker "Meus animes"**: cartões com capa, título, "EP x/y" e
  botões −/+ do episódio assistido (guarda no Room, chave única
  `"$workKey:ep"`); tocar abre os Detalhes. O progresso é gravado ao
  abrir um episódio no player e pelos botões +/−.
- **Chips de tema/género** (LazyRow com FilterChip) e **grade de
  categorias** (3 colunas, 9 géneros mais frequentes) — só géneros
  reais das obras carregadas; tocar filtra as listas "Em alta" e
  "Atualizados". Sem faixa "Airing this week": a API não devolve
  calendário de estreias, não foi inventado.
- Detalhes do anime: "Assistido até o ep. N" + botão "Continuar —
  Ep. N" que abre o player no episódio certo. "Continuar lendo" da
  Home agora mostra "Episódio N de M" para anime.

### Banco de dados v2 (migração sem perda)

- `history.detailUrl` (novo): a URL da página de detalhes, para o
  tracker e o "Continuar lendo" reabrirem a obra. `MIGRATION_1_2`
  (`ALTER TABLE history ADD COLUMN detailUrl TEXT NOT NULL DEFAULT ''`),
  registada no DatabaseProvider. Sem isto a 1.1.0 apagaria a biblioteca
  ao subir de versão (fallbackToDestructiveMigration).
- `BackupHistory.detailUrl` no JSON de backup (default `""`: backups
  da 1.1.0 continuam a ler).

### Ficheiros alterados na 1.2.0 (13)

`data/dto/AnimesOnlineDto.kt` (ero_embed), `data/api/AnimesOnlineApi.kt`
(busca ero_embed + extractEmbedUrl), `model/Models.kt`
(Episode.embedUrl), `data/repo/LibraryRepository.kt`
(saveEpisodeProgress/setEpisodeNumber + detailUrl no histórico),
`db/Entities.kt` (HistoryEntity.detailUrl), `db/AppDatabase.kt`
(v2 + MIGRATION_1_2), `db/DatabaseProvider.kt` (addMigrations),
`data/backup/BackupManager.kt` (detailUrl no JSON),
`ui/screens/PlayerScreen.kt` (Arc Player + interceção + progresso),
`ui/screens/AnimeScreen.kt` (tracker + chips + grade),
`ui/screens/DetailsScreen.kt` (progresso de anime),
`ui/screens/HomeScreen.kt` (versão + ContinueCard de anime),
`ui/nav/NavGraph.kt` (repository no Anime/Player),
`app/build.gradle.kts` (versionCode 3, versionName "1.2.0"),
`README.md`, `STATUS.md`. Keystore e workflow NÃO mexidos.

### Compile-check local (1.2.0)

- Camada de dados completa (model + dto + api + repo + settings +
  backup + db, com stubs mínimos do Room): **só os 2 erros conhecidos
  do `android-stub.jar`** (SettingsStore setLocale /
  createConfigurationContext — APIs reais do Android, iguais aos da
  1.1.0). Zero erros no código novo (migração, repositório, API,
  BackupManager).
- UI (Compose) não dá para verificar local — o primeiro build real é
  no GitHub Actions, depois da publicação.

### Resto da 1.2.0 — contagem, Novidades, fontes novas, downloads
(adicionado pelo coordenador, sem tocar na secção acima)

- **Contagem na Biblioteca** (`LibraryScreen.kt`): cabeçalho com "261
  obras" (singular "1 obra"); com filtro ativo mostra "X de 261 obras";
  na aba Histórico mostra "N itens no histórico".
- **Secção "Novidades"** (`data/Changelog.kt` novo + `SettingsScreen.kt`,
  no fim dos Ajustes): lista expansível por versão (1.2.0 aberta, as
  antigas fechadas), em português simples. A entrada da 1.2.0 já está
  completa: 3 fontes novas, importação com 365 obras, botão do Arc
  Player, downloads offline, tracker de anime, contagem e Novidades.
- **3 fontes novas de mangá** (verificação ao vivo em
  `STATUS-1.2.0-fontes.md`, local, não vai para o repo): **Vegitoons**
  (API `api.vegitoons.black`, sem login; detalhe traz capítulos; VIP
  dá erro claro), **Império da Britânia** (API MangoTheme; token
  `X-API-Token` extraído em runtime do chunk `env-*.js` da home, cache
  10 min, refresh em 401/403; `X-Noencryptionbritta: 1`; capítulos
  decimais como texto; paywall dá erro claro) e **MangaFire** (API
  `mangafire.to/api`; parâmetro `vrf` anti-bot portado do oficial
  `VrfSigner.kt`, testado: mesmo `vrf` que a reprodução em Python e
  HTTP 200 ao vivo; só pt-br; duplicados preferem o oficial). Ficheiros:
  `VegitoonsApi.kt` + `VegitoonsDto.kt`, `ImperioBritanniaApi.kt` +
  `ImperioDto.kt`, `MangaFireApi.kt` + `MangaFireDto.kt` +
  `VrfSigner.kt`; `SourceId` ganhou `VEGITOONS`, `IMPERIO_BRITANNIA`,
  `MANGAFIRE`; `Sources.mangaSources` com as 5 fontes; busca "Todas"
  apanha-as automaticamente; filtros por fonte novos na
  `SearchScreen.kt` (Vegitoons, Império, MangaFire).
- **Importador .tachibk** (`TachibkImporter.kt`): ids novos
  (Vegitoons 7104462396017692362, Império 7355004027880350247,
  MangaFire 7842137233968841729) + correção de um bug pré-existente
  (as 5 categorias vêm DEPOIS das 2.664 obras no ficheiro, por isso
  `categories` vinha sempre vazio — agora duas passagens). Teste com o
  backup real: **261 → 365 importáveis (+104)**, lendo 75 → 100 (+25).
  `BackupManager.kt` ganhou o mapeamento dos 3 ids (sem isto as obras
  novas eram parseadas mas descartadas).
- **Fontes fora da 1.2.0** (documentado, não implementado): Roxinha
  (leitura exige login via WebView + ticket), Verdinha (capítulos
  exigem login + VIP pago), Nexus Toons (duvidosa: detalhe cifrado
  `{d, v}`, `/api/read/{id}` sem confirmação — o `NexusDecrypt` não
  foi portado), GoldenManga BR (site morto, domínio à venda), Manga
  Livre (morta, site fechou).
- **Downloads offline** (`data/downloads/DownloadManager.kt` novo;
  `db` v3 com `MIGRATION_2_3` + tabela `downloads`; `MIGRATION_1_2`
  mantida): imagens em `files/downloads/<fonte>/<obraId>/<capituloId>/`
  (grava em pasta `.tmp` e só move no fim), botão por capítulo e
  "Baixar todos" nos Detalhes, selo "Baixado", leitor offline-first
  (disco primeiro, rede quando não há), gestão em Ajustes → Downloads
  (espaço ocupado, apagar por obra/tudo), filtro "Só baixados" na
  Biblioteca. Sem WorkManager (coroutine na tela de detalhes — pára se
  o app fechar, retoma com um toque); capítulos de novel sem imagens
  não dão para baixar.
- **Correções de integração** (o build falharia sem elas): `when`
  exaustivo em `ReaderScreen.kt`, `DownloadManager.kt` e
  `BackupManager.kt` ganhou os 3 ramos das fontes novas; mais um `when`
  em `DetailsScreen.kt` (tinha `else -> mangaFlix`, que mandava obras
  das fontes novas para a API errada).
- **CORREÇÃO — imagens da capa e do ícone (pedido do usuário, NÃO
  erro)**: às 08:15 e 08:20 de 14/12 o usuário pediu ele mesmo para
  trocar a capa e o ícone do app pela imagem nova (personagem de
  cabelo laranja com máscara preta), porque a da Alice "ficou muito
  simples". O coordenador da 1.2.0 interpretou a troca como erro e
  repôs as imagens da Alice a partir da APK 1.1.0 — essa reposição
  estava errada e foi desfeita pelo agente principal às 08:40: os
  ficheiros `res/drawable/alice_full.webp` (SHA-256 `f71bff42...`) e
  `res/drawable/ic_launcher_foreground.webp` (SHA-256 `1cdb6d2c...`)
  são a imagem nova do usuário e **ENTRAM na lista de upload da
  1.2.0**.
- **Compile-check final da 1.2.0** (coordenador, kotlinc 2.4.21):
  camada de dados completa (model + dto + api + settings + backup +
  repo + downloads + db, com stubs Room em
  `~/workspace/.compile-check/room-stubs/`): **só os 2 erros conhecidos
  do `android-stub.jar`** (SettingsStore 120–121). Todos os 45
  ficheiros Kotlin: 2.411 erros, todos em cascata de AndroidX/Compose/
  Room/Coil/`R` fora do classpath (2.282 "unresolved reference"; o
  resto é inferência de tipo a jusante) — zero erros de sintaxe, zero
  erros nos símbolos novos.

## O que é

## O que é

App Android próprio para ler mangá/manhwa e assistir anime, independente do
Komikku. Fontes já verificadas ao vivo no projeto da extensão
(`~/workspace/manga-extensao-komikku/`):

- **MangaFlix** — API oficial `https://api.mangaflix.net/v1` (a fonte que ele
  mais lê: 58 obras na lista "lendo").
- **Manhastro** — API própria `https://api.manhastro.net` (17 obras; "O Gamer",
  515 capítulos).
- **Animes Online** — WP REST `https://animesonline.io/wp-json/wp/v2`, só
  listagem + player em WebView com a página do episódio (o vídeo toca no
  embed do site; nada de mp4 extraído).

Nada é baixado nem rehospedado: o app busca tudo em runtime das APIs, como
a extensão. Biblioteca local em Room (favoritos, progresso de leitura,
histórico).

## Novidades da 1.1.0 (pedidas pelo usuário em 14/12/2026 às 07:21)

O player não carregava no teste dele ("ficou quase perfeito"), então a
base agora é a 1.1.0 com:

1. **Tela de configurações** (aba "Ajustes" na bottom nav, 5 itens):
   tema escuro/claro/sistema, cor de destaque (violeta, rosa,
   verde-água, âmbar), idioma PT/EN, layout de leitura (vertical ou
   paginado), direção de leitura (LTR ou RTL estilo mangá), manter a
   tela ligada. Tudo em SharedPreferences (`SettingsStore`).
2. **Backup e restauração** (em Ajustes → "Backup e restauração"):
   exporta/importa backup JSON próprio (favoritos, progresso, histórico
   e configurações, com merge) via seletor de arquivos; importa
   `.tachibk` do Komikku/Tachiyomi (parser mínimo do formato wire do
   protobuf + gzip, campos tirados de
   `~/workspace/tmp-drive/tachibk/build_limpo.py`). Testado com o backup
   real do usuário (`komikku_2026-09-27.tachibk`, 2.664 entradas):
   261 importáveis (MangaFlix 187 + Manhastro 74; 12.845 capítulos
   lidos de 43.198), 2.403 de outras fontes na lista de não importadas.
   Reimportar não duplica; restore com merge (só o progresso mais
   recente vence).
3. **Capa do app com a imagem da Alice**: ícone adaptativo com o recorte
   da personagem (`ic_launcher_foreground.webp`, 432×432, fundo
   `#0D0D17`) e imagem completa (`alice_full.webp`, 1600×1600) no
   cartão Sobre no topo da Home.
4. **Imagem de fundo personalizada**: em Ajustes, escolhe uma imagem da
   galeria (cópia no armazenamento interno do app), aplicada atrás das
   telas com véu escuro (~60%) para o texto continuar legível; opção de
   remover.
5. **Extras da Biblioteca**: ordenação (título, recentes, mais lidos),
   filtro (todas, não lidas, em andamento), grade/lista (persistidos em
   SharedPreferences); contagem de capítulos não lidos nos detalhes.
6. **Player: NÃO mexido.** Continua o WebView atual; a integração do
   player leve que o usuário vai enviar está pendente do arquivo dele.

## Ideias de layout — referências do usuário (14/12/2026 às 07:38)

O usuário mandou dois prints do app anime.com como referência de
layout para o Leitor (arquivos em
`~/workspace/user/files/1000044980_1_bb8f.png` e
`~/workspace/user/files/1000044979_2_g0w6.png`). Próxima versão
(1.2.0), sem mexer na 1.1.0 que já está a publicar:

- **Home "Find your next anime"**: busca no topo, chips de tema
  (ex.: Supernatural Powers, Character-Driven, Strong Female Leads,
  Emotional Stories, School Life, Coming of Age), grade de categorias
  populares (Seasonal, Action, Horror, Sports, Romance, Comedy,
  Fantasy, Sci-Fi, Slice of Life), secção Browse (Fall '26, Coming
  soon, Trending).
- **Tracker de anime**: cabeçalho de perfil com nível e missões
  semanais, faixa "Airing this week" (calendário DOM–SÁB com capas),
  cartões "Track your anime" com contador de episódios e botões +/−
  (ex.: EP 56/56, EP 53/54). Bottom nav: Home, My List, For you,
  Search, Community.
- Aproveitar no Leitor: chips de tema/gênero e grade de categorias na
  Home; cartões de anime com progresso de episódios e +/− na aba Anime;
  faixa de lançamentos da semana. Manter o visual dark atual do Leitor.
  **FEITO na 1.2.0** (ver secção no topo): chips + grade na aba Anime,
  tracker "Meus animes" com +/−, sem a faixa da semana (a API não
  devolve calendário de estreias).

## Arquivos principais da 1.1.0 (36 arquivos Kotlin no total)

- **Novos:** `data/settings/SettingsStore.kt` (SharedPreferences: tema,
  destaque, idioma, layout, direção, tela ligada + `toMap()` para o
  backup), `data/settings/BackgroundStore.kt` (cópia da imagem de fundo
  no armazenamento interno), `data/backup/BackupManager.kt` (JSON
  export/import + import .tachibk), `data/backup/TachibkImporter.kt`
  (parser protobuf wire + gzip), `ui/screens/SettingsScreen.kt`,
  `ui/screens/BackupScreen.kt`, `ui/screens/BackgroundSettings.kt`,
  `ui/screens/AppBackground.kt`.
- **Modificados:** `ui/theme/Color.kt` (paleta clara + 4 destaques),
  `ui/theme/Theme.kt` (`LeitorTheme(themeMode, accent)`),
  `MainActivity.kt` (aplica idioma no `attachBaseContext`, tema e
  `AppBackground`), `ui/nav/NavGraph.kt` (rotas SETTINGS e BACKUP,
  bottom nav com 5 itens), `ui/screens/ReaderScreen.kt` (modo
  paginado com HorizontalPager, RTL, FLAG_KEEP_SCREEN_ON),
  `ui/screens/LibraryScreen.kt` (ordem/filtro/grade-lista),
  `ui/screens/DetailsScreen.kt` (capítulos não lidos),
  `ui/screens/HomeScreen.kt` (cartão Sobre com a Alice, "Versão
  1.1.0"), `data/repo/LibraryRepository.kt` (acessor `progress()`),
  `app/build.gradle.kts` (versionCode 2, versionName "1.1.0"),
  `res/values/strings.xml` + `res/values-en/strings.xml` (47 strings
  cada, paridade verificada), `README.md`.
- **Recursos:** `res/drawable/ic_launcher_foreground.webp` (432×432,
  substitui o .xml antigo, apagado), `res/drawable/alice_full.webp`
  (1600×1600). `ic_launcher.xml` e `colors.xml` intactos.
- **Não tocado:** keystore (`debug.keystore.b64` — mesma assinatura da
  1.0.0, a 1.1.0 atualiza por cima), workflow, `PlayerScreen.kt`,
  camada de dados das fontes.

## Compile-check local

- `kotlinc 2.4.21` (em `~/workspace/.compile-check/`, JDK 17).
- **Camada pura** (model + dto + api + TachibkImporter + SettingsStore +
  BackgroundStore): **2 erros, ambos limitação do `android-stub.jar`**
  (não tem `Configuration.setLocale()` nem
  `Context.createConfigurationContext()` — APIs reais do Android,
  API 17+, minSdk é 26; verificado com `javap`).
- **Todos os 36 arquivos Kotlin: 2.092 erros**, todos em cascata de
  referências não resolvidas (AndroidX/Compose/Room/Coil/`R` fora do
  classpath, sem Android SDK aqui) + inferência de tipo que depende
  delas. Zero erros de sintaxe e zero erros em símbolos próprios do app
  (Sources, Work, Chapter, Episode, SourceId, SettingsStore,
  BackgroundStore, BackupManager, Tachibk, LeitorTheme, accentColors).
  O primeiro build real é no GitHub Actions, depois da publicação.
- **Testes reais feitos pelos workers:** parser .tachibk com o backup
  real do usuário (números acima); lógica de ordenação/filtro da
  biblioteca testada com entidades stub (TITLE, RECENT, MOST_READ,
  UNREAD, IN_PROGRESS, ALL passaram); BackupManager com DAO falso em
  memória (import, export 251 KB, restore com merge, reimport sem
  duplicar).

## Repositório

`hghit157/leitor-manga` — público. URL:
https://github.com/hghit157/leitor-manga

Versão no repo hoje: **1.2.0** (13 commits, run 49290050680).
A 1.2.0 ainda NÃO foi enviada — código local pronto, ver secção no topo.

## Limites conhecidos (documentados no código e no README)

- Leitor: zoom por toque duplo (1x↔2x) por página, não pinça; volta a 1x
  ao trocar de página. RTL só inverte as páginas no modo paginado; no
  vertical a leitura continua de cima para baixo.
- Idioma: só vale após reiniciar o app (aplicado no
  `attachBaseContext`; a tela avisa). Home, Busca, Biblioteca,
  Detalhes, Anime, Player e WorkCard ainda têm textos fixos em PT — só
  NavGraph, SettingsScreen e ReaderScreen usam `stringResource`.
- Seção de fundo personalizado e tela de backup têm textos fixos em PT.
- Player (1.2.0): o vídeo vem do embed do Animes Online (host
  anidrive.click, página `token/<token>`). O app abre a página do
  player direto no WebView (volta para a página do episódio se falhar)
  e captura o stream (.m3u8/.mp4) em runtime para o botão "Assistir no
  Arc Player". O host não tem API para resolver o token num link
  direto, e o link pode ser assinado/expirar. Sem stream detetado, o
  botão nem aparece e o WebView continua como antes. Testar no celular:
  abrir um episódio, esperar o botão aparecer e tocar nele com o Arc
  Player instalado.
- Manhastro: capítulos de novel (`text: true`) não têm imagens — a API
  lança erro nesses casos; documentado para tratar na UI.
- Animes Online: dublados e legendados são entradas separadas no site.
- Importação .tachibk: MangaFlix, Manhastro, Vegitoons, Império da
  Britânia e MangaFire são reconhecidos (365 obras no backup do
  usuário, 100 na lista lendo). Roxinha e Verdinha (login/VIP),
  Nexus Toons (detalhe cifrado), GoldenManga BR (morta) e Manga Livre
  (morta) ficam de fora. Histórico sem progresso correspondente é
  restaurado via `saveProgress` com o último capítulo lido (cria
  progresso com `pageIndex = 0`).
- Downloads offline: o download corre numa coroutine da tela de
  detalhes — pára se o app fechar a meio (retoma com um toque),
  sequencial (um capítulo de cada vez); capítulos de novel sem imagens
  não dão para baixar; a Home continua com secções só de MangaFlix e
  Manhastro (as fontes novas aparecem na busca "Todas" e na biblioteca
  via importação).

## Histórico da v1.0.0 (resumo)

Código completo na noite de 13 para 14/12 (coordenador entregou parcial
e o agente principal completou camada de dados e build); publicado no
GitHub (44 ficheiros) e, após 6 builds falhados no Actions (KSP,
Compose Compiler, compileSdk, tema XML, Modifier.padding), o build
passou em 14/12/2026 ~00:56 (run 49215296265): APK 1.0.0 verificada
(19,9 MB, assinatura da keystore fixa, 3 fontes compiladas), em
`~/workspace/leitor-1.0.0.apk`, entregue ao usuário às 7h de 14/12/2026.
Lições de build registradas nas seções abaixo.

## Regras de build (aprendidas na v1.0.0, NÃO quebrar)

- Kotlin **2.2.21**, KSP **2.2.21-2.0.5**, plugin Compose Compiler
  **2.2.21** (obrigatório desde o Kotlin 2.0), AGP **8.9.2**, Gradle
  **8.14**, compileSdk/targetSdk **35**, minSdk **26**. O KSP não tem
  versão para o Kotlin 2.4 (a mais recente é a 2.3.15); o KSP 2.3.0
  também falhou na resolução no Actions.
- Keystore fixa `debug.keystore.b64` no repo (certificado SHA-256
  `B7731E47…F7484F`); o workflow descodifica-a antes do build e o
  `app/build.gradle.kts` configura o `debug` SigningConfig existente
  com `getByName("debug")` (nunca `create("debug")`).
- O Material3 do Compose não define temas em XML: o pai do tema da
  Activity é `android:Theme.Material.NoActionBar` (não
  `Theme.Material3.DayNight.NoActionBar`).
- O cache do Gradle no workflow está desativado (`cache-disabled: true`)
  — dois builds falharam na resolução do plugin KSP com cache ligado.

## Passo a passo para publicar a 1.3.2

1. Subir o projeto ao `hghit157/leitor-manga` pelo navegador do
   celular, logado, sem aprovações por arquivo — o mesmo caminho usado
   na 1.0.0–1.3.1 (o navegador do celular pode estar indisponível; na
   1.3.1 o upload correu pelo navegador na nuvem, Environment 1, já
   logado como hghit157 — também serve). **Lista COMPLETA da 1.3.2
   (16 ficheiros):**
   `ui/screens/PlayerScreen.kt`, `data/settings/BackgroundStore.kt`
   (criar no repo se ainda não existir), `ui/screens/AppBackground.kt`,
   `ui/screens/BackgroundSettings.kt`, `ui/nav/NavGraph.kt`,
   `db/Entities.kt`, `db/AppDatabase.kt` (banco v5),
   `db/DatabaseProvider.kt`, `db/LibraryDao.kt`,
   `data/repo/LibraryRepository.kt`, `ui/screens/WorkCard.kt`,
   `ui/screens/LibraryScreen.kt`, `data/Changelog.kt`,
   `app/build.gradle.kts` (versionCode 6, versionName "1.3.2"),
   `README.md`, `STATUS.md`. Os `.kt` ficam em
   `app/src/main/kotlin/com/multifontes/leitor/`; `build.gradle.kts`
   existe na raiz E em `app/` — são ficheiros diferentes, subir só o
   de `app/`.
   **NÃO subir** `res/drawable/*.webp` (capa e ícone novos do usuário
   já estão certos no repo) nem `STATUS-1.2.0-fontes.md` /
   `STATUS-1.2.0-player.md` (relatórios locais de pesquisa, ficam fora
   do repo). Nada apagado, keystore e workflow intactos.
2. Esperar o Actions ("Build APK") e baixar o artefacto
   `leitor-debug-apk` (nightly.link:
   `https://nightly.link/hghit157/leitor-manga/workflows/build-apk.yml/main/leitor-debug-apk.zip`).
3. Verificar a APK antes de instalar: package
   `com.multifontes.leitor`, versionName 1.3.2, versionCode 6,
   assinatura com SHA-256 `B7731E47...F7484F` (a da keystore fixa — usar
   androguard `APK.get_certificates_der_v2()`, nunca um parser v2
   manual), tamanho plausível (~20–25 MB). Guardar em
   `~/workspace/leitor-1.3.2.apk`.
4. Instalar por cima da 1.3.1 (mesma assinatura, atualiza direto) e
   testar os 5 itens: (a) abrir um episódio de anime — esperado: ou o
   vídeo toca no player do app ("A tocar no player do app."), ou toca
   no player do site sem o botão do app aparecer; se falhar, anotar a
   mensagem exata do erro (agora traz o código real, ex.
   `ERROR_CODE_IO_...`); (b) Configurações → Fundo personalizado →
   escolher imagem — aparece logo nas Configurações e atrás de todas
   as telas sem reiniciar; fechar o app por completo e reabrir: a
   imagem continua lá; testar nos temas claro e escuro; (c) Biblioteca
   → "Gerir" — criar, renomear e apagar uma categoria; segurar o dedo
   num cartão → atribuir categoria; apagar a categoria não apaga as
   obras (ficam em "Sem categoria"); (d) selo por cima da capa:
   "Cap. N" (lido) ou "N caps" (nunca lido); (e) cabeçalho sempre com
   o total ("272 obras") e contagens nos chips; confirmar que a
   biblioteca (favoritos, progresso, histórico) sobreviveu à
   atualização (migração v4→v5).
5. Avisar o usuário com a APK e os passos de teste. O Arc Player já
   não é usado nem mencionado (só fica o histórico no Changelog da
   1.2.0/1.3.0 e um comentário no PlayerScreen).

## Passo a passo para publicar a 1.3.1

1. Subir o projeto ao `hghit157/leitor-manga` pelo navegador do
   celular, logado, sem aprovações por arquivo — o mesmo caminho usado
   na 1.0.0, na 1.1.0, na 1.2.0 e na 1.3.0. **Lista COMPLETA da 1.3.1
   (9 ficheiros):**
   `ui/screens/PlayerScreen.kt`, `ui/screens/LibraryScreen.kt`,
   `ui/screens/DetailsScreen.kt`, `ui/screens/AnimeScreen.kt`,
   `data/Changelog.kt`, `app/build.gradle.kts` (versionCode 5,
   versionName "1.3.1" + dependências Media3 1.6.1),
   `app/src/main/AndroidManifest.xml` (usaCleartextTraffic),
   `README.md`, `STATUS.md`. Os `.kt` ficam em
   `app/src/main/kotlin/com/multifontes/leitor/`; o Manifest fica em
   `app/src/main/`; `build.gradle.kts` existe na raiz E em `app/` — são
   ficheiros diferentes, subir cada um na sua pasta.
   **NÃO subir** `res/drawable/*.webp` (capa e ícone novos do usuário
   já estão certos no repo) nem `STATUS-1.2.0-fontes.md` /
   `STATUS-1.2.0-player.md` (relatórios locais de pesquisa, ficam fora
   do repo). Nada apagado, keystore e workflow intactos.
2. Esperar o Actions ("Build APK") e baixar o artefacto
   `leitor-debug-apk` (nightly.link:
   `https://nightly.link/hghit157/leitor-manga/workflows/build-apk.yml/main/leitor-debug-apk.zip`).
3. Verificar a APK antes de instalar: package
   `com.multifontes.leitor`, versionName 1.3.1, versionCode 5,
   assinatura com SHA-256 `B7731E47...F7484F` (a da keystore fixa — usar
   androguard `APK.get_certificates_der_v2()`, nunca um parser v2
   manual), tamanho plausível (~20–25 MB). Guardar em
   `~/workspace/leitor-1.3.1.apk`.
4. Instalar por cima da 1.3.0 (mesma assinatura, atualiza direto) e
   testar: abrir um episódio de anime e ver se o vídeo toca no player
   do app (controlos do ExoPlayer: play/pausa, seek, tela cheia); se o
   stream não for capturado, o player do site no WebView tem de tocar;
   abrir a Biblioteca e ver os chips Todas | Mangás | Animes por cima
   de Favoritos/Histórico, a funcionar nas duas abas; confirmar que a
   biblioteca (favoritos, progresso, histórico) sobreviveu à
   atualização (sem migração — banco continua v4). Se o player falhar,
   pedir ao usuário o que aparece na tela (mensagem de erro do player
   do app vs erro do site) antes de mexer no código.
5. Avisar o usuário com a APK e os passos de teste. O Arc Player já
   não é usado nem mencionado (só fica o histórico no Changelog da
   1.2.0/1.3.0).

## Passo a passo para publicar a 1.3.0

1. Subir o projeto ao `hghit157/leitor-manga` pelo navegador do
   celular, logado, sem aprovações por arquivo — o mesmo caminho usado
   na 1.0.0, na 1.1.0 e na 1.2.0. **Lista COMPLETA da 1.3.0 (23
   ficheiros):**
   `model/Models.kt`, `data/api/Sources.kt`,
   `data/api/ManhastroApi.kt`, `data/api/ImperioBritanniaApi.kt`,
   `data/api/GoldenMangaApi.kt` (novo), `data/api/WorkIdNormalizer.kt`
   (novo), `data/repo/LibraryRepository.kt`,
   `data/backup/TachibkImporter.kt`, `data/backup/BackupManager.kt`,
   `data/Changelog.kt`, `data/downloads/DownloadManager.kt`,
   `db/LibraryDao.kt`, `db/AppDatabase.kt`, `db/Entities.kt`,
   `db/DatabaseProvider.kt`, `ui/screens/ReaderScreen.kt`,
   `ui/screens/PlayerScreen.kt`, `ui/screens/SearchScreen.kt`,
   `ui/screens/DetailsScreen.kt`, `ui/screens/LibraryScreen.kt`,
   `app/build.gradle.kts` (versionCode 4, versionName "1.3.0"),
   `README.md`, `STATUS.md`. Os `.kt` ficam em
   `app/src/main/kotlin/com/multifontes/leitor/`; `build.gradle.kts`
   existe na raiz E em `app/` — são ficheiros diferentes, subir cada um
   na sua pasta.
   **NÃO subir** `res/drawable/*.webp` (capa e ícone novos do usuário
   já estão certos no repo) nem `STATUS-1.2.0-fontes.md` /
   `STATUS-1.2.0-player.md` (relatórios locais de pesquisa, ficam fora
   do repo). Nada apagado, keystore e workflow intactos.
2. Esperar o Actions ("Build APK") e baixar o artefacto
   `leitor-debug-apk` (nightly.link:
   `https://nightly.link/hghit157/leitor-manga/workflows/build-apk.yml/main/leitor-debug-apk.zip`).
3. Verificar a APK antes de instalar: package
   `com.multifontes.leitor`, versionName 1.3.0, versionCode 4,
   assinatura com SHA-256 `B7731E47...F7484F` (a da keystore fixa — usar
   androguard `APK.get_certificates_der_v2()`, nunca um parser v2
   manual), tamanho plausível (~20–25 MB). Guardar em
   `~/workspace/leitor-1.3.0.apk`.
4. Instalar por cima da 1.2.0 (mesma assinatura, atualiza direto) e
   testar: abrir um mangá da Biblioteca (ex.: MangaFlix ou Manhastro)
   e ver se a lista de capítulos carrega (antes dava "Nenhum capítulo
   encontrado"); os cartões da Biblioteca mostram "N caps."; os
   detalhes mostram o total e os não lidos; abrir o Warble e ver a
   mensagem "site fora do ar" com "Tentar de novo" (o site da
   GoldenManga morreu — NÃO esperar capítulos dele); abrir um episódio
   de anime e ver se o botão "Assistir no Arc Player" aparece (com o
   Arc Player instalado); confirmar que a biblioteca (favoritos,
   progresso, histórico) sobreviveu à atualização (migração v4 — o
   total de capítulos vai sendo preenchido ao abrir cada obra).
5. Avisar o usuário com a APK e os passos de teste (incluindo instalar
   o Arc Player — o ficheiro dele é um pacote dividido e pode precisar
   de instalador tipo APKMirror Installer/SAI, não de abrir o .apk+
   direto).

## 1.3.2 — Biblioteca: categorias editáveis, selo do capítulo na capa, total sempre visível (trabalho do item 3/4/5, 14/12/2026)

Escopo exato: só a Biblioteca. Player não mexido (outro trabalhador).
Banco v4→v5 (migração MIGRATION_4_5, sem perda de dados): tabela nova
`categories` (id, name único, createdAt) + `favorites.categoryId`
(null = "Sem categoria"). Apagar uma categoria só limpa a ligação —
as obras ficam em "Sem categoria", nunca são apagadas.
- Item 3: chips de categoria na aba Favoritos (Todas + cada categoria com
  contagem + Sem categoria) + botão "Gerir" (criar/renomear/apagar);
  toque longo num cartão abre o diálogo para atribuir a categoria da obra.
  Filtros Mangás/Animes continuam como estão; a categoria é um filtro
  adicional que combina com eles. Seleção de categoria guardada nas
  preferências da Biblioteca.
- Item 4: selo por cima da capa de cada cartão — "Cap. 52" (ou "Ep. 12"
  para animes) quando já leu, senão o total ("352 caps"); o "N caps."
  por baixo do cartão continua.
- Item 5: o total da biblioteca aparece sempre no cabeçalho ("272 obras"),
  nas duas abas; com filtro ativo mostra também "N a mostrar"; na aba
  Histórico mostra "272 obras · N itens no histórico". Os chips
  Todas/Mangás/Animes e os chips de categoria mostram a contagem.
Ficheiros: `db/Entities.kt`, `db/AppDatabase.kt` (versão 5),
`db/DatabaseProvider.kt`, `db/LibraryDao.kt`,
`data/repo/LibraryRepository.kt`, `ui/screens/WorkCard.kt`
(parâmetros novos `badgeText` e `onLongClick`, opcionais — os outros
usos do WorkCard não mudam), `ui/screens/LibraryScreen.kt`,
`data/Changelog.kt` (entrada 1.3.2). NÃO mexido: `build.gradle.kts`
(versionCode/versionName ficam com o coordenador), drawables da Alice,
PlayerScreen/DetailsScreen. Compile-check fica com o coordenador
(sem Android SDK nesta VM).
