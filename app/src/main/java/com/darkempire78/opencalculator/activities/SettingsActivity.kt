package com.darkempire78.opencalculator.activities

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.ImageView
import android.widget.SeekBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import com.darkempire78.opencalculator.MyPreferences
import com.darkempire78.opencalculator.R
import com.darkempire78.opencalculator.Themes
import com.darkempire78.opencalculator.calculator.parser.NumberingSystem
import com.darkempire78.opencalculator.util.ScientificMode
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Themes
        val themes = Themes(this)
        themes.applyDayNightOverride()
        setTheme(themes.getTheme())

        // Fix view for SDK 35
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(android.R.id.content)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.updatePadding(
                left = systemBars.left,
                top = systemBars.top,
                right = systemBars.right,
                bottom = systemBars.bottom
            )

            insets
        }

        setContentView(R.layout.settings_activity)

        if (savedInstanceState == null) {
            supportFragmentManager
                .beginTransaction()
                .replace(R.id.settings, SettingsFragment())
                .commit()
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Change status bar color
        if (MyPreferences(this).theme == 1) {
            window.statusBarColor = ContextCompat.getColor(
                this,
                R.color.amoled_background_color
            )
        } else {
            window.statusBarColor = ContextCompat.getColor(
                this,
                R.color.background_color
            )
        }

        // Back button
        findViewById<ImageView>(R.id.settings_back_button)
            .setOnClickListener {
                finish()
            }
    }

    class SettingsFragment : PreferenceFragmentCompat() {

        companion object {
            private const val BACKGROUND_URI_KEY = "as_calc_background_uri"
            private const val BACKGROUND_OPACITY_KEY = "as_calc_background_opacity"
            private const val DEFAULT_OPACITY = 100
        }

        private val backgroundPicker =
            registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->

                if (uri != null) {
                    try {
                        requireContext().contentResolver
                            .takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )

                        preferences.edit()
                            .putString(BACKGROUND_URI_KEY, uri.toString())
                            .apply()

                        findPreference<Preference>("as_calc_change_background")
                            ?.summary = "Custom background selected"

                    } catch (e: Exception) {
                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Unable to select image")
                            .setMessage("Please select another image.")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }

        private val preferences by lazy {
            PreferenceManager.getDefaultSharedPreferences(requireContext())
        }

        override fun onCreatePreferences(
            savedInstanceState: Bundle?,
            rootKey: String?
        ) {
            setPreferencesFromResource(R.xml.root_preferences, rootKey)

            // App Language
            val appLanguagePreference =
                findPreference<Preference>(
                    "darkempire78.opencalculator.APP_LANGUAGE"
                )

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                appLanguagePreference?.isVisible = false
            } else {
                appLanguagePreference?.summary =
                    Locale.getDefault().displayLanguage
            }

            appLanguagePreference?.setOnPreferenceClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launchChangeAppLanguageIntent()
                }
                true
            }

            // Theme
            val appThemePreference =
                findPreference<Preference>(
                    "darkempire78.opencalculator.APP_THEME_SELECTOR"
                )

            appThemePreference?.summary =
                Themes(requireContext()).getThemeNameFromId(
                    MyPreferences(requireContext()).theme
                )

            appThemePreference?.setOnPreferenceClickListener {
                Themes.openDialogThemeSelector(requireContext())
                true
            }

            // Numbering System
            val appNumberingSystemPreference =
                findPreference<Preference>(
                    "darkempire78.opencalculator.NUMBERING_SYSTEM"
                )

            appNumberingSystemPreference?.summary =
                NumberingSystem.getDescription(
                    MyPreferences(requireContext()).numberingSystem
                )

            appNumberingSystemPreference?.setOnPreferenceClickListener {
                openDialogNumberingSystemSelector(requireContext())
                true
            }

            // Scientific Mode
            val scientificModeTypesSystemPreference =
                findPreference<Preference>(
                    "darkempire78.opencalculator.SCIENTIFIC_MODE_ENABLED_BY_DEFAULT"
                )

            val storedType = MyPreferences(requireContext()).scientificMode

            val scientificModeType =
                ScientificMode.getScientificModeType(storedType)

            val typeDescription =
                ScientificMode.getScientificModeTypeDescription(
                    requireContext(),
                    scientificModeType
                )

            scientificModeTypesSystemPreference?.summary = typeDescription

            scientificModeTypesSystemPreference?.setOnPreferenceClickListener {
                openDialogScientificModeSelector(requireContext())
                true
            }

            // Custom Background Settings
            setupBackgroundPreferences()
        }

        // Background Preferences
        private fun setupBackgroundPreferences() {

            val changeBackground =
                findPreference<Preference>("as_calc_change_background")

            val backgroundOpacity =
                findPreference<Preference>("as_calc_background_opacity")

            val resetBackground =
                findPreference<Preference>("as_calc_reset_background")

            // Show current background status
            val savedUri = preferences.getString(BACKGROUND_URI_KEY, null)

            changeBackground?.summary =
                if (savedUri != null) {
                    "Custom background selected"
                } else {
                    "Choose a photo from your gallery"
                }

            // Show current opacity
            updateOpacitySummary(backgroundOpacity)

            // Change Background
            changeBackground?.setOnPreferenceClickListener {
                backgroundPicker.launch(arrayOf("image/*"))
                true
            }

            // Background Opacity
            backgroundOpacity?.setOnPreferenceClickListener {
                openBackgroundOpacityDialog(backgroundOpacity)
                true
            }

            // Reset Background
            resetBackground?.setOnPreferenceClickListener {

                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Reset Background?")
                    .setMessage(
                        "Are you sure you want to restore the default background?"
                    )
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Reset") { _, _ ->

                        val oldUri = preferences.getString(
                            BACKGROUND_URI_KEY,
                            null
                        )

                        if (oldUri != null) {
                            try {
                                requireContext().contentResolver
                                    .releasePersistableUriPermission(
                                        Uri.parse(oldUri),
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    )
                            } catch (_: Exception) {
                            }
                        }

                        preferences.edit()
                            .remove(BACKGROUND_URI_KEY)
                            .putInt(
                                BACKGROUND_OPACITY_KEY,
                                DEFAULT_OPACITY
                            )
                            .apply()

                        changeBackground?.summary =
                            "Choose a photo from your gallery"

                        updateOpacitySummary(backgroundOpacity)
                    }
                    .show()

                true
            }
        }

        // Update Opacity Summary
        private fun updateOpacitySummary(preference: Preference?) {

            val opacity = preferences.getInt(
                BACKGROUND_OPACITY_KEY,
                DEFAULT_OPACITY
            )

            preference?.summary = "$opacity% opacity"
        }

        // Background Opacity Dialog
        private fun openBackgroundOpacityDialog(
            preference: Preference?
        ) {

            val currentOpacity = preferences.getInt(
                BACKGROUND_OPACITY_KEY,
                DEFAULT_OPACITY
            )

            val seekBar = SeekBar(requireContext()).apply {
                max = 100
                progress = currentOpacity

                setPadding(
                    24,
                    24,
                    24,
                    24
                )
            }

            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Background Opacity")
                .setMessage("Adjust your background photo transparency.")
                .setView(seekBar)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply") { _, _ ->

                    val opacity = seekBar.progress

                    preferences.edit()
                        .putInt(BACKGROUND_OPACITY_KEY, opacity)
                        .apply()

                    preference?.summary = "$opacity% opacity"
                }
                .show()
        }

        // Numbering System Dialog
        private fun openDialogNumberingSystemSelector(context: Context) {

            val prefs = MyPreferences(context)

            val builder = MaterialAlertDialogBuilder(context)
            builder.background =
                ContextCompat.getDrawable(context, R.drawable.rounded)

            val numberingSystem = hashMapOf(
                0 to NumberingSystem.INTERNATIONAL.description,
                1 to NumberingSystem.INDIAN.description
            )

            val checkedItem = prefs.numberingSystem

            builder.setSingleChoiceItems(
                numberingSystem.values.toTypedArray(),
                checkedItem
            ) { dialog, which ->

                when (which) {
                    0 -> prefs.numberingSystem = 0
                    1 -> prefs.numberingSystem = 1
                }

                dialog.dismiss()
                reloadActivity(requireContext())
            }

            builder.create().show()
        }

        // Scientific Mode Dialog
        private fun openDialogScientificModeSelector(context: Context) {

            val prefs = MyPreferences(context)

            val builder = MaterialAlertDialogBuilder(context)
            builder.background =
                ContextCompat.getDrawable(context, R.drawable.rounded)

            val scientificMode = hashMapOf(
                0 to context.getString(
                    R.string.settings_general_scientific_mode_deactivate_desc
                ),
                1 to context.getString(
                    R.string.settings_general_scientific_mode_desc
                ),
                2 to context.getString(
                    R.string.settings_general_scientific_mode_hide_desc
                )
            )

            val checkedItem = prefs.scientificMode

            builder.setSingleChoiceItems(
                scientificMode.values.toTypedArray(),
                checkedItem
            ) { dialog, which ->

                when (which) {
                    0 -> prefs.scientificMode = 0
                    1 -> prefs.scientificMode = 1
                    2 -> prefs.scientificMode = 2
                }

                dialog.dismiss()
                reloadActivity(requireContext())
            }

            builder.create().show()
        }

        // Reload Activity
        private fun reloadActivity(context: Context) {
            (context as Activity).finish()
            ContextCompat.startActivity(context, context.intent, null)
        }

        // Change App Language
        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        fun launchChangeAppLanguageIntent() {

            try {
                Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                    data = Uri.fromParts(
                        "package",
                        requireContext().packageName,
                        null
                    )
                    startActivity(this)
                }
            } catch (e: Exception) {

                try {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts(
                            "package",
                            requireContext().packageName,
                            null
                        )
                        startActivity(this)
                    }
                } catch (e: Exception) {
                    println(e)
                }
            }
        }
    }
}
