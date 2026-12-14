# Otaku Life — app próprio para ler mangá/manhwa e ver anime

App Android standalone (Kotlin + Jetpack Compose), independente do Komikku.
Criado em 14/12/2026 porque o Komikku não reconhecia as extensões do
projeto MultiFontes. Chamava-se "Leitor" até à 1.3.4; renomeado para
"Otaku Life" na 1.3.5 (o pacote continua `com.multifontes.leitor`).

## O que faz

- **Mangá/manhwa** — MangaFlix, Manhastro, Vegitoons, Império da
  Britânia, MangaFire e GoldenManga (site morto — mostra erro claro em
  vez de lista vazia), com busca (filtro por fonte ou "Todas"),
  detalhes, lista de capítulos e leitor vertical ou paginado (zoom por
  toque duplo, progresso salvo, direção LTR ou RTL estilo mangá, manter
  a tela ligada).
- **Downloads offline** — baixar capítulos (por capítulo ou "Baixar
  todos") para o armazenamento interno do app e ler sem rede; o leitor
  carrega do disco quando há download. Gestão em Ajustes → Downloads
  (espaço ocupado, apagar por obra ou tudo).
- **Anime** — Animes Online, só listagem + player próprio no app
  (ExoPlayer/Media3): o app deteta o stream do vídeo (.m3u8/.mp4) e
  toca dentro do app com play/pausa, seek e tela cheia; sem link
  detetado, o player do site roda no WebView. Aba Anime com tracker
  "Meus animes" (progresso de episódios com botões +/−), chips de tema
  e grade de categorias.
- **Biblioteca local** — favoritos, histórico e "Continuar lendo" (Room),
  com o total de obras sempre visível no cabeçalho ("272 obras") e a
  contagem nos chips, separação Mangás × Animes (chips Todas | Mangás |
  Animes) e categorias próprias editáveis (criar, renomear, apagar;
  segurar o dedo numa obra para atribuir a categoria) numa linha compacta
  de abas com contagem, estilo Komikku; filtros (ordenação, estado e
  géneros "Temas" + "Categorias") numa secção "Filtros" recolhível — os
  géneros dos favoritos do backup são preenchidos em segundo plano e o
  género selecionado fica sempre visível (marcado na grade e no botão
  "Filtros · Ação"); histórico agrupado por dia ("Hoje", "Ontem" ou a
  data); selo do capítulo por cima da capa ("Cap. 52" se já leu,
  "352 caps" se ainda não), contagem de capítulos por obra ("53 caps."
  no cartão, total e não lidos nos detalhes), ordenação (título,
  recentes, mais lidos), filtro (todas, não lidas, em andamento, só
  baixados) e grade/lista. Secção "Novidades" nos Ajustes com o que
  mudou em cada versão. Os chips de género nos detalhes abrem a
  Biblioteca filtrada por esse género.
- **Configurações** — tema escuro/claro/sistema, cor de destaque (violeta,
  rosa, verde-água, âmbar), "Preto absoluto" (fundo totalmente preto no
  tema escuro), idioma (português/inglês), layout e direção
  de leitura, imagem de fundo personalizada (corrigida na 1.3.2: aparece
  logo que é escolhida e continua depois de reiniciar o app).
- **Backup** — exporta/importa a biblioteca em JSON e importa backup do
  Komikku/Tachiyomi (.tachibk): obras de MangaFlix, Manhastro, Vegitoons,
  Império da Britânia, MangaFire e GoldenManga entram como favoritos +
  progresso (499 obras no backup do usuário, 100 na lista lendo); as de
  outras fontes são listadas.
- **Visual** — tema escuro estilo otaku (fundo `#0D0D17`, violeta + rosa),
  ícone e cartão Sobre com a imagem escolhida pelo usuário.

## Fontes

Tudo é buscado em runtime das APIs públicas dos sites — nada é baixado
nem rehospedado:

- MangaFlix — API oficial `https://api.mangaflix.net/v1`
- Manhastro — API própria `https://api.manhastro.net`
- Vegitoons — API própria `https://api.vegitoons.black`
- Império da Britânia — API `https://api.imperiodabritannia.net/api`
  (exige header `X-API-Token` público, extraído em runtime da home do
  site, e `X-Noencryptionbritta: 1`)
- MangaFire — API `https://mangafire.to/api` (exige parâmetro `vrf`
  anti-bot em todas as chamadas; só capítulos em pt-br)
- GoldenManga — site `https://goldenmangas.top` **morto** (domínio à
  venda desde antes da 1.3.0): o cliente está implementado e deteta o
  parking, mas devolve erro claro — as obras dela não têm capítulos
  enquanto o site não voltar
- Animes Online — WP REST `https://animesonline.io/wp-json/wp/v2`

## Build

No GitHub Actions (workflow `Build APK`): cada push na `main` gera a
APK de debug (artefacto `leitor-debug-apk`).

Num PC: `./scripts/build.sh` (instala JDK 17 + Android SDK se preciso)
ou `./gradlew :app:assembleDebug`. APK em
`app/build/outputs/apk/debug/`.

## Assinatura

A APK de debug usa uma keystore fixa (`debug.keystore.b64`, base64, no
repo — pública; é só uma chave de debug, sem identidade real), para a
APK atualizar sempre por cima da anterior. O workflow descodifica-a
antes do build.

## Limites conhecidos

- Leitor: zoom por toque duplo (1x↔2x), não pinça. No modo vertical a
  direção RTL não muda a ordem (só o modo paginado inverte as páginas).
- Idioma: vale após reiniciar o app. Home, Busca, Biblioteca, Detalhes,
  Anime, Player e WorkCard ainda têm textos fixos em português.
- Player: o vídeo vem do embed do Animes Online (host anidrive.click,
  página `token/<token>` — não é o ficheiro de vídeo). O app abre a
  página do player direto no WebView; se o embed falhar (ex.: 404),
  cai sozinho para a página do episódio, e se essa também falhar mostra
  o erro com "Tentar de novo" e "Abrir no navegador". O app captura o
  stream (.m3u8/.mp4) em runtime — desde a 1.3.2 com sondas JS no player
  do site (vídeo, recursos carregados e HTML), classificação do link e
  cabeçalhos/cookies do player — e toca no player próprio
  (ExoPlayer/Media3 1.6.1) dentro do app; se o player do app falhar,
  volta ao player do site e mostra o erro real. Se o stream não for
  detetável (ex.: player por blob/MSE), só aparece o player do site.
  token num link direto, por isso não há link sem o player carregar: se
  o stream não for detetado, só o player do site aparece. O link pode
  ser assinado e expirar — é capturado na hora, por episódio. O Arc
  Player foi removido na 1.3.1 por decisão do usuário. O WebView tem
  conteúdo misto e cookies de terceiros ligados, e o app permite
  tráfego HTTP (`usesCleartextTraffic`), porque o stream do host pode
  vir por HTTP.
- Manhastro: capítulos de novel (`text: true`) não têm imagens.
- Animes Online: dublados e legendados são entradas separadas no site.
- Importação .tachibk: MangaFlix, Manhastro, Vegitoons, Império da
  Britânia, MangaFire e GoldenManga são reconhecidos; obras de outras
  fontes aparecem na lista de não importadas. Fora (re-checado na 1.3.0):
  Roxinha e Verdinha (leitura exige login/VIP), Nexus Toons (detalhe
  cifrado, `/api/read` sem confirmação), SlimeRead (site em
  pré-lançamento, sem leitura), MangaBR (morta, domínio à venda) e Manga
  Livre (morta, site fechou). Conteúdo +18 fica fora de propósito, por
  decisão do usuário — as fontes adultas (ex.: E-Hentai, HentaiHere)
  não são implementadas nem importadas, mesmo quando tecnicamente
  viáveis.
- Vegitoons/Império: capítulos VIP ou com paywall dão erro claro ao
  abrir, não lista vazia. Império: se o servidor passar a ignorar o
  header anti-cifra, as respostas vêm cifradas e a fonte falha — a
  desencriptação não foi portada. MangaFire: as tabelas do `vrf` podem
  rodar no servidor; pode aparecer captcha.
- Downloads offline: o download corre numa coroutine da tela de
  detalhes — pára se o app fechar a meio (retoma com um toque) e é
  sequencial (um capítulo de cada vez). Capítulos de novel sem imagens
  não dão para baixar. A Home continua com secções só de MangaFlix e
  Manhastro; as fontes novas aparecem na busca "Todas" e na biblioteca
  via importação.
