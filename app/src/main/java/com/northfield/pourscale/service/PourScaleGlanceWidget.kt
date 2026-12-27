package com.northfield.pourscale.service

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.northfield.pourscale.MainActivity
import com.northfield.pourscale.R
import com.northfield.pourscale.data.local.PourScaleDatabase
import com.northfield.pourscale.data.preferences.AppPreferencesRepository
import com.northfield.pourscale.domain.EventScalerEngine
import com.northfield.pourscale.domain.EventScalerInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PourScaleGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val activeEvent = withContext(Dispatchers.IO) {
            val prefs = AppPreferencesRepository(context).getSnapshot()
            val dao = PourScaleDatabase.getInstance(context).eventPlanDao()
            dao.getById(prefs.activeEventId)?.toDomain()
                ?: dao.getAll().firstOrNull()?.toDomain()
                ?: EventScalerInput()
        }
        val summary = EventScalerEngine.calculate(activeEvent)
        val headerLabel = context.getString(R.string.widget_header)
        val guestsLabel = context.getString(R.string.widget_guests)
        val bottlesLabel = context.getString(R.string.widget_bottles)
        val iceLabel = context.getString(R.string.widget_ice)
        val racksLabel = context.getString(R.string.widget_racks)

        provideContent {
            GlanceTheme {
                WidgetBody(
                    headerLabel = headerLabel,
                    eventName = summary.input.eventName,
                    guestCount = summary.input.guestCount,
                    bottles = summary.equipment.totalBottles750ml,
                    iceLbs = summary.equipment.totalIceLbs,
                    racks = summary.equipment.glasswareRacks25,
                    guestsLabel = guestsLabel,
                    bottlesLabel = bottlesLabel,
                    iceLabel = iceLabel,
                    racksLabel = racksLabel,
                )
            }
        }
    }

    @Composable
    private fun WidgetBody(
        headerLabel: String,
        eventName: String,
        guestCount: Int,
        bottles: Int,
        iceLbs: Int,
        racks: Int,
        guestsLabel: String,
        bottlesLabel: String,
        iceLabel: String,
        racksLabel: String,
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity<MainActivity>())
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start,
        ) {
            Column {
                Text(
                    text = headerLabel,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = eventName,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WidgetStat("$guestCount", guestsLabel, GlanceModifier.defaultWeight())
                WidgetStat("$bottles", bottlesLabel, GlanceModifier.defaultWeight())
                WidgetStat("${iceLbs}lb", iceLabel, GlanceModifier.defaultWeight())
                WidgetStat("$racks", racksLabel, GlanceModifier.defaultWeight())
            }
        }
    }

    @Composable
    private fun WidgetStat(value: String, label: String, modifier: GlanceModifier = GlanceModifier) {
        Column(modifier = modifier) {
            Text(
                text = value,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = label,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
            )
        }
    }
}

class PourScaleGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PourScaleGlanceWidget()
}
