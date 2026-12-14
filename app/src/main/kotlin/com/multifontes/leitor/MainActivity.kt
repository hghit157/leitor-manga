package com.multifontes.leitor

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.rememberNavController
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.data.settings.SettingsStore
import com.multifontes.leitor.db.DatabaseProvider
import com.multifontes.leitor.ui.nav.NavGraph
import com.multifontes.leitor.ui.screens.AppBackground
import com.multifontes.leitor.ui.theme.LeitorTheme

/** Activity única do app: monta o tema, o repositório local e o grafo de navegação. */
class MainActivity : ComponentActivity() {

    private lateinit var settingsStore: SettingsStore

    // Aplica o idioma salvo antes de inflar qualquer recurso.
    override fun attachBaseContext(newBase: Context) {
        val store = SettingsStore(newBase)
        super.attachBaseContext(store.localeContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settingsStore = SettingsStore(this)
        val repository = LibraryRepository(DatabaseProvider.get(this).libraryDao())
        setContent {
            val settings by settingsStore.settings.collectAsState()
            LeitorTheme(themeMode = settings.themeMode, accent = settings.accent, pureBlack = settings.pureBlack) {
                AppBackground {
                    val navController = rememberNavController()
                    NavGraph(
                        navController = navController,
                        repository = repository,
                        settingsStore = settingsStore,
                    )
                }
            }
        }
    }
}
