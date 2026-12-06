package dev.cankolay.twodo.android.presentation.view.onboarding

import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.cankolay.twodo.android.presentation.R
import dev.cankolay.twodo.android.presentation.composable.OnboardingLayout
import dev.cankolay.twodo.android.presentation.composable.app.Icon
import dev.cankolay.twodo.android.presentation.composable.app.SettingItem
import dev.cankolay.twodo.android.presentation.composable.app.SettingsGroup
import dev.cankolay.twodo.android.presentation.navigation.route.Route

@Composable
fun WelcomeView(authUrl: String) {
    val context = LocalContext.current

    WelcomeContent(
        onLogin = {
            val intent = CustomTabsIntent.Builder().setShowTitle(true).build()

            intent.launchUrl(context, authUrl.toUri())
        }
    )
}

@Composable
private fun WelcomeContent(onLogin: () -> Unit) {
    OnboardingLayout(
        route = Route.Welcome,
        title = stringResource(id = R.string.welcome),
        description = stringResource(id = R.string.welcome_desc),
        actions = {
            Button(modifier = Modifier.fillMaxWidth(), onClick = onLogin) {
                Text(text = stringResource(id = R.string.continue_with_unibyte))
            }
        },
        lazyContent = {
            item {
                SettingsGroup(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    items =
                        listOf(
                            SettingItem(
                                title = stringResource(id = R.string.feature_1),
                                description = stringResource(id = R.string.feature_1_desc),
                                leadingContent = { Icon(icon = Icons.Default.Checklist) },
                            ),
                            SettingItem(
                                title = stringResource(id = R.string.feature_2),
                                description = stringResource(id = R.string.feature_2_desc),
                                leadingContent = { Icon(icon = Icons.Default.Edit) },
                            ),
                            SettingItem(
                                title = stringResource(id = R.string.feature_3),
                                description = stringResource(id = R.string.feature_3_desc),
                                leadingContent = { Icon(icon = Icons.Default.CalendarMonth) },
                            ),
                            SettingItem(
                                title = stringResource(id = R.string.feature_4),
                                description = stringResource(id = R.string.feature_4_desc),
                                leadingContent = { Icon(icon = Icons.Default.MonitorHeart) },
                            ),
                        ),
                )
            }
        },
    )
}
