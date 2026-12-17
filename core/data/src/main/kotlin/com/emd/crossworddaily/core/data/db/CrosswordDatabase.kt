package com.emd.crossworddaily.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The app's database. When an entity changes, bump [version] and add a Migration so
 * players keep their progress; the exported schemas in core/data/schemas/ record each version.
 */
@Database(entities = [PuzzleEntity::class, ProgressEntity::class], version = 1, exportSchema = true)
abstract class CrosswordDatabase : RoomDatabase() {
    abstract fun puzzleDao(): PuzzleDao
    abstract fun progressDao(): ProgressDao

    companion object {
        const val NAME = "crossword.db"
    }
}
