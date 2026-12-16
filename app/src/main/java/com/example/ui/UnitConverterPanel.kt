package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.UnitCategory
import com.example.calculator.UnitConverterEngine
import com.example.calculator.UnitDefinitions
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.util.CalculatorHapticManager
import com.example.ui.theme.glassSurface

@Composable
fun UnitConverterPanel(
  category: UnitCategory,
  fromUnitId: String,
  toUnitId: String,
  inputValue: String,
  liveRates: Map<String, Double>,
  onSelectCategory: (UnitCategory) -> Unit,
  onSelectFromUnit: (String) -> Unit,
  onSelectToUnit: (String) -> Unit,
  onUpdateInput: (String) -> Unit,
  onSwapUnits: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val clipboard = LocalClipboardManager.current
  val haptics = LocalHapticFeedback.current
  var copiedFeedback by remember { mutableStateOf(false) }

  val units = UnitDefinitions.getUnits(category)
  val fromUnit = units.firstOrNull { it.id == fromUnitId } ?: units.first()
  val toUnit = units.firstOrNull { it.id == toUnitId } ?: units.getOrNull(1) ?: units.first()

  val convertedResult = remember(inputValue, category, fromUnit.id, toUnit.id, liveRates) {
    UnitConverterEngine.convert(inputValue, category, fromUnit.id, toUnit.id, liveRates)
  }

  Column(
    modifier = modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Category Selector Tabs
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .glassSurface(spec = glass.panelSurface, shape = CircleShape)
          .padding(4.dp)
          .testTag("converter_category_bar"),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      val catMeta =
        listOf(
          Triple(UnitCategory.LENGTH, "Length", Icons.Rounded.Straighten),
          Triple(UnitCategory.WEIGHT, "Weight", Icons.Rounded.Scale),
          Triple(UnitCategory.TEMPERATURE, "Temp", Icons.Rounded.Thermostat),
          Triple(UnitCategory.CURRENCY, "Currency", Icons.Rounded.AttachMoney),
        )

      catMeta.forEach { (cat, label, icon) ->
        val isSelected = category == cat
        Row(
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .glassSurface(
                spec = if (isSelected) glass.operatorActiveSurface else glass.digitSurface,
                shape = CircleShape,
              )
              .clickable {
                CalculatorHapticManager.vibrateKey()
                onSelectCategory(cat)
                val defaultUnits = UnitDefinitions.getUnits(cat)
                onSelectFromUnit(defaultUnits[0].id)
                onSelectToUnit(defaultUnits.getOrNull(1)?.id ?: defaultUnits[0].id)
              }
              .padding(horizontal = 6.dp, vertical = 7.dp)
              .testTag("conv_cat_${cat.name.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) glass.operatorActiveText else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) glass.operatorActiveText else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
        }
      }
    }

    // 2. From Card (Input)
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .glassSurface(spec = glass.displaySurface, shape = RoundedCornerShape(22.dp))
          .padding(14.dp)
          .testTag("converter_from_card"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.converter_from),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Unit selector chips
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          units.forEach { u ->
            val isSelected = u.id == fromUnit.id
            Box(
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .glassSurface(
                    spec = if (isSelected) glass.operatorActiveSurface else glass.operatorSurface,
                    shape = CircleShape,
                  )
                  .clickable { onSelectFromUnit(u.id) }
                  .padding(horizontal = 10.dp, vertical = 5.dp)
                  .testTag("from_unit_${u.id}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = u.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) glass.operatorActiveText else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        BasicTextField(
          value = inputValue,
          onValueChange = { onUpdateInput(it) },
          singleLine = true,
          textStyle = TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 36.sp,
            color = MaterialTheme.colorScheme.onSurface,
          ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier = Modifier.weight(1f).testTag("converter_input_field"),
        )
        Text(
          text = fromUnit.symbol,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(start = 8.dp),
        )
      }
    }

    // 3. Swap Button
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .size(44.dp)
            .glassSurface(spec = glass.operatorSurface, shape = CircleShape)
            .clickable {
              CalculatorHapticManager.vibrateKey()
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSwapUnits()
            }
            .testTag("converter_swap_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.CompareArrows,
          contentDescription = stringResource(R.string.cd_swap_units),
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    // 4. To Card (Output)
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .glassSurface(spec = glass.displaySurface, shape = RoundedCornerShape(22.dp))
          .padding(14.dp)
          .testTag("converter_to_card"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = stringResource(R.string.converter_to),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (category == UnitCategory.CURRENCY && liveRates.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "• Live Rates",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        // Unit selector chips
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          units.forEach { u ->
            val isSelected = u.id == toUnit.id
            Box(
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .glassSurface(
                    spec = if (isSelected) glass.operatorActiveSurface else glass.operatorSurface,
                    shape = CircleShape,
                  )
                  .clickable { onSelectToUnit(u.id) }
                  .padding(horizontal = 10.dp, vertical = 5.dp)
                  .testTag("to_unit_${u.id}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = u.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) glass.operatorActiveText else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = convertedResult,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 36.sp,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          modifier = Modifier.weight(1f).testTag("converter_output_text"),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = toUnit.symbol,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 6.dp),
          )
          IconButton(
            onClick = {
              clipboard.setText(AnnotatedString(convertedResult))
              CalculatorHapticManager.vibrateLongPress()
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              copiedFeedback = true
            },
            modifier = Modifier.size(36.dp).testTag("converter_copy_result"),
          ) {
            Icon(
              imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
              contentDescription = stringResource(R.string.cd_copy_result),
              tint = if (copiedFeedback) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}
