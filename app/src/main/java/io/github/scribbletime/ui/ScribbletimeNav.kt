package io.github.scribbletime.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.scribbletime.R
import io.github.scribbletime.ui.screens.CalendarScreen
import io.github.scribbletime.ui.screens.DayScreen
import io.github.scribbletime.ui.screens.NoteEditorScreen
import io.github.scribbletime.ui.screens.EntriesScreen
import io.github.scribbletime.ui.screens.InsightsScreen
import io.github.scribbletime.ui.screens.SettingsScreen
import io.github.scribbletime.ui.screens.HiddenWordsScreen
import io.github.scribbletime.ui.screens.TagsScreen
import io.github.scribbletime.ui.theme.LocalVintage
import io.github.scribbletime.ui.theme.linenBar
import io.github.scribbletime.ui.theme.paper
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

private data class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab("calendar", R.string.tab_calendar, Icons.Filled.CalendarMonth),
    Tab("entries", R.string.tab_entries, Icons.AutoMirrored.Filled.List),
    Tab("insights", R.string.tab_insights, Icons.Filled.Insights),
    Tab("settings", R.string.tab_settings, Icons.Filled.Settings),
)

@Composable
fun ScribbletimeNav(
    openRoute: MutableStateFlow<String?>,
    vm: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory),
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val openDay: (LocalDate) -> Unit = { nav.navigate("day/$it") }
    val openNote: (LocalDate, Long) -> Unit = { date, id -> nav.navigate("note/$date/$id") }

    // A screen requested by a notification or the widget.
    val requested by openRoute.collectAsStateWithLifecycle()
    LaunchedEffect(requested) {
        requested?.let {
            nav.navigate(it) { launchSingleTop = true }
            openRoute.value = null
        }
    }

    val v = LocalVintage.current
    Scaffold(
        // Each screen draws its own top bar and handles the status bar itself.
        contentWindowInsets = WindowInsets(0),
        containerColor = Color.Transparent,
        modifier = Modifier.paper(),
        bottomBar = {
            if (route in tabs.map { it.route }) {
                NavigationBar(
                    containerColor = Color.Transparent,
                    modifier = Modifier.linenBar(lineAtBottom = false),
                ) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id)
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = v.onWax,
                                selectedTextColor = v.ink,
                                indicatorColor = v.wax,
                                unselectedIconColor = v.muted,
                                unselectedTextColor = v.muted,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "calendar",
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable("calendar") {
                CalendarScreen(vm, onOpenDay = openDay, onNewNote = { openNote(LocalDate.now(), 0L) })
            }
            composable("entries") { EntriesScreen(vm, onOpenNote = openNote) }
            composable("insights") { InsightsScreen(vm) }
            composable("settings") {
                SettingsScreen(vm, onManageTags = { nav.navigate("tags") }, onHiddenWords = { nav.navigate("hidden_words") })
            }
            composable("hidden_words") { HiddenWordsScreen(vm, onBack = { nav.popBackStack() }) }
            composable("tags") { TagsScreen(vm, onBack = { nav.popBackStack() }) }
            composable("day/{date}", arguments = listOf(navArgument("date") { type = NavType.StringType })) { entry ->
                val date = parseDate(entry.arguments?.getString("date"))
                DayScreen(
                    vm,
                    initialDate = date,
                    onOpenNote = openNote,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                "note/{date}/{id}",
                arguments = listOf(
                    navArgument("date") { type = NavType.StringType },
                    navArgument("id") { type = NavType.LongType },
                ),
            ) { entry ->
                NoteEditorScreen(
                    vm,
                    date = parseDate(entry.arguments?.getString("date")),
                    noteId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}

private fun parseDate(raw: String?): LocalDate =
    raw?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
