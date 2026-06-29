package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WeatherCondition
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun WeatherHeader(
    cityName: String,
    currentTemp: Int,
    highTemp: Int,
    lowTemp: Int,
    condition: WeatherCondition,
    isFavorited: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weather_header_box"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Bento Header Row (City Name + Favorite Toggle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular icon placeholder matching HTML's "◈"
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "◈",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column {
                    Text(
                        text = cityName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Updated 2m ago",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            // Bookmark / Favorite location toggle
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .size(40.dp)
                    .testTag("favorite_toggle_button")
            ) {
                Icon(
                    imageVector = if (isFavorited) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Favorite location toggle button",
                    tint = if (isFavorited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 2. Dual Bento Grid Cells Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Card: Currently Highlight Cell (Light Blue)
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(20.dp)
            ) {
                // Subtle Particle canvas in the background of the blue card for premium visual appeal!
                Box(modifier = Modifier.fillMaxSize().alpha(0.12f)) {
                    WeatherConditionParticleCanvas(condition = condition)
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Currently",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$currentTemp°",
                            style = MaterialTheme.typography.displayLarge,
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val weatherIcon: ImageVector = when (condition) {
                            WeatherCondition.SUNNY -> Icons.Default.WbSunny
                            WeatherCondition.CLOUDY -> Icons.Default.Cloud
                            WeatherCondition.RAINY -> Icons.Default.WaterDrop
                            WeatherCondition.STORMY -> Icons.Default.FlashOn
                            WeatherCondition.SNOWY -> Icons.Default.AcUnit
                        }
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = "Condition icon",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = condition.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Right Card: High/Low Ranges & Info Cell (Dark Surface)
            Card(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "H: $highTemp°",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "L: $lowTemp°",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Premium custom slider representing the high/low temperature bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.7f) // beautiful visual representation fill
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Custom UV index info
                    val uvIndexVal = when (condition) {
                        WeatherCondition.SUNNY -> "6 (High)"
                        WeatherCondition.CLOUDY -> "3 (Moderate)"
                        WeatherCondition.RAINY -> "2 (Low)"
                        WeatherCondition.STORMY -> "1 (Low)"
                        WeatherCondition.SNOWY -> "2 (Low)"
                    }
                    Text(
                        text = "UV Index: $uvIndexVal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherConditionParticleCanvas(condition: WeatherCondition) {
    // Smooth frame tick trigger
    val infiniteTransition = rememberInfiniteTransition(label = "canvas_anim")
    val frameTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(40000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "frame"
    )

    // Lightning pulse trigger for storms
    var lightningAlpha by remember { mutableStateOf(0f) }
    if (condition == WeatherCondition.STORMY) {
        LaunchedEffect(Unit) {
            while (isActive) {
                delay(Random.nextLong(2000, 6000))
                // Double flash
                lightningAlpha = 0.8f
                delay(80)
                lightningAlpha = 0f
                delay(120)
                lightningAlpha = 0.6f
                delay(60)
                lightningAlpha = 0f
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        when (condition) {
            WeatherCondition.SUNNY -> {
                // Radiating heat pulses
                val centerOffset = androidx.compose.ui.geometry.Offset(width * 0.85f, height * 0.2f)
                val basePulse = sin(frameTime / 5f) * 12.dp.toPx()
                for (r in 1..3) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.05f),
                        radius = (r * 32.dp.toPx()) + basePulse,
                        center = centerOffset
                    )
                }
            }
            WeatherCondition.CLOUDY -> {
                // Floating high-altitude mist circles drifting across screen
                for (i in 0..4) {
                    val speed = (i + 1) * 0.4f
                    val xPos = ((frameTime * speed) % (width + 100.dp.toPx())) - 50.dp.toPx()
                    val yPos = height * (0.1f + (i * 0.15f))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f),
                        radius = 45.dp.toPx() + (i * 10.dp.toPx()),
                        center = androidx.compose.ui.geometry.Offset(xPos, yPos)
                    )
                }
            }
            WeatherCondition.RAINY -> {
                // Slanted rain lines sweeping down
                for (i in 0..15) {
                    val speed = 8.dp.toPx() + (i % 4) * 2.dp.toPx()
                    val xOffset = (i * (width / 16))
                    val yPos = ((frameTime * speed + i * 40.dp.toPx()) % (height + 60.dp.toPx())) - 40.dp.toPx()
                    // Slanted x path
                    val xPos = xOffset - (yPos * 0.2f)

                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = androidx.compose.ui.geometry.Offset(xPos, yPos),
                        end = androidx.compose.ui.geometry.Offset(xPos - 5.dp.toPx(), yPos + 18.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            }
            WeatherCondition.STORMY -> {
                // Torrential rain lines
                for (i in 0..20) {
                    val speed = 12.dp.toPx() + (i % 5) * 3.dp.toPx()
                    val xOffset = (i * (width / 20))
                    val yPos = ((frameTime * speed + i * 30.dp.toPx()) % (height + 60.dp.toPx())) - 40.dp.toPx()
                    val xPos = xOffset - (yPos * 0.25f)

                    drawLine(
                        color = Color.White.copy(alpha = 0.2f),
                        start = androidx.compose.ui.geometry.Offset(xPos, yPos),
                        end = androidx.compose.ui.geometry.Offset(xPos - 8.dp.toPx(), yPos + 22.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Thunderstorm sheet flashes
                if (lightningAlpha > 0f) {
                    drawRect(
                        color = Color.White.copy(alpha = lightningAlpha),
                        size = size
                    )
                }
            }
            WeatherCondition.SNOWY -> {
                // Slowly cascading snowflakes fluttering side to side
                for (i in 0..12) {
                    val speed = 1.2.dp.toPx() + (i % 3) * 0.5.dp.toPx()
                    val xOffset = (i * (width / 12))
                    val yPos = ((frameTime * speed + i * 50.dp.toPx()) % (height + 40.dp.toPx())) - 20.dp.toPx()
                    // Drift flutter
                    val xDrift = xOffset + sin(frameTime / 15f + i) * 15.dp.toPx()

                    drawCircle(
                        color = Color.White.copy(alpha = 0.5f),
                        radius = 2.dp.toPx() + (i % 3).dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(xDrift, yPos)
                    )
                }
            }
        }
    }
}
