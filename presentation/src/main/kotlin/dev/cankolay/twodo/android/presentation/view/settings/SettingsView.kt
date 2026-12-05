package dev.cankolay.twodo.android.presentation.view.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.cankolay.twodo.android.presentation.composable.ErrorCard
import dev.cankolay.twodo.android.presentation.composable.app.AppLinearProgressIndicator
import dev.cankolay.twodo.android.presentation.composable.app.Icon
import dev.cankolay.twodo.android.presentation.composable.app.SettingItem
import dev.cankolay.twodo.android.presentation.composable.app.SettingsGroup
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppLayout
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppLazyColumn
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.navigation.route.Route
import dev.cankolay.twodo.android.presentation.navigation.route.getDetails
import dev.cankolay.twodo.android.presentation.viewmodel.user.AccountUiState
import dev.cankolay.twodo.android.presentation.viewmodel.user.AccountViewModel

@Composable
fun SettingsView(onNavigate: (Route) -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsContent(
        state = state,
        actions = SettingsActions(onRefresh = viewModel::refresh, onNavigate = onNavigate),
    )
}

@Composable
internal fun SettingsContent(state: AccountUiState, actions: SettingsActions) {
    AppLayout(route = Route.Settings) {
        AppLinearProgressIndicator(isLoading = state.load.isLoading)

        AppLazyColumn(contentPadding = PaddingValues(vertical = 16.dp)) {
            val load = state.load
            if (load is OperationState.Failure) {
                item {
                    ErrorCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        error = load.error.message,
                        onRefresh = actions.onRefresh,
                    )
                }
            }
            item {
                val coupleDetails = Route.Couple.getDetails()

                SettingsGroup(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    items =
                        buildList {
                            state.user?.let { user ->
                                add(
                                    SettingItem(
                                        title = user.name,
                                        leadingContent = { Icon(icon = Icons.Default.Person) },
                                        onClick = { actions.onNavigate(Route.Profile) },
                                    )
                                )
                            }

                            add(
                                SettingItem(
                                    title = coupleDetails.title,
                                    leadingContent = { Icon(icon = coupleDetails.icon.default) },
                                    onClick = { actions.onNavigate(Route.Couple) },
                                )
                            )
                        },
                )
            }

            item {
                val routes = listOf(Route.Appearance, Route.Languages, Route.About)

                SettingsGroup(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    items =
                        routes.map { route ->
                            val details = route.getDetails()

                            SettingItem(
                                title = details.title,
                                description = details.description,
                                leadingContent = { Icon(icon = details.icon.default) },
                                onClick = { actions.onNavigate(route) },
                            )
                        },
                )
            }
        }
    }
}

internal data class SettingsActions(val onRefresh: () -> Unit, val onNavigate: (Route) -> Unit)
