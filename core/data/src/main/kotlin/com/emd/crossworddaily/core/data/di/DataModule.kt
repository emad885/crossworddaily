package com.emd.crossworddaily.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.emd.crossworddaily.core.data.DataStoreHintRepository
import com.emd.crossworddaily.core.data.DataStorePremiumRepository
import com.emd.crossworddaily.core.data.HintRepository
import com.emd.crossworddaily.core.data.LocalPracticeRepository
import com.emd.crossworddaily.core.data.LocalProgressRepository
import com.emd.crossworddaily.core.data.PracticeRepository
import com.emd.crossworddaily.core.data.LocalPuzzleRepository
import com.emd.crossworddaily.core.data.PremiumRepository
import com.emd.crossworddaily.core.data.ProgressRepository
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.content.AssetBundledPuzzleSource
import com.emd.crossworddaily.core.data.content.BundledPuzzleSource
import com.emd.crossworddaily.core.data.BuildConfig
import com.emd.crossworddaily.core.data.content.ContentVersionStore
import com.emd.crossworddaily.core.data.content.FeedClient
import com.emd.crossworddaily.core.data.content.FeedUrl
import com.emd.crossworddaily.core.data.content.UrlConnectionFeedClient
import com.emd.crossworddaily.core.data.db.CrosswordDatabase
import com.emd.crossworddaily.core.data.db.ProgressDao
import com.emd.crossworddaily.core.data.db.PuzzleDao
import com.emd.crossworddaily.core.data.settings.DataStoreSettingsRepository
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlin.time.TimeSource

/**
 * Tells Hilt how to build the data layer. Screens ask for an interface such as
 * PuzzleRepository; Hilt supplies the real implementation here, and tests can supply fakes.
 */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): CrosswordDatabase =
        Room.databaseBuilder(context, CrosswordDatabase::class.java, CrosswordDatabase.NAME).build()

    @Provides
    fun puzzleDao(db: CrosswordDatabase): PuzzleDao = db.puzzleDao()

    @Provides
    fun progressDao(db: CrosswordDatabase): ProgressDao = db.progressDao()

    @Provides
    @Singleton
    fun preferences(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    @Provides
    fun bundledPuzzleSource(@ApplicationContext context: Context): BundledPuzzleSource =
        AssetBundledPuzzleSource(context.assets)

    @Provides
    @FeedUrl
    fun feedUrl(): String = BuildConfig.PUZZLE_FEED_URL

    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()

    /** Monotonic time for measuring durations (solve timer): unaffected by clock changes. */
    @Provides
    fun timeSource(): TimeSource = TimeSource.Monotonic
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindings {
    @Binds
    abstract fun feedClient(impl: UrlConnectionFeedClient): FeedClient

    @Binds
    abstract fun puzzleRepository(impl: LocalPuzzleRepository): PuzzleRepository

    @Binds
    abstract fun practiceRepository(impl: LocalPracticeRepository): PracticeRepository

    @Binds
    abstract fun progressRepository(impl: LocalProgressRepository): ProgressRepository

    @Binds
    abstract fun premiumRepository(impl: DataStorePremiumRepository): PremiumRepository

    @Binds
    abstract fun hintRepository(impl: DataStoreHintRepository): HintRepository

    // One DataStore-backed object serves both roles.
    @Binds
    abstract fun settingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun contentVersionStore(impl: DataStoreSettingsRepository): ContentVersionStore
}
