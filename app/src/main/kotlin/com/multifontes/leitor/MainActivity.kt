package com.multifontes.leitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.rememberNavController
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.db.DatabaseProvider
import com.multifontes.leitor.ui.nav.NavGraph
import com.multifontes.leitor.ui.theme.LeitorTheme

/** Activity única do app: monta o tema, o repositório local e o grafo de navegação. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = LibraryRepository(DatabaseProvider.get(this).libraryDao())
        setContent {
            LeitorTheme {
                val navController = rememberNavController()
                NavGraph(navController = navController, repository = repository)
            }
        }
    }
}
