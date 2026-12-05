package com.flashsphere.privatednsqs.datastore

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferenceKeys {
    private const val SETTINGS_VERSION = 2

    val VERSION = PreferenceKey(intPreferencesKey("version"), SETTINGS_VERSION)
    val DNS_OFF_TOGGLE = PreferenceKey(booleanPreferencesKey("toggle_off"), true)
    val DNS_AUTO_TOGGLE = PreferenceKey(booleanPreferencesKey("toggle_auto"), true)
    val REQUIRE_UNLOCK = PreferenceKey(booleanPreferencesKey("require_unlock"), false)
    val DNS_PROVIDERS = PreferenceKey(stringPreferencesKey("dns_providers"), "[]")
    val ID_SEQUENCE = PreferenceKey(longPreferencesKey("id_sequence"), 0)
    val IMAGE_ID_SEQUENCE = PreferenceKey(longPreferencesKey("image_id_sequence"), 0)
    val SHOW_IN_TILE_TITLE = PreferenceKey(booleanPreferencesKey("show_in_tile_title"), false)
    val DNS_AUTO_AS_INACTIVE_TILE = PreferenceKey(booleanPreferencesKey("dns_auto_as_inactive_tile"), false)
    val SHOW_TEMPORARY_DNS = PreferenceKey(booleanPreferencesKey("show_temporary_dns"), true)
    val DNS_OFF_SHORTCUT = PreferenceKey(booleanPreferencesKey("shortcut_off"), true)
    val DNS_AUTO_SHORTCUT = PreferenceKey(booleanPreferencesKey("shortcut_auto"), true)
    val DNS_TOGGLE_SHORTCUT = PreferenceKey(booleanPreferencesKey("shortcut_toggle"), true)

    val TEMP_DNS_ACTIVE = PreferenceKey(booleanPreferencesKey("temp_dns_active"), false)
    val TEMP_DNS_END_TIME = PreferenceKey(longPreferencesKey("temp_dns_end_time"), 0L)
    val TEMP_DNS_PREV_MODE = PreferenceKey(stringPreferencesKey("temp_dns_prev_mode"), "")
    val TEMP_DNS_PREV_HOSTNAME = PreferenceKey(stringPreferencesKey("temp_dns_prev_hostname"), "")
    val TEMP_DNS_PREV_LABEL = PreferenceKey(stringPreferencesKey("temp_dns_prev_label"), "")
    val TEMP_DNS_PREV_ICON = PreferenceKey(stringPreferencesKey("temp_dns_prev_icon"), "")

    @Deprecated("Not used since migrating to datastore")
    val FIRST_RUN = booleanPreferencesKey("first_run")
    @Deprecated("Deprecated since version 2")
    val DNS_ON_TOGGLE = booleanPreferencesKey("toggle_on")
}

class PreferenceKey<T>(
    val key: Preferences.Key<T>,
    val defaultValue: T,
)