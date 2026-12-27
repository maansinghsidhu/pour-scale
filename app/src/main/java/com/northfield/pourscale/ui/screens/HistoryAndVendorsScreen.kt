package com.northfield.pourscale.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.R
import com.northfield.pourscale.domain.DrinkPreset
import com.northfield.pourscale.domain.EventScalerInput
import com.northfield.pourscale.domain.VendorCostComparison
import com.northfield.pourscale.ui.PourScaleUiState
import com.northfield.pourscale.ui.theme.PourNumericText
import java.util.Locale

@Composable
fun HistoryAndVendorsScreen(
    state: PourScaleUiState,
    onCreateEvent: () -> Unit,
    onSelectEvent: (EventScalerInput) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onApplyPreset: (DrinkPreset) -> Unit,
    onOpenUpgrade: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<EventScalerInput?>(null) }

    pendingDelete?.let { event ->
        DeleteEventDialog(
            event = event,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                onDeleteEvent(event.id)
                pendingDelete = null
            },
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            HistoryHeaderRow(isPro = state.entitlement.isPro, onCreateEvent = onCreateEvent)
        }
        items(state.savedEvents, key = { it.id }) { evt ->
            SavedEventRow(
                event = evt,
                isActive = evt.id == state.activeInput.id,
                canDelete = state.savedEvents.size > 1,
                onSelect = { onSelectEvent(evt) },
                onRequestDelete = { pendingDelete = evt },
            )
        }
        item {
            Text(
                text = stringResource(R.string.bar_presets_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        items(state.presets, key = { it.id }) { preset ->
            PresetRow(preset = preset, onClick = { onApplyPreset(preset) })
        }
        item {
            VendorMatrixHeader(isPro = state.entitlement.isPro, onOpenUpgrade = onOpenUpgrade)
        }
        items(state.vendorComparisons, key = { it.vendor.id }) { item ->
            VendorComparisonRow(item = item, isPro = state.entitlement.isPro)
        }
    }
}

@Composable
private fun DeleteEventDialog(
    event: EventScalerInput,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_event_title)) },
        text = { Text(stringResource(R.string.dialog_delete_event_body, event.eventName)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun HistoryHeaderRow(isPro: Boolean, onCreateEvent: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.saved_events_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(
                    if (isPro) R.string.saved_events_pro_subtitle else R.string.saved_events_free_subtitle,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = onCreateEvent,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("create_event_button"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
            Text(stringResource(R.string.action_new_event))
        }
    }
}

@Composable
private fun SavedEventRow(
    event: EventScalerInput,
    isActive: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val bgColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(event.eventName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${event.guestCount} guests · ${event.durationHours}h · ${event.barServiceStyle.label}",
                    style = PourNumericText.CompactMetric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isActive) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = "Active event",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            if (canDelete) {
                IconButton(onClick = onRequestDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${event.eventName}")
                }
            }
        }
    }
}

@Composable
private fun PresetRow(preset: DrinkPreset, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("preset_${preset.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(preset.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = preset.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VendorMatrixHeader(isPro: Boolean, onOpenUpgrade: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.vendor_matrix_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        if (!isPro) {
            OutlinedButton(onClick = onOpenUpgrade) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                Text(stringResource(R.string.action_unlock_pro))
            }
        }
    }
}

@Composable
private fun VendorComparisonRow(
    item: VendorCostComparison,
    isPro: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (item.isBestValue && isPro) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.vendor.vendorName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (item.isBestValue) "Lowest estimated wholesale total" else "Standard wholesale tier",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (isPro) {
                    String.format(Locale.US, "$%.2f", item.estimatedTotalUsd)
                } else {
                    "Pro"
                },
                style = PourNumericText.CardMetric,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}
