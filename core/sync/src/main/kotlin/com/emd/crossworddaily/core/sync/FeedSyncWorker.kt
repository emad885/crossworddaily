package com.emd.crossworddaily.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.emd.crossworddaily.core.data.content.RemoteFeedSync
import com.emd.crossworddaily.core.data.content.SyncResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Downloads new puzzles from the feed. WorkManager retries with back-off when offline. */
@HiltWorker
class FeedSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val feed: RemoteFeedSync,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = when (feed.sync()) {
        SyncResult.Disabled, is SyncResult.Success -> Result.success()
        is SyncResult.Failed -> if (runAttemptCount < 5) Result.retry() else Result.failure()
    }
}
