package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnimatedLessonSpec
import com.example.model.AnimatedVisualStep
import com.example.ui.theme.LocalStudyColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedCanvasStage(
    spec: AnimatedLessonSpec,
    stepIndex: Int,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val studyColors = LocalStudyColors.current
    val primary = studyColors.violet
    val emerald = studyColors.mastery
    val amber = studyColors.xpAmber
    val sky = studyColors.sky
    val pink = studyColors.pink
    val borderColor = studyColors.hairlineBorder
    val textColor = MaterialTheme.colorScheme.onSurface
    val cardBg = studyColors.cardSurface
    val step = spec.steps.getOrNull(stepIndex) ?: return
    val textMeasurer = rememberTextMeasurer()

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_val",
    )
    val revealProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(550),
        label = "reveal",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = studyColors.cardElevated,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    // Subtle engineering grid
                    val gridStep = 36f
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(borderColor.copy(alpha = 0.25f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += gridStep
                    }
                    var gy = 0f
                    while (gy < size.height) {
                        drawLine(borderColor.copy(alpha = 0.25f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += gridStep
                    }

                    when {
                        step.vectors.isNotEmpty() || spec.diagramType == "physics_vector" ->
                            drawPhysicsVectors(step, sky, emerald, amber, textColor, textMeasurer, if (isPlaying) pulse else 1f)

                        step.plotPoints.isNotEmpty() || spec.diagramType == "graph" ->
                            drawGraphPlot(step, pink, emerald, borderColor, textColor, textMeasurer, revealProgress)

                        step.timelineEvents.isNotEmpty() || spec.diagramType == "timeline" ->
                            drawTimeline(step, primary, amber, textColor, textMeasurer)

                        else ->
                            drawFlowchartNodes(step, sky, emerald, cardBg, primary.copy(alpha = 0.55f), textColor, textMeasurer, if (isPlaying) pulse else 1f)
                    }
                }

                if (step.formulaOrHighlight.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = step.formulaOrHighlight,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFlowchartNodes(
    step: AnimatedVisualStep,
    primary: Color,
    emerald: Color,
    cardBg: Color,
    borderColor: Color,
    textColor: Color,
    measurer: TextMeasurer,
    pulse: Float,
) {
    val nodeMap = step.nodes.associateBy { it.id }
    step.edges.forEach { edge ->
        val from = nodeMap[edge.fromId]
        val to = nodeMap[edge.toId]
        if (from != null && to != null) {
            val p1 = Offset(from.xFraction * size.width, from.yFraction * size.height)
            val p2 = Offset(to.xFraction * size.width, to.yFraction * size.height)
            drawLine(
                color = primary.copy(alpha = 0.75f),
                start = p1,
                end = p2,
                strokeWidth = 4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
            )
            drawCircle(primary, radius = 6f, center = p2)
            if (edge.label.isNotBlank()) {
                val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f - 14f)
                val layout = measurer.measure(edge.label.take(16), TextStyle(color = textColor, fontSize = 10.sp))
                drawText(layout, topLeft = Offset((mid.x - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width), mid.y.coerceIn(0f, size.height - 20f)))
            }
        }
    }

    val nodes = step.nodes.ifEmpty {
        listOf(
            com.example.model.VisualNode("s1", step.title.take(18), 0.5f, 0.45f, true)
        )
    }
    nodes.forEach { node ->
        val cx = node.xFraction * size.width
        val cy = node.yFraction * size.height
        val layout = measurer.measure(node.label.take(22), TextStyle(color = textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
        val boxW = (layout.size.width + 28f).coerceAtLeast(86f)
        val boxH = (layout.size.height + 18f).coerceAtLeast(38f)
        val topLeft = Offset((cx - boxW / 2f).coerceIn(4f, size.width - boxW - 4f), (cy - boxH / 2f).coerceIn(4f, size.height - boxH - 4f))
        if (node.highlighted) {
            drawRoundRect(
                color = emerald.copy(alpha = 0.22f),
                topLeft = Offset(topLeft.x - 4f * pulse, topLeft.y - 4f * pulse),
                size = Size(boxW + 8f * pulse, boxH + 8f * pulse),
                cornerRadius = CornerRadius(16f, 16f),
            )
        }
        drawRoundRect(
            color = cardBg,
            topLeft = topLeft,
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRoundRect(
            color = if (node.highlighted) emerald else borderColor,
            topLeft = topLeft,
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = if (node.highlighted) 3.5f else 2f),
        )
        drawText(
            layout,
            topLeft = Offset(topLeft.x + (boxW - layout.size.width) / 2f, topLeft.y + (boxH - layout.size.height) / 2f),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGraphPlot(
    step: AnimatedVisualStep,
    primary: Color,
    emerald: Color,
    axisColor: Color,
    textColor: Color,
    measurer: TextMeasurer,
    reveal: Float,
) {
    val pad = 34f
    val origin = Offset(pad, size.height - pad)
    drawLine(axisColor, origin, Offset(size.width - pad, size.height - pad), strokeWidth = 3f)
    drawLine(axisColor, origin, Offset(pad, pad), strokeWidth = 3f)

    val pts = step.plotPoints.ifEmpty {
        listOf(0f to 0.1f, 0.3f to 0.4f, 0.6f to 0.75f, 1f to 0.95f)
    }
    val mapped = pts.map { (x, y) ->
        Offset(
            x = pad + x.coerceIn(0f, 1f) * (size.width - pad * 2),
            y = (size.height - pad) - y.coerceIn(0f, 1f) * (size.height - pad * 2) * reveal,
        )
    }
    if (mapped.size >= 2) {
        val path = Path().apply {
            moveTo(mapped.first().x, mapped.first().y)
            mapped.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, color = primary, style = Stroke(width = 5f, cap = StrokeCap.Round))
    }
    mapped.forEachIndexed { idx, pt ->
        drawCircle(if (idx == mapped.lastIndex) emerald else primary, radius = 8f, center = pt)
    }
    val titleLayout = measurer.measure(step.title.take(28), TextStyle(color = textColor, fontSize = 11.sp))
    drawText(titleLayout, topLeft = Offset(pad + 10f, 6f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPhysicsVectors(
    step: AnimatedVisualStep,
    primary: Color,
    emerald: Color,
    amber: Color,
    textColor: Color,
    measurer: TextMeasurer,
    pulse: Float,
) {
    val center = Offset(size.width * 0.45f, size.height * 0.55f)
    drawCircle(primary.copy(alpha = 0.25f), radius = 20f * pulse, center = center)
    drawCircle(primary, radius = 12f, center = center)

    val vectors = step.vectors.ifEmpty {
        listOf(
            com.example.model.ForceVector("F", 25f, 0.75f, "primary"),
            com.example.model.ForceVector("N", 90f, 0.6f, "emerald"),
        )
    }
    val maxLen = minOf(size.width, size.height) * 0.38f
    vectors.forEach { vec ->
        val rad = vec.angleDegrees * (PI / 180.0)
        val len = maxLen * vec.magnitudeFraction
        val end = Offset(
            x = center.x + (cos(rad) * len).toFloat(),
            y = center.y - (sin(rad) * len).toFloat(),
        )
        val col = when (vec.colorRole) {
            "emerald", "secondary" -> emerald
            "amber", "tertiary" -> amber
            else -> primary
        }
        drawLine(col, center, end, strokeWidth = 6f, cap = StrokeCap.Round)
        drawCircle(col, radius = 7f, center = end)
        val label = measurer.measure("${vec.label} (${vec.angleDegrees.toInt()}°)", TextStyle(color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Bold))
        drawText(
            label,
            topLeft = Offset(
                (end.x + 6f).coerceIn(0f, (size.width - label.size.width).coerceAtLeast(0f)),
                (end.y - 16f).coerceIn(0f, (size.height - label.size.height).coerceAtLeast(0f)),
            )
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTimeline(
    step: AnimatedVisualStep,
    primary: Color,
    amber: Color,
    textColor: Color,
    measurer: TextMeasurer,
) {
    val events = step.timelineEvents.ifEmpty {
        listOf("Phase 1" to step.title.take(24))
    }.take(4)
    val yLine = size.height * 0.48f
    drawLine(primary, Offset(32f, yLine), Offset(size.width - 32f, yLine), strokeWidth = 5f, cap = StrokeCap.Round)
    val count = events.size
    events.forEachIndexed { idx, (year, desc) ->
        val x = if (count == 1) size.width / 2f else 48f + idx * ((size.width - 96f) / (count - 1))
        drawCircle(amber, radius = 11f, center = Offset(x, yLine))
        val yLayout = measurer.measure(year.take(10), TextStyle(color = amber, fontSize = 11.sp, fontWeight = FontWeight.Bold))
        drawText(yLayout, topLeft = Offset((x - yLayout.size.width / 2f).coerceIn(0f, size.width - yLayout.size.width), yLine - 34f))
        val dLayout = measurer.measure(desc.take(18), TextStyle(color = textColor, fontSize = 10.sp))
        drawText(dLayout, topLeft = Offset((x - dLayout.size.width / 2f).coerceIn(0f, size.width - dLayout.size.width), yLine + 20f))
    }
}
