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
package code.name.monkey.retromusic.helper

import code.name.monkey.retromusic.db.PlaylistWithSongs
import code.name.monkey.retromusic.db.toSongs
import code.name.monkey.retromusic.model.Playlist
import code.name.monkey.retromusic.model.Song
import java.io.*

object M3UWriter : M3UConstants {
    @JvmStatic
    @Throws(IOException::class)
    fun write(
        dir: File,
        playlist: Playlist
    ): File {
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, playlist.name + "." + M3UConstants.EXTENSION)
        val songs = playlist.getSongs()
        if (songs.isNotEmpty()) {
            BufferedWriter(FileWriter(file)).use { bw ->
                bw.write(M3UConstants.HEADER)
                for (song in songs) {
                    bw.newLine()
                    bw.write(M3UConstants.ENTRY + song.duration + M3UConstants.DURATION_SEPARATOR + song.artistName + " - " + song.title)
                    bw.newLine()
                    bw.write(song.data)
                }
            }
        }
        return file
    }

    @JvmStatic
    @Throws(IOException::class)
    fun writeIO(
        dir: File,
        playlistWithSongs: PlaylistWithSongs,
        relativePaths: Boolean = false
    ): File {
        if (!dir.exists()) dir.mkdirs()
        val fileName = "${playlistWithSongs.playlistEntity.playlistName}.${M3UConstants.EXTENSION}"
        val file = File(dir, fileName)
        val songs: List<Song> = playlistWithSongs.songs.sortedBy {
            it.songPrimaryKey
        }.toSongs()
        if (songs.isNotEmpty()) {
            BufferedWriter(FileWriter(file)).use { bw ->
                writeSongs(bw, songs, relativePaths)
            }
        }
        return file
    }

    fun writeIO(
        outputStream: OutputStream,
        playlistWithSongs: PlaylistWithSongs,
        relativePaths: Boolean = false
    ) {
        val songs: List<Song> = playlistWithSongs.songs.sortedBy {
            it.songPrimaryKey
        }.toSongs()
        if (songs.isNotEmpty()) {
            outputStream.use { os ->
                os.bufferedWriter().use { bw ->
                    writeSongs(bw, songs, relativePaths)
                }
            }
        }
    }

    private fun writeSongs(
        bw: BufferedWriter,
        songs: List<Song>,
        relativePaths: Boolean
    ) {
        val baseDir = if (relativePaths) commonBaseDir(songs) else null
        bw.write(M3UConstants.HEADER)
        songs.forEach {
            bw.newLine()
            bw.write(M3UConstants.ENTRY + it.duration + M3UConstants.DURATION_SEPARATOR + it.artistName + " - " + it.title)
            bw.newLine()
            bw.write(songEntryPath(it, baseDir))
        }
    }

    private fun songEntryPath(song: Song, baseDir: File?): String {
        if (baseDir == null) return song.data
        val prefix = baseDir.path + File.separator
        return if (song.data.startsWith(prefix)) {
            song.data.substring(prefix.length)
        } else {
            song.data
        }
    }

    private fun commonBaseDir(songs: List<Song>): File? {
        val dirs = songs.mapNotNull { File(it.data).parentFile }.distinct()
        if (dirs.isEmpty()) return null
        var base = dirs.first()
        for (dir in dirs.drop(1)) {
            while (base != null &&
                dir.path != base.path &&
                !dir.path.startsWith(base.path + File.separator)
            ) {
                base = base.parentFile
            }
            if (base == null) return null
        }
        return base
    }
}
