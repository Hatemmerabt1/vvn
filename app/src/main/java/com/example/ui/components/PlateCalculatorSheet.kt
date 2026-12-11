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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.WorkoutMathEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateCalculatorSheet(
    initialWeightKg: Double = 60.0,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var weightText by remember { mutableStateOf(WorkoutMathEngine.formatKg(initialWeightKg.coerceAtLeast(20.0))) }
    var barWeightKg by remember { mutableDoubleStateOf(20.0) }

    val targetWeight = weightText.toDoubleOrNull() ?: barWeightKg
    val breakdown = remember(targetWeight, barWeightKg) {
        WorkoutMathEngine.calculateBarbellPlates(targetWeight, barWeightKg)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Barbell Plate Calculator",
                style = MaterialTheme.typography.headlineMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val next = (targetWeight - 2.5).coerceAtLeast(barWeightKg)
                        weightText = WorkoutMathEngine.formatKg(next)
                    },
                    modifier = Modifier.height(52.dp)
                ) { Text("-2.5") }

                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Target (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plate_calc_weight_input")
                )

                OutlinedButton(
                    onClick = {
                        val next = targetWeight + 2.5
                        weightText = WorkoutMathEngine.formatKg(next)
                    },
                    modifier = Modifier.height(52.dp)
                ) { Text("+2.5") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(20.0 to "20 kg Bar", 15.0 to "15 kg Bar", 10.0 to "10 kg EZ").forEach { (w, label) ->
                    FilterChip(
                        selected = barWeightKg == w,
                        onClick = { barWeightKg = w },
                        label = { Text(label) }
                    )
                }
            }

            // Visual barbell sleeve diagram
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PER SIDE LOADING (${WorkoutMathEngine.formatKg(breakdown.achievedWeightKg)} kg total)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Barbell shaft left
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(10.dp)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        // Collar
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(28.dp)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        if (breakdown.perSidePlates.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .width(100.dp)
                                    .height(10.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                breakdown.perSidePlates.forEach { pc ->
                                    repeat(pc.countPerSide.coerceAtMost(6)) {
                                        val (plateHeight, plateColor) = plateStyle(pc.plateKg)
                                        Box(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .height(plateHeight.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(plateColor)
                                                .border(
                                                    1.dp,
                                                    Color.Black.copy(alpha = 0.25f),
                                                    RoundedCornerShape(4.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = WorkoutMathEngine.formatKg(pc.plateKg),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Black,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            // Remaining sleeve tip
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(10.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (breakdown.perSidePlates.isEmpty()) {
                        Text(
                            text = "Empty bar (${WorkoutMathEngine.formatKg(barWeightKg)} kg)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = breakdown.perSidePlates.joinToString("  +  ") {
                                "${it.countPerSide}× ${WorkoutMathEngine.formatKg(it.plateKg)} kg"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (breakdown.remainderKg > 0.0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Closest achievable load (${WorkoutMathEngine.formatKg(breakdown.remainderKg)} kg difference)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private fun plateStyle(plateKg: Double): Pair<Int, Color> {
    return when (plateKg) {
        25.0 -> 82 to Color(0xFFEF4444) // Competition Red
        20.0 -> 82 to Color(0xFF3B82F6) // Competition Blue
        15.0 -> 72 to Color(0xFFFACC15) // Competition Yellow
        10.0 -> 64 to Color(0xFF22C55E) // Competition Green
        5.0 -> 52 to Color(0xFFE2E8F0)  // White/Silver
        2.5 -> 44 to Color(0xFF94A3B8)  // Slate
        else -> 36 to Color(0xFFCBD5E1) // Microplate
    }
}
