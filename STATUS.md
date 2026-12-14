# Leitor — app Android standalone (mangá/manhwa + anime) — STATUS

> Estado em 14/12/2026 (~00:00): **COMPLETO — código pronto para publicar.**
> A camada de dados e o setup de build (que faltavam às 23:30) foram
> completados pelo agente principal nesta noite. Nada enviado ao GitHub
> ainda — publicação pendente (ver "Passo a passo" abaixo).

## O que é

App Android próprio para ler mangá/manhwa e assistir anime, independente do
Komikku, pedido pelo Malavia na noite de 13/12/2026. Fontes já verificadas ao
vivo no projeto da extensão (`~/workspace/manga-extensao-komikku/`):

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

## O que foi feito

- Estrutura do projeto em `~/workspace/leitor-manga/`, package
  `com.multifontes.leitor`, applicationId `com.multifontes.leitor`.
- **Camada de dados** (completada ~00:00): `model/Models.kt` (SourceId,
  Work, Chapter, Episode), `data/api/ApiClient.kt` (OkHttp + Json +
  parse de datas), `data/api/Sources.kt` (interfaces MangaSource /
  AnimeSource + object Sources), `data/api/MangaFlixApi.kt`,
  `ManhastroApi.kt`, `AnimesOnlineApi.kt` (adaptadas das fontes da
  extensão, mesmos endpoints e campos), `data/dto/` (DTOs das 3 APIs).
- **UI + banco** (23:30): `db/` (Entities, LibraryDao, AppDatabase,
  DatabaseProvider), `data/repo/LibraryRepository.kt`, `ui/theme/`
  (tema dark otaku: fundo `#0D0D17`, violeta `#8B5CF6`, rosa `#EC4899`,
  âmbar `#F59E0B`), `ui/nav/` (WorkStore, NavGraph — 7 rotas, bottom
  nav), `ui/screens/` (Home, Search, Details, Library, Anime, WorkCard,
  Reader — rolagem vertical, Coil, zoom por toque duplo, progresso salvo
  por página — e Player — WebView com JavaScript, tela cheia, anterior/
  próximo episódio).
- **Setup de build** (completado ~00:00): `settings.gradle.kts`,
  `build.gradle.kts` (raiz), `app/build.gradle.kts` (Kotlin 2.4.21,
  AGP 8.9.2, Gradle 8.14, minSdk 26, targetSdk 34, versionCode 1,
  versionName "1.0.0"; Compose BOM 2025.10.00, Navigation 2.9.4,
  Coil 2.7.0, OkHttp 4.12.0, kotlinx-serialization 1.11.0, Room 2.7.1
  com KSP; debug signing com `getByName("debug")` + `../debug.keystore`),
  `gradle/wrapper/gradle-wrapper.properties`, `gradle.properties`,
  `app/src/main/AndroidManifest.xml` (INTERNET, MainActivity launcher),
  `MainActivity.kt`, `app/src/main/res/` (tema, cores, ícone adaptativo),
  `.github/workflows/build-apk.yml` (JDK 17, Android SDK, passo
  `base64 -d debug.keystore.b64 > debug.keystore`, `:app:assembleDebug`,
  artefacto `leitor-debug-apk`), `scripts/build.sh`, `.gitignore`,
  `README.md` (pt-BR).
- **Keystore debug fixa** já gerada: `debug.keystore.b64` (base64, 3.576
  bytes; alias `androiddebugkey`, senhas `android`/`android`,
  DN `CN=Leitor Debug, O=MultiFontes, C=BR`).
  Certificado SHA-256:
  `B7731E4722A547BB5B8327159E7C2307BBA084C2AA548D49C1CEB1EAF9F7484F`.
  A APK sempre sai com a mesma assinatura e atualiza por cima.
- **Correções de bugs encontrados no compile-check** (~00:00):
  - `LibraryScreen.kt`: `lastChapterName` é `String?` — o acesso direto
    `.isNotBlank()` não compilava; corrigido com smart-cast local.
  - `SearchScreen.kt`: `SearchFilter` era `private enum class` mas o
    `SearchViewModel.search()` (público) o recebia — erro real de
    visibilidade; enum tornado público.
  - Divergência SourceId vs String: `HomeScreen` (Continuar lendo) e
    `LibraryScreen` (toWork) passavam `String` onde `Work.source`
    espera `SourceId` — corrigido com `SourceId.fromName(...)`.

## Compile-check local

- `kotlinc 2.4.21` (em `~/workspace/.compile-check/`, JDK 17) sobre a
  **camada de dados** (`model/` + `data/dto/` + `data/api/`, com os jars
  de kotlinx-serialization, OkHttp, coroutines): **0 erros**.
- Sobre **todos os 27 ficheiros Kotlin**: 1.514 erros, TODOS de
  resolução — `unresolved reference` a AndroidX/Compose/Room/Coil
  (jars fora do classpath, sem Android SDK aqui) e cascatas disso
  (tipos `Any` propagados por `collectAsState`/`items` não resolvidos).
  Nenhum erro de sintaxe e nenhum símbolo do app (`Sources`, `Work`,
  `Chapter`, `Episode`, `SourceId`, `LeitorTheme`, `formatDateBr`,
  `SectionHeader`) por resolver.
- `Color.copy(alpha = ...)` **não é experimental**: verificado com
  `javap` no AAR real do `ui-graphics-android 1.9.3` (BOM 2025.10.00)
  — o método `copy` não tem nenhuma anotação. Os erros "needs opt-in"
  no compile-check local são cascata do `Color` não resolvido.
- O primeiro build real é no GitHub Actions, depois da publicação.

## Repositório

`hghit157/leitor-manga` — criado em 13/12/2026 às 23:25 (público,
vazio). URL: https://github.com/hghit157/leitor-manga

## Limites conhecidos (documentados no código)

- Leitor: zoom por toque duplo (1x↔2x) por página, não pinça (a pinça
  brigaria com o scroll vertical); volta a 1x ao trocar de página.
- Player: o vídeo depende do embed do site Animes Online — se a Cloudflare
  desafiar ou o embed mudar, o vídeo pode não tocar (a tela ainda mostra
  a página do episódio). Nada de mp4 extraído.
- Manhastro: capítulos de novel (`text: true`) não têm imagens — a API
  lança erro nesses casos; documentado para tratar na UI.
- Animes Online: dublados e legendados são entradas separadas no site.

## Passo a passo para terminar e publicar

1. Subir o projeto ao `hghit157/leitor-manga` (de preferência pelo
   navegador do celular, logado, sem aprovações por arquivo — o mesmo
   caminho usado no MULTIFONTES). Atenção: `build.gradle.kts` existe
   na raiz E em `app/` — são ficheiros diferentes, subir cada um na
   sua pasta.
2. Esperar o Actions ("Build APK") e baixar o artefacto
   `leitor-debug-apk`.
3. Verificar a APK antes de instalar: package
   `com.multifontes.leitor`, versionName 1.0.0, assinatura com
   SHA-256 `B7731E47...F7484F` (a da keystore fixa).
4. Instalar no celular e testar: Início, busca (Martial Peak / The Gamer /
   Frieren), detalhes, leitor (capítulo do MangaFlix e do Manhastro),
   biblioteca (favoritar + continuar lendo) e player (episódio do
   Animes Online no WebView).
5. Avisar o Malavia às 7h de 14/12/2026 (cron `aviso-app-manga-7h`)
   com a APK e os passos de teste.
