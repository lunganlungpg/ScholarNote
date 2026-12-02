package com.scholarnote.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.MainTab
import com.scholarnote.feature.editor.PageEditorRoute
import com.scholarnote.feature.home.HomeRoute
import com.scholarnote.feature.notebooks.NotebookDetailRoute
import com.scholarnote.feature.notebooks.NotebooksRoute
import com.scholarnote.feature.pdf.PdfWorkspaceRoute
import com.scholarnote.feature.search.SearchRoute
import com.scholarnote.feature.settings.SettingsRoute
import com.scholarnote.feature.tools.ToolsRoute

private object Destinations {
    const val HOME = "home"
    const val NOTEBOOKS = "notebooks"
    const val SEARCH = "search"
    const val TOOLS = "tools"
    const val SETTINGS = "settings"
    const val NOTEBOOK_DETAIL = "notebook/{notebookId}"
    const val PAGE_EDITOR = "page/{pageId}"
    const val PDF_WORKSPACE = "pdf_workspace"

    fun notebookDetail(notebookId: Long): String = "notebook/$notebookId"
    fun pageEditor(pageId: Long): String = "page/$pageId"
}

private data class NavTabItem(
    val tab: MainTab,
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainNavTabs = listOf(
    NavTabItem(
        tab = MainTab.HOME,
        route = Destinations.HOME,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    NavTabItem(
        tab = MainTab.NOTEBOOKS,
        route = Destinations.NOTEBOOKS,
        selectedIcon = Icons.Rounded.Book,
        unselectedIcon = Icons.Outlined.Book
    ),
    NavTabItem(
        tab = MainTab.SEARCH,
        route = Destinations.SEARCH,
        selectedIcon = Icons.Rounded.Search,
        unselectedIcon = Icons.Outlined.Search
    ),
    NavTabItem(
        tab = MainTab.TOOLS,
        route = Destinations.TOOLS,
        selectedIcon = Icons.Rounded.Science,
        unselectedIcon = Icons.Outlined.Science
    ),
    NavTabItem(
        tab = MainTab.SETTINGS,
        route = Destinations.SETTINGS,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

@Composable
fun ScholarNoteApp(
    onboardingCompleted: Boolean,
    useNavigationRail: Boolean,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isDetailRoute = currentDestination?.route == Destinations.NOTEBOOK_DETAIL ||
        currentDestination?.route == Destinations.PAGE_EDITOR ||
        currentDestination?.route == Destinations.PDF_WORKSPACE
    val showTopLevelNav = onboardingCompleted && !isDetailRoute
    val scholarColors = LocalScholarColors.current

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = scholarColors.deskBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showTopLevelNav && !useNavigationRail) {
                NavigationBar(
                    containerColor = scholarColors.paperElevated,
                    contentColor = scholarColors.inkPrimary
                ) {
                    mainNavTabs.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == item.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { switchTab(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = item.tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showTopLevelNav && useNavigationRail) {
                NavigationRail(
                    containerColor = scholarColors.paperElevated,
                    contentColor = scholarColors.inkPrimary
                ) {
                    mainNavTabs.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == item.route
                        } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { switchTab(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.tab.label
                                )
                            },
                            label = { Text(item.tab.label) }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                NavHost(
                    navController = navController,
                    startDestination = Destinations.HOME
                ) {
                    composable(Destinations.HOME) {
                        HomeRoute(
                            onOpenNotebook = { id ->
                                navController.navigate(Destinations.notebookDetail(id))
                            },
                            onOpenNotebooksLibrary = { switchTab(Destinations.NOTEBOOKS) },
                            onOpenSearch = { switchTab(Destinations.SEARCH) },
                            onOpenSettings = { switchTab(Destinations.SETTINGS) }
                        )
                    }
                    composable(Destinations.NOTEBOOKS) {
                        NotebooksRoute(
                            onOpenNotebook = { id ->
                                navController.navigate(Destinations.notebookDetail(id))
                            }
                        )
                    }
                    composable(Destinations.SEARCH) {
                        SearchRoute(
                            onOpenNotebook = { id ->
                                navController.navigate(Destinations.notebookDetail(id))
                            },
                            onOpenPage = { pageId ->
                                navController.navigate(Destinations.pageEditor(pageId))
                            },
                            onBrowseNotebooks = { switchTab(Destinations.NOTEBOOKS) }
                        )
                    }
                    composable(Destinations.TOOLS) {
                        ToolsRoute(
                            onOpenPdfWorkspace = {
                                navController.navigate(Destinations.PDF_WORKSPACE)
                            }
                        )
                    }
                    composable(Destinations.PDF_WORKSPACE) {
                        PdfWorkspaceRoute(
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Destinations.SETTINGS) {
                        SettingsRoute(
                            onReopenOnboarding = { switchTab(Destinations.HOME) }
                        )
                    }
                    composable(
                        route = Destinations.NOTEBOOK_DETAIL,
                        arguments = listOf(
                            navArgument("notebookId") { type = NavType.LongType }
                        )
                    ) {
                        NotebookDetailRoute(
                            onBack = { navController.popBackStack() },
                            onOpenPage = { pageId ->
                                navController.navigate(Destinations.pageEditor(pageId))
                            }
                        )
                    }
                    composable(
                        route = Destinations.PAGE_EDITOR,
                        arguments = listOf(
                            navArgument("pageId") { type = NavType.LongType }
                        )
                    ) {
                        PageEditorRoute(
                            onBack = { navController.popBackStack() },
                            onSwitchPage = { targetPageId ->
                                navController.navigate(Destinations.pageEditor(targetPageId)) {
                                    popUpTo(Destinations.PAGE_EDITOR) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
