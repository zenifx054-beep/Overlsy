package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.OverlayPreferencesRepository
import com.example.ui.theme.OverlayMenuTheme
import com.example.ui.theme.StatusGranted
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class OverlayMenuService :
  Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

  private val lifecycleRegistry = LifecycleRegistry(this)
  private val savedStateRegistryController = SavedStateRegistryController.create(this)
  private val store = ViewModelStore()
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private lateinit var windowManager: WindowManager
  private lateinit var layoutParams: WindowManager.LayoutParams
  private lateinit var preferencesRepository: OverlayPreferencesRepository
  private var overlayView: ComposeView? = null
  private var touchSlop: Int = 12

  override val lifecycle: Lifecycle
    get() = lifecycleRegistry

  override val viewModelStore: ViewModelStore
    get() = store

  override val savedStateRegistry: SavedStateRegistry
    get() = savedStateRegistryController.savedStateRegistry

  override fun onCreate() {
    super.onCreate()
    savedStateRegistryController.performRestore(null)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    preferencesRepository = OverlayPreferencesRepository(applicationContext)
    touchSlop = ViewConfiguration.get(this).scaledTouchSlop

    createNotificationChannel()
    val fgsType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
      } else {
        0
      }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), fgsType)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_TOGGLE_EXPAND -> {
        val next = !OverlayStateHolder.serviceState.value.isExpanded
        OverlayStateHolder.setExpanded(next)
        return START_STICKY
      }
    }

    if (!OverlayPermissionHelper.hasOverlayPermission(this)) {
      stopSelf()
      return START_NOT_STICKY
    }

    if (overlayView == null) {
      val initialExpanded =
        intent?.getBooleanExtra(EXTRA_START_EXPANDED, OverlayStateHolder.settings.value.startExpanded)
          ?: OverlayStateHolder.settings.value.startExpanded
      attachOverlayWindow(initialExpanded)
    }

    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

    return START_STICKY
  }

  private fun attachOverlayWindow(startExpanded: Boolean) {
    val windowType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
      }

    val density = resources.displayMetrics.density
    val initialX = (16 * density).roundToInt()
    val initialY = (140 * density).roundToInt()

    layoutParams =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        windowType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = initialX
        y = initialY
      }

    val composeView =
      ComposeView(this).apply {
        setViewTreeLifecycleOwner(this@OverlayMenuService)
        setViewTreeSavedStateRegistryOwner(this@OverlayMenuService)
        setViewTreeViewModelStoreOwner(this@OverlayMenuService)
        setContent {
          OverlayMenuTheme {
            val serviceState by OverlayStateHolder.serviceState.collectAsStateWithLifecycle()
            val settings by OverlayStateHolder.settings.collectAsStateWithLifecycle()
            val slots by OverlayStateHolder.slots.collectAsStateWithLifecycle()

            FloatingOverlayContent(
              serviceState = serviceState,
              settings = settings,
              slots = slots.filter { it.isEnabled },
              touchSlop = touchSlop,
              onToggleExpand = { OverlayStateHolder.setExpanded(!serviceState.isExpanded) },
              onDragBy = { dx, dy -> moveOverlayBy(dx, dy) },
              onDragFinished = {
                if (!serviceState.isExpanded && settings.snapToEdge) {
                  snapHorizontallyToNearestEdge()
                }
              },
              onSlotSelected = { slot -> handleSlotAction(slot) },
              onDismissBanner = { OverlayStateHolder.clearBanner() },
              onOpenHostApp = { openHostApp() },
              onStopService = { stopSelf() },
            )
          }
        }
      }

    overlayView = composeView
    windowManager.addView(composeView, layoutParams)
    OverlayStateHolder.setRunning(running = true, expanded = startExpanded)
  }

  private var dragOriginX = 0
  private var dragOriginY = 0

  private fun moveOverlayBy(totalDx: Int, totalDy: Int) {
    val view = overlayView ?: return
    val (screenW, screenH) = currentScreenBounds()
    val maxX = (screenW - view.width.coerceAtLeast(120)).coerceAtLeast(0)
    val maxY = (screenH - view.height.coerceAtLeast(120)).coerceAtLeast(0)
    layoutParams.x = (dragOriginX + totalDx).coerceIn(0, maxX)
    layoutParams.y = (dragOriginY + totalDy).coerceIn(0, maxY)
    windowManager.updateViewLayout(view, layoutParams)
  }

  private fun snapHorizontallyToNearestEdge() {
    val view = overlayView ?: return
    val (screenW, _) = currentScreenBounds()
    val viewW = view.width.coerceAtLeast(120)
    val margin = (12 * resources.displayMetrics.density).roundToInt()
    val centerX = layoutParams.x + viewW / 2
    layoutParams.x =
      if (centerX < screenW / 2) {
        margin
      } else {
        (screenW - viewW - margin).coerceAtLeast(margin)
      }
    windowManager.updateViewLayout(view, layoutParams)
  }

  private fun currentScreenBounds(): Pair<Int, Int> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.currentWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      @Suppress("DEPRECATION")
      val metrics = DisplayMetrics()
      @Suppress("DEPRECATION")
      windowManager.defaultDisplay.getMetrics(metrics)
      metrics.widthPixels to metrics.heightPixels
    }
  }

  private fun handleSlotAction(slot: OverlayMenuSlot) {
    when (slot.id) {
      OverlayMenuRegistry.SLOT_PING -> {
        val nextCount = OverlayStateHolder.serviceState.value.triggerCount + 1
        OverlayStateHolder.recordSlotTrigger(slot, "Hook ping #$nextCount OK")
      }
      OverlayMenuRegistry.SLOT_OPACITY -> {
        val current = OverlayStateHolder.settings.value
        val nextOpacity = if (current.menuOpacity > 0.85f) 0.74f else 0.94f
        val updated = current.copy(menuOpacity = nextOpacity)
        OverlayStateHolder.updateSettings(updated)
        serviceScope.launch { preferencesRepository.setMenuOpacity(nextOpacity) }
        val pct = (nextOpacity * 100).roundToInt()
        OverlayStateHolder.recordSlotTrigger(slot, "Surface opacity set to $pct%")
      }
      OverlayMenuRegistry.SLOT_OPEN_HOST -> {
        OverlayStateHolder.recordSlotTrigger(slot, "Opening Control Hub")
        openHostApp()
      }
      else -> {
        OverlayStateHolder.recordSlotTrigger(slot, "Executed: ${slot.title}")
      }
    }
  }

  private fun openHostApp() {
    val intent =
      Intent(this, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      }
    startActivity(intent)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val channel =
        NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            getString(R.string.overlay_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply { description = getString(R.string.overlay_notification_channel_desc) }
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(): Notification {
    val openIntent =
      Intent(this, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      }
    val openPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent = Intent(this, OverlayMenuService::class.java).apply { action = ACTION_STOP }
    val stopPendingIntent =
      PendingIntent.getService(
        this,
        1,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_menu_sort_by_size)
      .setContentTitle(getString(R.string.overlay_notification_title))
      .setContentText(getString(R.string.overlay_notification_text))
      .setContentIntent(openPendingIntent)
      .setOngoing(true)
      .addAction(0, getString(R.string.overlay_notification_stop), stopPendingIntent)
      .build()
  }

  override fun onDestroy() {
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    overlayView?.let { view ->
      if (view.isAttachedToWindow) {
        windowManager.removeView(view)
      }
    }
    overlayView = null
    OverlayStateHolder.setRunning(running = false)
    serviceScope.cancel()
    store.clear()
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  @OptIn(ExperimentalComposeUiApi::class)
  @Composable
  private fun FloatingOverlayContent(
    serviceState: OverlayServiceState,
    settings: OverlaySettings,
    slots: List<OverlayMenuSlot>,
    touchSlop: Int,
    onToggleExpand: () -> Unit,
    onDragBy: (Int, Int) -> Unit,
    onDragFinished: () -> Unit,
    onSlotSelected: (OverlayMenuSlot) -> Unit,
    onDismissBanner: () -> Unit,
    onOpenHostApp: () -> Unit,
    onStopService: () -> Unit,
  ) {
    AnimatedContent(
      targetState = serviceState.isExpanded,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "overlay_expand_state",
    ) { expanded ->
      if (!expanded) {
        // Minimized draggable floating orb / pill
        var downRawX = remember { 0f }
        var downRawY = remember { 0f }
        var hasMoved = remember { false }

        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface.copy(alpha = settings.menuOpacity),
          tonalElevation = 8.dp,
          shadowElevation = 10.dp,
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
          modifier =
            Modifier.size(56.dp)
              .testTag("floating_overlay_bubble")
              .pointerInteropFilter { event ->
                when (event.actionMasked) {
                  MotionEvent.ACTION_DOWN -> {
                    dragOriginX = layoutParams.x
                    dragOriginY = layoutParams.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    hasMoved = false
                    true
                  }
                  MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).roundToInt()
                    val dy = (event.rawY - downRawY).roundToInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                      hasMoved = true
                    }
                    if (hasMoved) {
                      onDragBy(dx, dy)
                    }
                    true
                  }
                  MotionEvent.ACTION_UP -> {
                    if (!hasMoved) {
                      onToggleExpand()
                    } else {
                      onDragFinished()
                    }
                    true
                  }
                  MotionEvent.ACTION_CANCEL -> {
                    if (hasMoved) onDragFinished()
                    true
                  }
                  else -> false
                }
              },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Layers,
              contentDescription = stringResource(R.string.overlay_bubble_cd),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(26.dp),
            )
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(10.dp)
                  .size(9.dp)
                  .clip(CircleShape)
                  .background(StatusGranted)
            )
          }
        }
      } else {
        // Expanded Floating Overlay Menu Card
        var downRawX = remember { 0f }
        var downRawY = remember { 0f }

        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = settings.menuOpacity),
          tonalElevation = 10.dp,
          shadowElevation = 14.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.widthIn(min = 252.dp, max = 296.dp).testTag("floating_overlay_menu"),
        ) {
          Column(modifier = Modifier.padding(bottom = 8.dp)) {
            // Draggable Header Bar
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier =
                Modifier.fillMaxWidth()
                  .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                  .pointerInteropFilter { event ->
                    when (event.actionMasked) {
                      MotionEvent.ACTION_DOWN -> {
                        dragOriginX = layoutParams.x
                        dragOriginY = layoutParams.y
                        downRawX = event.rawX
                        downRawY = event.rawY
                        true
                      }
                      MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - downRawX).roundToInt()
                        val dy = (event.rawY - downRawY).roundToInt()
                        onDragBy(dx, dy)
                        true
                      }
                      MotionEvent.ACTION_UP,
                      MotionEvent.ACTION_CANCEL -> {
                        onDragFinished()
                        true
                      }
                      else -> false
                    }
                  }
                  .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.overlay_menu_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onToggleExpand,
                modifier = Modifier.size(48.dp).testTag("overlay_collapse_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.KeyboardArrowDown,
                  contentDescription = stringResource(R.string.overlay_collapse_cd),
                  tint = MaterialTheme.colorScheme.onSurface,
                )
              }
              IconButton(
                onClick = onStopService,
                modifier = Modifier.size(48.dp).testTag("overlay_stop_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.overlay_close_cd),
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }

            // Live Action Feedback Banner
            serviceState.lastActionBanner?.let { banner ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onDismissBanner)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
              ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(StatusGranted))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = banner,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
            }

            // Modular Menu Slots List
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(max = 260.dp)
                  .verticalScroll(rememberScrollState())
                  .padding(vertical = 4.dp)
            ) {
              slots.forEach { slot ->
                OverlayMenuSlotRow(slot = slot, onClick = { onSlotSelected(slot) })
              }
            }

            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            )

            // Footer Actions
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            ) {
              TextButton(onClick = onOpenHostApp) {
                Icon(
                  imageVector = Icons.Rounded.Home,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = stringResource(R.string.overlay_open_app))
              }
              TextButton(onClick = onStopService) {
                Icon(
                  imageVector = Icons.Rounded.PowerSettingsNew,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = stringResource(R.string.overlay_stop),
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }
    }
  }

  @Composable
  private fun OverlayMenuSlotRow(slot: OverlayMenuSlot, onClick: () -> Unit) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 52.dp)
          .clickable(onClick = onClick)
          .padding(horizontal = 14.dp, vertical = 8.dp)
          .testTag("overlay_slot_${slot.id}"),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
      ) {
        Icon(
          imageVector = iconForKey(slot.iconKey),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = slot.title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (slot.subtitle.isNotBlank()) {
          Text(
            text = slot.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }

  companion object {
    const val ACTION_START = "com.example.overlay.START"
    const val ACTION_STOP = "com.example.overlay.STOP"
    const val ACTION_TOGGLE_EXPAND = "com.example.overlay.TOGGLE_EXPAND"
    const val EXTRA_START_EXPANDED = "extra_start_expanded"

    private const val NOTIFICATION_CHANNEL_ID = "overlay_menu_channel"
    private const val NOTIFICATION_ID = 4102

    fun start(context: Context, startExpanded: Boolean) {
      val intent =
        Intent(context, OverlayMenuService::class.java).apply {
          action = ACTION_START
          putExtra(EXTRA_START_EXPANDED, startExpanded)
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      val intent = Intent(context, OverlayMenuService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }
  }
}

fun iconForKey(key: SlotIconKey): ImageVector =
  when (key) {
    SlotIconKey.BOLT -> Icons.Rounded.Bolt
    SlotIconKey.TUNE -> Icons.Rounded.Tune
    SlotIconKey.HOME -> Icons.Rounded.Home
    SlotIconKey.LAYERS -> Icons.Rounded.Layers
    SlotIconKey.BOOKMARK -> Icons.Rounded.Bookmark
    SlotIconKey.WIDGETS -> Icons.Rounded.Widgets
  }
