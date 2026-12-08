package com.flashsphere.privatednsqs.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue.EndToStart
import androidx.compose.material3.SwipeToDismissBoxValue.Settled
import androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.flashsphere.privatednsqs.R
import com.flashsphere.privatednsqs.ui.theme.AppTheme
import com.flashsphere.privatednsqs.ui.theme.AppTypography
import com.flashsphere.privatednsqs.util.DnsConfigSchedule
import com.flashsphere.privatednsqs.util.DnsConfiguration
import com.flashsphere.privatednsqs.util.absolutePathIfExists
import com.flashsphere.privatednsqs.util.getFormattedApplyTime
import com.flashsphere.privatednsqs.util.iconsDir
import com.flashsphere.privatednsqs.util.toLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import kotlin.time.Duration.Companion.hours

@Composable
fun SelectDnsDialog(
    configsFlow: StateFlow<List<DnsConfiguration>>,
    currentConfigFlow: StateFlow<DnsConfiguration>,
    dnsConfigScheduleFlow: StateFlow<DnsConfigSchedule?>,
    onCancelSchedule: () -> Unit,
    onRunScheduleNow: () -> Unit,
    onSelect: (DnsConfiguration) -> Unit,
    onSelectWithRevert: (DnsConfiguration, Long) -> Unit,
    notificationsGrantedState: State<Boolean>,
    ignoreBatteryGrantedState: State<Boolean>,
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
                        configsFlow = configsFlow,
                        currentConfigFlow = currentConfigFlow,
                        dnsConfigScheduleFlow = dnsConfigScheduleFlow,
                        onCancelSchedule = onCancelSchedule,
                        onRunScheduleNow = onRunScheduleNow,
                        onSelect = onSelect,
                        onSelectWithRevert = onSelectWithRevert,
                        notificationsGrantedState = notificationsGrantedState,
                        ignoreBatteryGrantedState = ignoreBatteryGrantedState,
                        openApp = openApp,
                        onDismiss = onDismiss,
                    )
                }
            },
        )
    }
}

@Composable
private fun SelectDnsDialogContent(
    configsFlow: StateFlow<List<DnsConfiguration>>,
    currentConfigFlow: StateFlow<DnsConfiguration>,
    dnsConfigScheduleFlow: StateFlow<DnsConfigSchedule?>,
    onSelect: (DnsConfiguration) -> Unit,
    onSelectWithRevert: (DnsConfiguration, Long) -> Unit,
    onCancelSchedule: () -> Unit,
    onRunScheduleNow: () -> Unit,
    notificationsGrantedState: State<Boolean>,
    ignoreBatteryGrantedState: State<Boolean>,
    openApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val configs = configsFlow.collectAsStateWithLifecycle().value
    val currentConfig = currentConfigFlow.collectAsStateWithLifecycle().value

    val selectedIndex = configs.indexOf(currentConfig)

    val backgroundColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceBright
    } else {
        MaterialTheme.colorScheme.surfaceDim
    }

    var showDurationPicker by rememberSaveable { mutableStateOf<DnsConfiguration?>(null) }

    Column(modifier = Modifier
        .heightIn(max = 380.dp)
        .widthIn(max = 380.dp)
        .padding(top = 24.dp, bottom = 8.dp)
        .padding(horizontal = 20.dp)
    ) {
        DnsScheduleInfo(
            dnsConfigScheduleFlow = dnsConfigScheduleFlow,
            onCancel = onCancelSchedule,
            onRunNow = onRunScheduleNow,
        )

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
                    DnsConfigItem(
                        item = item,
                        onSelect = onSelect,
                        onSelectDuration = { showDurationPicker = it },
                        selected = selectedIndex == index,
                        backgroundColor = backgroundColor,
                    )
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

    showDurationPicker?.let { dnsConfig ->
        val notificationsGranted = notificationsGrantedState.value
        val ignoreBatteryGranted = ignoreBatteryGrantedState.value

        if (!notificationsGranted || !ignoreBatteryGranted) {
            PermissionsDialog(
                notificationsGranted = notificationsGranted,
                ignoreBatteryGranted = ignoreBatteryGranted,
                onDismiss = { showDurationPicker = null }
            )
        } else {
            DurationPickerDialog(
                onSelect = { onSelectWithRevert(dnsConfig, it) },
                onDismiss = { showDurationPicker = null },
            )
        }
    }
}

@Composable
private fun DnsConfigItem(
    item: DnsConfiguration,
    onSelect: (DnsConfiguration) -> Unit,
    onSelectDuration: (DnsConfiguration) -> Unit,
    selected: Boolean,
    backgroundColor: Color,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val dismissState = rememberNoFlingSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !selected,
        enableDismissFromEndToStart = !selected,
        backgroundContent = { DnsConfigItemSwipeBackground(dismissState) },
        onDismiss = { direction ->
            when (direction) {
                StartToEnd,
                EndToStart -> onSelectDuration(item)
                else -> {}
            }
            scope.launch { dismissState.reset() }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        backgroundColor
                    }
                )
                .clickable(
                    onClick = { onSelect(item) }
                )
                .padding(horizontal = 16.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val textColor = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onBackground
            }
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
    }
}

@Composable
private fun DnsConfigItemSwipeBackground(state: SwipeToDismissBoxState) {
    val alignment = when (state.dismissDirection) {
        StartToEnd -> Alignment.CenterStart
        EndToStart -> Alignment.CenterEnd
        Settled -> return
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = alignment) {
            Icon(
                painter = painterResource(R.drawable.ic_timer),
                contentDescription = stringResource(R.string.select_duration)
            )
        }
    }
}

@Composable
private fun DnsScheduleInfo(
    dnsConfigScheduleFlow: StateFlow<DnsConfigSchedule?>,
    onRunNow: () -> Unit,
    onCancel: () -> Unit,
) {
    val dnsConfigSchedule = dnsConfigScheduleFlow.collectAsStateWithLifecycle().value ?: return

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current

    val dismissState = rememberNoFlingSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { DnsScheduleSwipeBackground(dismissState) },
        onDismiss = { direction ->
            when (direction) {
                StartToEnd -> onRunNow()
                EndToStart -> onCancel()
                Settled -> scope.launch { dismissState.reset() }
            }
        },
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val configBgColor = if (isSystemInDarkTheme()) {
                    MaterialTheme.colorScheme.surfaceBright
                } else {
                    MaterialTheme.colorScheme.surfaceDim
                }
                val configTextColor = MaterialTheme.colorScheme.onBackground

                val text = remember(dnsConfigSchedule) {
                    val placeholder = '\uFFFC'

                    val template = resources.getString(R.string.reverting_to, placeholder,
                        dnsConfigSchedule.getFormattedApplyTime(context))
                    val parts = template.split(placeholder, limit = 2)

                    buildAnnotatedString {
                        append(parts[0])
                        if (parts.size == 2) {
                            withStyle(
                                SpanStyle(
                                    color = configTextColor,
                                    background = configBgColor,
                                ),
                            ) {
                                append(" ${dnsConfigSchedule.config.toLabel(resources)} ")
                            }
                            append(parts[1])
                        }
                    }
                }

                Text(
                    modifier = Modifier.padding(vertical = 2.dp),
                    text = text,
                    style = AppTypography.bodyMedium,
                )
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun DnsScheduleSwipeBackground(state: SwipeToDismissBoxState) {
    val [alignment, backgroundColor, iconRes] = when (state.dismissDirection) {
        StartToEnd -> Triple(
            Alignment.CenterStart,
            MaterialTheme.colorScheme.primaryContainer,
            R.drawable.ic_check,
        )
        EndToStart -> Triple(
            Alignment.CenterEnd,
            MaterialTheme.colorScheme.errorContainer,
            R.drawable.ic_delete,
        )
        Settled -> return
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.medium,
        color = backgroundColor,
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = alignment) {
            Icon(
                painterResource(iconRes),
                contentDescription = stringResource(R.string.revert_now)
            )
        }
    }
}

@Preview
@Composable
private fun SelectDnsDialogPreview() {
    val configs = remember {
        MutableStateFlow(listOf(
            DnsConfiguration.Off,
            DnsConfiguration.Auto,
            DnsConfiguration.On("one", null, null),
            DnsConfiguration.On("two two two two two two two two two two two two " +
                    "two two two two two two two two two two two two two two two", null, null),
            DnsConfiguration.On("three", "Label for DNS three", null),
            DnsConfiguration.On("four", "Label label label label label label", null),
        ))
    }

    Surface(Modifier.fillMaxSize()) {
        SelectDnsDialog(
            configsFlow = configs,
            currentConfigFlow = remember { MutableStateFlow(configs.value[2]) },
            dnsConfigScheduleFlow = remember {
                MutableStateFlow(DnsConfigSchedule(
                    config = configs.value[5],
                    applyAtEpochMillis = System.currentTimeMillis() + 24.hours.inWholeMilliseconds
                ))
            },
            onCancelSchedule = {},
            onRunScheduleNow = {},
            onSelect = {},
            onSelectWithRevert = { _, _ -> },
            notificationsGrantedState = remember { mutableStateOf(false) },
            ignoreBatteryGrantedState = remember { mutableStateOf(false) },
            openApp = {},
            onDismiss = {},
        )
    }
}
