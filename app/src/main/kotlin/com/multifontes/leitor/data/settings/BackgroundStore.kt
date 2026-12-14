package com.multifontes.leitor.data.settings

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * Guarda a imagem de fundo personalizada escolhida pelo usuário.
 *
 * A imagem é copiada para o armazenamento interno do app (filesDir) e o
 * caminho é salvo em SharedPreferences. Nada fica fora do app nem depende
 * da galeria continuar com o arquivo original.
 */
object BackgroundStore {

    private const val PREFS_NAME = "leitor_settings"
    private const val KEY_BACKGROUND_PATH = "custom_background_path"
    private const val FILE_NAME = "custom_background"

    /** Copia a imagem do [uri] para o armazenamento interno. Retorna true se deu certo. */
    fun saveBackground(context: Context, uri: Uri): Boolean {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return false
            val file = File(context.filesDir, FILE_NAME)
            input.use { inputStream ->
                file.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BACKGROUND_PATH, file.absolutePath)
                .apply()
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
        return if (file.exists()) file else null
    }

    /** Remove o fundo personalizado: apaga o arquivo e limpa a preferência. */
    fun removeBackground(context: Context) {
        val file = getBackgroundFile(context)
        file?.delete()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_BACKGROUND_PATH)
            .apply()
    }
}
