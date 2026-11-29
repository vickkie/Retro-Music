/*
 * Copyright (c) 2020 Hemanth Savarla.
 *
 * Licensed under the GNU General Public License v3
 *
 * This is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 */
package code.name.monkey.retromusic.fragments.settings

import android.media.MediaScannerConnection
import android.os.Bundle
import android.os.Environment
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import code.name.monkey.appthemehelper.common.prefs.supportv7.ATEListPreference
import code.name.monkey.retromusic.LANGUAGE_NAME
import code.name.monkey.retromusic.LAST_ADDED_CUTOFF
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.SCAN_MUSIC_LIBRARY
import code.name.monkey.retromusic.extensions.installLanguageAndRecreate
import code.name.monkey.retromusic.fragments.LibraryViewModel
import code.name.monkey.retromusic.fragments.ReloadType.HomeSections
import code.name.monkey.retromusic.fragments.folder.FoldersFragment
import code.name.monkey.retromusic.fragments.folder.ScanViewModel
import code.name.monkey.retromusic.helper.ScanMusicBottomSheet
import code.name.monkey.retromusic.misc.FolderMediaScannerCompletionListener
import code.name.monkey.retromusic.util.FileUtil
import code.name.monkey.retromusic.util.PreferenceUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.io.File

/**
 * @author Hemanth S (h4h13).
 */

class OtherSettingsFragment : AbsSettingsFragment() {
    private val libraryViewModel by activityViewModel<LibraryViewModel>()
    private val scanViewModel: ScanViewModel by activityViewModels()

    override fun invalidateSettings() {
        val languagePreference: ATEListPreference? = findPreference(LANGUAGE_NAME)
        languagePreference?.setOnPreferenceChangeListener { _, _ ->
            restartActivity()
            return@setOnPreferenceChangeListener true
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        PreferenceUtil.languageCode =
            AppCompatDelegate.getApplicationLocales().toLanguageTags().ifEmpty { "auto" }
        addPreferencesFromResource(R.xml.pref_advanced)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val preference: Preference? = findPreference(LAST_ADDED_CUTOFF)
        preference?.setOnPreferenceChangeListener { lastAdded, newValue ->
            setSummary(lastAdded, newValue)
            libraryViewModel.forceReload(HomeSections)
            true
        }
        findPreference<Preference>(SCAN_MUSIC_LIBRARY)
            ?.setOnPreferenceClickListener {
                startMusicLibraryScan()
                true
            }
        val languagePreference: Preference? = findPreference(LANGUAGE_NAME)
        languagePreference?.setOnPreferenceChangeListener { prefs, newValue ->
            setSummary(prefs, newValue)
            if (newValue as? String == "auto") {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
            } else {
                // Install the languages from Play Store first and then set the application locale
                requireActivity().installLanguageAndRecreate(newValue.toString()) {
                    AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags(
                            newValue as? String
                        )
                    )
                }
            }
            true
        }
    }

    private fun startMusicLibraryScan() {
        val musicDir = Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_MUSIC
        )
        val target = if (musicDir != null && musicDir.isDirectory) {
            musicDir
        } else {
            Environment.getExternalStorageDirectory()
        }
        val sheet = ScanMusicBottomSheet.newInstance(target)
        sheet.listener = object : ScanMusicBottomSheet.ScanMusicStartListener {
            override fun onMusicScanStart(fileToScan: File) {
                scanViewModel.notifyScanStarted()
                lifecycleScope.launch {
                    val paths = withContext(Dispatchers.IO) {
                        val all = linkedSetOf<String>()
                        all.addAll(libraryViewModel.allSongPaths())
                        if (musicDir != null && musicDir.isDirectory) {
                            FileUtil.listFilesDeep(
                                musicDir,
                                FoldersFragment.AUDIO_FILE_FILTER
                            ).forEach { all.add(FileUtil.safeGetCanonicalPath(it)) }
                        }
                        all.filterNotNull().toTypedArray()
                    }
                    if (paths.isEmpty()) {
                        scanViewModel.notifyScanFinishedSuccessfully(
                            getString(R.string.scan_complete, 0)
                        )
                        return@launch
                    }
                    MediaScannerConnection.scanFile(
                        requireContext().applicationContext,
                        paths,
                        null,
                        FolderMediaScannerCompletionListener(
                            requireContext().applicationContext,
                            paths.toList(),
                            scanViewModel
                        )
                    )
                }
            }
        }
        sheet.show(childFragmentManager, "ScanMusicBottomSheet")
    }
}
