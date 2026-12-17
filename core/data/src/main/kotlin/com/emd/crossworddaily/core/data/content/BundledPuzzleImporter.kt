package com.emd.crossworddaily.core.data.content

import android.content.res.AssetManager
import android.util.Log
import com.emd.crossworddaily.core.data.db.PuzzleDao
import com.emd.crossworddaily.core.data.db.PuzzleEntity
import com.emd.crossworddaily.core.puzzle.PuzzleFormatException
import com.emd.crossworddaily.core.puzzle.PuzzleParser
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Reads the puzzles packaged in the app (assets/puzzles/, written by the bundlePuzzles build task). */
interface BundledPuzzleSource {
    /** The manifest: content version plus file names, or null if there is none. */
    fun manifest(): BundleManifest?
    fun read(fileName: String): String
}

data class BundleManifest(val version: String, val files: List<String>)

/** Remembers which bundle version has already been imported. */
interface ContentVersionStore {
    suspend fun importedBundleVersion(): String?
    suspend fun setImportedBundleVersion(version: String)
}

class AssetBundledPuzzleSource(private val assets: AssetManager) : BundledPuzzleSource {
    override fun manifest(): BundleManifest? {
        val lines = try {
            assets.open("puzzles/manifest.txt").bufferedReader().use { it.readLines() }
        } catch (_: java.io.IOException) {
            return null
        }.filter { it.isNotBlank() }
        return lines.firstOrNull()?.let { BundleManifest(it, lines.drop(1)) }
    }

    override fun read(fileName: String): String =
        assets.open("puzzles/$fileName").bufferedReader().use { it.readText() }
}

/**
 * Copies bundled puzzles into the database, once per bundle version: on first launch and
 * after an app update that changes the puzzles. Saved progress is untouched, because puzzles
 * are upserted and progress lives in its own table.
 *
 * A puzzle that fails to parse is skipped and logged, so one bad file can't break the app.
 */
@Singleton
class BundledPuzzleImporter @Inject constructor(
    private val source: BundledPuzzleSource,
    private val puzzleDao: PuzzleDao,
    private val versionStore: ContentVersionStore,
) {
    private val mutex = Mutex()

    @Volatile
    private var checked = false

    /** Safe to call often and from many places: after the first call it returns immediately. */
    suspend fun importIfNeeded() {
        if (checked) return
        mutex.withLock {
            if (checked) return
            val manifest = source.manifest()
            if (manifest != null && manifest.version != versionStore.importedBundleVersion()) {
                puzzleDao.upsert(manifest.files.mapNotNull(::parse))
                versionStore.setImportedBundleVersion(manifest.version)
            }
            checked = true
        }
    }

    private fun parse(fileName: String): PuzzleEntity? {
        val json = source.read(fileName)
        val puzzle = try {
            PuzzleParser.parse(json)
        } catch (e: PuzzleFormatException) {
            Log.w(TAG, "Skipping bundled puzzle $fileName: ${e.message}")
            return null
        }
        return PuzzleEntity(
            id = puzzle.id,
            title = puzzle.title,
            date = puzzle.date?.toString(),
            difficulty = puzzle.difficulty.name,
            category = puzzle.category,
            json = json,
            source = "bundled",
        )
    }

    private companion object {
        const val TAG = "BundledPuzzleImporter"
    }
}
