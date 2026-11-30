package com.example.overlay

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

object OverlayPermissionHelper {

  fun hasOverlayPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

  fun createOverlaySettingsIntent(context: Context): Intent {
    val packageIntent =
      Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
      )
    val resolved = packageIntent.resolveActivity(context.packageManager)
    return if (resolved != null) {
      packageIntent
    } else {
      Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun requiresRuntimeNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}
