package com.flashsphere.privatednsqs.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.flashsphere.privatednsqs.BaseViewModelTest
import com.flashsphere.privatednsqs.room.DnsProvider
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.seconds

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class SuggestionsTest : BaseViewModelTest() {
    @Test
    fun getSuggestions_return_all_suggestions_if_text_is_empty() = runTest(timeout = 10.seconds) {
        val viewModel = createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        val suggestions = viewModel.getSuggestions("")
        advanceUntilIdle()

        assertThat(suggestions).hasSize(suggestions.size)
        assertThat(suggestions).isEqualTo(suggestions)
    }

    @Test
    fun getSuggestions_return_matched_suggestions_based_on_text() = runTest(timeout = 10.seconds) {
        val viewModel = createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        val suggestions = viewModel.getSuggestions("mullvad")
        advanceUntilIdle()

        assertThat(suggestions).hasSize(6)
        assertThat(suggestions).isEqualTo(setOf(
            "dns.mullvad.net",
            "adblock.dns.mullvad.net",
            "base.dns.mullvad.net",
            "extended.dns.mullvad.net",
            "family.dns.mullvad.net",
            "all.dns.mullvad.net",
        ))
    }

    @Test
    fun getSuggestions_exclude_items_from_existing_dns_providers() = runTest(timeout = 10.seconds) {
        appRepository.addDnsProviders(listOf(
            DnsProvider(
                hostname = "dns.mullvad.net",
                enabled = true,
                icon = null,
            ),
        ))
        advanceUntilIdle()

        val viewModel = createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        val suggestions = viewModel.getSuggestions("mullvad")
        advanceUntilIdle()

        assertThat(suggestions).hasSize(5)
        assertThat(suggestions).isEqualTo(setOf(
            "adblock.dns.mullvad.net",
            "base.dns.mullvad.net",
            "extended.dns.mullvad.net",
            "family.dns.mullvad.net",
            "all.dns.mullvad.net",
        ))
    }

    @Test
    fun getSuggestions_does_not_return_results_when_text_exactly_matches_suggestions() = runTest(timeout = 10.seconds) {
        val viewModel = createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        val suggestions = viewModel.getSuggestions("one.one.one.one")
        advanceUntilIdle()

        assertThat(suggestions).isEmpty()
    }
}
