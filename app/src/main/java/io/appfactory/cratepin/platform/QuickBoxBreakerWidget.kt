package io.appfactory.cratepin.platform

import android.content.Context
import android.content.Intent
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.cratepin.CratePinApplication
import io.appfactory.cratepin.MainActivity
import io.appfactory.cratepin.R
import io.appfactory.cratepin.data.repository.WidgetSnapshot
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.VaultSummaryStats

private val CratePinWidgetColors =
    ColorProviders(
        light =
        lightColorScheme(
            primary = Color(0xFF0284C7),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE0F2FE),
            onPrimaryContainer = Color(0xFF075985),
            secondary = Color(0xFFEAB308),
            onSecondary = Color(0xFF1A1400),
            tertiary = Color(0xFFE11D48),
            surface = Color(0xFFF5F7FA),
            onSurface = Color(0xFF0F172A),
        ),
        dark =
        darkColorScheme(
            primary = Color(0xFF38BDF8),
            onPrimary = Color(0xFF082F49),
            primaryContainer = Color(0xFF0C4A6E),
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = Color(0xFFEAB308),
            onSecondary = Color(0xFF1A1400),
            tertiary = Color(0xFFFB7185),
            surface = Color(0xFF0D1526),
            onSurface = Color(0xFFF1F5F9),
        ),
    )

/**
 * Resizable "Quick Box & Breaker Lookup" Jetpack Glance widget with instant QR scan launch,
 * critical/tripped breaker callouts, and pinned storage bins.
 */
class QuickBoxBreakerWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot =
            runCatching {
                val app = context.applicationContext as CratePinApplication
                app.container.repository.snapshotForWidget()
            }.getOrNull() ?: WidgetSnapshot(emptyList(), emptyList(), emptyList(), VaultSummaryStats())

        provideContent {
            GlanceTheme(colors = CratePinWidgetColors) {
                WidgetBody(context = context, snapshot = snapshot)
            }
        }
    }

    companion object {
        val SMALL = DpSize(120.dp, 110.dp)
        val MEDIUM = DpSize(240.dp, 110.dp)
        val LARGE = DpSize(240.dp, 240.dp)
    }
}

@Composable
private fun WidgetBody(context: Context, snapshot: WidgetSnapshot) {
    val size = LocalSize.current
    val openVault = buildLaunchIntent(context, MainActivity.ACTION_SEARCH_LOOKUP)
    val openScan = buildLaunchIntent(context, MainActivity.ACTION_SCAN_QR)
    val openBreakers = buildLaunchIntent(context, MainActivity.ACTION_BREAKER_MAP)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(20.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(openVault)),
    ) {
        WidgetHeaderRow(context = context, showScanButton = size.width >= 190.dp, openScan = openScan)
        Spacer(GlanceModifier.height(6.dp))
        WidgetMetricsRow(context = context, stats = snapshot.stats, openBreakers = openBreakers)
        if (size.height >= 170.dp) {
            Spacer(GlanceModifier.height(8.dp))
            WidgetSummaryList(context = context, snapshot = snapshot)
        }
    }
}

@Composable
private fun WidgetHeaderRow(context: Context, showScanButton: Boolean, openScan: Intent) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = context.getString(R.string.widget_header_title),
            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp),
            modifier = GlanceModifier.defaultWeight(),
        )
        if (showScanButton) {
            Box(
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.secondary)
                    .cornerRadius(8.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clickable(actionStartActivity(openScan)),
            ) {
                Text(
                    text = context.getString(R.string.widget_scan_qr),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun WidgetMetricsRow(context: Context, stats: VaultSummaryStats, openBreakers: Intent) {
    val tripped = stats.trippedBreakerCount
    val breakerColor = if (tripped > 0) GlanceTheme.colors.tertiary else GlanceTheme.colors.onSurface
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "${stats.totalBins}",
            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 24.sp),
        )
        Text(
            text = context.getString(R.string.widget_bins_suffix),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
        )
        Spacer(GlanceModifier.width(10.dp))
        Text(
            text = "${stats.totalBreakers}",
            style = TextStyle(color = breakerColor, fontWeight = FontWeight.Bold, fontSize = 24.sp),
        )
        Text(
            text = if (tripped > 0) {
                context.getString(R.string.widget_breakers_tripped_suffix, tripped)
            } else {
                context.getString(R.string.widget_breakers_suffix)
            },
            style = TextStyle(color = breakerColor, fontSize = 12.sp),
            modifier = GlanceModifier.clickable(actionStartActivity(openBreakers)),
        )
    }
}

@Composable
private fun WidgetSummaryList(context: Context, snapshot: WidgetSnapshot) {
    val sortedBreakers =
        snapshot.breakers
            .sortedWith(
                compareByDescending<CircuitBreaker> { it.status == BreakerStatus.TRIPPED }
                    .thenByDescending { it.isCritical },
            )
            .take(3)
    val pinnedBins = snapshot.bins.sortedByDescending { it.isPinnedToWidget }.take(4)
    val trippedTag = context.getString(R.string.widget_breaker_tripped_tag)
    val rows =
        buildList {
            sortedBreakers.forEach { br ->
                val tag = if (br.status == BreakerStatus.TRIPPED) trippedTag else "${br.amperage}A"
                add("$tag #${br.slotNumber} ${br.label}")
            }
            pinnedBins.forEach { bin -> add("${bin.codeTag} · ${bin.label}") }
        }

    if (rows.isEmpty()) {
        Text(
            text = context.getString(R.string.widget_empty_hint),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
        )
    } else {
        LazyColumn(modifier = GlanceModifier.fillMaxWidth()) {
            items(rows) { row ->
                Text(
                    text = row,
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 11.sp),
                    maxLines = 1,
                    modifier = GlanceModifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}

private fun buildLaunchIntent(context: Context, intentAction: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        action = intentAction
    }

class QuickBoxBreakerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickBoxBreakerWidget()
}
