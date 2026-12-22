package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.models.GrindSimPoint
import com.example.ui.theme.LocalForgeColors

@Composable
fun GrindCurveChart(
    points: List<GrindSimPoint>,
    modifier: Modifier = Modifier
) {
    val cyan = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val muted = LocalForgeColors.current.mutedText

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(modifier = Modifier.size(8.dp), shape = CircleShape, color = cyan) {}
                Text("With Soft-Pity", style = MaterialTheme.typography.labelSmall, color = muted)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(modifier = Modifier.size(8.dp), shape = CircleShape, color = amber) {}
                Text("Pure RNG", style = MaterialTheme.typography.labelSmall, color = muted)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padH = 10.dp.toPx()
                val padV = 12.dp.toPx()
                val w = size.width - padH * 2
                val h = size.height - padV * 2

                for (i in 0..4) {
                    val y = padV + h * (i / 4f)
                    drawLine(gridColor, Offset(padH, y), Offset(padH + w, y), 1.dp.toPx())
                }
                if (points.size >= 2) {
                    val maxRun = points.last().runIndex.coerceAtLeast(1)
                    fun drawCurve(selector: (GrindSimPoint) -> Float, color: Color, stroke: Float) {
                        val path = Path()
                        points.forEachIndexed { idx, pt ->
                            val x = padH + (pt.runIndex.toFloat() / maxRun) * w
                            val y = padV + (1f - selector(pt)) * h
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    drawCurve({ it.pureRngCumulative }, amber.copy(alpha = 0.85f), 2.5.dp.toPx())
                    drawCurve({ it.pityCumulative }, cyan, 3.2.dp.toPx())
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, start = 6.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Run 1", style = MaterialTheme.typography.labelSmall, color = muted)
            Text(
                "Cumulative Drop Probability (0–100%)",
                style = MaterialTheme.typography.labelSmall,
                color = muted
            )
            Text(
                "Run ${points.lastOrNull()?.runIndex ?: 0}",
                style = MaterialTheme.typography.labelSmall,
                color = muted
            )
        }
    }
}

@Composable
fun FatigueGauge(
    score: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    val forge = LocalForgeColors.current
    val gaugeColor: Color = when {
        score <= 30 -> forge.success
        score <= 55 -> MaterialTheme.colorScheme.secondary
        score <= 75 -> forge.warning
        else -> forge.danger
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 8.dp.toPx()
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(stroke / 2f, stroke / 2f)
                drawArc(
                    color = trackColor,
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = gaugeColor,
                    startAngle = 140f,
                    sweepAngle = 260f * (score / 100f).coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "$score",
                style = MaterialTheme.typography.headlineSmall,
                color = gaugeColor
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "BURNOUT / FATIGUE INDEX",
                style = MaterialTheme.typography.labelSmall,
                color = forge.subtleText
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = gaugeColor
            )
            Text(
                text = "Lower is healthier (target 20–55 for sustained seasonal engagement).",
                style = MaterialTheme.typography.bodySmall,
                color = forge.mutedText
            )
        }
    }
}
