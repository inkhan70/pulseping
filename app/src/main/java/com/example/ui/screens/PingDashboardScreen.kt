package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ping.PingUiState
import com.example.ping.PingViewModel
import com.example.ui.components.PacketSizeCard
import com.example.ui.components.PingLogRow
import com.example.ui.components.ProbeControlCard
import com.example.ui.components.RttTraceCard
import com.example.ui.components.TargetHostCard
import com.example.ui.components.TelemetryStatsRow
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PingDashboardScreen(
    uiState: PingUiState,
    viewModel: PingViewModel,
    modifier: Modifier = Modifier
) {
    var showMtuGuide by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.NetworkCheck,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.isRunning) {
                        ActivePulsePill()
                    }
                    IconButton(
                        onClick = viewModel::toggleTheme,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle color theme"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpanded = maxWidth >= 840.dp

            if (isExpanded) {
                // Two-pane tablet / foldable canonical layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            TargetHostCard(
                                uiState = uiState,
                                onHostChanged = viewModel::onTargetHostChanged,
                                onSelectQuickTarget = viewModel::selectQuickTarget,
                                onStartOrStop = viewModel::toggleStartStop,
                                onRefreshGateway = viewModel::refreshGateway
                            )
                        }
                        item {
                            PacketSizeCard(
                                uiState = uiState,
                                onDecrease = viewModel::decreasePacketSize,
                                onIncrease = viewModel::increasePacketSize,
                                onSelectStep = viewModel::setStepIncrement,
                                onSelectPreset = viewModel::setPacketSizePreset,
                                onPacketSizeInputChanged = viewModel::onPacketSizeInputChanged,
                                onCommitPacketSizeInput = viewModel::commitPacketSizeInput,
                                onOpenMtuGuide = { showMtuGuide = true }
                            )
                        }
                        item {
                            ProbeControlCard(
                                uiState = uiState,
                                onSelectCount = viewModel::setCountOption,
                                onSelectInterval = viewModel::setIntervalOption,
                                onSelectTimeout = viewModel::setTimeoutOption,
                                onStartOrStop = viewModel::toggleStartStop,
                                onClear = viewModel::clearResults
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            ActiveStatusStrip(statusText = uiState.activeProbeStatus)
                        }
                        item {
                            TelemetryStatsRow(stats = uiState.stats)
                        }
                        item {
                            RttTraceCard(results = uiState.results)
                        }
                        if (uiState.results.isNotEmpty()) {
                            item {
                                LogHeaderRow(
                                    count = uiState.results.size,
                                    onCopyLog = {
                                        val dump = uiState.results.asReversed().joinToString("\n") { it.rawLine }
                                        clipboardManager.setText(AnnotatedString(dump))
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Copied ${uiState.results.size} log lines")
                                        }
                                    }
                                )
                            }
                        }
                        items(
                            items = uiState.results,
                            key = { "${it.sequence}-${it.timestampMs}" }
                        ) { entry ->
                            PingLogRow(item = entry)
                        }
                    }
                }
            } else {
                // Single-column handheld layout centered cleanly up to 640.dp
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            TargetHostCard(
                                uiState = uiState,
                                onHostChanged = viewModel::onTargetHostChanged,
                                onSelectQuickTarget = viewModel::selectQuickTarget,
                                onStartOrStop = viewModel::toggleStartStop,
                                onRefreshGateway = viewModel::refreshGateway
                            )
                        }
                        item {
                            PacketSizeCard(
                                uiState = uiState,
                                onDecrease = viewModel::decreasePacketSize,
                                onIncrease = viewModel::increasePacketSize,
                                onSelectStep = viewModel::setStepIncrement,
                                onSelectPreset = viewModel::setPacketSizePreset,
                                onPacketSizeInputChanged = viewModel::onPacketSizeInputChanged,
                                onCommitPacketSizeInput = viewModel::commitPacketSizeInput,
                                onOpenMtuGuide = { showMtuGuide = true }
                            )
                        }
                        item {
                            ProbeControlCard(
                                uiState = uiState,
                                onSelectCount = viewModel::setCountOption,
                                onSelectInterval = viewModel::setIntervalOption,
                                onSelectTimeout = viewModel::setTimeoutOption,
                                onStartOrStop = viewModel::toggleStartStop,
                                onClear = viewModel::clearResults
                            )
                        }
                        item {
                            ActiveStatusStrip(statusText = uiState.activeProbeStatus)
                        }
                        item {
                            TelemetryStatsRow(stats = uiState.stats)
                        }
                        item {
                            RttTraceCard(results = uiState.results)
                        }
                        if (uiState.results.isNotEmpty()) {
                            item {
                                LogHeaderRow(
                                    count = uiState.results.size,
                                    onCopyLog = {
                                        val dump = uiState.results.asReversed().joinToString("\n") { it.rawLine }
                                        clipboardManager.setText(AnnotatedString(dump))
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Copied ${uiState.results.size} log lines")
                                        }
                                    }
                                )
                            }
                        }
                        items(
                            items = uiState.results,
                            key = { "${it.sequence}-${it.timestampMs}" }
                        ) { entry ->
                            PingLogRow(item = entry)
                        }
                    }
                }
            }
        }
    }

    if (showMtuGuide) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMtuGuide = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            MtuGuideContent(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun ActivePulsePill() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.padding(end = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
            )
            Text(
                text = "PROBING",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun ActiveStatusStrip(statusText: String?) {
    AnimatedVisibility(visible = statusText != null) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = statusText.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun LogHeaderRow(
    count: Int,
    onCopyLog: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${stringResource(R.string.packet_log_title)} ($count)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        IconButton(
            onClick = onCopyLog,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("copy_log_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.cd_copy_log),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MtuGuideContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.mtu_guide_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Ping payload size controls only the ICMP data portion. The OS adds protocol headers before sending the IP packet:",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        GuideRow("IPv4 Header + ICMP", "20 B + 8 B = 28 B overhead")
        GuideRow("IPv6 Header + ICMPv6", "40 B + 8 B = 48 B overhead")
        GuideRow("Standard Ethernet MTU", "1500 B max (1472 B IPv4 payload)")
        GuideRow("PPPoE / DSL MTU", "1492 B max (1464 B IPv4 payload)")
        GuideRow("VPN / WireGuard", "~1420 B max (1392 B IPv4 payload)")
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Tip: Use ±1 B or ±8 B steps while running a continuous ping to pinpoint the exact largest packet size that passes without fragmentation.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun GuideRow(title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
