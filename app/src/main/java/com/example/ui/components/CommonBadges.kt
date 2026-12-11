package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ProgressionType
import com.example.model.RecoveryState
import com.example.model.SetType
import com.example.ui.theme.LocalStrengthColors

@Composable
fun SetTypeBadge(
    setType: SetType,
    indexLabel: String,
    isChildSet: Boolean,
    modifier: Modifier = Modifier
) {
    val strengthColors = LocalStrengthColors.current
    val (bg, fg, label) = when {
        setType == SetType.WARMUP -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            strengthColors.warmup,
            "W"
        )
        setType == SetType.FAILURE -> Triple(
            strengthColors.fatigueContainer,
            strengthColors.fatigue,
            "F"
        )
        setType == SetType.DROP_SET && isChildSet -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            strengthColors.dropSet,
            "↳D"
        )
        setType == SetType.DROP_SET -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            strengthColors.dropSet,
            indexLabel
        )
        setType == SetType.MYO_REP && isChildSet -> Triple(
            strengthColors.recoveringContainer,
            strengthColors.myoRep,
            "↳M"
        )
        setType == SetType.MYO_REP -> Triple(
            strengthColors.recoveringContainer,
            strengthColors.myoRep,
            indexLabel
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurface,
            indexLabel
        )
    }

    Box(
        modifier = modifier
            .size(width = 38.dp, height = 34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun ProgressionBadge(
    progressionType: ProgressionType,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (progressionType) {
        ProgressionType.LINEAR -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ProgressionType.DOUBLE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ProgressionType.MYO_DROP -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ProgressionType.MANUAL -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = progressionType.shortBadge,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RecoveryPill(
    state: RecoveryState,
    modifier: Modifier = Modifier
) {
    val strengthColors = LocalStrengthColors.current
    val (bg, fg) = when (state) {
        RecoveryState.READY -> strengthColors.readyContainer to strengthColors.ready
        RecoveryState.RECOVERING -> strengthColors.recoveringContainer to strengthColors.recovering
        RecoveryState.HIGH_FATIGUE -> strengthColors.fatigueContainer to strengthColors.fatigue
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(fg)
        )
        Text(
            text = state.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun MetricStatTile(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun formatDuration(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
    }
}
