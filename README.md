# Leitor — app próprio para ler mangá/manhwa e ver anime

App Android standalone (Kotlin + Jetpack Compose), independente do Komikku.
Criado em 14/12/2026 porque o Komikku não reconhecia as extensões do
projeto MultiFontes.

## O que faz

- **Mangá/manhwa** — MangaFlix e Manhastro, com busca, detalhes, lista de
  capítulos e leitor vertical (zoom por toque duplo, progresso salvo).
- **Anime** — Animes Online, só listagem + player embutido (WebView com a
  página do episódio; o vídeo roda no player do site).
- **Biblioteca local** — favoritos, histórico e "Continuar lendo" (Room).
- **Visual** — tema escuro estilo otaku (fundo `#0D0D17`, violeta + rosa).

## Fontes

Tudo é buscado em runtime das APIs públicas dos sites — nada é baixado
nem rehospedado:

- MangaFlix — API oficial `https://api.mangaflix.net/v1`
- Manhastro — API própria `https://api.manhastro.net`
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

- Leitor: zoom por toque duplo (1x↔2x), não pinça.
- Player: o vídeo depende do embed do Animes Online — se a Cloudflare
  desafiar ou o embed mudar, o vídeo pode não tocar (a tela ainda mostra
  a página do episódio).
- Manhastro: capítulos de novel (`text: true`) não têm imagens.
- Animes Online: dublados e legendados são entradas separadas no site.
