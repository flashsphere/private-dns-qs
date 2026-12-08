package com.flashsphere.privatednsqs.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import com.flashsphere.privatednsqs.R
import java.time.ZonedDateTime

@Composable
fun TimePickerDialog(
    title: @Composable () -> Unit = {},
    onCancel: () -> Unit,
    onConfirm: (TimePickerState) -> Unit,
) {
    val currentTime = ZonedDateTime.now()
    val context = LocalContext.current
    val timePickerState = rememberTimePickerState(
        initialHour = currentTime.hour,
        initialMinute = currentTime.minute,
        is24Hour = DateFormat.is24HourFormat(context),
    )

    CustomAlertDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.width(IntrinsicSize.Min),
        content = {
            val layoutType = TimePickerDefaults.layoutType()
            if (layoutType == TimePickerLayoutType.Horizontal) {
                title()
                TimePicker(state = timePickerState, layoutType = layoutType,
                    colors = TimePickerDefaults.colors(
                        periodSelectorContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ))
            } else {
                Column {
                    title()
                    TimePicker(state = timePickerState, layoutType = layoutType,
                        colors = TimePickerDefaults.colors(
                            periodSelectorContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ))
                }
            }
        },
        buttons = {
            Spacer(Modifier.weight(1F))
            TextButton(onClick = onCancel) {
                Text(text = stringResource(id = R.string.cancel))
            }
            TextButton(onClick = { onConfirm(timePickerState) }) {
                Text(text = stringResource(id = android.R.string.ok))
            }
        },
    )
}

@Preview
@Composable
private fun TimePickerDialogPreview() {
    Surface(Modifier.fillMaxSize()) {
        TimePickerDialog(
            title = { Text("Some title") },
            onCancel = {},
            onConfirm = {},
        )
    }
}
