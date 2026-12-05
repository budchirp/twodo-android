package dev.cankolay.twodo.android.presentation.composable

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppLayout
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppRefreshableLazyColumn
import dev.cankolay.twodo.android.presentation.navigation.route.Route

@Composable
fun OnboardingLayout(
    route: Route,
    title: String,
    description: String,
    isLoading: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    lazyContent: LazyListScope.() -> Unit,
    content: @Composable () -> Unit = {},
) {
    val context = LocalContext.current

    val icon = remember(key1 = context.packageName) {
        context.packageManager.getApplicationIcon(
            context.packageName,
        ).toBitmap().asImageBitmap()
    }

    AppLayout(
        route = route,
        windowInsets = WindowInsets.safeDrawing,
        topBar = {},
        bottomBar = {
            if (actions != null) {
                NavigationBar {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        actions()
                    }
                }
            }
        },
    ) {
        AppRefreshableLazyColumn(
            isLoading = isLoading,
            onRefresh = { onRefresh?.invoke() },
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Image(
                        bitmap = icon,
                        modifier = Modifier
                            .size(size = 64.dp),
                        contentDescription = null,
                    )


                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )

                        Text(
                            text = description,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }
            }

            lazyContent()
        }

        content()
    }
}
