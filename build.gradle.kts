// Top-level build file — as versões dos plugins vivem aqui (apply false);
// o módulo :app usa-as sem repetir a versão.
//
// NOTA: Kotlin 2.3.0 (não 2.4.21) — o KSP ainda não tem versão para o
// Kotlin 2.4 (a mais recente é a 2.3.15) e o build falhava na resolução
// do plugin com.google.devtools.ksp 2.4.21-1.0.1. O app não precisa do
// Kotlin 2.4 — esse requisito só existia no projeto da extensão
// (extensions-lib 1.6 do Komikku).
plugins {
    id("com.android.application") version "8.9.2" apply false
    id("org.jetbrains.kotlin.android") version "2.3.0" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.3.0" apply false
    id("com.google.devtools.ksp") version "2.3.0" apply false
}
