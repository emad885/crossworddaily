package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.content.BundledPuzzleImporter
import com.emd.crossworddaily.core.data.content.FeedClient
import com.emd.crossworddaily.core.data.content.RemoteFeedSync
import com.emd.crossworddaily.core.data.content.SyncResult
import com.emd.crossworddaily.core.data.content.sha256
import com.google.common.truth.Truth.assertThat
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RemoteFeedSyncTest {
    private val db = inMemoryDatabase()
    private val importer = BundledPuzzleImporter(FakeBundledPuzzleSource(), db.puzzleDao(), FakeContentVersionStore())
    private val repository = LocalPuzzleRepository(db.puzzleDao(), importer)

    /** Serves files from memory; a missing file behaves like a network error. */
    private class FakeFeed : FeedClient {
        val files = mutableMapOf<String, String>()
        val requests = mutableListOf<String>()
        override suspend fun get(url: String): String {
            requests += url
            return files[url] ?: throw IOException("404 $url")
        }
    }

    private val feed = FakeFeed()
    private fun sync(baseUrl: String = "https://example.test/feed/") =
        RemoteFeedSync(baseUrl, feed, db.puzzleDao(), importer)

    private fun publish(vararg puzzles: Pair<String, String>, checksumOverride: String? = null) {
        feed.files["https://example.test/feed/manifest.json"] = """
            {"version": 1, "puzzles": [${puzzles.joinToString { (id, json) ->
            """{"id": "$id", "path": "puzzles/$id.json", "sha256": "${checksumOverride ?: sha256(json)}"}"""
        }}]}
        """.trimIndent()
        puzzles.forEach { (id, json) -> feed.files["https://example.test/feed/puzzles/$id.json"] = json }
    }

    @After
    fun close() = db.close()

    @Test
    fun `without a feed URL nothing is fetched`() = runTest {
        assertThat(sync(baseUrl = "").sync()).isEqualTo(SyncResult.Disabled)
        assertThat(feed.requests).isEmpty()
    }

    @Test
    fun `new puzzles are downloaded and appear in the app`() = runTest {
        publish("d1" to samplePuzzleJson("d1", "2026-12-18"))

        assertThat(sync().sync()).isEqualTo(SyncResult.Success(added = 1, skipped = 0))

        assertThat(repository.observeLatestDaily(LocalDate.of(2026, 12, 18)).first().map { it.id }).containsExactly("d1")
    }

    @Test
    fun `puzzles already up to date are not downloaded again`() = runTest {
        publish("d1" to samplePuzzleJson("d1", "2026-12-18"))
        sync().sync()
        feed.requests.clear()

        assertThat(sync().sync()).isEqualTo(SyncResult.Success(added = 0, skipped = 0))
        assertThat(feed.requests).containsExactly("https://example.test/feed/manifest.json")
    }

    @Test
    fun `corrupt or invalid files are skipped`() = runTest {
        publish("bad" to samplePuzzleJson("bad", "2026-12-18"), checksumOverride = "0000")
        assertThat(sync().sync()).isEqualTo(SyncResult.Success(added = 0, skipped = 1))

        publish("broken" to "{ not a puzzle")
        assertThat(sync().sync()).isEqualTo(SyncResult.Success(added = 0, skipped = 1))
        assertThat(repository.getPuzzle("broken")).isNull()
    }

    @Test
    fun `being offline is reported for a retry`() = runTest {
        assertThat(sync().sync()).isInstanceOf(SyncResult.Failed::class.java)
    }
}
