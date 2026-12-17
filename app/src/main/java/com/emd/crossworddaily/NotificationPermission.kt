package com.emd.crossworddaily

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/**
 * Returns a function that asks for the notification permission (Android 13+) the first
 * time it is called, if it isn't granted already. Later calls do nothing, so the player
 * is asked at most once; they can still turn reminders on from Settings.
 */
@Composable
fun rememberNotificationPermissionRequest(onlyOnce: Boolean = true): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return remember(context, launcher) {
        request@{
            val prefs = context.getSharedPreferences("permissions", Context.MODE_PRIVATE)
            if (onlyOnce && prefs.getBoolean("notifications_asked", false)) return@request
            prefs.edit { putBoolean("notifications_asked", true) }
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
