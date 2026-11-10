package pipi.android.ui.screen.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pipi.android.chat.ChatBubble
import pipi.android.ui.common.PipiOutlinedTextField
import pipi.android.ui.theme.PipiOnAccent
import pipi.android.ui.theme.PipiPrimary
import pipi.android.ui.theme.PipiTertiary

private val TheirBubbleSurface = Color(0xFF1F2937)
private val TheirBubbleBorder = Color(0xFF334155)
private val BubbleShape = RoundedCornerShape(16.dp)
private val PingMuted = Color(0xFF94A3B8)

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ChatScreenContent(
        uiState = uiState,
        onBack = onBack,
        onDraftChange = viewModel::onDraftChange,
        onSend = viewModel::onSend,
        modifier = modifier,
    )
}

@Composable
fun ChatScreenContent(
    uiState: ChatUiState,
    onBack: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val showComposer = uiState.mode == ChatMode.Active
    val transcriptItemCount =
        uiState.logBubbles.size +
            (if (showComposer && uiState.currentBubbles.isNotEmpty()) 1 else 0) +
            uiState.currentBubbles.size
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)

    LaunchedEffect(transcriptItemCount, uiState.currentBubbles.lastOrNull()?.id, imeBottom) {
        if (transcriptItemCount > 0) {
            listState.animateScrollToItem(transcriptItemCount - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
        ChatTitleBar(
            username = uiState.username,
            peerPingMs = uiState.peerPingMs,
            onBack = onBack,
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = uiState.logBubbles, key = { "log-${it.id}" }) { bubble ->
                MessageBubble(bubble = bubble)
            }
            if (showComposer && uiState.currentBubbles.isNotEmpty()) {
                item(key = "session-divider") {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
            items(items = uiState.currentBubbles, key = { "cur-${it.id}" }) { bubble ->
                MessageBubble(bubble = bubble)
            }
        }
        if (showComposer) {
            ChatComposer(
                draft = uiState.draft,
                onDraftChange = onDraftChange,
                onSend = onSend,
            )
        }
    }
}

@Composable
private fun ChatTitleBar(
    username: String,
    peerPingMs: Int?,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = if (username.isNotEmpty()) "@$username" else "",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            PeerPingBadge(peerPingMs = peerPingMs)
            Spacer(modifier = Modifier.width(12.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun PeerPingBadge(
    peerPingMs: Int?,
    modifier: Modifier = Modifier,
) {
    val label = peerPingMs?.let { "$it" } ?: "—"
    val tint = if (peerPingMs != null) PipiTertiary else PingMuted
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.NetworkPing,
            contentDescription = "Peer ping",
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
        )
    }
}

@Composable
private fun MessageBubble(
    bubble: ChatBubble,
    modifier: Modifier = Modifier,
) {
    val alignment = if (bubble.isMine) Alignment.CenterEnd else Alignment.CenterStart
    val background = if (bubble.isMine) PipiPrimary else TheirBubbleSurface
    val textColor = if (bubble.isMine) PipiOnAccent else Color.White
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = alignment,
    ) {
        Text(
            text = bubble.text,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .then(
                    if (bubble.isMine) {
                        Modifier.background(color = background, shape = BubbleShape)
                    } else {
                        Modifier
                            .background(color = background, shape = BubbleShape)
                            .border(width = 1.dp, color = TheirBubbleBorder, shape = BubbleShape)
                    },
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun ChatComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 0.dp, end = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PipiOutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            label = "Message",
            placeholder = "Say something",
            singleLine = false,
            onDone = onSend,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onSend,
            enabled = draft.isNotBlank(),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send",
                tint = if (draft.isNotBlank()) {
                    PipiPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
            )
        }
    }
}
