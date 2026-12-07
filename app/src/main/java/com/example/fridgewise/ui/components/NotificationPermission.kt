package com.example.fridgewise.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fridgewise.ui.viewmodels.SettingsViewModel

/** Android 13+ and the POST_NOTIFICATIONS runtime permission is not granted yet. */
fun needsNotificationRuntimePermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

/** The app can actually post notifications: runtime permission (13+) and not blocked in system settings. */
fun canPostNotifications(context: Context): Boolean =
    !needsNotificationRuntimePermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

/**
 * Asks for POST_NOTIFICATIONS once per install when reminders are on (default) and the permission is missing,
 * so the scheduled reminder does not fail silently (AC 4.5). Denial turns reminders off.
 */
@Composable
fun NotificationPermissionOnFirstRun(
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }
    LaunchedEffect(Unit) {
        if (viewModel.shouldRequestNotificationPermission() && needsNotificationRuntimePermission(context)) {
            // Marked before launching so recreation or returning to the dashboard never asks twice.
            viewModel.onNotificationPermissionRequested()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
