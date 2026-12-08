package com.flashsphere.privatednsqs.ui

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.flashsphere.privatednsqs.R

@Composable
fun PermissionsDialog(
    notificationsGranted: Boolean,
    ignoreBatteryGranted: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) return@rememberLauncherForActivityResult

        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }

        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        }
    }

    CustomAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        title = {
            Text(stringResource(R.string.permissions), style = MaterialTheme.typography.titleLarge)
        },
        content = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Box {
                        if (notificationsGranted) {
                            Icon(
                                modifier = Modifier.align(Alignment.TopEnd),
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row {
                            Column(Modifier.weight(1F)) {
                                Text(stringResource(R.string.permission_notification), style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(4.dp))
                                Text(stringResource(R.string.permission_notification_desc))
                            }

                            Spacer(Modifier.width(8.dp))

                            if (!notificationsGranted) {
                                Button(onClick = {
                                    notificationPermissionLauncher.launch(POST_NOTIFICATIONS)
                                }) {
                                    Text(stringResource(R.string.grant))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                Box {
                    if (ignoreBatteryGranted) {
                        Icon(
                            modifier = Modifier.align(Alignment.TopEnd),
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row {
                        Column(Modifier.weight(1F)) {
                            Text(stringResource(R.string.permission_ignore_battery), style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.permission_ignore_battery_desc))
                        }

                        Spacer(Modifier.width(8.dp))

                        if (!ignoreBatteryGranted) {
                            Button(onClick = {
                                Toast.makeText(context, R.string.permission_ignore_battery_help, Toast.LENGTH_LONG).show()
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    ),
                                )
                            }) {
                                Text(stringResource(R.string.grant))
                            }
                        }
                    }
                }
            }
        },
        buttons = {
            Spacer(Modifier.weight(1F))
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.cancel))
            }
        },
    )
}

@Preview
@Composable
private fun PermissionsDialogPreview() {
    Surface(Modifier.fillMaxSize()) {
        PermissionsDialog(
            notificationsGranted = true,
            ignoreBatteryGranted = false,
            onDismiss = {},
        )
    }
}
