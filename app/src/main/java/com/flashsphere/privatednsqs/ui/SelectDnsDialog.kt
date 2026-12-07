package com.flashsphere.privatednsqs.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.flashsphere.privatednsqs.R
import com.flashsphere.privatednsqs.ui.theme.AppTheme
import com.flashsphere.privatednsqs.ui.theme.AppTypography
import com.flashsphere.privatednsqs.util.DnsConfiguration
import com.flashsphere.privatednsqs.util.TemporaryDnsState
import com.flashsphere.privatednsqs.util.absolutePathIfExists
import com.flashsphere.privatednsqs.util.iconsDir
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.time.Duration.Companion.milliseconds


@Composable
fun SelectDnsDialog(
    configs: SnapshotStateList<DnsConfiguration>,
    currentConfig: DnsConfiguration,
    showTemporaryDns: Boolean,
    temporaryDnsState: TemporaryDnsState?,
    onSelect: (config: DnsConfiguration) -> Unit,
    onSelectTemporary: (config: DnsConfiguration, durationMillis: Long) -> Unit,
    openApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppTheme {
        Dialog(
            onDismissRequest = onDismiss,
            content = {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = AlertDialogDefaults.containerColor,
                    tonalElevation = AlertDialogDefaults.TonalElevation,
                ) {
                    SelectDnsDialogContent(
                        configs = configs,
                        currentConfig = currentConfig,
                        showTemporaryDns = showTemporaryDns,
                        temporaryDnsState = temporaryDnsState,
                        onSelect = onSelect,
                        onSelectTemporary = onSelectTemporary,
                        openApp = openApp,
                        onDismiss = onDismiss,
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectDnsDialogContent(
    configs: SnapshotStateList<DnsConfiguration>,
    currentConfig: DnsConfiguration,
    showTemporaryDns: Boolean,
    temporaryDnsState: TemporaryDnsState?,
    onSelect: (config: DnsConfiguration) -> Unit,
    onSelectTemporary: (config: DnsConfiguration, durationMillis: Long) -> Unit,
    openApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val selectedIndex = configs.indexOf(currentConfig)
    val backgroundColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceBright
    } else {
        MaterialTheme.colorScheme.surfaceDim
    }

    var durationDialogItem by remember { mutableStateOf<DnsConfiguration?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(temporaryDnsState) {
        while (temporaryDnsState != null) {
            val remainingMs = temporaryDnsState.endTimeMillis - System.currentTimeMillis()
            val updateDelay = if (remainingMs <= 60_000L) {
                1000L
            } else {
                val millisToNextMinute = remainingMs % 60_000L
                if (millisToNextMinute > 100L) millisToNextMinute else 60_000L
            }
            delay(updateDelay.milliseconds)
            now = System.currentTimeMillis()
        }
    }

    Column(modifier = Modifier
        .heightIn(max = 380.dp)
        .widthIn(max = 380.dp)
        .padding(top = 24.dp, bottom = 8.dp)
        .padding(horizontal = 20.dp)
    ) {
        if (temporaryDnsState != null) {
            val remainingMs = temporaryDnsState.endTimeMillis - now
            val timeString = formatRemainingTime(remainingMs)
            val prevConfig = temporaryDnsState.previousConfig
            val prevConfigName = getDnsConfigName(prevConfig, context)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.returning_to_prefix),
                        style = AppTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = backgroundColor,
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            text = prevConfigName,
                            style = AppTypography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = stringResource(R.string.returning_to_suffix, timeString),
                        style = AppTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        Box(Modifier.weight(weight = 1F, fill = false)) {
            if (configs.isEmpty()) {
                CircularProgressIndicator(
                    Modifier.align(Alignment.Center)
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = configs,
                    key = { index, _ -> index },
                ) { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (selectedIndex == index) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                backgroundColor
                            }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val textColor = if (selectedIndex == index) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        }

                        Row(
                            modifier = Modifier
                                .weight(1F)
                                .clickable(onClick = { onSelect(item) })
                                .padding(horizontal = 16.dp)
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (item is DnsConfiguration.On) {
                                val iconPath = remember(item.icon) {
                                    item.icon?.let { File(context.iconsDir, it).absolutePathIfExists }
                                }

                                if (iconPath != null) {
                                    AsyncImage(
                                        modifier = Modifier.size(24.dp),
                                        model = iconPath,
                                        contentDescription = stringResource(R.string.icon),
                                        colorFilter = ColorFilter.tint(textColor),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                            } else {
                                Icon(
                                    modifier = Modifier.size(24.dp),
                                    painter = painterResource(id = item.mode.iconResId),
                                    contentDescription = stringResource(R.string.icon),
                                    tint = textColor,
                                )
                                Spacer(Modifier.width(8.dp))
                            }

                            when (item) {
                                is DnsConfiguration.On -> {
                                    Column(Modifier.weight(1F)) {
                                        var hostnameStyle = AppTypography.bodyMedium
                                        if (!item.label.isNullOrBlank()) {
                                            hostnameStyle = AppTypography.bodySmall

                                            Text(
                                                text = item.label,
                                                color = textColor,
                                                style = AppTypography.bodyMedium
                                            )
                                            Spacer(Modifier.height(2.dp))
                                        }
                                        Text(
                                            text = item.hostname,
                                            color = textColor,
                                            style = hostnameStyle
                                        )
                                    }
                                }
                                else -> {
                                    Text(
                                        modifier = Modifier.weight(1F),
                                        color = textColor,
                                        text = stringResource(item.mode.labelResId),
                                        style = AppTypography.bodyMedium
                                    )
                                }
                            }
                        }

                        val isCurrent = selectedIndex == index
                        val isPreviousTarget = temporaryDnsState != null && temporaryDnsState.previousConfig == item
                        val shouldShowTimer = showTemporaryDns && if (temporaryDnsState == null) {
                            !isCurrent
                        } else {
                            !isPreviousTarget
                        }

                        if (shouldShowTimer) {
                            val tooltipState = rememberTooltipState()
                            Tooltip(
                                state = tooltipState,
                                text = stringResource(R.string.temporary_dns),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .padding(end = 4.dp)
                                        .combinedClickable(
                                            onClick = { durationDialogItem = item },
                                            onLongClick = { coroutineScope.launch { tooltipState.show() } }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_timer_custom),
                                        contentDescription = stringResource(R.string.temporary_dns),
                                        tint = textColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = openApp) { Text(stringResource(R.string.settings)) }
            Spacer(Modifier.weight(1F))
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    }

    if (durationDialogItem != null) {
        val item = durationDialogItem!!
        CustomAlertDialog(
            onDismissRequest = { durationDialogItem = null },
            title = { Text(stringResource(R.string.select_duration)) },
            content = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val durations = listOf(
                        stringResource(R.string.duration_1_min) to 1 * 60_000L,
                        stringResource(R.string.duration_5_min) to 5 * 60_000L,
                        stringResource(R.string.duration_15_min) to 15 * 60_000L,
                        stringResource(R.string.duration_30_min) to 30 * 60_000L,
                        stringResource(R.string.duration_1_h) to 60 * 60_000L,
                        stringResource(R.string.duration_2_h) to 2 * 60 * 60_000L,
                        stringResource(R.string.duration_4_h) to 4 * 60 * 60_000L,
                        stringResource(R.string.duration_8_h) to 8 * 60 * 60_000L,
                        stringResource(R.string.duration_12_h) to 12 * 60 * 60_000L,
                    )
                    durations.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { pair ->
                                val label = pair.first
                                val durationMs = pair.second
                                TextButton(
                                    modifier = Modifier.weight(1F),
                                    onClick = {
                                        durationDialogItem = null
                                        onSelectTemporary(item, durationMs)
                                    }
                                ) {
                                    Text(
                                        text = label,
                                        style = AppTypography.bodyMedium
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1F))
                            }
                        }
                    }

                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            durationDialogItem = null
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    val totalMinutes = hour * 60 + minute
                                    if (totalMinutes > 0) {
                                        onSelectTemporary(item, totalMinutes * 60_000L)
                                    }
                                },
                                0,
                                30,
                                true
                            ).show()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.duration_custom),
                            style = AppTypography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            buttons = {
                TextButton(onClick = { durationDialogItem = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

private fun getDnsConfigName(config: DnsConfiguration, context: android.content.Context): String {
    return when (config) {
        is DnsConfiguration.Off -> context.getString(config.mode.labelResId)
        is DnsConfiguration.Auto -> context.getString(config.mode.labelResId)
        is DnsConfiguration.On -> {
            if (!config.label.isNullOrBlank()) config.label else config.hostname
        }
    }
}

private fun formatRemainingTime(millis: Long): String {
    if (millis <= 0) return "0 s"
    val seconds = millis / 1000
    if (seconds < 60) return "$seconds s"
    val minutes = seconds / 60
    if (minutes < 60) return "$minutes min"
    val hours = minutes / 60
    val remMinutes = minutes % 60
    return if (remMinutes > 0) {
        "$hours h $remMinutes min"
    } else {
        "$hours h"
    }
}

@Preview
@Composable
private fun SelectDnsDialogPreview() {
    val configs = remember {
        mutableStateListOf(
            DnsConfiguration.Off,
            DnsConfiguration.Auto,
            DnsConfiguration.On("one", null, null),
            DnsConfiguration.On("two two two two two two two two two two two two " +
                    "two two two two two two two two two two two two two two two", null, null),
            DnsConfiguration.On("three", "Label for DNS three", null),
            DnsConfiguration.On("four", null, null),
        )
    }
    Surface(Modifier.fillMaxSize()) {
        SelectDnsDialog(
            configs = configs,
            currentConfig = DnsConfiguration.On("one", null, null),
            showTemporaryDns = true,
            temporaryDnsState = TemporaryDnsState(
                previousConfig = DnsConfiguration.Off,
                endTimeMillis = System.currentTimeMillis() + 900_000L
            ),
            onSelect = {},
            onSelectTemporary = { _, _ -> },
            openApp = {},
            onDismiss = {},
        )
    }
}
