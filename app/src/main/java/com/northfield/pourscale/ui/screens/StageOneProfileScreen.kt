package com.northfield.pourscale.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.R
import com.northfield.pourscale.domain.BarServiceStyle
import com.northfield.pourscale.domain.EventScalerResult
import com.northfield.pourscale.domain.WeatherCondition
import com.northfield.pourscale.ui.PourScaleUiState
import com.northfield.pourscale.ui.components.CoolerPackingCanvas
import com.northfield.pourscale.ui.theme.PourNumericText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun StageOneProfileScreen(
    state: PourScaleUiState,
    onEventNameChange: (String) -> Unit,
    onGuestCountChange: (Int) -> Unit,
    onDurationChange: (Double) -> Unit,
    onWeatherSelect: (WeatherCondition) -> Unit,
    onBarStyleSelect: (BarServiceStyle) -> Unit,
    onInquiryTextChange: (String) -> Unit,
    onParseInquiry: (Bitmap?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        OutlinedTextField(
            value = state.activeInput.eventName,
            onValueChange = onEventNameChange,
            label = { Text(stringResource(R.string.event_name_label)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("event_name_input"),
            shape = RoundedCornerShape(14.dp),
        )

        GuestHeadcountCard(
            result = state.result,
            onGuestCountChange = onGuestCountChange,
            onDurationChange = onDurationChange,
        )

        CoolerPackingCanvas(result = state.result)

        EnvironmentAndStyleCard(
            selectedWeather = state.activeInput.weatherCondition,
            selectedStyle = state.activeInput.barServiceStyle,
            onWeatherSelect = onWeatherSelect,
            onBarStyleSelect = onBarStyleSelect,
        )

        InquiryAiParserCard(
            inquiryText = state.inquiryText,
            isParsing = state.isParsingInquiry,
            isPro = state.entitlement.isPro,
            lastSummary = state.lastParsedInquiry?.confidenceSummary,
            lastEngine = state.lastParsedInquiry?.sourceEngine,
            onInquiryTextChange = onInquiryTextChange,
            onParseInquiry = onParseInquiry,
        )
    }
}

@Composable
private fun GuestHeadcountCard(
    result: EventScalerResult,
    onGuestCountChange: (Int) -> Unit,
    onDurationChange: (Double) -> Unit,
) {
    val guestCount = result.input.guestCount
    val durationHours = result.input.durationHours

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GuestStepperHeader(result = result, onGuestCountChange = onGuestCountChange)

            Slider(
                value = guestCount.coerceIn(10, 500).toFloat(),
                onValueChange = { onGuestCountChange(it.roundToInt()) },
                valueRange = 10f..500f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guest_count_slider"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = guestCount.toString(),
                    onValueChange = { raw -> raw.filter { it.isDigit() }.toIntOrNull()?.let(onGuestCountChange) },
                    label = { Text(stringResource(R.string.guests_exact_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("guest_exact_input"),
                    shape = RoundedCornerShape(12.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.service_duration_label, durationHours.toInt()),
                        style = PourNumericText.CompactMetric,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Slider(
                        value = durationHours.toFloat(),
                        onValueChange = { onDurationChange(it.roundToInt().toDouble()) },
                        valueRange = 1f..10f,
                        steps = 8,
                        modifier = Modifier.testTag("duration_slider"),
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestStepperHeader(
    result: EventScalerResult,
    onGuestCountChange: (Int) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val guestCount = result.input.guestCount
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.guest_count_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${result.bufferedTotalPours} buffered pours · ${result.equipment.totalIceLbs} lb ice",
                style = PourNumericText.CompactMetric,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onGuestCountChange(guestCount - 10)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .testTag("guest_minus_button"),
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.decrease_guests_desc))
            }
            Text(
                text = "$guestCount",
                style = PourNumericText.HeroMetric,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("guest_count_value"),
            )
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onGuestCountChange(guestCount + 10)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .testTag("guest_plus_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.increase_guests_desc))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnvironmentAndStyleCard(
    selectedWeather: WeatherCondition,
    selectedStyle: BarServiceStyle,
    onWeatherSelect: (WeatherCondition) -> Unit,
    onBarStyleSelect: (BarServiceStyle) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = stringResource(R.string.venue_climate_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WeatherCondition.entries.forEach { weather ->
                    FilterChip(
                        selected = weather == selectedWeather,
                        onClick = { onWeatherSelect(weather) },
                        label = { Text("${weather.label} (${weather.outdoorHeatMult}x)") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("weather_${weather.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = stringResource(R.string.bar_service_style_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BarServiceStyle.entries.forEach { style ->
                    FilterChip(
                        selected = style == selectedStyle,
                        onClick = { onBarStyleSelect(style) },
                        label = { Text(style.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("bar_style_${style.name.lowercase()}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun InquiryAiParserCard(
    inquiryText: String,
    isParsing: Boolean,
    isPro: Boolean,
    lastSummary: String?,
    lastEngine: String?,
    onInquiryTextChange: (String) -> Unit,
    onParseInquiry: (Bitmap?) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.inquiry_scaler_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(
                        if (isPro) R.string.engine_gemini_label else R.string.engine_smart_parser_label,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            OutlinedTextField(
                value = inquiryText,
                onValueChange = onInquiryTextChange,
                label = { Text(stringResource(R.string.inquiry_input_hint)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_inquiry_input"),
                shape = RoundedCornerShape(12.dp),
            )
            InquiryActionButtons(
                isParsing = isParsing,
                isPro = isPro,
                onParseInquiry = onParseInquiry,
            )
            if (!lastSummary.isNullOrBlank()) {
                Text(
                    text = "${lastEngine.orEmpty()}: $lastSummary",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun InquiryActionButtons(
    isParsing: Boolean,
    isPro: Boolean,
    onParseInquiry: (Bitmap?) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val bitmap = withContext(Dispatchers.IO) { decodeUriToBitmap(context, uri) }
                if (bitmap != null) {
                    onParseInquiry(bitmap)
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { onParseInquiry(null) },
            enabled = !isParsing,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("ai_parse_button"),
        ) {
            if (isParsing) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
            Text(stringResource(R.string.action_auto_scale_text))
        }

        OutlinedButton(
            onClick = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("ai_photo_button"),
        ) {
            Icon(
                Icons.Outlined.Image,
                contentDescription = stringResource(R.string.scan_menu_photo_desc),
                modifier = Modifier.padding(end = 4.dp),
            )
            Text(stringResource(if (isPro) R.string.action_menu_photo else R.string.action_photo_pro))
        }
    }
}

private fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val maxDim = maxOf(info.size.width, info.size.height)
            if (maxDim > MAX_MENU_PHOTO_DIM) {
                decoder.setTargetSampleSize((maxDim + MAX_MENU_PHOTO_DIM - 1) / MAX_MENU_PHOTO_DIM)
            }
        }
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
}.getOrNull()

private const val MAX_MENU_PHOTO_DIM = 1280
