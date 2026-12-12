package raigen.audiovoicechanger.backgrod.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import raigen.audiovoicechanger.backgrod.R
import raigen.audiovoicechanger.backgrod.ui.theme.StudioColors

@Composable
fun AnimatedSpectrumVisualizer(
    isActive: Boolean,
    intensity: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 28
) {
    val transition = rememberInfiniteTransition(label = "spectrum")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 1300 else 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spectrumPhase"
    )

    val primary = MaterialTheme.colorScheme.primary
    val green = MaterialTheme.colorScheme.secondary
    val surfaceHighest = MaterialTheme.colorScheme.surfaceContainerHighest

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = w / barCount
        val barWidth = (step * 0.56f).coerceAtLeast(3f)
        val clampedIntensity = intensity.coerceIn(0.08f, 1f)

        for (i in 0 until barCount) {
            val normX = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val envelope = sin(normX * PI).toFloat().coerceAtLeast(0.22f)
            val wave1 = sin(phase * 2f + i * 0.55f)
            val wave2 = sin(phase * 3f - i * 0.35f)
            val amp = if (isActive) {
                (0.24f + 0.76f * abs(wave1 * 0.65f + wave2 * 0.35f)) * envelope * clampedIntensity
            } else {
                (0.14f + 0.14f * abs(wave1)) * envelope
            }
            val barH = (h * amp).coerceIn(4f, h * 0.94f)
            val x = i * step + (step - barWidth) / 2f
            val y = (h - barH) / 2f

            val color = if (isActive) {
                if (i % 3 == 0) green else primary
            } else {
                surfaceHighest
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun AnimatedNoInternetCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "offlineOrb")
    val ring1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring1"
    )
    val ring2 by transition.animateFloat(
        initialValue = 0.1f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, delayMillis = 550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring2"
    )
    val floatY by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val waveShift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveShift"
    )

    val amber = StudioColors.Amber
    val red = StudioColors.Red
    val primary = StudioColors.Primary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("no_internet_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 20.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(if (compact) 112.dp else 148.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f + floatY)
                    val maxR = size.minDimension * 0.48f

                    drawCircle(
                        color = red.copy(alpha = (1f - ring1) * 0.45f),
                        radius = maxR * ring1,
                        center = c,
                        style = Stroke(width = 3f)
                    )
                    drawCircle(
                        color = amber.copy(alpha = (1f - ring2) * 0.35f),
                        radius = maxR * ring2,
                        center = c,
                        style = Stroke(width = 2.5f)
                    )

                    val wavePath = Path()
                    val yBase = size.height * 0.84f
                    for (xPx in 0..size.width.toInt() step 4) {
                        val t = xPx / size.width
                        val dy = sin(t * 4f * PI + waveShift).toFloat() * 5f
                        if (xPx == 0) wavePath.moveTo(0f, yBase + dy)
                        else wavePath.lineTo(xPx.toFloat(), yBase + dy)
                    }
                    drawPath(
                        path = wavePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, primary.copy(alpha = 0.55f), Color.Transparent)
                        ),
                        style = Stroke(width = 3f, cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(if (compact) 58.dp else 72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(StudioColors.RedCont, StudioColors.SurfaceHigh)
                            )
                        )
                        .border(1.5.dp, StudioColors.Red.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = stringResource(R.string.no_internet_title),
                        tint = StudioColors.Red,
                        modifier = Modifier.size(if (compact) 28.dp else 34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.no_internet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.no_internet_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("retry_connection_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.retry_connection),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun StudioStatusBadge(
    label: String,
    active: Boolean,
    warning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = when {
        active -> StudioColors.GreenCont
        warning -> StudioColors.AmberCont
        else -> StudioColors.RedCont
    }
    val fg = when {
        active -> StudioColors.Green
        warning -> StudioColors.Amber
        else -> StudioColors.Red
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StudioSplashOverlay(visible: Boolean) {
    val transition = rememberInfiniteTransition(label = "splash")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashPulse"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.96f, animationSpec = spring()),
        exit = fadeOut(animationSpec = tween(420))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioColors.Bg),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size((110 * pulse).dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(2.dp, StudioColors.Primary.copy(alpha = 0.45f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = StudioColors.Primary
                    )
                    Text(
                        text = "RAIGEN AUDIX FF",
                        style = MaterialTheme.typography.headlineSmall,
                        color = StudioColors.Txt
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Classic Studio Audio & Voice Injection",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioColors.Sub
                )
            }
        }
    }
}
