package com.flashsphere.privatednsqs.activity

import android.os.Bundle
import androidx.annotation.CallSuper
import androidx.core.content.pm.ShortcutManagerCompat
import com.flashsphere.privatednsqs.PrivateDnsApplication
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.ui.NoPermissionMessage
import com.flashsphere.privatednsqs.ui.SnackbarMessage
import com.flashsphere.privatednsqs.util.DnsConfiguration
import com.flashsphere.privatednsqs.util.PrivateDns
import com.flashsphere.privatednsqs.util.toLabel
import jakarta.inject.Inject

abstract class DnsShortcutActivity : BaseActivity() {
    @Inject lateinit var privateDns: PrivateDns
    @Inject lateinit var settingsRepository: SettingsRepository

    protected open val showToastAfterSet: Boolean = false

    abstract fun getDnsConfig(): DnsConfiguration?

    @CallSuper
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        reportShortcutUsed()
        if (privateDns.hasPermission()) {
            getDnsConfig()?.let {
                privateDns.setDnsConfig(it)
                if (showToastAfterSet) showToast(it)
            }
        } else {
            showMessage(NoPermissionMessage)
        }
        finish()
    }

    private fun showToast(dnsConfig: DnsConfiguration) {
        val application = this.application
        if (application !is PrivateDnsApplication) return

        application.showToast(dnsConfig.toLabel(resources))
    }

    protected fun showMessage(message: SnackbarMessage) {
        MainActivity.startActivity(this, message)
    }

    protected fun reportShortcutUsed() {
        val shortcutId = intent?.action
        if (shortcutId?.startsWith("privatedns.shortcut.") == true) {
            ShortcutManagerCompat.reportShortcutUsed(this, shortcutId)
        }
    }
}