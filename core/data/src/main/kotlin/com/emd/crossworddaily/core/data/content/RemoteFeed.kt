package com.emd.crossworddaily.core.data.content

import android.util.Log
import com.emd.crossworddaily.core.data.db.PuzzleDao
import com.emd.crossworddaily.core.data.db.PuzzleEntity
import com.emd.crossworddaily.core.puzzle.PuzzleParser
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * The remote feed is a static folder (any web host works: GitHub Pages, Firebase Hosting,
 * a storage bucket...). Its layout, written by the generator's `publish` command:
 *
 *     manifest.json              {"version": 1, "puzzles": [{"id", "path", "sha256"}, ...]}
 *     puzzles/<id>.json          puzzle files, the same format as bundled ones
 *
 * The SHA-256 lets the app skip puzzles it already has and reject corrupt downloads.
 */
@Serializable
data class FeedManifest(val version: Int = 1, val puzzles: List<FeedEntry> = emptyList())

@Serializable
data class FeedEntry(val id: String, val path: String, val sha256: String)

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class FeedUrl

/** Fetches text over HTTP. An interface so tests can serve files from memory. */
interface FeedClient {
    /** The body of [url], or throws IOException (network problems, non-200 responses). */
    suspend fun get(url: String): String
}

class UrlConnectionFeedClient @Inject constructor() : FeedClient {
    override suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("HTTP $code for $url")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

sealed interface SyncResult {
    /** No feed URL configured: the app uses bundled puzzles only. */
    data object Disabled : SyncResult
    data class Success(val added: Int, val skipped: Int) : SyncResult
    /** Worth retrying later (e.g. offline). */
    data class Failed(val reason: String) : SyncResult
}

/**
 * Downloads new or changed puzzles from the feed into the database. Like bundled puzzles,
 * they are upserted, so saved progress is never touched. A single bad puzzle is skipped
 * (and logged) rather than failing the whole sync.
 */
@Singleton
class RemoteFeedSync @Inject constructor(
    @param:FeedUrl private val baseUrl: String,
    private val client: FeedClient,
    private val puzzleDao: PuzzleDao,
    private val importer: BundledPuzzleImporter,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun sync(): SyncResult {
        if (baseUrl.isBlank()) return SyncResult.Disabled
        importer.importIfNeeded() // so bundled copies don't later overwrite newer downloads
        val root = baseUrl.trimEnd('/')

        val manifest = try {
            json.decodeFromString<FeedManifest>(client.get("$root/manifest.json"))
        } catch (e: IOException) {
            return SyncResult.Failed(e.message ?: "network error")
        } catch (e: SerializationException) {
            return SyncResult.Failed("bad manifest: ${e.message}")
        } catch (e: IllegalArgumentException) {
            return SyncResult.Failed("bad manifest: ${e.message}")
        }

        var added = 0
        var skipped = 0
        for (entry in manifest.puzzles) {
            val existing = puzzleDao.get(entry.id)
            if (existing != null && sha256(existing.json) == entry.sha256) continue
            val text = try {
                client.get("$root/${entry.path.trimStart('/')}")
            } catch (e: IOException) {
                return SyncResult.Failed(e.message ?: "network error") // try again later
            }
            val entity = toEntity(entry, text)
            if (entity == null) {
                skipped++
            } else {
                puzzleDao.upsert(listOf(entity))
                added++
            }
        }
        return SyncResult.Success(added, skipped)
    }

    private fun toEntity(entry: FeedEntry, text: String): PuzzleEntity? {
        if (sha256(text) != entry.sha256) {
            Log.w(TAG, "Skipping ${entry.id}: checksum mismatch")
            return null
        }
        val puzzle = try {
            PuzzleParser.parse(text)
        } catch (e: Exception) {
            Log.w(TAG, "Skipping ${entry.id}: ${e.message}")
            return null
        }
        if (puzzle.id != entry.id) {
            Log.w(TAG, "Skipping ${entry.id}: file has id ${puzzle.id}")
            return null
        }
        return PuzzleEntity(
            id = puzzle.id,
            title = puzzle.title,
            date = puzzle.date?.toString(),
            difficulty = puzzle.difficulty.name,
            category = puzzle.category,
            json = text,
            source = "remote",
        )
    }

    private companion object {
        const val TAG = "RemoteFeedSync"
    }
}

internal fun sha256(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
