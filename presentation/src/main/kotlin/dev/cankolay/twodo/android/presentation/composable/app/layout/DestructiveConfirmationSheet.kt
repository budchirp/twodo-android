package dev.cankolay.twodo.android.presentation.composable.app.layout

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.cankolay.twodo.android.presentation.R
import dev.cankolay.twodo.android.presentation.core.OperationState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DestructiveConfirmationSheet(
    title: String,
    description: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    result: OperationState = OperationState.Idle,
) {
    val isLoading = result.isLoading

    AppBottomSheet(
        title = title,
        description = description,
        onDismiss = onDismiss,
        result = result,
        onRefresh = onConfirm,
        actions = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(text = stringResource(id = R.string.cancel))
            }

            Button(
                enabled = !isLoading,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                onClick = onConfirm,
            ) {
                Text(text = confirmText)
            }
        },
    )
}
