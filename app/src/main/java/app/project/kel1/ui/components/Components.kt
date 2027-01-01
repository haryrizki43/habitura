package app.project.kel1.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.project.kel1.domain.model.Habit
import app.project.kel1.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val ID: Locale = Locale.forLanguageTag("id-ID")
fun LocalDate.pretty(pattern: String = "EEEE, d MMMM yyyy"): String = format(DateTimeFormatter.ofPattern(pattern, ID))

val habitIcons = linkedMapOf(
    "star" to Icons.Outlined.StarOutline, "book" to Icons.Outlined.MenuBook,
    "code" to Icons.Outlined.Code, "sport" to Icons.Outlined.FitnessCenter,
    "water" to Icons.Outlined.WaterDrop, "write" to Icons.Outlined.Edit,
    "sleep" to Icons.Outlined.Bedtime, "heart" to Icons.Outlined.FavoriteBorder,
)
val habitColors = listOf("#0E7490", "#2E7452", "#FF7F66", "#FFD25F", "#6B5BD2", "#C2417A")
fun hex(c: String): Color = runCatching { Color(android.graphics.Color.parseColor(c)) }.getOrDefault(Lagoon)

@Composable
fun HabitBadge(habit: Habit, size: Dp = 48.dp) {
    val color = hex(habit.color)
    Box(
        Modifier.size(size)
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(16.dp)),
        Alignment.Center
    ) {
        Icon(habitIcons[habit.icon] ?: Icons.Outlined.StarOutline, null,
            tint = color, modifier = Modifier.size(size * .48f))
    }
}

fun Habit.targetText() = targetValue?.let { "$it $targetUnit".trim() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitCard(
    habit: Habit,
    done: Boolean?,
    subtitle: String,
    onClick: () -> Unit,
    isSelected: Boolean? = null,
    onLongClick: (() -> Unit)? = null,
    onToggle: (Boolean) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val colors = if (isSelected == true) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    val cardContent = @Composable {
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            HabitBadge(habit)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(habit.title, style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (done == true) TextDecoration.LineThrough else null)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isSelected != null) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "${habit.title}, pilihan habit"
                            stateDescription = if (isSelected) "Dipilih" else "Tidak dipilih"
                        }
                    )
                }
            } else if (done != null) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Checkbox(
                        checked = done,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggle(it)
                        },
                        modifier = Modifier.semantics {
                            contentDescription = habit.title
                            stateDescription = if (done) "Selesai" else "Belum selesai"
                        }
                    )
                }
            }
        }
    }

    if (onLongClick != null) {
        Card(
            modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
            colors = colors,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
        ) {
            cardContent()
        }
    } else {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
        ) {
            cardContent()
        }
    }
}

@Composable
fun ProgressRing(percent: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val animatedPercent by animateFloatAsState(
        targetValue = percent.toFloat(),
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "progressRing"
    )
    Box(modifier.size(92.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val stroke = Stroke(11.dp.toPx(), cap = StrokeCap.Round)
            drawArc(colors.onPrimary.copy(alpha = .22f), 0f, 360f, false, style = stroke)
            drawArc(colors.secondary, -90f, animatedPercent * 3.6f, false, style = stroke)
        }
        Text("$percent%", style = MaterialTheme.typography.titleMedium, color = colors.onPrimary)
    }
}

@Composable
fun Sprout(modifier: Modifier = Modifier.size(180.dp)) {
    Canvas(modifier) {
        val w = size.width
        val outline = Color(0xFF285640)
        val stoneLine = Color(0xFFC7C3AF)
        drawOval(
            Color(0xFFE7E2CE).copy(alpha = .55f),
            Offset(w * .12f, w * .75f),
            Size(w * .76f, w * .12f)
        )
        drawOval(
            Color(0xFFE7E2CE),
            Offset(w * .22f, w * .61f),
            Size(w * .55f, w * .22f)
        )
        drawOval(
            Color(0xFFFAF6EA),
            Offset(w * .22f, w * .57f),
            Size(w * .55f, w * .2f)
        )
        drawOval(
            stoneLine,
            Offset(w * .22f, w * .57f),
            Size(w * .55f, w * .2f),
            style = Stroke(width = 1.dp.toPx())
        )
        drawLine(outline, Offset(w * .58f, w * .63f), Offset(w * .58f, w * .34f), 1.8.dp.toPx(), StrokeCap.Round)
        val leftLeaf = Path().apply {
            moveTo(w * .57f, w * .43f)
            cubicTo(w * .42f, w * .42f, w * .33f, w * .32f, w * .34f, w * .23f)
            cubicTo(w * .45f, w * .23f, w * .55f, w * .29f, w * .57f, w * .43f)
        }
        val rightLeaf = Path().apply {
            moveTo(w * .58f, w * .48f)
            cubicTo(w * .61f, w * .34f, w * .71f, w * .26f, w * .82f, w * .24f)
            cubicTo(w * .81f, w * .36f, w * .72f, w * .46f, w * .58f, w * .48f)
        }
        drawPath(leftLeaf, Color(0xFFD6E7D5))
        drawPath(leftLeaf, outline, style = Stroke(width = 1.dp.toPx()))
        drawPath(rightLeaf, Color(0xFFA6C6A8))
        drawPath(rightLeaf, outline, style = Stroke(width = 1.dp.toPx()))
        drawLine(outline.copy(alpha = .72f), Offset(w * .55f, w * .4f), Offset(w * .39f, w * .28f), 1.dp.toPx(), StrokeCap.Round)
        drawLine(outline.copy(alpha = .72f), Offset(w * .6f, w * .45f), Offset(w * .76f, w * .29f), 1.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun WaterGlass(modifier: Modifier = Modifier.size(88.dp)) {
    val ink = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val outline = Path().apply {
            moveTo(w * .27f, h * .14f)
            lineTo(w * .38f, h * .84f)
            quadraticTo(w * .5f, h * .9f, w * .62f, h * .84f)
            lineTo(w * .73f, h * .14f)
        }
        drawPath(outline, ink, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        drawLine(
            ink.copy(alpha = .65f),
            Offset(w * .39f, h * .58f),
            Offset(w * .61f, h * .58f),
            1.5.dp.toPx(),
            StrokeCap.Round
        )
        drawLine(ink, Offset(w * .2f, h * .1f), Offset(w * .14f, h * .03f), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(ink, Offset(w * .27f, h * .08f), Offset(w * .25f, h * 0f), 1.5.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun Empty(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Outlined.Spa,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
