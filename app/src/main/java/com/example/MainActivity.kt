package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.overlay.OverlayPermissionHelper
import com.example.ui.OverlayHubScreen
import com.example.ui.OverlayViewModel
import com.example.ui.theme.OverlayMenuTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      OverlayMenuTheme {
        val viewModel: OverlayViewModel = viewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current

        val overlaySettingsLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.refreshPermissions()
          }

        val notificationPermissionLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshPermissions()
          }

        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
              viewModel.refreshPermissions()
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        OverlayHubScreen(
          uiState = uiState,
          onRequestOverlayPermission = {
            overlaySettingsLauncher.launch(
              OverlayPermissionHelper.createOverlaySettingsIntent(context)
            )
          },
          onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
          onToggleOverlayService = { viewModel.toggleOverlayService() },
          onToggleOverlayExpanded = { viewModel.toggleOverlayExpanded() },
          onStartExpandedChanged = { viewModel.setStartExpanded(it) },
          onSnapToEdgeChanged = { viewModel.setSnapToEdge(it) },
          onOpacityChanged = { viewModel.setMenuOpacity(it) },
          onToggleSlotEnabled = { viewModel.toggleSlotEnabled(it) },
          onAddCustomSlot = { title, subtitle, iconKey ->
            viewModel.addCustomSlot(title, subtitle, iconKey)
          },
          onRemoveCustomSlot = { viewModel.removeCustomSlot(it) },
          onResetDefaultSlots = { viewModel.resetDefaultSlots() },
        )
      }
    }
  }
}
