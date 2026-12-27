package com.northfield.pourscale.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.BuildConfig
import com.northfield.pourscale.R
import com.northfield.pourscale.ui.PourScaleUiState

@Composable
fun SettingsSheet(
    state: PourScaleUiState,
    onDynamicColorChange: (Boolean) -> Unit,
    onBrandNameChange: (String) -> Unit,
    onSignInGoogle: (Activity) -> Unit,
    onSignOutGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onShareJsonBackup: () -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)

        BrandingAndThemeCard(
            brandName = state.preferences.companyBrandName,
            useDynamicColor = state.preferences.useDynamicColor,
            onBrandNameChange = onBrandNameChange,
            onDynamicColorChange = onDynamicColorChange,
        )

        CloudSyncCard(
            state = state,
            activity = activity,
            onSignInGoogle = onSignInGoogle,
            onSignOutGoogle = onSignOutGoogle,
            onSyncNow = onSyncNow,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onShareJsonBackup,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_export_json_backup))
            }
            Button(
                onClick = onOpenSubscription,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_upgrade_button"),
            ) {
                Text(
                    stringResource(
                        if (state.entitlement.isPro) {
                            R.string.action_manage_pro
                        } else {
                            R.string.action_pourscale_pro
                        },
                    ),
                )
            }
        }

        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL))
                runCatching { context.startActivity(intent) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.action_privacy_policy))
        }
    }
}

@Composable
private fun BrandingAndThemeCard(
    brandName: String,
    useDynamicColor: Boolean,
    onBrandNameChange: (String) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.branding_section_title), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = brandName,
                onValueChange = onBrandNameChange,
                label = { Text(stringResource(R.string.branding_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.dynamic_color_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.dynamic_color_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = useDynamicColor,
                    onCheckedChange = onDynamicColorChange,
                    modifier = Modifier.testTag("dynamic_color_switch"),
                )
            }
        }
    }
}

@Composable
private fun CloudSyncCard(
    state: PourScaleUiState,
    activity: Activity?,
    onSignInGoogle: (Activity) -> Unit,
    onSignOutGoogle: () -> Unit,
    onSyncNow: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Optional Cloud Sync (${BuildConfig.FIREBASE_TENANT_ID})",
                style = MaterialTheme.typography.titleMedium,
            )
            val email = state.cloudSync.signedInEmail
            Text(
                text = if (email != null) {
                    "Signed in as $email · ${state.cloudSync.lastSyncLabel}"
                } else {
                    stringResource(R.string.cloud_sync_offline_desc)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (email == null) {
                    OutlinedButton(
                        onClick = { if (activity != null) onSignInGoogle(activity) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("google_signin_button"),
                    ) {
                        Text(stringResource(R.string.action_google_signin))
                    }
                } else {
                    OutlinedButton(
                        onClick = onSignOutGoogle,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.action_sign_out))
                    }
                }
                Button(
                    onClick = onSyncNow,
                    enabled = !state.cloudSync.isSyncing,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sync_now_button"),
                ) {
                    Text(
                        stringResource(
                            if (state.cloudSync.isSyncing) R.string.action_syncing else R.string.action_sync_now,
                        ),
                    )
                }
            }
        }
    }
}
