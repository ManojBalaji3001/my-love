package com.mb.mylove.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mb.mylove.R
import com.mb.mylove.data.prefs.UserSettings
import com.mb.mylove.domain.AgeRules
import com.mb.mylove.services.Ads
import com.mb.mylove.services.Routes
import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import com.mb.mylove.ui.checkin.CheckinScreen
import com.mb.mylove.ui.journal.EntryEditorScreen
import com.mb.mylove.ui.journal.JournalScreen
import com.mb.mylove.ui.journal.JournalsScreen
import com.mb.mylove.ui.me.AddDateScreen
import com.mb.mylove.ui.me.AddPersonScreen
import com.mb.mylove.ui.me.CalendarScreen
import com.mb.mylove.ui.me.MeScreen
import com.mb.mylove.ui.me.PeopleScreen
import com.mb.mylove.ui.me.PersonScreen
import com.mb.mylove.ui.me.ProfileScreen
import com.mb.mylove.ui.me.SettingsScreen
import com.mb.mylove.ui.account.AccountScreen
import com.mb.mylove.ui.account.AccountViewModel
import com.mb.mylove.data.remote.Session
import com.mb.mylove.ui.us.StoriesNotBuiltScreen
import com.mb.mylove.ui.us.UsLinkedScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mb.mylove.ui.us.StoriesSignedOutScreen
import com.mb.mylove.ui.us.UsLockedScreen
import com.mb.mylove.ui.vibe.VibeScreen
import java.time.LocalDate

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private object Dest {
    const val VIBE = "vibe"
    const val US = "us"
    const val JOURNALS = "journals"
    const val STORIES = "stories"
    const val ME = "me"
    const val SIGN_IN = "signin"
    const val PEOPLE = "people"
    const val ADD_PERSON = "people/add"
    const val SETTINGS = "settings"
    const val PROFILE = "profile"
    fun journal(personId: Long) = "journal/$personId"
    fun entry(personId: Long, epochDay: Long) = "journal/$personId/$epochDay"
    fun person(id: Long) = "people/$id"
    fun addDate(personId: Long? = null) = "dates/add?personId=${personId ?: -1}"
}

/** The five tabs and every screen reachable from them. The tab bar shows only on the tab screens. */
@Composable
fun MainNav(
    settings: UserSettings,
    pendingRoute: String?,
    onRouteConsumed: () -> Unit,
    ads: Ads,
    firstLaunch: Boolean,
    openedFromNotification: Boolean,
) {
    val nav = rememberNavController()
    // One account view model for the whole app, so every tab sees the same session.
    val accountViewModel: AccountViewModel = hiltViewModel()
    val session by accountViewModel.session.collectAsStateWithLifecycle()
    val showStories = remember(settings.dobEpochDay) {
        // Stories is for users aged 16 and over; younger users do not see the tab at all.
        AgeRules.canUsePublicFeatures(settings.dobEpochDay?.let(LocalDate::ofEpochDay), LocalDate.now())
    }
    val tabs = remember(showStories) {
        listOfNotNull(
            Tab(Dest.VIBE, R.string.tab_vibe, Icons.Filled.Home),
            Tab(Dest.US, R.string.tab_us, Icons.Filled.Favorite),
            Tab(Dest.JOURNALS, R.string.tab_journal, Icons.AutoMirrored.Filled.MenuBook),
            Tab(Dest.STORIES, R.string.tab_stories, Icons.Filled.AutoStories).takeIf { showStories },
            Tab(Dest.ME, R.string.tab_me, Icons.Filled.Person),
        )
    }
    val currentRoute = nav.currentBackStackEntryAsState().value?.destination?.route

    // Ads start once the main app is on screen (so after first launch and after the app lock), and
    // an app open ad is offered each time the app comes back to the front.
    val activity = LocalContext.current as? Activity
    val foregrounds by ads.foregrounds.collectAsStateWithLifecycle()
    val adsReady by ads.ready.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        val dob = settings.dobEpochDay?.let(LocalDate::ofEpochDay)
        val under18 = dob == null || AgeRules.ageOn(dob, LocalDate.now()) < 18
        activity?.let { ads.start(it, under18) }
    }
    LaunchedEffect(foregrounds, adsReady) {
        activity?.let { ads.showAppOpenIfAllowed(it, firstLaunch, openedFromNotification, currentRoute) }
    }

    // A tapped notification names the screen to open. Only routes we know are followed.
    LaunchedEffect(pendingRoute) {
        val route = pendingRoute ?: return@LaunchedEffect
        when {
            route.startsWith(Routes.CHECKIN) -> nav.navigate(Routes.CHECKIN) { launchSingleTop = true }
            route == Routes.CALENDAR -> nav.navigate(Routes.CALENDAR) { launchSingleTop = true }
        }
        onRouteConsumed()
    }

    Scaffold(
        bottomBar = {
            if (tabs.any { it.route == currentRoute }) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { nav.openTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        // Tab screens have no top bar of their own, so they take the scaffold's insets here.
        // Inner screens bring their own Scaffold and handle insets themselves.
        NavHost(nav, startDestination = Dest.VIBE, modifier = Modifier.fillMaxSize()) {
            composable(Dest.VIBE) {
                Box(Modifier.padding(padding)) {
                    VibeScreen(
                        onOpenMe = { nav.openTab(Dest.ME) },
                        onOpenCheckin = { nav.navigate(Routes.CHECKIN) },
                        onOpenJournal = { nav.openTab(Dest.JOURNALS) },
                        onAddDate = { nav.navigate(Dest.addDate()) },
                        onOpenCalendar = { nav.navigate(Routes.CALENDAR) },
                        onSignIn = { nav.navigate(Dest.SIGN_IN) },
                        session = session,
                    )
                }
            }
            composable(Dest.US) {
                Box(Modifier.padding(padding)) {
                    when (val current = session) {
                        is Session.Linked -> UsLinkedScreen(current.partnerName ?: stringResource(R.string.partner))
                        else -> UsLockedScreen(onSignIn = { nav.navigate(Dest.SIGN_IN) })
                    }
                }
            }
            composable(Dest.JOURNALS) {
                Box(Modifier.padding(padding)) {
                    JournalsScreen(onOpenJournal = { nav.navigate(Dest.journal(it)) }, onAddPerson = { nav.navigate(Dest.ADD_PERSON) })
                }
            }
            composable(Dest.STORIES) {
                Box(Modifier.padding(padding)) {
                    if (session.isSignedIn) StoriesNotBuiltScreen() else StoriesSignedOutScreen(onSignIn = { nav.navigate(Dest.SIGN_IN) })
                }
            }
            composable(Dest.ME) {
                Box(Modifier.padding(padding)) {
                    MeScreen(
                        onEditProfile = { nav.navigate(Dest.PROFILE) },
                        onPeople = { nav.navigate(Dest.PEOPLE) },
                        onCalendar = { nav.navigate(Routes.CALENDAR) },
                        onSettings = { nav.navigate(Dest.SETTINGS) },
                        onAccount = { nav.navigate(Dest.SIGN_IN) },
                        session = session,
                    )
                }
            }

            composable(Routes.CHECKIN) { CheckinScreen(onBack = nav::popBackStack) }
            composable(Dest.SIGN_IN) { AccountScreen(onBack = nav::popBackStack, viewModel = accountViewModel) }
            composable(Dest.PROFILE) { ProfileScreen(onBack = nav::popBackStack) }
            composable(Dest.SETTINGS) { SettingsScreen(onBack = nav::popBackStack, onSignIn = { nav.navigate(Dest.SIGN_IN) }, session = session) }
            composable(Routes.CALENDAR) { CalendarScreen(onBack = nav::popBackStack, onAddDate = { nav.navigate(Dest.addDate()) }, ads = ads) }
            composable(
                "dates/add?personId={personId}",
                arguments = listOf(navArgument("personId") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val personId = entry.arguments?.getLong("personId")?.takeIf { it >= 0 }
                AddDateScreen(presetPersonId = personId, onBack = nav::popBackStack)
            }

            composable(Dest.PEOPLE) {
                PeopleScreen(
                    onBack = nav::popBackStack,
                    onOpenPerson = { nav.navigate(Dest.person(it)) },
                    onAddPerson = { nav.navigate(Dest.ADD_PERSON) },
                )
            }
            composable(Dest.ADD_PERSON) {
                AddPersonScreen(
                    onBack = nav::popBackStack,
                    onAdded = { id ->
                        nav.popBackStack()
                        nav.navigate(Dest.person(id))
                    },
                )
            }
            composable("people/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                PersonScreen(
                    personId = entry.arguments?.getLong("id") ?: return@composable,
                    onBack = nav::popBackStack,
                    onOpenJournal = { nav.navigate(Dest.journal(it)) },
                    onAddDate = { nav.navigate(Dest.addDate(it)) },
                )
            }

            composable("journal/{personId}", arguments = listOf(navArgument("personId") { type = NavType.LongType })) { entry ->
                val personId = entry.arguments?.getLong("personId") ?: return@composable
                JournalScreen(personId, onBack = nav::popBackStack, onOpenEntry = { day -> nav.navigate(Dest.entry(personId, day)) })
            }
            composable(
                "journal/{personId}/{epochDay}",
                arguments = listOf(
                    navArgument("personId") { type = NavType.LongType },
                    navArgument("epochDay") { type = NavType.LongType },
                ),
            ) { entry ->
                EntryEditorScreen(
                    personId = entry.arguments?.getLong("personId") ?: return@composable,
                    epochDay = entry.arguments?.getLong("epochDay") ?: return@composable,
                    onBack = nav::popBackStack,
                )
            }
        }
    }
}

/** Switches tab the way a tab bar should: one copy of each tab, and its state kept. */
private fun NavHostController.openTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
