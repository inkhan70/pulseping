package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ping.PingPacketResult
import com.example.ping.PingStats
import com.example.ping.PingStatus
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@Composable
fun TelemetryStatsRow(
    stats: PingStats,
    modifier: Modifier = Modifier
) {
    val lossColor = when {
        stats.sent == 0 -> MaterialTheme.colorScheme.onSurface
        stats.lossPercent == 0.0 -> MaterialTheme.colorScheme.secondary
        stats.lossPercent < 15.0 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(
                label = stringResource(R.string.stat_avg),
                value = stats.avgRttMs?.let { String.format(Locale.US, "%.1f ms", it) } ?: "—",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "${stringResource(R.string.stat_sent)} / ${stringResource(R.string.stat_received)}",
                value = "${stats.sent} / ${stats.received}",
                accentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = stringResource(R.string.stat_loss),
                value = if (stats.sent > 0) String.format(Locale.US, "%.1f%%", stats.lossPercent) else "0.0%",
                accentColor = lossColor,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(
                label = stringResource(R.string.stat_min),
                value = stats.minRttMs?.let { String.format(Locale.US, "%.1f ms", it) } ?: "—",
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = stringResource(R.string.stat_max),
                value = stats.maxRttMs?.let { String.format(Locale.US, "%.1f ms", it) } ?: "—",
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = stringResource(R.string.stat_jitter),
                value = stats.jitterMs?.let { String.format(Locale.US, "%.1f ms", it) } ?: "—",
                accentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RttTraceCard(
    results: List<PingPacketResult>,
    modifier: Modifier = Modifier
) {
    val ordered = results.take(30).asReversed()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp
    ) {
        if (ordered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ping_banner_1796512969159),
                    contentDescription = stringResource(R.string.cd_app_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x990B131E),
                                    Color(0xEB0B131E)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = stringResource(R.string.empty_state_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF1F5F9)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.empty_state_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        } else {
            val lineColor = MaterialTheme.colorScheme.primary
            val payloadBarColor = MaterialTheme.colorScheme.secondary
            val errorColor = MaterialTheme.colorScheme.error
            val gridColor = MaterialTheme.colorScheme.outlineVariant
            val maxRtt = (ordered.mapNotNull { it.rttMs }.maxOrNull() ?: 20.0).coerceAtLeast(10.0)
            val maxPayload = ordered.maxOf { it.payloadBytes }.coerceAtLeast(64)

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.rtt_chart_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Peak ${String.format(Locale.US, "%.1f ms", maxRtt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val chartH = h * 0.78f
                    val barAreaTop = h * 0.84f
                    val barAreaH = h * 0.16f

                    // Horizontal reference grid lines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    for (i in 0..2) {
                        val y = chartH * (i / 2f)
                        drawLine(
                            color = gridColor.copy(alpha = 0.7f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    val count = ordered.size
                    val stepX = if (count > 1) w / (count - 1).toFloat() else w / 2f
                    val barWidth = (if (count > 1) (w / count) * 0.5f else 18.dp.toPx()).coerceIn(4f, 22f)

                    val rttPath = Path()
                    val fillPath = Path()
                    var hasSegment = false
                    var lastX = 0f

                    ordered.forEachIndexed { idx, item ->
                        val x = if (count == 1) w / 2f else idx * stepX

                        // Draw subtle bottom packet payload size indicator bar
                        val payloadFrac = (item.payloadBytes.toFloat() / maxPayload.toFloat()).coerceIn(0.15f, 1f)
                        val barHeight = barAreaH * payloadFrac
                        drawRect(
                            color = payloadBarColor.copy(alpha = 0.45f),
                            topLeft = Offset(x - barWidth / 2f, barAreaTop + (barAreaH - barHeight)),
                            size = Size(barWidth, barHeight)
                        )

                        val rtt = item.rttMs
                        if (item.status == PingStatus.SUCCESS && rtt != null) {
                            val norm = (rtt / (maxRtt * 1.15)).toFloat().coerceIn(0.03f, 1f)
                            val y = chartH * (1f - norm)
                            if (!hasSegment) {
                                rttPath.moveTo(x, y)
                                fillPath.moveTo(x, chartH)
                                fillPath.lineTo(x, y)
                                hasSegment = true
                            } else {
                                rttPath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                            lastX = x
                            drawCircle(
                                color = lineColor,
                                radius = 3.5.dp.toPx(),
                                center = Offset(x, y)
                            )
                        } else {
                            // Timeout / Error vertical marker
                            drawLine(
                                color = errorColor.copy(alpha = 0.85f),
                                start = Offset(x, 0f),
                                end = Offset(x, chartH),
                                strokeWidth = 1.8.dp.toPx(),
                                pathEffect = dashEffect
                            )
                            if (hasSegment) {
                                fillPath.lineTo(lastX, chartH)
                                fillPath.close()
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                                        startY = 0f,
                                        endY = chartH
                                    )
                                )
                                drawPath(
                                    path = rttPath,
                                    color = lineColor,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                rttPath.reset()
                                fillPath.reset()
                                hasSegment = false
                            }
                        }
                    }

                    if (hasSegment) {
                        fillPath.lineTo(lastX, chartH)
                        fillPath.close()
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                                startY = 0f,
                                endY = chartH
                            )
                        )
                        drawPath(
                            path = rttPath,
                            color = lineColor,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Cyan line: RTT (ms)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Green bars: Payload size",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
