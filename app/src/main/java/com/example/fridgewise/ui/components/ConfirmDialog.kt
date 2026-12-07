package com.example.fridgewise.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.example.fridgewise.R
import com.example.fridgewise.ui.theme.FridgeWiseTheme

/** Destructive confirmation dialog (e.g. delete item). Confirm button uses the error color. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = stringResource(R.string.action_cancel),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } },
    )
}

@PreviewLightDark
@Composable
private fun ConfirmDialogPreview() {
    FridgeWiseTheme {
        ConfirmDialog(
            title = "Xoá \"Sữa tươi\"?",
            message = "Thao tác này không thể hoàn tác.",
            confirmLabel = "Xoá",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
