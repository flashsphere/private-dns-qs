package com.flashsphere.privatednsqs.ui

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.flashsphere.privatednsqs.R
import com.flashsphere.privatednsqs.ui.theme.AppTypography
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@Composable
fun DurationPickerDialog(
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val locale = LocalLocale.current.platformLocale
    val measureFormatter = remember(locale) {
        MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
    }

    CustomAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.select_duration)) },
        content = {
            FlowRow(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                maxItemsInEachRow = 3,
            ) {
                durations.forEach { duration ->
                    TextButton(
                        modifier = Modifier.weight(1F),
                        onClick = {
                            val endTimeInMillis = System.currentTimeMillis() + duration.inWholeMilliseconds
                            onSelect(endTimeInMillis)
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = duration.toLabel(measureFormatter),
                            style = AppTypography.bodyMedium
                        )
                    }
                }
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showTimePicker = true }
                ) {
                    Text(
                        text = stringResource(R.string.select_time),
                        style = AppTypography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    if (showTimePicker) {
        TimePickerDialog(
            onCancel = { showTimePicker = false },
            onConfirm = { state ->
                val now = ZonedDateTime.now()
                val endTimeInMillis = now
                    .withHour(state.hour)
                    .withMinute(state.minute)
                    .truncatedTo(ChronoUnit.MINUTES)
                    .run {
                        if (this.isBefore(now)) {
                            this.plusDays(1)
                        } else {
                            this
                        }
                    }
                    .toInstant()
                    .toEpochMilli()
                onSelect(endTimeInMillis)
            },
        )
    }
}

private val durations = listOf(
    1.minutes,
    5.minutes,
    15.minutes,
    30.minutes,
    1.hours,
    2.hours,
    4.hours,
    8.hours,
    12.hours,
)

private fun Duration.toLabel(formatter: MeasureFormat): String {
    val measure = if (inWholeHours >= 1) {
        Measure(inWholeHours, MeasureUnit.HOUR)
    } else {
        Measure(inWholeMinutes, MeasureUnit.MINUTE)
    }
    return formatter.format(measure)
}

@Preview
@Composable
private fun DurationPickerDialogPreview() {
    Surface(Modifier.fillMaxSize()) {
        DurationPickerDialog(
            onSelect = {},
            onDismiss = {},
        )
    }
}
