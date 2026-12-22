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
import com.example.data.models.ProgressionStage
import com.example.data.models.ScalingPoint
import com.example.ui.theme.LocalForgeColors

@Composable
fun ProgressionChart(
    points: List<ScalingPoint>,
    selectedStage: ProgressionStage,
    modifier: Modifier = Modifier
) {
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val muted = LocalForgeColors.current.mutedText

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LegendDot("Player Power", cyan)
            LegendDot("Enemy Threat", amber)
            LegendDot("XP Curve", violet)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padH = 12.dp.toPx()
                val padV = 14.dp.toPx()
                val w = size.width - padH * 2
                val h = size.height - padV * 2

                // Highlight selected progression stage band
                val (bandStart, bandEnd) = when (selectedStage) {
                    ProgressionStage.EARLY -> 0f to 0.30f
                    ProgressionStage.MID -> 0.30f to 0.68f
                    ProgressionStage.ENDGAME -> 0.68f to 1.0f
                }
                drawRect(
                    color = amber.copy(alpha = 0.11f),
                    topLeft = Offset(padH + w * bandStart, padV),
                    size = Size(w * (bandEnd - bandStart), h)
                )

                // Gridlines
                for (i in 0..4) {
                    val y = padV + h * (i / 4f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padH, y),
                        end = Offset(padH + w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                // Phase divider lines
                listOf(0.30f, 0.68f).forEach { frac ->
                    val x = padH + w * frac
                    drawLine(
                        color = amber.copy(alpha = 0.35f),
                        start = Offset(x, padV),
                        end = Offset(x, padV + h),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (points.size >= 2) {
                    fun drawSeries(selector: (ScalingPoint) -> Float, color: Color, strokeWidth: Float) {
                        val path = Path()
                        points.forEachIndexed { idx, pt ->
                            val x = padH + pt.normalizedLevel * w
                            val y = padV + (1f - selector(pt)) * h
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    drawSeries({ it.xpRequirement }, violet, 2.5.dp.toPx())
                    drawSeries({ it.enemyThreat }, amber, 3.dp.toPx())
                    drawSeries({ it.playerPower }, cyan, 3.dp.toPx())
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 8.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "EARLY (1–25)",
                style = MaterialTheme.typography.labelSmall,
                color = if (selectedStage == ProgressionStage.EARLY) amber else muted
            )
            Text(
                text = "MID (26–65)",
                style = MaterialTheme.typography.labelSmall,
                color = if (selectedStage == ProgressionStage.MID) amber else muted
            )
            Text(
                text = "ENDGAME (66+)",
                style = MaterialTheme.typography.labelSmall,
                color = if (selectedStage == ProgressionStage.ENDGAME) amber else muted
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.size(8.dp),
            shape = CircleShape,
            color = color
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalForgeColors.current.mutedText
        )
    }
}
