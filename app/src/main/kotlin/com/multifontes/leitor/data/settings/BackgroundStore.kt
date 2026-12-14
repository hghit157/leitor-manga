package com.multifontes.leitor.data.settings

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Guarda a imagem de fundo personalizada escolhida pelo usuário.
 *
 * A imagem é copiada para o armazenamento interno do app (filesDir) e o
 * caminho é salvo em SharedPreferences. Nada fica fora do app nem depende
 * da galeria continuar com o arquivo original.
 *
 * DIAGNÓSTICO 1.3.2 — por que a imagem não aparecia (1.1.0–1.3.1):
 * a cópia para filesDir e o caminho salvo JÁ estavam certos; o que
 * quebrava era a exibição, não o armazenamento:
 *   1. O Scaffold do NavGraph desenhava por cima da imagem um fundo
 *      opaco (colorScheme.background, o padrão do Scaffold) — a imagem
 *      estava lá atrás, mas tapada em todas as telas. Corrigido no
 *      NavGraph (Scaffold transparente) + AppBackground (fundo do tema
 *      como base quando não há imagem).
 *   2. O arquivo era salvo sem extensão ("custom_background"), o que
 *      deixa a detecção do formato por conta do conteúdo — funciona na
 *      maioria, mas é frágil. Agora a extensão original é preservada
 *      (do MIME type ou da URI).
 *   3. AppBackground lia o arquivo uma só vez, sem estado: escolher
 *      a imagem nas Configurações não redesenhava nada até reiniciar
 *      o app (e, com o Scaffold opaco, nem reiniciando aparecia).
 *      Agora há um [version] que a tela observa e reage na hora.
 *   4. O véu preto de 60% por cima da imagem deixava o texto ilegível
 *      no tema claro. Agora o véu usa a cor de fundo do tema.
 */
object BackgroundStore {

    private const val PREFS_NAME = "leitor_settings"
    private const val KEY_BACKGROUND_PATH = "custom_background_path"
    private const val FILE_NAME = "custom_background"

    // Contador que muda a cada guardar/remover: AppBackground observa-o
    // e volta a ler o arquivo sem precisar reiniciar o app.
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    /** Arquivos da imagem de fundo salva (normalmente um só). */
    private fun backgroundFiles(context: Context): List<File> {
        val files = context.filesDir.listFiles() ?: return emptyList()
        return files.filter { it.name.startsWith(FILE_NAME) }
    }

    /** Extensão da imagem (ex. "jpg"), do MIME type ou da URI. */
    private fun extensionFor(context: Context, uri: Uri): String? {
        val mime = context.contentResolver.getType(uri)
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        if (!fromMime.isNullOrBlank()) return fromMime
        return uri.lastPathSegment?.substringAfterLast('.', "")?.takeIf { it.isNotBlank() }
    }

    /** Copia a imagem do [uri] para o armazenamento interno. Retorna true se deu certo. */
    fun saveBackground(context: Context, uri: Uri): Boolean {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return false
            // Apaga o fundo anterior (qualquer extensão) antes de guardar o novo.
            backgroundFiles(context).forEach { it.delete() }
            val extension = extensionFor(context, uri)
            val fileName = if (extension.isNullOrBlank()) FILE_NAME else "$FILE_NAME.$extension"
            val file = File(context.filesDir, fileName)
            input.use { inputStream ->
                file.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            // Ficheiro vazio (ex. cópia falhada a meio) não vale: apaga e falha.
            if (!file.exists() || file.length() <= 0L) {
                file.delete()
                return false
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BACKGROUND_PATH, file.absolutePath)
                .apply()
            _version.value += 1
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Arquivo da imagem de fundo salva, ou null se não houver nenhuma. */
    fun getBackgroundFile(context: Context): File? {
        val path = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BACKGROUND_PATH, null) ?: return null
        val file = File(path)
        return if (file.exists() && file.length() > 0L) file else null
    }

    /** Remove o fundo personalizado: apaga o arquivo e limpa a preferência. */
    fun removeBackground(context: Context) {
        backgroundFiles(context).forEach { it.delete() }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_BACKGROUND_PATH)
            .apply()
        _version.value += 1
    }
}
