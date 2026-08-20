package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VibeRepository

@Composable
fun MoodSelector(
    selectedScore: Int,
    onScoreSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedType = VibeRepository.VIBE_TYPES.find { it.score == selectedScore }
        ?: VibeRepository.VIBE_TYPES[1]

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "How's your vibe today?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VibeRepository.VIBE_TYPES.forEach { vibe ->
                val isSelected = vibe.score == selectedScore
                val vibeColor = Color(vibe.colorHex)

                val backgroundColor by animateColorAsState(
                    if (isSelected) vibeColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                    label = "vibe_bg"
                )

                val borderColor by animateColorAsState(
                    if (isSelected) vibeColor else Color.Transparent,
                    label = "vibe_border"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(backgroundColor)
                            .border(2.dp, borderColor, CircleShape)
                            .clickable { onScoreSelected(vibe.score) }
                            .testTag("vibe_button_${vibe.score}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = vibe.emoji,
                            fontSize = 28.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = vibe.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) vibeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Vibe Description Banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(selectedType.colorHex).copy(alpha = 0.15f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = selectedType.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
            )
        }
    }
}

@Composable
fun EnergySelector(
    selectedEnergy: Int,
    onEnergySelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.FlashOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Energy Level",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = when (selectedEnergy) {
                    1 -> "1 - Low Energy"
                    2 -> "2 - Rested"
                    3 -> "3 - Steady"
                    4 -> "4 - High Energy"
                    else -> "5 - Supercharged"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..5).forEach { energy ->
                val isSelected = energy <= selectedEnergy
                val levelColor = when (selectedEnergy) {
                    1 -> Color(0xFF95A5A6)
                    2 -> Color(0xFF4ECDC4)
                    3 -> Color(0xFF3498DB)
                    4 -> Color(0xFF9B59B6)
                    else -> Color(0xFFFF6B6B)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) levelColor else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { onEnergySelected(energy) }
                        .testTag("energy_level_$energy"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚡ $energy",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
