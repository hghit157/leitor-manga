# Leitor — app Android standalone (mangá/manhwa + anime) — STATUS

> Estado em 14/12/2026 (~07:30): **1.1.0 PRONTA NO CÓDIGO — falta publicar.**
> A v1.0.0 já foi publicada e a APK entregue ao usuário em 14/12/2026
> às 7h (build do Actions passou, run 49215296265; APK verificada em
> `~/workspace/leitor-1.0.0.apk`, 19,9 MB). A 1.1.0 está completa
> localmente em `~/workspace/leitor-manga/` — nada enviado ao GitHub
> ainda. O player NÃO foi mexido: a integração do player novo está
> pendente de um arquivo que o usuário vai enviar.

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

Versão no repo hoje: **1.0.0** (29 commits, último `bd1fd0a`). A 1.1.0
ainda NÃO foi enviada.

## Limites conhecidos (documentados no código e no README)

- Leitor: zoom por toque duplo (1x↔2x) por página, não pinça; volta a 1x
  ao trocar de página. RTL só inverte as páginas no modo paginado; no
  vertical a leitura continua de cima para baixo.
- Idioma: só vale após reiniciar o app (aplicado no
  `attachBaseContext`; a tela avisa). Home, Busca, Biblioteca,
  Detalhes, Anime, Player e WorkCard ainda têm textos fixos em PT — só
  NavGraph, SettingsScreen e ReaderScreen usam `stringResource`.
- Seção de fundo personalizado e tela de backup têm textos fixos em PT.
- Player: o vídeo depende do embed do site Animes Online — se a Cloudflare
  desafiar ou o embed mudar, o vídeo pode não tocar (a tela ainda mostra
  a página do episódio). Nada de mp4 extraído. **Integração do player
  novo pendente do arquivo do usuário.**
- Manhastro: capítulos de novel (`text: true`) não têm imagens — a API
  lança erro nesses casos; documentado para tratar na UI.
- Animes Online: dublados e legendados são entradas separadas no site.
- Importação .tachibk: só MangaFlix e Manhastro são reconhecidos; o
  resto aparece na lista de não importadas. Histórico sem progresso
  correspondente é restaurado via `saveProgress` com o último capítulo
  lido (cria progresso com `pageIndex = 0`).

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

## Passo a passo para publicar a 1.1.0

1. Subir o projeto ao `hghit157/leitor-manga` pelo navegador do
   celular, logado, sem aprovações por arquivo — o mesmo caminho usado
   na 1.0.0. Arquivos novos/alterados na 1.1.0: os 8 arquivos Kotlin
   novos listados acima, `Color.kt`, `Theme.kt`, `MainActivity.kt`,
   `NavGraph.kt`, `ReaderScreen.kt`, `LibraryScreen.kt`,
   `DetailsScreen.kt`, `HomeScreen.kt`, `LibraryRepository.kt`,
   `SettingsStore.kt` (novo), `app/build.gradle.kts` (versão 1.1.0),
   `res/values/strings.xml`, `res/values-en/strings.xml`,
   `res/drawable/ic_launcher_foreground.webp` (novo),
   `res/drawable/alice_full.webp` (novo), `README.md`, `STATUS.md`.
   Atenção: `ic_launcher_foreground.xml` foi APAGADO — conferir que ele
   some do repo; e `build.gradle.kts` existe na raiz E em `app/` — são
   ficheiros diferentes, subir cada um na sua pasta.
2. Esperar o Actions ("Build APK") e baixar o artefacto
   `leitor-debug-apk` (nightly.link:
   `https://nightly.link/hghit157/leitor-manga/workflows/build-apk.yml/main/leitor-debug-apk.zip`).
3. Verificar a APK antes de instalar: package
   `com.multifontes.leitor`, versionName 1.1.0, versionCode 2,
   assinatura com SHA-256 `B7731E47...F7484F` (a da keystore fixa — usar
   androguard `APK.get_certificates_der_v2()`, nunca um parser v2
   manual), ícone com a imagem da Alice.
4. Instalar por cima da 1.0.0 (mesma assinatura, atualiza direto) e
   testar: Ajustes (tema claro, destaque, idioma EN, layout paginado,
   RTL), fundo personalizado, backup JSON (exportar/importar), importar
   o .tachibk do Komikku, biblioteca (ordenar/filtrar/grade-lista) e o
   leitor nos dois layouts.
5. Avisar o usuário com a APK e os passos de teste.
