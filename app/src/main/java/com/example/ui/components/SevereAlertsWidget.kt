package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AlertSeverity
import com.example.data.SevereAlert

@Composable
fun SevereAlertsWidget(
    alerts: List<SevereAlert>,
    modifier: Modifier = Modifier
) {
    if (alerts.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("severe_alerts_column"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        alerts.forEachIndexed { index, alert ->
            SevereAlertItem(alert = alert, tagId = "alert_item_$index")
        }
    }
}

@Composable
fun SevereAlertItem(
    alert: SevereAlert,
    tagId: String
) {
    var isExpanded by remember { mutableStateOf(true) }

    // Alert theme colors based on severity
    val (backgroundColor, strokeColor, labelColor) = when (alert.severity) {
        AlertSeverity.EXTREME -> Triple(
            Color(0xFFFFEBEE), // Soft red
            Color(0xFFEF5350), // Crimson
            Color(0xFFC62828)  // Dark red
        )
        AlertSeverity.SEVERE -> Triple(
            Color(0xFFFFF3E0), // Soft orange
            Color(0xFFFFB74D), // Amber orange
            Color(0xFFEF6C00)  // Dark orange
        )
        AlertSeverity.MODERATE -> Triple(
            Color(0xFFFFFDE7), // Soft yellow
            Color(0xFFFFEE58), // Bright yellow
            Color(0xFFF57F17)  // Gold/Bronze
        )
        AlertSeverity.MINOR -> Triple(
            Color(0xFFE3F2FD), // Soft blue
            Color(0xFF64B5F6), // Sky blue
            Color(0xFF1565C0)  // Dark blue
        )
    }

    // Gentle pulsing effect for severe alerts
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val borderAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "borderAlpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tagId)
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, strokeColor.copy(alpha = if (alert.severity >= AlertSeverity.SEVERE) borderAlpha else 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Main Banner Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Warning Symbol with pulse background
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(strokeColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Severe Alert Banner Icon",
                        tint = labelColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(labelColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = alert.severity.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = alert.effectiveTime,
                            style = MaterialTheme.typography.bodySmall,
                            color = labelColor.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = labelColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Expand/Collapse warning details",
                    tint = labelColor
                )
            }

            // Expanded Safety Instructions
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                ) {
                    Divider(color = strokeColor.copy(alpha = 0.25f), thickness = 1.dp)

                    Spacer(modifier = Modifier.height(10.dp))

                    // Description Bulletin
                    Text(
                        text = "ALERT BULLETIN",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = labelColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = alert.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = labelColor.copy(alpha = 0.9f),
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.15
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Instructions Bulletin
                    Text(
                        text = "SAFETY INSTRUCTIONS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = labelColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = alert.instructions,
                        style = MaterialTheme.typography.bodyMedium,
                        color = labelColor.copy(alpha = 0.9f),
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.15
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Issued by: ${alert.issuedBy}",
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
