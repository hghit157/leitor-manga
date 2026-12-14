// Top-level build file — as versões dos plugins vivem aqui (apply false);
// o módulo :app usa-as sem repetir a versão.
//
// NOTA: Kotlin 2.2.21 + KSP 2.2.21-2.0.5. O KSP não tem versão para o
// Kotlin 2.4 (a mais recente é a 2.3.15), e o KSP 2.3.0 também falhou
// na resolução no Actions (run 49209787851) — por isso o par 2.2.21,
// publicado há mais tempo, com artefactos verificados no Plugin Portal.
// O app não precisa do Kotlin 2.4 — esse requisito só existia no projeto
// da extensão (extensions-lib 1.6 do Komikku).
//
plugins {
    id("com.android.application") version "8.9.2" apply false
    id("org.jetbrains.kotlin.android") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
    id("com.google.devtools.ksp") version "2.2.21-2.0.5" apply false
}
