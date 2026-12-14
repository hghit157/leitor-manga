package com.multifontes.leitor.ui.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.multifontes.leitor.data.repo.LibraryRepository
import com.multifontes.leitor.ui.screens.AnimeScreen
import com.multifontes.leitor.ui.screens.DetailsScreen
import com.multifontes.leitor.ui.screens.HomeScreen
import com.multifontes.leitor.ui.screens.LibraryScreen
import com.multifontes.leitor.ui.screens.PlayerScreen
import com.multifontes.leitor.ui.screens.ReaderScreen
import com.multifontes.leitor.ui.screens.SearchScreen
import com.multifontes.leitor.ui.theme.Primary
import com.multifontes.leitor.ui.theme.Secondary
import com.multifontes.leitor.ui.theme.Surface

// Rotas do app.
object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val ANIME = "anime"
    const val DETAILS = "details"
    const val READER = "reader"
    const val PLAYER = "player"
}

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

private val bottomItems = listOf(
    BottomItem(Routes.HOME, "Início", Icons.Filled.Home),
    BottomItem(Routes.SEARCH, "Buscar", Icons.Filled.Search),
    BottomItem(Routes.LIBRARY, "Biblioteca", Icons.Filled.Book),
    BottomItem(Routes.ANIME, "Anime", Icons.Filled.PlayArrow)
)

private val mainRoutes = bottomItems.map { it.route }.toSet()

/**
 * Grafo de navegação. As 4 rotas principais usam Scaffold com bottom nav;
 * detalhes, leitor e player ocupam a tela toda, sem a barra inferior.
 */
@Composable
fun NavGraph(navController: NavHostController, repository: LibraryRepository) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in mainRoutes

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = Surface) {
                    bottomItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    // Volta ao início da pilha e evita duplicar a rota.
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Secondary,
                                selectedTextColor = Secondary,
                                indicatorColor = Primary.copy(alpha = 0.25f)
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.HOME) { HomeScreen(navController = navController, repository = repository) }
            composable(Routes.SEARCH) { SearchScreen(navController = navController) }
            composable(Routes.LIBRARY) { LibraryScreen(navController = navController, repository = repository) }
            composable(Routes.ANIME) { AnimeScreen(navController = navController) }
            composable(Routes.DETAILS) { DetailsScreen(navController = navController, repository = repository) }
            composable(Routes.READER) { ReaderScreen(navController = navController, repository = repository) }
            composable(Routes.PLAYER) { PlayerScreen(navController = navController) }
        }
    }
}
