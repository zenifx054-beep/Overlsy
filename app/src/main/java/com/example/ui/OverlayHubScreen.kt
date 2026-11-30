package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.overlay.OverlayMenuSlot
import com.example.overlay.SlotIconKey
import com.example.overlay.iconForKey
import com.example.ui.theme.StatusGranted
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToInt

@Composable
fun OverlayHubScreen(
  uiState: OverlayHubUiState,
  onRequestOverlayPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onToggleOverlayService: () -> Unit,
  onToggleOverlayExpanded: () -> Unit,
  onStartExpandedChanged: (Boolean) -> Unit,
  onSnapToEdgeChanged: (Boolean) -> Unit,
  onOpacityChanged: (Float) -> Unit,
  onToggleSlotEnabled: (String) -> Unit,
  onAddCustomSlot: (String, String, SlotIconKey) -> Unit,
  onRemoveCustomSlot: (String) -> Unit,
  onResetDefaultSlots: () -> Unit,
) {
  var showAddSlotDialog by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 16.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isWide = maxWidth >= 760.dp

      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        HeroStatusBanner(uiState = uiState)

        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              PermissionsSection(
                uiState = uiState,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
              )
              OverlayControlsSection(
                uiState = uiState,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onToggleOverlayService = onToggleOverlayService,
                onToggleOverlayExpanded = onToggleOverlayExpanded,
                onStartExpandedChanged = onStartExpandedChanged,
                onSnapToEdgeChanged = onSnapToEdgeChanged,
                onOpacityChanged = onOpacityChanged,
              )
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              MenuSlotsSection(
                slots = uiState.slots,
                onToggleSlotEnabled = onToggleSlotEnabled,
                onOpenAddDialog = { showAddSlotDialog = true },
                onRemoveCustomSlot = onRemoveCustomSlot,
                onResetDefaultSlots = onResetDefaultSlots,
              )
              EventLogSection(eventLog = uiState.eventLog)
            }
          }
        } else {
          PermissionsSection(
            uiState = uiState,
            onRequestOverlayPermission = onRequestOverlayPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
          )
          OverlayControlsSection(
            uiState = uiState,
            onRequestOverlayPermission = onRequestOverlayPermission,
            onToggleOverlayService = onToggleOverlayService,
            onToggleOverlayExpanded = onToggleOverlayExpanded,
            onStartExpandedChanged = onStartExpandedChanged,
            onSnapToEdgeChanged = onSnapToEdgeChanged,
            onOpacityChanged = onOpacityChanged,
          )
          MenuSlotsSection(
            slots = uiState.slots,
            onToggleSlotEnabled = onToggleSlotEnabled,
            onOpenAddDialog = { showAddSlotDialog = true },
            onRemoveCustomSlot = onRemoveCustomSlot,
            onResetDefaultSlots = onResetDefaultSlots,
          )
          EventLogSection(eventLog = uiState.eventLog)
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showAddSlotDialog) {
    AddCustomSlotDialog(
      onDismiss = { showAddSlotDialog = false },
      onConfirm = { title, subtitle, iconKey ->
        onAddCustomSlot(title, subtitle, iconKey)
        showAddSlotDialog = false
      },
    )
  }
}

@Composable
private fun HeroStatusBanner(uiState: OverlayHubUiState) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
  val permissionAccent by
    animateColorAsState(
      targetValue = if (uiState.hasOverlayPermission) StatusGranted else StatusWarning,
      label = "hero_perm_accent",
    )

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth().testTag("hero_status_card"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .drawBehind {
            drawRect(
              brush =
                Brush.radialGradient(
                  colors = listOf(primaryColor.copy(alpha = 0.16f), Color.Transparent),
                  center = Offset(size.width * 0.88f, size.height * 0.2f),
                  radius = size.width * 0.65f,
                )
            )
            val step = 28.dp.toPx()
            var x = step
            while (x < size.width) {
              drawLine(
                color = outlineColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 0.75f,
              )
              x += step
            }
          }
          .padding(20.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(44.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
              Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(24.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.hero_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          StatusBadge(
            label =
              if (uiState.hasOverlayPermission) {
                stringResource(R.string.permission_status_granted)
              } else {
                stringResource(R.string.permission_status_missing)
              },
            accentColor = permissionAccent,
            icon =
              if (uiState.hasOverlayPermission) Icons.Rounded.CheckCircle
              else Icons.Rounded.WarningAmber,
            modifier = Modifier.testTag("permission_status_badge"),
          )

          StatusBadge(
            label =
              if (uiState.serviceState.isRunning) {
                stringResource(R.string.overlay_running_badge)
              } else {
                stringResource(R.string.overlay_idle_badge)
              },
            accentColor =
              if (uiState.serviceState.isRunning) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            icon = Icons.Rounded.Layers,
            modifier = Modifier.testTag("overlay_running_badge"),
          )
        }

        Text(
          text =
            if (uiState.hasOverlayPermission) {
              stringResource(R.string.permission_status_granted_desc)
            } else {
              stringResource(R.string.permission_status_missing_desc)
            },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun StatusBadge(
  label: String,
  accentColor: Color,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = CircleShape,
    color = accentColor.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accentColor,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PermissionsSection(
  uiState: OverlayHubUiState,
  onRequestOverlayPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Text(
        text = stringResource(R.string.section_permissions),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      // Step 1: Display Over Other Apps
      PermissionItemRow(
        icon = Icons.Rounded.Shield,
        title = stringResource(R.string.step_overlay_title),
        description = stringResource(R.string.step_overlay_desc),
        badgeText =
          if (uiState.hasOverlayPermission) stringResource(R.string.status_granted)
          else stringResource(R.string.status_required),
        badgeColor = if (uiState.hasOverlayPermission) StatusGranted else StatusWarning,
        actionLabel =
          if (uiState.hasOverlayPermission) stringResource(R.string.action_manage_overlay)
          else stringResource(R.string.action_grant_overlay),
        isPrimaryAction = !uiState.hasOverlayPermission,
        buttonTestTag = "grant_overlay_permission_button",
        onAction = onRequestOverlayPermission,
      )

      if (uiState.requiresNotificationPermission) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        PermissionItemRow(
          icon = Icons.Rounded.NotificationsActive,
          title = stringResource(R.string.step_notifications_title),
          description = stringResource(R.string.step_notifications_desc),
          badgeText =
            if (uiState.hasNotificationPermission) stringResource(R.string.status_granted)
            else stringResource(R.string.status_optional),
          badgeColor =
            if (uiState.hasNotificationPermission) StatusGranted
            else MaterialTheme.colorScheme.tertiary,
          actionLabel =
            if (uiState.hasNotificationPermission) stringResource(R.string.status_granted)
            else stringResource(R.string.action_allow_notifications),
          isPrimaryAction = false,
          buttonEnabled = !uiState.hasNotificationPermission,
          buttonTestTag = "grant_notification_permission_button",
          onAction = onRequestNotificationPermission,
        )
      }
    }
  }
}

@Composable
private fun PermissionItemRow(
  icon: ImageVector,
  title: String,
  description: String,
  badgeText: String,
  badgeColor: Color,
  actionLabel: String,
  isPrimaryAction: Boolean,
  buttonTestTag: String,
  buttonEnabled: Boolean = true,
  onAction: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(badgeColor.copy(alpha = 0.14f)),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = badgeColor,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelMedium,
            color = badgeColor,
          )
        }
      }
    }

    Text(
      text = description,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (isPrimaryAction) {
      Button(
        onClick = onAction,
        enabled = buttonEnabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(buttonTestTag),
      ) {
        Icon(
          imageVector = Icons.Rounded.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = actionLabel)
      }
    } else {
      OutlinedButton(
        onClick = onAction,
        enabled = buttonEnabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(buttonTestTag),
      ) {
        Icon(
          imageVector = Icons.Rounded.Settings,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = actionLabel)
      }
    }
  }
}

@Composable
private fun OverlayControlsSection(
  uiState: OverlayHubUiState,
  onRequestOverlayPermission: () -> Unit,
  onToggleOverlayService: () -> Unit,
  onToggleOverlayExpanded: () -> Unit,
  onStartExpandedChanged: (Boolean) -> Unit,
  onSnapToEdgeChanged: (Boolean) -> Unit,
  onOpacityChanged: (Float) -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Text(
        text = stringResource(R.string.section_controls),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      val isRunning = uiState.serviceState.isRunning
      Button(
        onClick = {
          if (uiState.hasOverlayPermission || isRunning) {
            onToggleOverlayService()
          } else {
            onRequestOverlayPermission()
          }
        },
        colors =
          if (isRunning) {
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            )
          } else {
            ButtonDefaults.buttonColors()
          },
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("toggle_overlay_button"),
      ) {
        Icon(
          imageVector =
            when {
              isRunning -> Icons.Rounded.Stop
              uiState.hasOverlayPermission -> Icons.Rounded.PlayArrow
              else -> Icons.Rounded.Shield
            },
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            when {
              isRunning -> stringResource(R.string.action_stop_overlay)
              uiState.hasOverlayPermission -> stringResource(R.string.action_launch_overlay)
              else -> stringResource(R.string.action_grant_overlay)
            }
        )
      }

      AnimatedVisibility(visible = isRunning) {
        OutlinedButton(
          onClick = onToggleOverlayExpanded,
          modifier =
            Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("toggle_expand_from_hub_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.UnfoldMore,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (uiState.serviceState.isExpanded) "Minimize Floating Menu"
              else "Expand Floating Menu"
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

      SettingSwitchRow(
        title = stringResource(R.string.label_start_expanded),
        subtitle = stringResource(R.string.desc_start_expanded),
        checked = uiState.settings.startExpanded,
        testTag = "switch_start_expanded",
        onCheckedChange = onStartExpandedChanged,
      )

      SettingSwitchRow(
        title = stringResource(R.string.label_snap_to_edge),
        subtitle = stringResource(R.string.desc_snap_to_edge),
        checked = uiState.settings.snapToEdge,
        testTag = "switch_snap_to_edge",
        onCheckedChange = onSnapToEdgeChanged,
      )

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.label_overlay_opacity),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${(uiState.settings.menuOpacity * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = uiState.settings.menuOpacity,
          onValueChange = onOpacityChanged,
          valueRange = 0.65f..1.0f,
          modifier = Modifier.fillMaxWidth().testTag("opacity_slider"),
        )
      }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable { onCheckedChange(!checked) }
        .padding(vertical = 4.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun MenuSlotsSection(
  slots: List<OverlayMenuSlot>,
  onToggleSlotEnabled: (String) -> Unit,
  onOpenAddDialog: () -> Unit,
  onRemoveCustomSlot: (String) -> Unit,
  onResetDefaultSlots: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.section_menu_slots),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(
          onClick = onResetDefaultSlots,
          modifier = Modifier.size(48.dp).testTag("reset_slots_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = stringResource(R.string.action_reset_slots),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = stringResource(R.string.section_menu_slots_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      slots.forEach { slot ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(36.dp)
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
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = slot.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (!slot.isBuiltIn) {
              IconButton(
                onClick = { onRemoveCustomSlot(slot.id) },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Remove slot",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
            Switch(
              checked = slot.isEnabled,
              onCheckedChange = { onToggleSlotEnabled(slot.id) },
              modifier = Modifier.testTag("slot_switch_${slot.id}"),
            )
          }
        }
      }

      OutlinedButton(
        onClick = onOpenAddDialog,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_custom_slot_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.action_add_slot))
      }
    }
  }
}

@Composable
private fun EventLogSection(eventLog: List<String>) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Terminal,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Overlay Activity Feed",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (eventLog.isEmpty()) {
        Text(
          text = "Launch the floating menu and tap any slot to verify live hook dispatch.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            eventLog.forEach { entry ->
              Text(
                text = entry,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Normal,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AddCustomSlotDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String, SlotIconKey) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var subtitle by remember { mutableStateOf("") }
  var selectedIcon by remember { mutableStateOf(SlotIconKey.WIDGETS) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.dialog_add_slot_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.dialog_slot_label_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_slot_title_input"),
        )
        OutlinedTextField(
          value = subtitle,
          onValueChange = { subtitle = it },
          label = { Text(stringResource(R.string.dialog_slot_subtitle_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_slot_subtitle_input"),
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          listOf(SlotIconKey.WIDGETS, SlotIconKey.BOLT, SlotIconKey.BOOKMARK).forEach { key ->
            FilterChip(
              selected = selectedIcon == key,
              onClick = { selectedIcon = key },
              label = {
                Icon(
                  imageVector = iconForKey(key),
                  contentDescription = key.name,
                  modifier = Modifier.size(18.dp),
                )
              },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(title, subtitle, selectedIcon) },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("dialog_confirm_add_slot"),
      ) {
        Text(stringResource(R.string.action_add))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
