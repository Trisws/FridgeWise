package com.example.fridgewise.ui.screens.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fridgewise.R
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import com.example.fridgewise.ui.viewmodels.SettingsViewModel

/** Stateful settings screen: reminder toggle plus the Android 13+ notification permission flow (AC 4.4, 4.5). */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val context = LocalContext.current
    val remindersEnabled by viewModel.remindersEnabled.collectAsStateWithLifecycle()
    var hasPermission by remember { mutableStateOf(hasNotificationPermission(context)) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

    // The user may grant or revoke the permission in system settings while we are in the background.
    LifecycleResumeEffect(Unit) {
        hasPermission = hasNotificationPermission(context)
        onPauseOrDispose {}
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        permissionDenied = !granted
        // Denied: the toggle stays off and the explanation row is shown.
        viewModel.setRemindersEnabled(granted)
    }

    SettingsContent(
        remindersOn = remindersEnabled && hasPermission,
        showPermissionWarning = !hasPermission && (remindersEnabled || permissionDenied),
        onRemindersToggle = { enabled ->
            when {
                !enabled -> viewModel.setRemindersEnabled(false)
                hasPermission -> viewModel.setRemindersEnabled(true)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onOpenSystemSettings = { context.startActivity(notificationSettingsIntent(context)) },
        onBack = onBack,
    )
}

/** Stateless settings UI (S4 in docs/02-ux-ui.md). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    remindersOn: Boolean,
    showPermissionWarning: Boolean,
    onRemindersToggle: (Boolean) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            ListItem(
                supportingContent = { Text(stringResource(R.string.settings_reminders_description)) },
                // The whole row is the touch target; the Switch itself is decorative for accessibility.
                trailingContent = { Switch(checked = remindersOn, onCheckedChange = null) },
                modifier = Modifier
                    .heightIn(min = Dimens.minTouchTarget)
                    .toggleable(value = remindersOn, role = Role.Switch, onValueChange = onRemindersToggle),
            ) {
                Text(stringResource(R.string.settings_reminders_title))
            }
            if (showPermissionWarning) {
                PermissionWarning(onOpenSystemSettings = onOpenSystemSettings)
            }
        }
    }
}

@Composable
private fun PermissionWarning(onOpenSystemSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = Dimens.sm),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.width(Dimens.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_permission_denied),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onOpenSystemSettings) {
                Text(stringResource(R.string.action_open_settings))
            }
        }
    }
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

private fun notificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

@PreviewLightDark
@Composable
private fun SettingsOnPreview() {
    FridgeWiseTheme {
        SettingsContent(
            remindersOn = true,
            showPermissionWarning = false,
            onRemindersToggle = {},
            onOpenSystemSettings = {},
            onBack = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SettingsOffPreview() {
    FridgeWiseTheme {
        SettingsContent(
            remindersOn = false,
            showPermissionWarning = false,
            onRemindersToggle = {},
            onOpenSystemSettings = {},
            onBack = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SettingsPermissionDeniedPreview() {
    FridgeWiseTheme {
        SettingsContent(
            remindersOn = false,
            showPermissionWarning = true,
            onRemindersToggle = {},
            onOpenSystemSettings = {},
            onBack = {},
        )
    }
}
