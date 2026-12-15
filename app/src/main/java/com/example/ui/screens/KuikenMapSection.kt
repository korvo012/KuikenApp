package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.KuikenGeoDefaults
import com.example.model.MapPin
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers

@Composable
fun KuikenMapSection(
  strings: AppStrings,
  schoolTitle: String,
  schoolAddress: String,
  geoUri: String,
  onOpenFullMap: (List<MapPin>, Double, Double) -> Unit = { _, _, _ -> },
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val emptyPins = emptyList<MapPin>()

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    MapHeaderRow(
      strings = strings,
      onExpand = {
        onOpenFullMap(
          emptyPins,
          KuikenGeoDefaults.SCHOOL_LAT,
          KuikenGeoDefaults.SCHOOL_LNG,
        )
      },
      onOpenExternalMap = { IntentHelpers.openGeoMap(context, geoUri, strings.noAppError) },
    )

    SafeMapCard(
      schoolTitle = schoolTitle,
      schoolAddress = schoolAddress,
      pins = emptyPins,
      focusLat = KuikenGeoDefaults.SCHOOL_LAT,
      focusLng = KuikenGeoDefaults.SCHOOL_LNG,
      focusNonce = 0L,
      strings = strings,
      modifier = Modifier.fillMaxWidth().height(290.dp),
    )
  }
}

@Composable
private fun MapHeaderRow(
  strings: AppStrings,
  onExpand: () -> Unit,
  onOpenExternalMap: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(text = strings.mapSectionTitle, style = MaterialTheme.typography.titleMedium)
      Text(
        text = strings.mapSectionSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      IconButton(
        onClick = onExpand,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("expand_map_btn"),
      ) {
        Icon(
          imageVector = Icons.Filled.Fullscreen,
          contentDescription = strings.expandMap,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
      IconButton(
        onClick = onOpenExternalMap,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("external_map_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = strings.openInGoogleMaps,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}
