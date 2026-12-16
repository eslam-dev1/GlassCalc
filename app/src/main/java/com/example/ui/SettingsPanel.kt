package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.glassSurface
import com.example.ui.theme.rememberPressFeedback
import com.example.util.CalculatorHapticManager
import com.example.util.CalculatorSoundManager
import com.example.util.GlassCalcNotificationManager
import com.example.util.HapticIntensity
import kotlin.math.roundToInt

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Composable
fun SettingsPanel(
  currentTheme: Boolean?,
  isHighIntensityGlass: Boolean = false,
  isSoundEnabled: Boolean,
  isHapticsEnabled: Boolean,
  hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
  isNotificationsEnabled: Boolean,
  onSelectTheme: (Boolean?) -> Unit,
  onToggleHighIntensityGlass: () -> Unit = {},
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onSelectHapticIntensity: (HapticIntensity) -> Unit = {},
  onSetNotificationsEnabled: (Boolean) -> Unit,
  onShowMessage: (String) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val spec = LocalAdaptiveDisplaySpec.current
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val permissionDeniedMessage = stringResource(R.string.notification_permission_denied)
  val permanentlyDeniedMessage = stringResource(R.string.notification_permission_permanently_denied)
  var showOpenSettingsFallback by remember { mutableStateOf(false) }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME && GlassCalcNotificationManager.hasNotificationPermission(context)) {
        showOpenSettingsFallback = false
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val openAppNotificationSettings: () -> Unit = {
    val intent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
      }
    runCatching { context.startActivity(intent) }
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
      if (granted) {
        showOpenSettingsFallback = false
        onSetNotificationsEnabled(true)
        GlassCalcNotificationManager.showConfirmationNotification(context)
      } else {
        onSetNotificationsEnabled(false)
        val activity = context.findActivity()
        val canShowRationale =
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(
              activity,
              Manifest.permission.POST_NOTIFICATIONS,
            )
        if (!canShowRationale) {
          showOpenSettingsFallback = true
          onShowMessage(permanentlyDeniedMessage)
        } else {
          showOpenSettingsFallback = false
          onShowMessage(permissionDeniedMessage)
        }
      }
    }

  val handleToggleNotifications: () -> Unit = {
    CalculatorHapticManager.vibrateKey(isHapticsEnabled)
    CalculatorSoundManager.playClick(isSoundEnabled)
    if (isNotificationsEnabled) {
      showOpenSettingsFallback = false
      onSetNotificationsEnabled(false)
      GlassCalcNotificationManager.clearAllNotifications(context)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !GlassCalcNotificationManager.hasNotificationPermission(context)
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      showOpenSettingsFallback = false
      onSetNotificationsEnabled(true)
      GlassCalcNotificationManager.showConfirmationNotification(context)
    }
  }

  Column(
    modifier =
      modifier
        .glassSurface(spec = glass.panelSurface, shape = RoundedCornerShape(spec.cardCornerRadius))
        .verticalScroll(rememberScrollState())
        .padding(spec.horizontalPadding)
        .testTag("settings_panel"),
    verticalArrangement = Arrangement.spacedBy(spec.sectionSpacing * 1.4f),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f).padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Palette,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = stringResource(R.string.settings_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      val closePress = rememberPressFeedback(pressedScale = 0.90f, label = "close_settings_scale")
      IconButton(
        onClick = {
          CalculatorHapticManager.vibrateKey(isHapticsEnabled)
          CalculatorSoundManager.playClick(isSoundEnabled)
          onClose()
        },
        interactionSource = closePress.interactionSource,
        modifier =
          Modifier.scale(closePress.scale)
            .minimumInteractiveComponentSize()
            .testTag("close_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.cd_close_settings),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Theme Section
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.theme_setting_title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp),
      )

      val themeOptions =
        listOf(
          Triple(null, stringResource(R.string.theme_system), Icons.Rounded.BrightnessMedium),
          Triple(false, stringResource(R.string.theme_light), Icons.Rounded.LightMode),
          Triple(true, stringResource(R.string.theme_dark), Icons.Rounded.DarkMode),
        )

      themeOptions.forEach { (themeValue, label, icon) ->
        val isSelected = currentTheme == themeValue
        val optionPress = rememberPressFeedback(pressedScale = 0.97f, label = "theme_option_scale_$label")
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .scale(optionPress.scale)
              .minimumInteractiveComponentSize()
              .glassSurface(
                spec = if (isSelected) glass.operatorActiveSurface else glass.digitSurface,
                shape = RoundedCornerShape(16.dp),
              )
              .clickable(
                interactionSource = optionPress.interactionSource,
                indication = ripple(),
              ) {
                CalculatorHapticManager.vibrateKey(isHapticsEnabled)
                CalculatorSoundManager.playClick(isSoundEnabled)
                onSelectTheme(themeValue)
              }
              .padding(horizontal = 14.dp, vertical = 12.dp)
              .testTag("theme_option_${label.lowercase().replace(" ", "_")}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = if (isSelected) glass.operatorActiveText else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = label,
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color = if (isSelected) glass.operatorActiveText else MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (isSelected) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              tint = glass.operatorActiveText,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      val glassRowPress = rememberPressFeedback(pressedScale = 0.97f, label = "high_glass_row_scale")
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .scale(glassRowPress.scale)
            .minimumInteractiveComponentSize()
            .glassSurface(
              spec = if (isHighIntensityGlass) glass.operatorActiveSurface else glass.digitSurface,
              shape = RoundedCornerShape(spec.chipCornerRadius + 2.dp),
            )
            .clickable(
              interactionSource = glassRowPress.interactionSource,
              indication = ripple(),
            ) {
              CalculatorHapticManager.vibrateKey(isHapticsEnabled)
              CalculatorSoundManager.playClick(isSoundEnabled)
              onToggleHighIntensityGlass()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("settings_high_glass_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.BlurOn,
            contentDescription = null,
            tint =
              if (isHighIntensityGlass) glass.operatorActiveText
              else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.high_glass_setting_label),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color =
                if (isHighIntensityGlass) glass.operatorActiveText
                else MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.high_glass_setting_desc),
              style = MaterialTheme.typography.bodySmall,
              color =
                if (isHighIntensityGlass) glass.operatorActiveText.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Switch(
          checked = isHighIntensityGlass,
          onCheckedChange = {
            CalculatorHapticManager.vibrateKey(isHapticsEnabled)
            CalculatorSoundManager.playClick(isSoundEnabled)
            onToggleHighIntensityGlass()
          },
          modifier = Modifier.testTag("settings_high_glass_switch"),
        )
      }
    }

    // Feedback & Local Alerts Section
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.feedback_setting_title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp),
      )

      val soundRowPress = rememberPressFeedback(pressedScale = 0.97f, label = "sound_row_scale")
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .scale(soundRowPress.scale)
            .minimumInteractiveComponentSize()
            .glassSurface(spec = glass.digitSurface, shape = RoundedCornerShape(spec.chipCornerRadius + 2.dp))
            .clickable(
              interactionSource = soundRowPress.interactionSource,
              indication = ripple(),
            ) {
              CalculatorHapticManager.vibrateKey(isHapticsEnabled)
              CalculatorSoundManager.playClick(isSoundEnabled)
              onToggleSound()
            }
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("settings_sound_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector =
              if (isSoundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
              else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.sound_setting_label),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Switch(
          checked = isSoundEnabled,
          onCheckedChange = {
            CalculatorHapticManager.vibrateKey(isHapticsEnabled)
            CalculatorSoundManager.playClick(isSoundEnabled)
            onToggleSound()
          },
        )
      }

      val hapticsRowPress = rememberPressFeedback(pressedScale = 0.97f, label = "haptics_row_scale")
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .scale(hapticsRowPress.scale)
            .minimumInteractiveComponentSize()
            .glassSurface(spec = glass.digitSurface, shape = RoundedCornerShape(spec.chipCornerRadius + 2.dp))
            .clickable(
              interactionSource = hapticsRowPress.interactionSource,
              indication = ripple(),
            ) {
              CalculatorHapticManager.vibrateKey(isHapticsEnabled)
              CalculatorSoundManager.playClick(isSoundEnabled)
              onToggleHaptics()
            }
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("settings_haptics_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Vibration,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.haptics_setting_label),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Switch(
          checked = isHapticsEnabled,
          onCheckedChange = {
            CalculatorHapticManager.vibrateKey(isHapticsEnabled)
            CalculatorSoundManager.playClick(isSoundEnabled)
            onToggleHaptics()
          },
        )
      }

      AnimatedVisibility(visible = isHapticsEnabled) {
        val intensityLabels =
          listOf(
            HapticIntensity.LIGHT to stringResource(R.string.haptic_intensity_light),
            HapticIntensity.MEDIUM to stringResource(R.string.haptic_intensity_medium),
            HapticIntensity.STRONG to stringResource(R.string.haptic_intensity_strong),
          )
        val activeLabel =
          intensityLabels.firstOrNull { it.first == hapticIntensity }?.second.orEmpty()
        val sliderCd = stringResource(R.string.cd_haptic_intensity_slider)

        Column(
          modifier =
            Modifier.fillMaxWidth()
              .glassSurface(spec = glass.digitSurface, shape = RoundedCornerShape(spec.chipCornerRadius + 2.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp)
              .testTag("settings_haptic_intensity_card"),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.haptic_intensity_label),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(
              text = activeLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.testTag("haptic_intensity_value"),
            )
          }

          Slider(
            value = hapticIntensity.level.toFloat(),
            onValueChange = { raw ->
              val next = HapticIntensity.fromLevel(raw.roundToInt())
              if (next != hapticIntensity) {
                CalculatorHapticManager.setIntensity(next)
                CalculatorHapticManager.vibrateKey(enabled = true, intensity = next)
                CalculatorSoundManager.playClick(isSoundEnabled)
                onSelectHapticIntensity(next)
              }
            },
            valueRange = 0f..2f,
            steps = 1,
            colors =
              SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                activeTickColor = MaterialTheme.colorScheme.onPrimary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
              ),
            modifier =
              Modifier.fillMaxWidth()
                .semantics { contentDescription = sliderCd }
                .testTag("haptic_intensity_slider"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            intensityLabels.forEach { (mode, modeLabel) ->
              val selected = mode == hapticIntensity
              TextButton(
                onClick = {
                  CalculatorHapticManager.setIntensity(mode)
                  CalculatorHapticManager.vibrateKey(enabled = true, intensity = mode)
                  CalculatorSoundManager.playClick(isSoundEnabled)
                  onSelectHapticIntensity(mode)
                },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("haptic_intensity_option_${mode.name.lowercase()}"),
              ) {
                Text(
                  text = modeLabel,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }
      }

      val notifRowPress = rememberPressFeedback(pressedScale = 0.97f, label = "notif_row_scale")
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .scale(notifRowPress.scale)
            .minimumInteractiveComponentSize()
            .glassSurface(spec = glass.digitSurface, shape = RoundedCornerShape(spec.chipCornerRadius + 2.dp))
            .clickable(
              interactionSource = notifRowPress.interactionSource,
              indication = ripple(),
              onClick = handleToggleNotifications,
            )
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("settings_notifications_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector =
              if (isNotificationsEnabled) Icons.Rounded.NotificationsActive
              else Icons.Rounded.NotificationsOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.notifications_setting_label),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Switch(
          checked = isNotificationsEnabled,
          onCheckedChange = { handleToggleNotifications() },
        )
      }

      AnimatedVisibility(visible = showOpenSettingsFallback) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .glassSurface(spec = glass.operatorSurface, shape = RoundedCornerShape(14.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("notifications_settings_fallback"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = permanentlyDeniedMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          )
          TextButton(
            onClick = {
              CalculatorHapticManager.vibrateKey(isHapticsEnabled)
              CalculatorSoundManager.playClick(isSoundEnabled)
              openAppNotificationSettings()
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("open_app_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(R.string.open_app_settings_action))
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(4.dp))
  }
}
