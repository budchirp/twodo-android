package dev.cankolay.twodo.android.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.cankolay.twodo.android.presentation.composable.app.AppCircularProgressIndicator
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppMainLayout
import dev.cankolay.twodo.android.presentation.composition.ProvideNavBackStack
import dev.cankolay.twodo.android.presentation.composition.ProvideNotesLayout
import dev.cankolay.twodo.android.presentation.navigation.AppNavigation
import dev.cankolay.twodo.android.presentation.theme.AppTheme
import dev.cankolay.twodo.android.presentation.view.LoginErrorSheet
import dev.cankolay.twodo.android.presentation.view.StartupErrorView
import dev.cankolay.twodo.android.presentation.viewmodel.application.AppUiState
import dev.cankolay.twodo.android.presentation.viewmodel.application.AppViewModel
import dev.cankolay.twodo.android.presentation.viewmodel.application.SettingsUiState
import dev.cankolay.twodo.android.presentation.viewmodel.application.SettingsViewModel

@Composable
fun AppUI(appViewModel: AppViewModel, settingsViewModel: SettingsViewModel) {
    val state by appViewModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.uiState.collectAsStateWithLifecycle()

    AppContent(
        state = state,
        settings = settings,
        authUrl = appViewModel.authUrl,
        onLogout = appViewModel::logout,
        onRetry = appViewModel::retry,
        onDismissError = appViewModel::dismissError,
    )
}

@Composable
internal fun AppContent(
    state: AppUiState,
    settings: SettingsUiState,
    authUrl: String,
    onLogout: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
) {
    AppTheme(settingsState = settings.settings) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            val route = state.phase.route
            Box(modifier = Modifier.fillMaxSize()) {
                if (!settings.isLoading && route != null) key(state.id) {
                    ProvideNavBackStack(startRoute = route) {
                        AppMainLayout {
                            ProvideNotesLayout {
                                AppNavigation(
                                    authUrl = authUrl,
                                    onLogout = onLogout,
                                    startup = {
                                        StartupErrorView(
                                            result = state.result,
                                            onRetry = onRetry,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
                AppCircularProgressIndicator(
                    isLoading = settings.isLoading || route == null,
                    modifier = Modifier.align(alignment = Alignment.Center),
                )
            }
            state.error?.let { error ->
                LoginErrorSheet(error = error, onDismiss = onDismissError)
            }
        }
    }
}
