package io.github.armancodes38.amberol.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class PlaylistStore(context: Context) {
    private val file = File(context.filesDir, "playlists.json")

    fun load(): List<UserPlaylist> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val urisArr = obj.optJSONArray("songUris") ?: JSONArray()
                    val uris = buildList {
                        for (j in 0 until urisArr.length()) {
                            add(urisArr.getString(j))
                        }
                    }
                    add(
                        UserPlaylist(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            name = obj.optString("name", "Playlist"),
                            songUris = uris,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(playlists: List<UserPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject()
            obj.put("id", pl.id)
            obj.put("name", pl.name)
            val uris = JSONArray()
            pl.songUris.forEach { uris.put(it) }
            obj.put("songUris", uris)
            arr.put(obj)
        }
        file.writeText(arr.toString(2))
    }

    fun create(name: String): List<UserPlaylist> {
        val current = load().toMutableList()
        current.add(
            UserPlaylist(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                songUris = emptyList(),
            )
        )
        save(current)
        return current
    }

    fun delete(playlistId: String): List<UserPlaylist> {
        val updated = load().filterNot { it.id == playlistId }
        save(updated)
        return updated
    }

    fun addSongs(playlistId: String, uris: Collection<String>): List<UserPlaylist> {
        val updated = load().map { pl ->
            if (pl.id == playlistId) {
                val merged = (pl.songUris + uris).distinct()
                pl.copy(songUris = merged)
            } else {
                pl
            }
        }
        save(updated)
        return updated
    }

    fun removeSong(playlistId: String, uri: String): List<UserPlaylist> {
        val updated = load().map { pl ->
            if (pl.id == playlistId) {
                pl.copy(songUris = pl.songUris.filterNot { it == uri })
            } else {
                pl
            }
        }
        save(updated)
        return updated
    }
}
