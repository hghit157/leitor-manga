package com.multifontes.leitor.ui.nav

import com.multifontes.leitor.model.Chapter
import com.multifontes.leitor.model.Episode
import com.multifontes.leitor.model.Work

// Chave usada no Room para favoritos, progresso e histórico.
fun Work.workKey(): String = "${source.name}:$id"

/**
 * Ponte simples entre telas: a DetailsScreen escreve a obra e a lista de
 * capítulos/episódios; a ReaderScreen e a PlayerScreen leem o capítulo ou
 * episódio atual. Evita passar objetos grandes como argumento de rota.
 */
object WorkStore {
    var work: Work? = null
    var chapters: List<Chapter> = emptyList()
    var episodes: List<Episode> = emptyList()
    var currentChapter: Chapter? = null
    var currentEpisode: Episode? = null
    /**
     * Género pedido a partir dos detalhes (1.3.4): a DetailsScreen
     * grava-o aqui (e nas preferências da Biblioteca) quando se toca
     * num chip de género; a LibraryScreen aplica-o ao voltar e
     * limpa-o. Null = nenhum pedido pendente.
     */
    var pendingLibraryGenre: String? = null

    fun clearCurrent() {
        currentChapter = null
        currentEpisode = null
    }
}
