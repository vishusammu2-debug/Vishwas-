package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.CoreState
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.IcyCyan
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.NavySurfaceHigh
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SubtleViolet
import kotlin.math.roundToInt

@Composable
fun NuetronBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightBlack, DeepNavy, MidnightBlack)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricBlue.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.12f),
                radius = size.width * 0.7f
            )
        }
        content()
    }
}

@Composable
fun NuetronGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorder,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = GlassCardBg,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun NuetronPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "btnScale"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun NuetronOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "outlinedScale"
    )
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MetallicSilver,
            containerColor = NavySurfaceHigh.copy(alpha = 0.45f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StatusPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(NavySurfaceHigh.copy(alpha = 0.8f))
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MetallicSilver
        )
    }
}

/**
 * NUETRON Neural Core Orb:
 * Circular metallic structure with central sleek N, electric-blue & cyan detailing,
 * and silver orbital arcs contained strictly around the perimeter (never crossing the N).
 */
@Composable
fun FloatingNeuralCoreOrb(
    state: CoreState,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val active = state != CoreState.SLEEPING
    val infiniteTransition = rememberInfiniteTransition(label = "coreOrbit")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    CoreState.THINKING -> 2200
                    CoreState.LISTENING, CoreState.SPEAKING -> 3200
                    CoreState.IDLE -> 7000
                    CoreState.SLEEPING -> 12000
                    CoreState.ERROR -> 4500
                },
                easing = LinearEasing
            )
        ),
        label = "angle"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val ringColor = when (state) {
        CoreState.IDLE -> ElectricBlue
        CoreState.LISTENING -> IcyCyan
        CoreState.THINKING -> SubtleViolet
        CoreState.SPEAKING -> EmeraldSuccess
        CoreState.SLEEPING -> SilverMuted.copy(alpha = 0.55f)
        CoreState.ERROR -> CrimsonError
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "NUETRON Neural Core ${state.label}" }
    ) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = (this.size.minDimension / 2f) - 4f
        val effectivePulse = if (active) pulse else 0.78f

        // Midnight metallic sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0E1B3B), MidnightBlack),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Contained internal glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ringColor.copy(alpha = 0.28f * effectivePulse), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 0.92f
            ),
            radius = r * 0.92f,
            center = Offset(cx, cy)
        )

        // Outer metallic bezel
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(MetallicSilver, ringColor, MetallicSilver.copy(alpha = 0.6f))
            ),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.6.dp.toPx())
        )

        // Silver & Cyan orbital arcs strictly along outer ring (never crossing N)
        val arcInset = r * 0.14f
        val arcTopLeft = Offset(cx - r + arcInset, cy - r + arcInset)
        val arcSize = Size((r - arcInset) * 2f, (r - arcInset) * 2f)
        rotate(degrees = if (active) orbitAngle else 0f, pivot = Offset(cx, cy)) {
            drawArc(
                color = ringColor.copy(alpha = 0.9f),
                startAngle = -35f,
                sweepAngle = 85f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = MetallicSilver.copy(alpha = 0.75f),
                startAngle = 145f,
                sweepAngle = 85f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Sleek central metallic N with electric-blue edge
        val halfW = r * 0.34f
        val halfH = r * 0.38f
        val leg = r * 0.14f
        val nPath = Path().apply {
            moveTo(cx - halfW, cy + halfH)
            lineTo(cx - halfW, cy - halfH)
            lineTo(cx - halfW + leg, cy - halfH)
            lineTo(cx + halfW - leg, cy + halfH - leg * 1.4f)
            lineTo(cx + halfW - leg, cy - halfH)
            lineTo(cx + halfW, cy - halfH)
            lineTo(cx + halfW, cy + halfH)
            lineTo(cx + halfW - leg, cy + halfH)
            lineTo(cx - halfW + leg, cy - halfH + leg * 1.4f)
            lineTo(cx - halfW + leg, cy + halfH)
            close()
        }

        drawPath(
            path = nPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF3F7FC), MetallicSilver, Color(0xFF7B93B8)),
                start = Offset(cx - halfW, cy - halfH),
                end = Offset(cx + halfW, cy + halfH)
            )
        )
        drawPath(
            path = nPath,
            color = ringColor.copy(alpha = 0.95f),
            style = Stroke(width = 1.3.dp.toPx())
        )
    }
}

@Composable
fun DraggableInAppFloatingCore(
    coreState: CoreState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Surface(
        onClick = onTap,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .testTag("in_app_floating_core")
    ) {
        FloatingNeuralCoreOrb(state = coreState, size = 58.dp)
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MetallicSilver,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
        }
    }
}
