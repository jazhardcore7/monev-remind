package id.magang.absenmonev.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import id.magang.absenmonev.ServiceLocator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

private object Routes {
    const val ONBOARDING = "onboarding"
    const val MAIN = "main"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavigation() {
    // Tujuan awal dibaca sekali saja agar perubahan pengaturan tidak membangun ulang NavHost.
    val onboardingDone by remember {
        flow { emit(ServiceLocator.settings.settings.first().onboardingDone) }
    }.collectAsStateWithLifecycle(initialValue = null)
    val done = onboardingDone ?: return

    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = if (done) Routes.MAIN else Routes.ONBOARDING) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onFinished = {
                nav.navigate(Routes.MAIN) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
            })
        }
        composable(Routes.MAIN) {
            MainScreen(
                onOpenHistory = { nav.navigate(Routes.HISTORY) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.HISTORY) { HistoryScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
    }
}
