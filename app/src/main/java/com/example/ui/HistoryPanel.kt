package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculator.CalculationRecord
import com.example.util.CalculatorHapticManager
import com.example.util.CalculatorSoundManager
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.glassSurface
import com.example.ui.theme.rememberPressFeedback
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryPanel(
  history: List<CalculationRecord>,
  isHapticsEnabled: Boolean = true,
  isSoundEnabled: Boolean = true,
  onSelectRecord: (CalculationRecord) -> Unit,
  onDeleteRecord: (String) -> Unit,
  onClearHistory: () -> Unit,
  onExportJson: () -> Unit,
  onClose: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val spec = LocalAdaptiveDisplaySpec.current

  Column(
    modifier =
      modifier
        .glassSurface(spec = glass.panelSurface, shape = RoundedCornerShape(spec.cardCornerRadius))
        .padding(spec.horizontalPadding)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.History,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = stringResource(R.string.history_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (history.isNotEmpty()) {
          val exportPress = rememberPressFeedback(pressedScale = 0.90f, label = "export_history_scale")
          IconButton(
            onClick = {
              CalculatorHapticManager.vibrateKey(isHapticsEnabled)
              CalculatorSoundManager.playClick(isSoundEnabled)
              onExportJson()
            },
            interactionSource = exportPress.interactionSource,
            modifier =
              Modifier.scale(exportPress.scale)
                .minimumInteractiveComponentSize()
                .testTag("export_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Download,
              contentDescription = stringResource(R.string.cd_export_history),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          val clearPress = rememberPressFeedback(pressedScale = 0.94f, label = "clear_history_scale")
          TextButton(
            onClick = {
              CalculatorHapticManager.vibrateBackspace(isHapticsEnabled)
              CalculatorSoundManager.playBackspace(isSoundEnabled)
              onClearHistory()
            },
            interactionSource = clearPress.interactionSource,
            modifier =
              Modifier.scale(clearPress.scale)
                .minimumInteractiveComponentSize()
                .testTag("clear_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.cd_clear_history),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(R.string.clear_all))
          }
        }
        if (onClose != null) {
          val closePress = rememberPressFeedback(pressedScale = 0.90f, label = "close_history_scale")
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
                .testTag("close_history_button"),
          ) {

            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close_history),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    if (history.isNotEmpty()) {
      Text(
        text = stringResource(R.string.tap_to_use),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
      )
    } else {
      Spacer(modifier = Modifier.height(16.dp))
    }

    if (history.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().weight(1f, fill = false).padding(vertical = 36.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier.size(64.dp)
                .glassSurface(spec = glass.operatorSurface, shape = CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(30.dp),
            )
          }
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.history_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
      ) {
        items(items = history, key = { it.id }) { item ->
          HistoryEntryCard(
            record = item,
            isHapticsEnabled = isHapticsEnabled,
            isSoundEnabled = isSoundEnabled,
            onClick = { onSelectRecord(item) },
            onDelete = { onDeleteRecord(item.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun HistoryEntryCard(
  record: CalculationRecord,
  isHapticsEnabled: Boolean,
  isSoundEnabled: Boolean,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  val glass = LocalGlassPalette.current
  val spec = LocalAdaptiveDisplaySpec.current
  val cardPress = rememberPressFeedback(pressedScale = 0.97f, label = "history_card_scale")
  val deletePress = rememberPressFeedback(pressedScale = 0.88f, label = "history_delete_scale")

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .scale(cardPress.scale)
        .minimumInteractiveComponentSize()
        .glassSurface(spec = glass.digitSurface, shape = RoundedCornerShape(spec.chipCornerRadius + 4.dp))
        .clickable(
          interactionSource = cardPress.interactionSource,
          indication = ripple(),
          onClick = {
            CalculatorHapticManager.vibrateKey(isHapticsEnabled)
            CalculatorSoundManager.playClick(isSoundEnabled)
            onClick()
          },
        )
        .padding(start = 8.dp, end = 14.dp, top = 10.dp, bottom = 10.dp)
        .testTag("history_item_${record.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = {
        CalculatorHapticManager.vibrateBackspace(isHapticsEnabled)
        CalculatorSoundManager.playBackspace(isSoundEnabled)
        onDelete()
      },
      interactionSource = deletePress.interactionSource,
      modifier =
        Modifier.scale(deletePress.scale)
          .minimumInteractiveComponentSize()
          .testTag("delete_history_${record.id}"),
    ) {

      Icon(
        imageVector = Icons.Rounded.DeleteOutline,
        contentDescription = stringResource(R.string.cd_delete_item),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }

    Column(
      modifier = Modifier.weight(1f),
      horizontalAlignment = Alignment.End,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = formatTimestamp(record.timestampMillis),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = record.expression,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(start = 12.dp),
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "= ${record.result}",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        fontSize = spec.boundedSp(24f, minEffectiveSp = 18f, maxEffectiveSp = 30f),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private fun formatTimestamp(timestampMillis: Long): String {
  if (timestampMillis <= 0L) return ""
  val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
  return formatter.format(Date(timestampMillis))
}
