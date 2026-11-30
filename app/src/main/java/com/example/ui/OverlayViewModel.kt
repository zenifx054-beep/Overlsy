package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OverlayPreferencesRepository
import com.example.overlay.OverlayMenuRegistry
import com.example.overlay.OverlayMenuService
import com.example.overlay.OverlayMenuSlot
import com.example.overlay.OverlayPermissionHelper
import com.example.overlay.OverlayServiceState
import com.example.overlay.OverlaySettings
import com.example.overlay.OverlayStateHolder
import com.example.overlay.SlotIconKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OverlayHubUiState(
  val hasOverlayPermission: Boolean = false,
  val hasNotificationPermission: Boolean = true,
  val requiresNotificationPermission: Boolean = false,
  val serviceState: OverlayServiceState = OverlayServiceState(),
  val settings: OverlaySettings = OverlaySettings(),
  val slots: List<OverlayMenuSlot> = OverlayMenuRegistry.defaultSlots,
  val eventLog: List<String> = emptyList(),
)

class OverlayViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val repository = OverlayPreferencesRepository(appContext)

  private val _uiState =
    MutableStateFlow(
      OverlayHubUiState(
        hasOverlayPermission = OverlayPermissionHelper.hasOverlayPermission(appContext),
        hasNotificationPermission = OverlayPermissionHelper.hasNotificationPermission(appContext),
        requiresNotificationPermission =
          OverlayPermissionHelper.requiresRuntimeNotificationPermission(),
      )
    )
  val uiState: StateFlow<OverlayHubUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      repository.settingsFlow.collect { savedSettings ->
        OverlayStateHolder.updateSettings(savedSettings)
      }
    }
    viewModelScope.launch {
      repository.slotsFlow.collect { savedSlots -> OverlayStateHolder.setSlots(savedSlots) }
    }
    viewModelScope.launch {
      OverlayStateHolder.serviceState.collect { serviceState ->
        _uiState.update { it.copy(serviceState = serviceState) }
      }
    }
    viewModelScope.launch {
      OverlayStateHolder.settings.collect { settings ->
        _uiState.update { it.copy(settings = settings) }
      }
    }
    viewModelScope.launch {
      OverlayStateHolder.slots.collect { slots -> _uiState.update { it.copy(slots = slots) } }
    }
    viewModelScope.launch {
      OverlayStateHolder.eventLog.collect { log -> _uiState.update { it.copy(eventLog = log) } }
    }
  }

  fun refreshPermissions() {
    val overlayGranted = OverlayPermissionHelper.hasOverlayPermission(appContext)
    val notifGranted = OverlayPermissionHelper.hasNotificationPermission(appContext)
    _uiState.update {
      it.copy(hasOverlayPermission = overlayGranted, hasNotificationPermission = notifGranted)
    }
    if (!overlayGranted && OverlayStateHolder.serviceState.value.isRunning) {
      OverlayMenuService.stop(appContext)
    }
  }

  fun toggleOverlayService() {
    if (_uiState.value.serviceState.isRunning) {
      OverlayMenuService.stop(appContext)
    } else if (_uiState.value.hasOverlayPermission) {
      OverlayMenuService.start(appContext, _uiState.value.settings.startExpanded)
    }
  }

  fun toggleOverlayExpanded() {
    if (_uiState.value.serviceState.isRunning) {
      OverlayStateHolder.setExpanded(!_uiState.value.serviceState.isExpanded)
    }
  }

  fun setStartExpanded(enabled: Boolean) {
    viewModelScope.launch { repository.setStartExpanded(enabled) }
  }

  fun setSnapToEdge(enabled: Boolean) {
    viewModelScope.launch { repository.setSnapToEdge(enabled) }
  }

  fun setMenuOpacity(opacity: Float) {
    viewModelScope.launch { repository.setMenuOpacity(opacity) }
  }

  fun toggleSlotEnabled(slotId: String) {
    val updated =
      _uiState.value.slots.map { slot ->
        if (slot.id == slotId) slot.copy(isEnabled = !slot.isEnabled) else slot
      }
    OverlayStateHolder.setSlots(updated)
    viewModelScope.launch { repository.saveSlots(updated) }
  }

  fun addCustomSlot(title: String, subtitle: String, iconKey: SlotIconKey) {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) return
    val newSlot =
      OverlayMenuSlot(
        id = "custom_${System.currentTimeMillis()}",
        title = trimmedTitle,
        subtitle = subtitle.trim().ifEmpty { "Custom feature slot" },
        iconKey = iconKey,
        isEnabled = true,
        isBuiltIn = false,
      )
    val updated = _uiState.value.slots + newSlot
    OverlayStateHolder.setSlots(updated)
    viewModelScope.launch { repository.saveSlots(updated) }
  }

  fun removeCustomSlot(slotId: String) {
    val updated = _uiState.value.slots.filterNot { it.id == slotId && !it.isBuiltIn }
    OverlayStateHolder.setSlots(updated)
    viewModelScope.launch { repository.saveSlots(updated) }
  }

  fun resetDefaultSlots() {
    OverlayStateHolder.setSlots(OverlayMenuRegistry.defaultSlots)
    viewModelScope.launch { repository.resetDefaultSlots() }
  }
}
