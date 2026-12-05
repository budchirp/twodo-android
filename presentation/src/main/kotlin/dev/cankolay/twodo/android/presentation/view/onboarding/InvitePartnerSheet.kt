package dev.cankolay.twodo.android.presentation.view.onboarding

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.cankolay.twodo.android.presentation.R
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppBottomSheet
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.form.FormField
import dev.cankolay.twodo.android.presentation.form.FormTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InvitePartnerSheet(
    username: FormField<String>,
    result: OperationState,
    actions: CoupleSetupActions,
) {
    val isLoading = result.isLoading

    AppBottomSheet(
        title = stringResource(id = R.string.invite_partner),
        onDismiss = actions.onDismissSheet,
        result = result,
        onRefresh = actions.onInvite,
        actions = {
            Button(
                enabled = username.value.isNotBlank() && !isLoading,
                onClick = actions.onInvite
            ) {
                Text(text = stringResource(id = R.string.invite))
            }
        },
    ) {
        item {
            FormTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                field = username,
                enabled = !isLoading,
                onValueChange = actions.onUsernameChange,
                label = stringResource(id = R.string.username),
                onSubmit = actions.onInvite,
            )
        }
    }
}
