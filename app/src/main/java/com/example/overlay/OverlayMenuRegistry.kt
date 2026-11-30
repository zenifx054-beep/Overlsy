package com.example.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SlotIconKey {
  BOLT,
  TUNE,
  HOME,
  LAYERS,
  BOOKMARK,
  WIDGETS,
}

/**
 * Modular definition for an item inside the floating overlay menu.
 * Add your own feature hooks here or register custom slots dynamically via [OverlayStateHolder].
 */
data class OverlayMenuSlot(
  val id: String,
  val title: String,
  val subtitle: String,
  val iconKey: SlotIconKey = SlotIconKey.WIDGETS,
  val isEnabled: Boolean = true,
  val isBuiltIn: Boolean = false,
)

data class OverlaySettings(
  val startExpanded: Boolean = false,
  val snapToEdge: Boolean = true,
  val menuOpacity: Float = 0.94f,
)

data class OverlayServiceState(
  val isRunning: Boolean = false,
  val isExpanded: Boolean = false,
  val lastActionBanner: String? = null,
  val triggerCount: Int = 0,
)

object OverlayMenuRegistry {
  const val SLOT_PING = "builtin_ping"
  const val SLOT_OPACITY = "builtin_opacity"
  const val SLOT_OPEN_HOST = "builtin_open_host"

  val defaultSlots: List<OverlayMenuSlot> =
    listOf(
      OverlayMenuSlot(
        id = SLOT_PING,
        title = "Feature Hook Test",
        subtitle = "Verifies live overlay dispatch",
        iconKey = SlotIconKey.BOLT,
        isEnabled = true,
        isBuiltIn = true,
      ),
      OverlayMenuSlot(
        id = SLOT_OPACITY,
        title = "Cycle Glass Opacity",
        subtitle = "Switch between 94% and 74% alpha",
        iconKey = SlotIconKey.TUNE,
        isEnabled = true,
        isBuiltIn = true,
      ),
      OverlayMenuSlot(
        id = SLOT_OPEN_HOST,
        title = "Open Control Hub",
        subtitle = "Return to Overlay Menu app",
        iconKey = SlotIconKey.HOME,
        isEnabled = true,
        isBuiltIn = true,
      ),
    )
}

object OverlayStateHolder {
  private val _serviceState = MutableStateFlow(OverlayServiceState())
  val serviceState: StateFlow<OverlayServiceState> = _serviceState.asStateFlow()

  private val _settings = MutableStateFlow(OverlaySettings())
  val settings: StateFlow<OverlaySettings> = _settings.asStateFlow()

  private val _slots = MutableStateFlow(OverlayMenuRegistry.defaultSlots)
  val slots: StateFlow<List<OverlayMenuSlot>> = _slots.asStateFlow()

  private val _eventLog = MutableStateFlow<List<String>>(emptyList())
  val eventLog: StateFlow<List<String>> = _eventLog.asStateFlow()

  fun setRunning(running: Boolean, expanded: Boolean = false) {
    _serviceState.update {
      it.copy(
        isRunning = running,
        isExpanded = if (running) expanded else false,
        lastActionBanner = if (running) it.lastActionBanner else null,
      )
    }
    logEvent(if (running) "Overlay service started" else "Overlay service stopped")
  }

  fun setExpanded(expanded: Boolean) {
    _serviceState.update { it.copy(isExpanded = expanded) }
  }

  fun updateSettings(newSettings: OverlaySettings) {
    _settings.value = newSettings
  }

  fun setSlots(newSlots: List<OverlayMenuSlot>) {
    _slots.value = newSlots
  }

  fun recordSlotTrigger(slot: OverlayMenuSlot, detail: String? = null) {
    val message = detail ?: "${slot.title} triggered"
    _serviceState.update {
      it.copy(lastActionBanner = message, triggerCount = it.triggerCount + 1)
    }
    logEvent(message)
  }

  fun clearBanner() {
    _serviceState.update { it.copy(lastActionBanner = null) }
  }

  private fun logEvent(message: String) {
    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    _eventLog.update { current -> (listOf("[$time] $message") + current).take(12) }
  }
}
