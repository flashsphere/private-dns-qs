package com.flashsphere.privatednsqs.datastore

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferenceKeys {
    private const val SETTINGS_VERSION = 3

    val VERSION = PreferenceKey(intPreferencesKey("version"), SETTINGS_VERSION)
    val DNS_OFF_TOGGLE = PreferenceKey(booleanPreferencesKey("toggle_off"), true)
    val DNS_AUTO_TOGGLE = PreferenceKey(booleanPreferencesKey("toggle_auto"), true)
    val REQUIRE_UNLOCK = PreferenceKey(booleanPreferencesKey("require_unlock"), false)
    val IMAGE_ID_SEQUENCE = PreferenceKey(longPreferencesKey("image_id_sequence"), 0)
    val SHOW_IN_TILE_TITLE = PreferenceKey(booleanPreferencesKey("show_in_tile_title"), false)
    val DNS_AUTO_AS_INACTIVE_TILE = PreferenceKey(booleanPreferencesKey("dns_auto_as_inactive_tile"), false)
    val DNS_OFF_SHORTCUT = PreferenceKey(booleanPreferencesKey("shortcut_off"), true)
    val DNS_AUTO_SHORTCUT = PreferenceKey(booleanPreferencesKey("shortcut_auto"), true)
    val DNS_TOGGLE_SHORTCUT = PreferenceKey(booleanPreferencesKey("shortcut_toggle"), true)

    @Deprecated("Not used since migrating to datastore")
    val FIRST_RUN = booleanPreferencesKey("first_run")
    @Deprecated("Deprecated since version 2")
    val DNS_ON_TOGGLE = booleanPreferencesKey("toggle_on")
    @Deprecated("Deprecated since version 3")
    val DNS_PROVIDERS = stringPreferencesKey("dns_providers")
    @Deprecated("Deprecated since version 3")
    val ID_SEQUENCE = longPreferencesKey("id_sequence")
    @Deprecated("Deprecated since version 3")
    val DNS_SCHEDULE = stringPreferencesKey("dns_schedule")
}

class PreferenceKey<T>(
    val key: Preferences.Key<T>,
    val defaultValue: T,
)