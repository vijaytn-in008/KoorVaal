package com.focusforge.app.ui.protection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusforge.app.enforcement.DnsBufferDecision

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhyBlockedScreen(
    onNavigateBack: () -> Unit,
    viewModel: WhyBlockedViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    val spacing = com.focusforge.app.ui.theme.LocalSanctuarySpacing.current
    com.focusforge.app.ui.components.SanctuaryAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            com.focusforge.app.ui.components.ForgeTopBar(
                title = "Why was this blocked?",
                compactTitle = true,
                onBackClick = onNavigateBack,
                action = if (uiState.entries.isNotEmpty()) {
                    {
                        com.focusforge.app.ui.components.ForgeActionPill(
                            text = "Clear",
                            accentColor = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.clearBuffer() }
                        )
                    }
                } else null
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenPaddingHorizontal)
            ) {
            uiState.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            if (!uiState.isEnabled) {
                Text(
                    text = "DNS decision buffer is OFF. Enable it in DNS Protection to inspect recent queries in memory (cleared when VPN stops).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else if (uiState.entries.isEmpty()) {
                Text(
                    text = "No DNS queries recorded in this session yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.entries, key = { it.id }) { entry ->
                        val isBlocked = entry.decision == DnsBufferDecision.BLOCKED
                        com.focusforge.app.ui.components.ForgeCard(
                            level = com.focusforge.app.ui.theme.GlassLevel.SUBTLE,
                            accentColor = if (isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                            borderColor = if (isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.displayDomain,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${entry.queryType} • ${entry.decision.name}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Reason: ${entry.reason} • ${entry.upstreamLatencyMs}ms",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isBlocked) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    com.focusforge.app.ui.components.ForgeActionPill(
                                        text = "Report as false positive",
                                        accentColor = MaterialTheme.colorScheme.error,
                                        onClick = { viewModel.reportFalsePositive(entry) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
