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
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.text.Spanned
import android.util.Log
import androidx.core.os.BundleCompat
import androidx.core.os.bundleOf
import androidx.core.text.parseAsHtml
import androidx.fragment.app.DialogFragment
import code.name.monkey.retromusic.EXTRA_SONG
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.databinding.DialogFileDetailsBinding
import code.name.monkey.retromusic.extensions.colorButtons
import code.name.monkey.retromusic.extensions.materialDialog
import code.name.monkey.retromusic.model.Song
import code.name.monkey.retromusic.util.MusicUtil
import org.jaudiotagger.audio.AudioFileIO
import java.io.File

class SongDetailDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context: Context = requireContext()
        val binding = DialogFileDetailsBinding.inflate(layoutInflater)

        val song = BundleCompat.getParcelable(requireArguments(), EXTRA_SONG, Song::class.java)
        with(binding) {
            fileName.text = makeTextWithTitle(context, R.string.label_file_name, "-")
            filePath.text = makeTextWithTitle(context, R.string.label_file_path, "-")
            fileSize.text = makeTextWithTitle(context, R.string.label_file_size, "-")
            fileFormat.text = makeTextWithTitle(context, R.string.label_file_format, "-")
            trackLength.text = makeTextWithTitle(context, R.string.label_track_length, "-")
            bitrate.text = makeTextWithTitle(context, R.string.label_bit_rate, "-")
            samplingRate.text = makeTextWithTitle(context, R.string.label_sampling_rate, "-")
        }

        if (song != null) {
            val songFile = File(song.data)
            if (songFile.exists()) {
                binding.fileName.text =
                    makeTextWithTitle(context, R.string.label_file_name, songFile.name)
                binding.filePath.text =
                    makeTextWithTitle(context, R.string.label_file_path, songFile.absolutePath)

                binding.dateModified.text = makeTextWithTitle(
                    context, R.string.label_last_modified,
                    MusicUtil.getDateModifiedString(songFile.lastModified())
                )

                binding.fileSize.text =
                    makeTextWithTitle(
                        context,
                        R.string.label_file_size,
                        getFileSizeString(songFile.length())
                    )
                try {
                    val mediaInfo = readMediaInfo(songFile.absolutePath)

                    if (songFile.extension.equals("opus", ignoreCase = true)) {

                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(songFile.absolutePath)

                            val duration =
                                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                                    ?.toLongOrNull() ?: 0L

                            binding.fileFormat.text =
                                makeTextWithTitle(context, R.string.label_file_format, "Opus")
                            binding.trackLength.text = makeTextWithTitle(
                                context,
                                R.string.label_track_length,
                                MusicUtil.getReadableDurationString(duration)
                            )
                            binding.bitrate.text = makeTextWithTitle(
                                context,
                                R.string.label_bit_rate,
                                mediaInfo?.bitRateKbps?.let { "$it kb/s" } ?: "-"
                            )
                            binding.samplingRate.text =
                                makeTextWithTitle(
                                    context,
                                    R.string.label_sampling_rate,
                                    mediaInfo?.sampleRate?.let { "$it Hz" } ?: "-"
                                )
                        } finally {
                            retriever.release()
                        }
                    } else {
                        // Use JAudioTagger for other formats
                        val audioFile = AudioFileIO.read(songFile)
                        val audioHeader = audioFile.audioHeader

                        binding.fileFormat.text =
                            makeTextWithTitle(context, R.string.label_file_format, audioHeader.format)
                        binding.trackLength.text = makeTextWithTitle(
                            context,
                            R.string.label_track_length,
                            MusicUtil.getReadableDurationString((audioHeader.trackLength * 1000).toLong())
                        )
                        val bitRateKbps = audioHeader.bitRate.toIntOrNull()
                            ?.takeIf { it > 0 }
                            ?: mediaInfo?.bitRateKbps
                        val sampleRate = audioHeader.sampleRate.toIntOrNull()
                            ?.takeIf { it > 0 }
                            ?: mediaInfo?.sampleRate
                        binding.bitrate.text = makeTextWithTitle(
                            context,
                            R.string.label_bit_rate,
                            bitRateKbps?.let { "$it kb/s" } ?: "-"
                        )
                        binding.samplingRate.text =
                            makeTextWithTitle(
                                context,
                                R.string.label_sampling_rate,
                                sampleRate?.let { "$it Hz" } ?: "-"
                            )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "error while reading the song file", e)
                    // fallback
                    binding.trackLength.text = makeTextWithTitle(
                        context,
                        R.string.label_track_length,
                        MusicUtil.getReadableDurationString(song.duration)
                    )
                }
            } else {
                // fallback
                binding.fileName.text =
                    makeTextWithTitle(context, R.string.label_file_name, song.title)
                binding.trackLength.text = makeTextWithTitle(
                    context,
                    R.string.label_track_length,
                    MusicUtil.getReadableDurationString(song.duration)
                )
            }
        }
        return materialDialog(R.string.action_details)
            .setPositiveButton(android.R.string.ok, null)
            .setView(binding.root)
            .create()
            .colorButtons()
    }

    private data class MediaInfo(val bitRateKbps: Int?, val sampleRate: Int?)

    private fun readMediaInfo(path: String): MediaInfo? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(path)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("audio/")) {
                    val bitRateBps = if (format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        format.getInteger(MediaFormat.KEY_BIT_RATE)
                    } else null
                    val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    } else null
                    return MediaInfo(
                        bitRateKbps = bitRateBps?.takeIf { it > 0 }?.div(1000),
                        sampleRate = sampleRate?.takeIf { it > 0 }
                    )
                }
            }
            null
        } catch (e: Exception) {
            null
        } finally {
            extractor.release()
        }
    }

    companion object {

        val TAG: String = SongDetailDialog::class.java.simpleName

        fun create(song: Song): SongDetailDialog {
            return SongDetailDialog().apply {
                arguments = bundleOf(
                    EXTRA_SONG to song
                )
            }
        }

        private fun makeTextWithTitle(context: Context, titleResId: Int, text: String?): Spanned {
            return ("<b>" + context.resources.getString(titleResId) + ": " + "</b>" + text)
                .parseAsHtml()
        }

        private fun getFileSizeString(sizeInBytes: Long): String {
            val fileSizeInKB = sizeInBytes / 1024
            val fileSizeInMB = fileSizeInKB / 1024
            return "$fileSizeInMB MB"
        }
    }
}