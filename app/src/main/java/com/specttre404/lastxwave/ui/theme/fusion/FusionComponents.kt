package com.specttre404.lastxwave.ui.theme.fusion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.ui.theme.LocalHighContrast
import com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme
import com.specttre404.lastxwave.ui.theme.LocalReduceTransparency
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassEngine.liquidGlassSurface
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassEngine.liquidTouchLens

@Composable
fun rememberGyroGlintOffset(): State<Float> {
    val context = LocalContext.current
    val isReducedMotion = LocalReducedMotion.current
    val reduceTransparency = LocalReduceTransparency.current
    val offsetState = remember { mutableFloatStateOf(0f) }

    DisposableEffect(context, isReducedMotion, reduceTransparency) {
        if (isReducedMotion || reduceTransparency) {
            offsetState.floatValue = 0f
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        var lastVal = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                val raw = event.values.getOrNull(0) ?: 0f
                val normalized = (raw / 9.81f).coerceIn(-1f, 1f)
                lastVal = lastVal + 0.15f * (normalized - lastVal)
                offsetState.floatValue = lastVal
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
    return offsetState
}

@Composable
fun FusionGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    clarity: Float = LocalGlassClarity.current,
    elevation: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val touchModifier = if (onClick != null) Modifier.liquidTouchLens(onTap = onClick) else Modifier

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(shape = shape, clarity = clarity, elevation = elevation)
            .then(touchModifier),
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun ExpressiveTonalCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    val gyroState = rememberGyroGlintOffset()
    val touchModifier = if (onClick != null) Modifier.expressiveGlassPress(onClick) else Modifier

    val containerColor = when {
        isPitchBlack -> Color.Black
        reduceTransparency -> MaterialTheme.colorScheme.surfaceContainerHigh
        isDark -> Color(0xD9101727)
        else -> Color(0xE8F6F9FF)
    }

    val borderWidth = if (highContrast) 1.5.dp else 1.2.dp
    val outlineColor = MaterialTheme.colorScheme.outline

    val glintModifier = Modifier.drawWithContent {
        drawContent()
        val gyro = gyroState.value
        val shiftPx = gyro * 80f
        val borderBrush = when {
            isPitchBlack -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.28f)))
            highContrast -> Brush.linearGradient(listOf(outlineColor, outlineColor))
            isDark -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.22f + gyro * 0.06f).coerceIn(0.10f, 0.40f)),
                    Color(0xFF7F52FF).copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.05f),
                ),
                start = Offset(0f + shiftPx, 0f),
                end = Offset(400f + shiftPx, 400f),
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.85f + gyro * 0.10f).coerceIn(0.50f, 1.0f)),
                    Color(0xFFCBD8EE).copy(alpha = 0.45f),
                ),
                start = Offset(0f + shiftPx, 0f),
                end = Offset(400f + shiftPx, 400f),
            )
        }
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            brush = borderBrush,
            style = Stroke(width = borderWidth.toPx()),
        )
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(glintModifier)
            .then(touchModifier),
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun Depth25DIconBadge(
    icon: ImageVector,
    domain: ExpressiveDomain,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
) {
    val isDark = LocalIsDarkTheme.current
    val accentColor = vividDomainColor(domain)
    val shape = RoundedCornerShape(13.dp)

    val bgGradient = if (isDark) {
        Brush.verticalGradient(
            listOf(accentColor.copy(alpha = 0.24f), accentColor.copy(alpha = 0.12f)),
        )
    } else {
        Brush.verticalGradient(
            listOf(accentColor.copy(alpha = 0.18f), accentColor.copy(alpha = 0.08f)),
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgGradient)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (isDark) 0.35f else 0.70f), Color.Transparent),
                ),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@Composable
fun DotMatrixDivider(
    accentColor: Color,
    dotCount: Int = 5,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width = (dotCount * 6).dp, height = 4.dp)) {
        val r = 1.5.dp.toPx()
        for (i in 0 until dotCount) {
            drawCircle(
                color = accentColor.copy(alpha = 0.35f + (i % 2) * 0.25f),
                radius = r,
                center = Offset(x = i * 6.dp.toPx() + r, y = size.height / 2f),
            )
        }
    }
}

@Composable
fun FusionFilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = rememberExpressiveMorphShape(isSelected)

    Box(
        modifier = modifier
            .clip(shape)
            .liquidGlassSurface(shape = shape, clarity = if (isSelected) 0.8f else 0.3f)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
fun FusionSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 8.dp, bottom = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
