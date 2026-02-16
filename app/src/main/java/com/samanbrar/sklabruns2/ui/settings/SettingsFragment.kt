package com.samanbrar.sklabruns2.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.samanbrar.sklabruns2.ui.settings.ProfileActivity
import com.samanbrar.sklabruns2.R

class SettingsFragment : PreferenceFragmentCompat() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.fragment_settings, rootKey)

        // 1) Opens the existing profile UI
        findPreference<Preference>("pref_profile")?.setOnPreferenceClickListener {
            // the profile screen is an Activity in this app
            startActivity(Intent(requireContext(), ProfileActivity::class.java))
            true
        }

        // 2) Webpage goes to external browser
        findPreference<Preference>("pref_webpage")?.intent =
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.sfu.ca/computing.html"))

        // 3) Show the current selected unit as summary (nice UX)
        findPreference<ListPreference>("pref_units")?.apply {
            summaryProvider = ListPreference.SimpleSummaryProvider.getInstance()
        }

        // 4) Show current comment snippet as summary
        findPreference<EditTextPreference>("pref_comments")?.apply {
            // Summary will always reflect the saved text (or "Not set")
            summaryProvider = Preference.SummaryProvider<EditTextPreference> { pref ->
                val v = pref.text
                if (v.isNullOrBlank()) "Not set" else v
            }
        }
    }
}