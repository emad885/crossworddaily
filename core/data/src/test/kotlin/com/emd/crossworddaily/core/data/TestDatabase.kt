package com.emd.crossworddaily.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.emd.crossworddaily.core.data.content.BundleManifest
import com.emd.crossworddaily.core.data.content.BundledPuzzleSource
import com.emd.crossworddaily.core.data.content.ContentVersionStore
import com.emd.crossworddaily.core.data.db.CrosswordDatabase
import com.emd.crossworddaily.core.puzzle.TestPuzzles
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** A fresh in-memory database for each test: fast, and nothing leaks between tests. */
fun inMemoryDatabase(): CrosswordDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CrosswordDatabase::class.java)
        .allowMainThreadQueries()
        .build()

/** A clock the test controls. */
class TestClock(var now: Instant = Instant.parse("2026-12-18T09:00:00Z")) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
    override fun instant(): Instant = now
}

class FakeBundledPuzzleSource(
    var version: String = "v1",
    val files: MutableMap<String, String> = mutableMapOf(),
) : BundledPuzzleSource {
    var manifestReads = 0
    override fun manifest(): BundleManifest {
        manifestReads++
        return BundleManifest(version, files.keys.sorted())
    }
    override fun read(fileName: String): String = files.getValue(fileName)
}

class FakeContentVersionStore(var version: String? = null) : ContentVersionStore {
    override suspend fun importedBundleVersion(): String? = version
    override suspend fun setImportedBundleVersion(version: String) {
        this.version = version
    }
}

/** The sample mini, re-dated and re-identified, so tests can create several puzzles. */
fun samplePuzzleJson(id: String, date: String?, difficulty: String = "EASY"): String =
    TestPuzzles.sampleJson
        .replace("\"id\": \"sample-mini\"", "\"id\": \"$id\"")
        .replace("\"date\": \"2026-12-17\"", if (date == null) "\"date\": null" else "\"date\": \"$date\"")
        .replace("\"difficulty\": \"EASY\"", "\"difficulty\": \"$difficulty\"")
