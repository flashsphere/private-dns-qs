package com.flashsphere.privatednsqs.util

import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import androidx.core.graphics.drawable.toIcon
import com.flashsphere.privatednsqs.R
import java.io.File

class TileInfoFactory(
    private val context: Context,
    private val fileOperations: FileOperations,
) {
    private val iconSizePx = context.resources.getDimensionPixelSize(R.dimen.qs_tile_icon_size)

    suspend fun create(
        dnsConfiguration: DnsConfiguration,
        showInTileTitle: Boolean,
        dnsAutoAsInactiveTile: Boolean,
    ): TileInfo {
        val dnsMode = dnsConfiguration.mode
        val displayLabel = when (dnsConfiguration) {
            is DnsConfiguration.On -> {
                dnsConfiguration.label.takeUnless(String?::isNullOrBlank)
                    ?: dnsConfiguration.hostname.takeIf(String::isNotBlank)
            }
            else -> null
        } ?: context.getString(dnsMode.labelResId)

        val label: String
        val subtitle: String?
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            label = displayLabel
            subtitle = null
        } else if (showInTileTitle) {
            label = displayLabel
            subtitle = if (dnsConfiguration is DnsConfiguration.On && !dnsConfiguration.label.isNullOrBlank()) {
                dnsConfiguration.hostname
            } else {
                null
            }
        } else {
            label = context.getString(R.string.tile_name)
            subtitle = displayLabel
        }

        val state = if (dnsConfiguration is DnsConfiguration.Auto && dnsAutoAsInactiveTile) {
            Tile.STATE_INACTIVE
        } else {
            dnsMode.tileState
        }

        val icon = toIcon(dnsConfiguration)

        return TileInfo(
            label = label,
            subtitle = subtitle,
            state = state,
            stateDescription = displayLabel,
            icon = icon,
            contentDescription = context.getString(R.string.tile_name),
        )
    }

    private suspend fun toIcon(dnsConfiguration: DnsConfiguration): Icon {
        if (dnsConfiguration is DnsConfiguration.On && !dnsConfiguration.icon.isNullOrBlank()) {
            val bitmap = fileOperations.toBitmap(
                context = context,
                file = File(context.iconsDir, dnsConfiguration.icon),
                targetSizePx = iconSizePx,
            )
            if (bitmap != null) {
                return bitmap.toIcon()
            }
        }
        return Icon.createWithResource(context, dnsConfiguration.mode.iconResId)
    }
}
