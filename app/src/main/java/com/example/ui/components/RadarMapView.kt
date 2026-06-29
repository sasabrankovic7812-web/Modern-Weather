package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WeatherCondition
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class RadarMode {
    PRECIPITATION, WIND_CURRENTS, TEMPERATURE
}

@Composable
fun RadarMapView(
    cityCondition: WeatherCondition,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(RadarMode.PRECIPITATION) }
    var isPlaying by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1.2f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var layerOpacity by remember { mutableFloatStateOf(0.75f) }

    // Continuous time animation for sweeps & currents
    var frameTime by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            val startTime = System.currentTimeMillis() - frameTime
            while (isActive) {
                frameTime = System.currentTimeMillis() - startTime
                withFrameNanos { }
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("radar_map_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = "Radar Symbol",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Interactive Weather Radar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Play / Pause Indicator
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("radar_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Toggle Radar Animation",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Map canvas with gesture controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0F1219))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            zoomScale = (zoomScale * zoom).coerceIn(0.5f, 3.5f)
                            panOffset += pan
                        }
                    }
                    .testTag("radar_canvas_container")
            ) {
                // Interactive Radar Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height
                    val center = Offset(canvasWidth / 2f, canvasHeight / 2f)

                    // Draw map coordinate grid and elements
                    withTransform({
                        translate(panOffset.x, panOffset.y)
                        scale(zoomScale, zoomScale, center)
                    }) {
                        // 1. Grid lines representing latitude and longitude
                        val gridSize = 80.dp.toPx()
                        val gridPaint = Paint().apply {
                            color = Color(0xFF22293A)
                            strokeWidth = 1.dp.toPx()
                        }

                        var x = -gridSize * 10
                        while (x < canvasWidth + gridSize * 10) {
                            drawLine(
                                color = Color(0xFF1B2232),
                                start = Offset(x, -canvasHeight * 10),
                                end = Offset(x, canvasHeight * 10),
                                strokeWidth = 1.dp.toPx()
                            )
                            x += gridSize
                        }

                        var y = -gridSize * 10
                        while (y < canvasHeight + gridSize * 10) {
                            drawLine(
                                color = Color(0xFF1B2232),
                                start = Offset(-canvasWidth * 10, y),
                                end = Offset(canvasWidth * 10, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            y += gridSize
                        }

                        // 2. Mock geography segments (concentric radar ranges and sectors)
                        for (r in 1..4) {
                            drawCircle(
                                color = Color(0xFF1E2535),
                                radius = r * 110.dp.toPx(),
                                center = center,
                                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                            )
                        }

                        // 3. Draw radar modes
                        when (mode) {
                            RadarMode.PRECIPITATION -> {
                                drawPrecipitationRadar(center, canvasWidth, frameTime, layerOpacity, cityCondition)
                            }
                            RadarMode.WIND_CURRENTS -> {
                                drawWindCurrentsRadar(center, canvasWidth, frameTime, layerOpacity)
                            }
                            RadarMode.TEMPERATURE -> {
                                drawTemperatureRadar(center, canvasWidth, frameTime, layerOpacity, cityCondition)
                            }
                        }

                        // 4. City and sector tags which stick to coordinates
                        val cities = listOf(
                            Triple("North Sector", Offset(center.x - 120.dp.toPx(), center.y - 140.dp.toPx()), Color.LightGray),
                            Triple("Metro Center", center, Color.White),
                            Triple("East Valley", Offset(center.x + 140.dp.toPx(), center.y + 20.dp.toPx()), Color.LightGray),
                            Triple("Airport Hub", Offset(center.x - 130.dp.toPx(), center.y + 110.dp.toPx()), Color.LightGray),
                            Triple("Ocean Basin", Offset(center.x + 80.dp.toPx(), center.y - 120.dp.toPx()), Color.LightGray)
                        )

                        cities.forEach { (cityName, pos, color) ->
                            drawCircle(
                                color = color.copy(alpha = 0.8f),
                                radius = 4.dp.toPx(),
                                center = pos
                            )
                            // Standard Canvas drawing does not support text easily without native paint,
                            // we can draw neat little crosshairs around city pins!
                            drawLine(
                                color = color.copy(alpha = 0.3f),
                                start = Offset(pos.x - 8.dp.toPx(), pos.y),
                                end = Offset(pos.x + 8.dp.toPx(), pos.y),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = color.copy(alpha = 0.3f),
                                start = Offset(pos.x, pos.y - 8.dp.toPx()),
                                end = Offset(pos.x, pos.y + 8.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }

                    // 5. Draw overlay sweeping beam strictly fixed to radar center
                    val sweepDegrees = ((frameTime / 18) % 360).toFloat()
                    val sweepRad = (sweepDegrees * PI / 180f).toFloat()
                    val beamEnd = Offset(
                        x = center.x + panOffset.x + 400.dp.toPx() * cos(sweepRad),
                        y = center.y + panOffset.y + 400.dp.toPx() * sin(sweepRad)
                    )
                    drawLine(
                        color = Color(0x354CAF50),
                        start = center + panOffset,
                        end = beamEnd,
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Compass & Overlay control indicators on map
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Zoom In button
                    FloatingActionButton(
                        onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(3.5f) },
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Add, "Zoom In", modifier = Modifier.size(18.dp))
                    }

                    // Zoom Out button
                    FloatingActionButton(
                        onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(0.5f) },
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Remove, "Zoom Out", modifier = Modifier.size(18.dp))
                    }

                    // Reset Pan/Zoom button
                    FloatingActionButton(
                        onClick = {
                            zoomScale = 1.2f
                            panOffset = Offset.Zero
                        },
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.MyLocation, "Reset View", modifier = Modifier.size(18.dp))
                    }
                }

                // Current Map Scale display
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Range: ${(150 / zoomScale).toInt()} km",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = Color.LightGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Controls Column
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Mode selector segmented buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RadarMode.values().forEach { m ->
                        val isSelected = m == mode
                        Button(
                            onClick = { mode = m },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("radar_mode_button_${m.name.lowercase()}"),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = when (m) {
                                    RadarMode.PRECIPITATION -> "Rain/Precip"
                                    RadarMode.WIND_CURRENTS -> "Wind Vector"
                                    RadarMode.TEMPERATURE -> "Thermal map"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Opacity slider row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Layer Opacity",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(90.dp)
                    )
                    Slider(
                        value = layerOpacity,
                        onValueChange = { layerOpacity = it },
                        valueRange = 0.1f..1.0f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("radar_opacity_slider")
                    )
                }
            }
        }
    }
}

// Draw precipitation radar cells
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPrecipitationRadar(
    center: Offset,
    canvasWidth: Float,
    frameTime: Long,
    opacity: Float,
    cityCondition: WeatherCondition
) {
    // Generate 3 precipitation cells moving slowly to the east
    val timeFactor = (frameTime / 4000f) % 2.0f // Loops every 4s

    val intensityColor = Brush.radialGradient(
        colors = listOf(
            Color(0xFFFF00FF).copy(alpha = opacity), // Intense Magenta
            Color(0xFFFF3300).copy(alpha = opacity), // High Red
            Color(0xFFFFFF00).copy(alpha = opacity), // Moderate Yellow
            Color(0xFF00FF00).copy(alpha = opacity), // Light Green
            Color.Transparent
        )
    )

    // Adjust rain/snow footprint depending on current weather
    val count = when (cityCondition) {
        WeatherCondition.STORMY -> 4
        WeatherCondition.RAINY, WeatherCondition.SNOWY -> 3
        WeatherCondition.CLOUDY -> 1
        WeatherCondition.SUNNY -> 0
    }

    if (count == 0) return

    val isSnow = cityCondition == WeatherCondition.SNOWY

    // Custom snow radar gradient (soft cyan and blues)
    val snowColor = Brush.radialGradient(
        colors = listOf(
            Color(0xFFE0F7FA).copy(alpha = opacity),
            Color(0xFF80DEEA).copy(alpha = opacity),
            Color(0xFF00ACC1).copy(alpha = opacity),
            Color.Transparent
        )
    )

    val selectedBrush = if (isSnow) snowColor else intensityColor

    for (i in 0 until count) {
        // Base coordinate with offsets shifting with time
        val xShift = timeFactor * 80.dp.toPx()
        val baseCenter = when (i) {
            0 -> Offset(center.x - 30.dp.toPx() + xShift, center.y - 40.dp.toPx())
            1 -> Offset(center.x + 60.dp.toPx() + xShift, center.y + 30.dp.toPx())
            2 -> Offset(center.x - 90.dp.toPx() + xShift, center.y + 80.dp.toPx())
            else -> Offset(center.x + xShift, center.y - 120.dp.toPx())
        }

        // Pulse the size to feel live
        val pulse = 1.0f + 0.12f * sin(frameTime / 300f + i)
        val radiusSize = when (i) {
            0 -> 65.dp.toPx() * pulse
            1 -> 90.dp.toPx() * pulse
            2 -> 45.dp.toPx() * pulse
            else -> 110.dp.toPx() * pulse
        }

        drawCircle(
            brush = selectedBrush,
            radius = radiusSize,
            center = baseCenter
        )
    }
}

// Draw wind current vector lines (flowing streams)
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWindCurrentsRadar(
    center: Offset,
    canvasWidth: Float,
    frameTime: Long,
    opacity: Float
) {
    val windColor = Color(0xFF00E5FF).copy(alpha = opacity)
    val pathEffect = PathEffect.dashPathEffect(floatArrayOf(30f, 40f), (frameTime / 4f) % 70f)

    // Draw 5 curved streamline current vectors
    for (i in 0 until 5) {
        val yBase = center.y - 120.dp.toPx() + (i * 60.dp.toPx())
        val path = Path().apply {
            moveTo(center.x - 220.dp.toPx(), yBase)
            cubicTo(
                center.x - 110.dp.toPx(), yBase - 40.dp.toPx() * sin((frameTime / 1200f) + i),
                center.x + 110.dp.toPx(), yBase + 40.dp.toPx() * cos((frameTime / 1200f) + i),
                center.x + 220.dp.toPx(), yBase
            )
        }
        drawPath(
            path = path,
            color = windColor,
            style = Stroke(width = 3.dp.toPx(), pathEffect = pathEffect)
        )
    }
}

// Draw a thermal heatmap layer
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTemperatureRadar(
    center: Offset,
    canvasWidth: Float,
    frameTime: Long,
    opacity: Float,
    cityCondition: WeatherCondition
) {
    // Hot sunny colors or cold snowy colors
    val thermalColors = when (cityCondition) {
        WeatherCondition.SUNNY -> listOf(
            Color(0xFFFF3D00).copy(alpha = opacity * 0.8f), // Hot Orange-Red
            Color(0xFFFFC400).copy(alpha = opacity * 0.5f), // Yellow
            Color(0x00FFC400)
        )
        WeatherCondition.SNOWY -> listOf(
            Color(0xFF2979FF).copy(alpha = opacity * 0.8f), // Deep Ice Blue
            Color(0xFFB2EBF2).copy(alpha = opacity * 0.5f), // Pale Cyan
            Color(0x00B2EBF2)
        )
        else -> listOf(
            Color(0xFF00E676).copy(alpha = opacity * 0.6f), // Warm Green
            Color(0xFF81C784).copy(alpha = opacity * 0.3f), // Mild Green
            Color(0x0081C784)
        )
    }

    val dynamicRadius = 220.dp.toPx() + 15.dp.toPx() * sin(frameTime / 800f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = thermalColors,
            center = center,
            radius = dynamicRadius
        ),
        radius = dynamicRadius,
        center = center
    )
}

// Standard design helper for FontWeight
internal object FontWeight {
    val Light = androidx.compose.ui.text.font.FontWeight.W300
    val Normal = androidx.compose.ui.text.font.FontWeight.W400
    val Medium = androidx.compose.ui.text.font.FontWeight.W500
    val SemiBold = androidx.compose.ui.text.font.FontWeight.W600
    val Bold = androidx.compose.ui.text.font.FontWeight.W700
}
