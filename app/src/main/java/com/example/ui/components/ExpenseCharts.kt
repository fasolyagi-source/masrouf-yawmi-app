package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.ui.CategoryBreakdownItem
import com.example.ui.DailyTrendPoint
import com.example.util.Formatters
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sqrt

@Composable
fun CategoryDonutChart(
    breakdown: List<CategoryBreakdownItem>,
    totalAmount: Double,
    currencySymbol: String,
    selectedCategory: ExpenseCategory?,
    onSelectCategory: (ExpenseCategory?) -> Unit,
    modifier: Modifier = Modifier
) {
    val sweepProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )

    val selectedItem = breakdown.firstOrNull { it.category == selectedCategory }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .size(220.dp)
            .semantics {
                contentDescription = "رسم بياني دائري لتوزيع المصاريف حسب التصنيف"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(breakdown, selectedCategory) {
                    detectTapGestures { offset ->
                        if (breakdown.isEmpty()) return@detectTapGestures
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val dx = offset.x - centerX
                        val dy = offset.y - centerY
                        val dist = sqrt(dx * dx + dy * dy)
                        val maxR = min(centerX, centerY)
                        if (dist < maxR * 0.45f || dist > maxR) {
                            onSelectCategory(null)
                            return@detectTapGestures
                        }
                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                        if (angle < 0f) angle += 360f
                        var cumulative = 0f
                        for (item in breakdown) {
                            val sweep = item.ratio * 360f
                            if (angle in cumulative..(cumulative + sweep)) {
                                val next = if (selectedCategory == item.category) null else item.category
                                onSelectCategory(next)
                                break
                            }
                            cumulative += sweep
                        }
                    }
                }
        ) {
            val baseStroke = 28.dp.toPx()
            val selectedStroke = 34.dp.toPx()
            val diameter = min(size.width, size.height) - selectedStroke - 8.dp.toPx()
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f
            )
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStroke, cap = StrokeCap.Butt)
            )

            var startAngle = -90f
            val gapDegrees = if (breakdown.size > 1) 2.5f else 0f
            breakdown.forEach { item ->
                val rawSweep = (item.ratio * 360f) * sweepProgress
                val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f)
                val isSelected = selectedCategory == item.category
                val alpha = if (selectedCategory == null || isSelected) 1f else 0.35f

                drawArc(
                    color = item.category.color.copy(alpha = alpha),
                    startAngle = startAngle + gapDegrees / 2f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(
                        width = if (isSelected) selectedStroke else baseStroke,
                        cap = StrokeCap.Butt
                    )
                )
                startAngle += rawSweep
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clickable { onSelectCategory(null) }
        ) {
            if (selectedItem != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(selectedItem.category.color)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(selectedItem.category.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.formatAmount(selectedItem.total),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${Formatters.formatPercent(selectedItem.ratio)} • $currencySymbol",
                    style = MaterialTheme.typography.labelSmall,
                    color = selectedItem.category.color,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = "الإجمالي",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatAmount(totalAmount),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun WeeklyTrendBarChart(
    points: List<DailyTrendPoint>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val maxTotal = (points.maxOfOrNull { it.total } ?: 0.0).coerceAtLeast(1.0)
    val selectedBarColor = MaterialTheme.colorScheme.primary
    val regularBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "رسم بياني بالأعمدة لمقارنة مصاريف آخر سبعة أيام"
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barCount = points.size.coerceAtLeast(1)
                val slotWidth = size.width / barCount
                val barWidth = (slotWidth * 0.44f).coerceAtMost(28.dp.toPx())
                val chartHeight = size.height - 6.dp.toPx()

                // Subtle horizontal baseline & mid guide
                drawLine(
                    color = gridColor,
                    start = Offset(0f, chartHeight),
                    end = Offset(size.width, chartHeight),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gridColor.copy(alpha = 0.55f),
                    start = Offset(0f, chartHeight * 0.5f),
                    end = Offset(size.width, chartHeight * 0.5f),
                    strokeWidth = 1.dp.toPx()
                )

                points.forEachIndexed { index, point ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val fraction = (point.total / maxTotal).toFloat().coerceIn(0f, 1f)
                    val barHeight = if (point.total > 0.0) {
                        (fraction * (chartHeight - 10.dp.toPx())).coerceAtLeast(10.dp.toPx())
                    } else {
                        5.dp.toPx()
                    }
                    val color = when {
                        point.total <= 0.0 -> emptyBarColor
                        point.isSelected -> selectedBarColor
                        else -> regularBarColor
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(centerX - barWidth / 2f, chartHeight - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            points.forEach { point ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (point.total > 0) Formatters.formatAmount(point.total) else "-",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (point.isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (point.isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (point.isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (point.isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "الأرقام بعملة ($currencySymbol)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun CategoryProportionBar(
    breakdown: List<CategoryBreakdownItem>,
    modifier: Modifier = Modifier
) {
    val trackColor = Color.White.copy(alpha = 0.2f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        breakdown.forEach { item ->
            val weight = item.ratio.coerceAtLeast(0.04f)
            Box(
                modifier = Modifier
                    .weight(weight)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(item.category.color)
            )
        }
    }
}
