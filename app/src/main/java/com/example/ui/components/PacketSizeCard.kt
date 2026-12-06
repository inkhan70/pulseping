package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ping.PingUiState
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PacketSizeCard(
    uiState: PingUiState,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onSelectStep: (Int) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onPacketSizeInputChanged: (String) -> Unit,
    onCommitPacketSizeInput: () -> Unit,
    onOpenMtuGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val mtuExceeded = uiState.exceedsStandardMtu
    val mtuProgress = (uiState.totalIpPacketBytes.toFloat() / PingUiState.STANDARD_ETHERNET_MTU.toFloat())
        .coerceIn(0f, 1f)
    val mtuBarColor by animateColorAsState(
        targetValue = if (mtuExceeded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
        label = "mtuBarColor"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.packet_size_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.isRunning) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Payload ${uiState.packetSizeBytes} B + ${uiState.headerOverheadBytes} B hdr = ${uiState.totalIpPacketBytes} B total",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mtuExceeded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSelectPreset(PingUiState.DEFAULT_PACKET_SIZE) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reset_packet_size_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.reset_packet_size),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenMtuGuide,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mtu_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = stringResource(R.string.mtu_guide_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Main - [Size Input] + Stepper Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RepeatableStepButton(
                    icon = Icons.Rounded.Remove,
                    label = "-${uiState.stepIncrementBytes}",
                    contentDesc = stringResource(R.string.decrease_packet_size),
                    enabled = uiState.packetSizeBytes > PingUiState.MIN_PACKET_SIZE,
                    onStep = onDecrease,
                    modifier = Modifier.testTag("decrease_packet_size_button")
                )

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (mtuExceeded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        BasicTextField(
                            value = uiState.packetSizeInputText,
                            onValueChange = onPacketSizeInputChanged,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    onCommitPacketSizeInput()
                                    focusManager.clearFocus()
                                }
                            ),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("packet_size_input")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "bytes",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                RepeatableStepButton(
                    icon = Icons.Rounded.Add,
                    label = "+${uiState.stepIncrementBytes}",
                    contentDesc = stringResource(R.string.increase_packet_size),
                    enabled = uiState.packetSizeBytes < PingUiState.MAX_PACKET_SIZE,
                    onStep = onIncrease,
                    modifier = Modifier.testTag("increase_packet_size_button")
                )
            }

            // Smooth Slider for quick range sweeping (8..2048 B)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Slider(
                    value = uiState.packetSizeBytes.coerceAtMost(2048).toFloat(),
                    onValueChange = { onSelectPreset(it.toInt()) },
                    valueRange = PingUiState.MIN_PACKET_SIZE.toFloat()..2048f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("packet_size_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "8 B",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (uiState.packetSizeBytes > 2048) {
                            "Custom: ${uiState.packetSizeBytes} B (Max 65500 B)"
                        } else {
                            "Ethernet 1500 MTU @ 1472 B"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mtuExceeded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "2048 B",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // MTU Utilization Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { mtuProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = mtuBarColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                if (mtuExceeded) {
                    Text(
                        text = "Exceeds standard 1500 B Ethernet MTU — packet may fragment or drop on DF links.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            // Step Size Selector Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.packet_size_step_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PingUiState.STEP_OPTIONS.forEach { step ->
                        val selected = uiState.stepIncrementBytes == step
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectStep(step) },
                            label = {
                                Text(
                                    text = "±$step B",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("step_chip_$step")
                        )
                    }
                }
            }

            // Quick MTU Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PingUiState.SIZE_PRESETS.forEach { preset ->
                    val isSelected = uiState.packetSizeBytes == preset.payloadBytes
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPreset(preset.payloadBytes) },
                        label = {
                            Text(
                                text = "${preset.label} · ${preset.subtitle}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("preset_chip_${preset.payloadBytes}")
                    )
                }
            }
        }
    }
}

@Composable
private fun RepeatableStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDesc: String,
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnStep by rememberUpdatedState(onStep)
    val currentEnabled by rememberUpdatedState(enabled)
    val scope = rememberCoroutineScope()

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(68.dp)
            .height(64.dp)
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) return@awaitEachGesture
                    currentOnStep()
                    val repeatJob = scope.launch {
                        delay(380L)
                        while (currentEnabled) {
                            currentOnStep()
                            delay(85L)
                        }
                    }
                    waitForUpOrCancellation()
                    repeatJob.cancel()
                }
            },
        shape = MaterialTheme.shapes.medium,
        color = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    },
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                )
            }
        }
    }
}
