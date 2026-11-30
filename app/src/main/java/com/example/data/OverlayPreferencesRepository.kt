package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.overlay.OverlayMenuRegistry
import com.example.overlay.OverlayMenuSlot
import com.example.overlay.OverlaySettings
import com.example.overlay.SlotIconKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.overlayDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "overlay_menu_prefs")

class OverlayPreferencesRepository(private val context: Context) {

  private object Keys {
    val START_EXPANDED = booleanPreferencesKey("start_expanded")
    val SNAP_TO_EDGE = booleanPreferencesKey("snap_to_edge")
    val MENU_OPACITY = floatPreferencesKey("menu_opacity")
    val SLOTS_JSON = stringPreferencesKey("slots_json")
  }

  val settingsFlow: Flow<OverlaySettings> =
    context.overlayDataStore.data.map { prefs ->
      OverlaySettings(
        startExpanded = prefs[Keys.START_EXPANDED] ?: false,
        snapToEdge = prefs[Keys.SNAP_TO_EDGE] ?: true,
        menuOpacity = (prefs[Keys.MENU_OPACITY] ?: 0.94f).coerceIn(0.65f, 1.0f),
      )
    }

  val slotsFlow: Flow<List<OverlayMenuSlot>> =
    context.overlayDataStore.data.map { prefs ->
      val raw = prefs[Keys.SLOTS_JSON]
      if (raw.isNullOrBlank()) {
        OverlayMenuRegistry.defaultSlots
      } else {
        decodeSlots(raw).ifEmpty { OverlayMenuRegistry.defaultSlots }
      }
    }

  suspend fun setStartExpanded(enabled: Boolean) {
    context.overlayDataStore.edit { it[Keys.START_EXPANDED] = enabled }
  }

  suspend fun setSnapToEdge(enabled: Boolean) {
    context.overlayDataStore.edit { it[Keys.SNAP_TO_EDGE] = enabled }
  }

  suspend fun setMenuOpacity(opacity: Float) {
    context.overlayDataStore.edit { it[Keys.MENU_OPACITY] = opacity.coerceIn(0.65f, 1.0f) }
  }

  suspend fun saveSlots(slots: List<OverlayMenuSlot>) {
    context.overlayDataStore.edit { it[Keys.SLOTS_JSON] = encodeSlots(slots) }
  }

  suspend fun resetDefaultSlots() {
    context.overlayDataStore.edit { it.remove(Keys.SLOTS_JSON) }
  }

  private fun encodeSlots(slots: List<OverlayMenuSlot>): String {
    val array = JSONArray()
    slots.forEach { slot ->
      array.put(
        JSONObject().apply {
          put("id", slot.id)
          put("title", slot.title)
          put("subtitle", slot.subtitle)
          put("iconKey", slot.iconKey.name)
          put("isEnabled", slot.isEnabled)
          put("isBuiltIn", slot.isBuiltIn)
        }
      )
    }
    return array.toString()
  }

  private fun decodeSlots(raw: String): List<OverlayMenuSlot> {
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val iconName = obj.optString("iconKey", SlotIconKey.WIDGETS.name)
          val iconKey =
            SlotIconKey.entries.firstOrNull { it.name == iconName } ?: SlotIconKey.WIDGETS
          add(
            OverlayMenuSlot(
              id = obj.getString("id"),
              title = obj.getString("title"),
              subtitle = obj.optString("subtitle", ""),
              iconKey = iconKey,
              isEnabled = obj.optBoolean("isEnabled", true),
              isBuiltIn = obj.optBoolean("isBuiltIn", false),
            )
          )
        }
      }
    }.getOrDefault(OverlayMenuRegistry.defaultSlots)
  }
}
