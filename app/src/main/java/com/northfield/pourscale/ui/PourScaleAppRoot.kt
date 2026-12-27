package com.northfield.pourscale.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.pourscale.R
import com.northfield.pourscale.ui.components.ScalerStage
import com.northfield.pourscale.ui.components.StepperHeader
import com.northfield.pourscale.ui.screens.HistoryAndVendorsScreen
import com.northfield.pourscale.ui.screens.SettingsSheet
import com.northfield.pourscale.ui.screens.StageOneProfileScreen
import com.northfield.pourscale.ui.screens.StageThreeQuoteScreen
import com.northfield.pourscale.ui.screens.StageTwoMatrixScreen
import com.northfield.pourscale.ui.screens.SubscriptionScreen
import com.northfield.pourscale.ui.theme.PourNumericText
import com.northfield.pourscale.ui.theme.PourScaleTheme
import java.io.File

@Composable
fun PourScaleAppRoot(
    viewModel: PourScaleViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val mergedBanner = state.statusBanner
        ?: state.entitlement.statusMessage
        ?: state.cloudSync.statusMessage

    LaunchedEffect(mergedBanner) {
        if (!mergedBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(mergedBanner)
            viewModel.clearStatusBanner()
        }
    }

    PourScaleTheme(useDynamicColor = state.preferences.useDynamicColor) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                PourScaleTopBar(
                    isPro = state.entitlement.isPro,
                    onOpenHistory = { viewModel.openSheet(PourSheet.HISTORY_AND_VENDORS) },
                    onOpenPro = { viewModel.openSheet(PourSheet.SUBSCRIPTION) },
                    onOpenSettings = { viewModel.openSheet(PourSheet.SETTINGS) },
                )
            },
            bottomBar = {
                PourScaleBottomStepperBar(
                    state = state,
                    onPrevious = viewModel::previousStage,
                    onNext = viewModel::nextStage,
                    onShareList = {
                        sharePlainText(context, viewModel.exportPayload("text"), "PourScale Prep List")
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                StepperHeader(
                    currentStage = state.currentStage,
                    onSelectStage = viewModel::selectStage,
                )
                PourScaleStageBody(
                    state = state,
                    viewModel = viewModel,
                    context = context,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        state.activeSheet?.let { sheet ->
            PourScaleModalSheet(
                sheet = sheet,
                state = state,
                viewModel = viewModel,
                context = context,
            )
        }
    }
}

@Composable
private fun PourScaleStageBody(
    state: PourScaleUiState,
    viewModel: PourScaleViewModel,
    context: Context,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(state.currentStage) {
        scrollState.scrollTo(0)
    }
    Column(modifier = modifier.verticalScroll(scrollState)) {
        when (state.currentStage) {
            ScalerStage.PROFILE -> StageOneProfileScreen(
                state = state,
                onEventNameChange = { name -> viewModel.updateInput { it.copy(eventName = name.take(80)) } },
                onGuestCountChange = viewModel::updateGuestCount,
                onDurationChange = { hrs ->
                    viewModel.updateInput { it.copy(durationHours = hrs.coerceIn(1.0, 12.0)) }
                },
                onWeatherSelect = viewModel::updateWeather,
                onBarStyleSelect = { style ->
                    viewModel.updateInput { it.copy(barServiceStyle = style, drinkMix = style.defaultMix) }
                },
                onInquiryTextChange = viewModel::updateInquiryText,
                onParseInquiry = viewModel::parseInquiry,
            )
            ScalerStage.MATRIX -> StageTwoMatrixScreen(
                state = state,
                onMixChange = { mix -> viewModel.updateInput { it.copy(drinkMix = mix) } },
                onWinePourOzChange = { oz -> viewModel.updateInput { it.copy(winePourOz = oz.coerceIn(3.0, 9.0)) } },
                onSpiritPourOzChange = { oz ->
                    viewModel.updateInput { it.copy(spiritPourOz = oz.coerceIn(1.0, 3.0)) }
                },
                onSpillageChange = { pct ->
                    viewModel.updateInput { it.copy(spillageBufferPercent = pct.coerceIn(0.0, 25.0)) }
                },
                onChafingStyleSelect = { style -> viewModel.updateInput { it.copy(chafingCourseStyle = style) } },
            )
            ScalerStage.QUOTE -> StageThreeQuoteScreen(
                state = state,
                onGlasswareBufferChange = { pct ->
                    viewModel.updateInput { it.copy(glasswareBufferPercent = pct.coerceIn(0.0, 50.0)) }
                },
                onRatesChange = { perGuest, iceRate, rackRate ->
                    viewModel.updateInput {
                        it.copy(
                            serviceFeePerGuestUsd = perGuest.coerceIn(0.0, 250.0),
                            iceBagRateUsd = iceRate.coerceIn(0.0, 40.0),
                            glassRackRateUsd = rackRate.coerceIn(0.0, 80.0),
                        )
                    }
                },
                onSharePlainText = {
                    sharePlainText(context, viewModel.exportPayload("text"), "PourScale Prep List")
                },
                onShareCsv = {
                    shareCsvFile(context, viewModel.exportPayload("csv"), state.activeInput.eventName)
                },
                onExportPdf = {
                    viewModel.generateProposalPdf(context)?.let { file -> sharePdfFile(context, file) }
                },
                onOpenVendorMatrix = { viewModel.openSheet(PourSheet.HISTORY_AND_VENDORS) },
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PourScaleModalSheet(
    sheet: PourSheet,
    state: PourScaleUiState,
    viewModel: PourScaleViewModel,
    context: Context,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { viewModel.openSheet(null) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .semantics { testTagsAsResourceId = true },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(
                    onClick = { viewModel.openSheet(null) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .testTag("close_sheet_button"),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close_sheet))
                }
            }
            when (sheet) {
                PourSheet.HISTORY_AND_VENDORS -> HistoryAndVendorsScreen(
                    state = state,
                    onCreateEvent = viewModel::createNewEvent,
                    onSelectEvent = viewModel::selectSavedEvent,
                    onDeleteEvent = viewModel::deleteSavedEvent,
                    onApplyPreset = viewModel::applyPreset,
                    onOpenUpgrade = { viewModel.openSheet(PourSheet.SUBSCRIPTION) },
                    modifier = Modifier.heightIn(max = 580.dp),
                )
                PourSheet.SUBSCRIPTION -> SubscriptionScreen(
                    entitlement = state.entitlement,
                    onPurchase = { act, prod -> viewModel.handleBillingAction("purchase", act, prod) },
                    onRestorePurchases = { viewModel.handleBillingAction("restore") },
                    onTogglePreviewPro = viewModel::setDebugPreviewPro,
                )
                PourSheet.SETTINGS -> SettingsSheet(
                    state = state,
                    onDynamicColorChange = { viewModel.updateSettings(dynamicColor = it) },
                    onBrandNameChange = { viewModel.updateSettings(brandName = it) },
                    onSignInGoogle = { act -> viewModel.handleCloudAction("sign_in", act) },
                    onSignOutGoogle = { viewModel.handleCloudAction("sign_out") },
                    onSyncNow = { viewModel.handleCloudAction("sync") },
                    onShareJsonBackup = {
                        sharePlainText(context, viewModel.exportPayload("json"), "PourScale JSON Backup")
                    },
                    onOpenSubscription = { viewModel.openSheet(PourSheet.SUBSCRIPTION) },
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PourScaleTopBar(
    isPro: Boolean,
    onOpenHistory: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val subColor = if (isPro) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(if (isPro) R.string.app_tagline_pro else R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .testTag("top_history_button"),
                ) {
                    Icon(
                        Icons.Outlined.FolderOpen,
                        contentDescription = stringResource(R.string.action_events_presets),
                    )
                }
                IconButton(
                    onClick = onOpenPro,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .testTag("top_pro_button"),
                ) {
                    Icon(
                        Icons.Outlined.WorkspacePremium,
                        contentDescription = stringResource(R.string.action_pourscale_pro),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .testTag("top_settings_button"),
                ) {
                    Icon(
                        Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                    )
                }
            }
        }
    }
}

@Composable
private fun PourScaleBottomStepperBar(
    state: PourScaleUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShareList: () -> Unit,
) {
    val eq = state.result.equipment
    Surface(
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.activeInput.guestCount} guests · ${eq.totalBottles750ml} btls",
                    style = PourNumericText.CompactMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${eq.totalIceLbs} lb ice · ${eq.glasswareRacks25} racks",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            if (state.currentStage != ScalerStage.PROFILE) {
                OutlinedButton(
                    onClick = onPrevious,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bottom_back_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.action_previous_stage),
                    )
                }
            }

            if (state.currentStage != ScalerStage.QUOTE) {
                Button(
                    onClick = onNext,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bottom_next_button"),
                ) {
                    Text(
                        stringResource(
                            if (state.currentStage == ScalerStage.PROFILE) {
                                R.string.stage_matrix_title
                            } else {
                                R.string.stage_quote_title
                            },
                        ),
                    )
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            } else {
                Button(
                    onClick = onShareList,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bottom_share_button"),
                ) {
                    Text(stringResource(R.string.action_share_prep))
                }
            }
        }
    }
}

private fun sharePlainText(context: Context, text: String, subject: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, subject))
    }
}

private fun shareCsvFile(context: Context, csvBody: String, eventName: String) {
    runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "pourscale-picklist.csv")
        file.writeText(csvBody)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "$eventName — PourScale CSV")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export CSV Picklist"))
    }.onFailure {
        sharePlainText(context, csvBody, "$eventName — CSV")
    }
}

private fun sharePdfFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, "PourScale Client Proposal")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF Proposal"))
    }
}
