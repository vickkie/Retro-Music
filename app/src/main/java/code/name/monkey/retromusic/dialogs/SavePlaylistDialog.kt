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
package code.name.monkey.retromusic.dialogs

import android.app.Dialog
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Bundle
import android.widget.CheckBox
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.core.os.bundleOf
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import code.name.monkey.appthemehelper.util.VersionUtils
import code.name.monkey.retromusic.EXTRA_PLAYLIST
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.db.PlaylistWithSongs
import code.name.monkey.retromusic.extensions.*
import code.name.monkey.retromusic.helper.M3UWriter
import code.name.monkey.retromusic.util.PlaylistsUtil
import com.afollestad.materialdialogs.customview.customView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SavePlaylistDialog : DialogFragment() {
    companion object {
        fun create(playlistWithSongs: PlaylistWithSongs): SavePlaylistDialog {
            return SavePlaylistDialog().apply {
                arguments = bundleOf(
                    EXTRA_PLAYLIST to playlistWithSongs
                )
            }
        }
    }

    private var pendingPlaylist: PlaylistWithSongs? = null
    private var pendingRelativePaths = false

    private val createFileLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            onCreateDocumentResult(result)
        }

    private fun savePlaylist(playlistWithSongs: PlaylistWithSongs, relativePaths: Boolean) {
        if (VersionUtils.hasR()) {
            pendingPlaylist = playlistWithSongs
            pendingRelativePaths = relativePaths
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            intent.type = "audio/mpegurl"
            intent.putExtra(
                Intent.EXTRA_TITLE,
                playlistWithSongs.playlistEntity.playlistName
            )
            createFileLauncher.launch(intent)
        } else {
            lifecycleScope.launch(Dispatchers.IO) {
                val file = PlaylistsUtil.savePlaylistWithSongs(playlistWithSongs, relativePaths)
                MediaScannerConnection.scanFile(
                    requireActivity(),
                    arrayOf<String>(file.path),
                    null
                ) { _, _ ->
                }
                withContext(Dispatchers.Main) {
                    showToast(
                        getString(R.string.saved_playlist_to, file),
                        Toast.LENGTH_LONG
                    )
                    dismiss()
                }
            }
        }
    }

    private fun onCreateDocumentResult(result: ActivityResult) {
        val playlistWithSongs = pendingPlaylist ?: return
        val uri: Uri? = result.data?.data
        if (result.resultCode != android.app.Activity.RESULT_OK || uri == null) return
        try {
            val outputStream = requireContext().contentResolver.openOutputStream(uri)
            if (outputStream != null) {
                lifecycleScope.launch(Dispatchers.IO) {
                    M3UWriter.writeIO(
                        outputStream,
                        playlistWithSongs,
                        pendingRelativePaths
                    )
                    withContext(Dispatchers.Main) {
                        showToast(
                            requireContext().getString(R.string.saved_playlist_to,
                                uri.lastPathSegment),
                            Toast.LENGTH_LONG
                        )
                        dismiss()
                    }
                }
            }
        } catch (e: Exception) {
            showToast("Something went wrong : " + e.message)
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val playlistWithSongs = extraNotNull<PlaylistWithSongs>(EXTRA_PLAYLIST).value
        val checkBox = CheckBox(requireContext()).apply {
            text = getString(R.string.export_playlist_relative_paths)
            addAccentColor()
        }
        return materialDialog()
            .title(R.string.save_playlist_title)
            .customView(view = checkBox)
            .noAutoDismiss()
            .positiveButton(R.string.save) {
                savePlaylist(playlistWithSongs, checkBox.isChecked)
            }
            .negativeButton(android.R.string.cancel) { dismiss() }
    }
}
