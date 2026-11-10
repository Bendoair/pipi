package pipi.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import pipi.dashboard.api.DashboardPeerRow
import pipi.dashboard.api.DashboardSnapshot

private val Bg = Color(0xFFF3EFE6)
private val Card = Color(0xFFFFFCF7)
private val Ink = Color(0xFF1C1915)
private val Muted = Color(0xFF6D6458)
private val Line = Color(0xFFE4DCCF)
private val AmberInk = Color(0xFF7A4E00)
private val AmberWash = Color(0xFFFFF3D1)
private val AmberBrand = Color(0xFFC48400)
private val CyanInk = Color(0xFF0B6778)
private val CyanWash = Color(0xFFE5F8FC)
private val Ok = Color(0xFF1F8A4C)
private val AmberGlow = Color(0x47FFB300)

@Composable
fun DashboardApp() {
    var snapshot by remember { mutableStateOf<DashboardSnapshot?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            runCatching { fetchDashboard() }
                .onSuccess {
                    snapshot = it
                    error = null
                }
                .onFailure {
                    error = it.message ?: "Failed to load dashboard"
                }
            delay(2_000)
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            background = Bg,
            surface = Card,
            onBackground = Ink,
            onSurface = Ink,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(AmberGlow, Bg),
                        radius = 1200f,
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1080.dp)
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 40.dp),
            ) {
                Header(uptimeSeconds = snapshot?.uptimeSeconds ?: 0)
                Spacer(Modifier.height(28.dp))
                when {
                    snapshot != null -> {
                        StatsRow(snapshot!!)
                        Spacer(Modifier.height(22.dp))
                        PeerTable(snapshot!!.peers)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Updates every 2 seconds.",
                            color = Muted,
                            fontSize = 13.sp,
                        )
                    }
                    error != null -> {
                        Text(error!!, color = AmberInk)
                    }
                    else -> {
                        Text("Loading…", color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(uptimeSeconds: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column {
            Text(
                text = buildAnnotatedString {
                    append("pi")
                    withStyle(SpanStyle(color = AmberBrand)) { append("pi") }
                },
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.05 * 16).sp,
                color = Ink,
                lineHeight = 38.sp,
            )
            Text("Discovery", color = Muted, fontSize = 15.sp)
        }
        Row(
            modifier = Modifier
                .background(Card, RoundedCornerShape(999.dp))
                .border(1.dp, Line, RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(Ok, CircleShape),
            )
            Text("Status: up", color = Ink, fontSize = 14.sp)
            Text("· ${formatUptime(uptimeSeconds)}", color = Muted, fontSize = 14.sp)
        }
    }
}

@Composable
private fun StatsRow(snapshot: DashboardSnapshot) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard(snapshot.livePeers.toString(), "Live peers", Modifier.weight(1f))
        StatCard(snapshot.discoverablePeers.toString(), "Discoverable", Modifier.weight(1f))
        StatCard(snapshot.privatePeers.toString(), "Private", Modifier.weight(1f))
        StatCard(snapshot.heartbeatsAccepted.toString(), "Heartbeats accepted", Modifier.weight(1f))
        StatCard(snapshot.peersEvicted.toString(), "Peers evicted", Modifier.weight(1f))
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Card, RoundedCornerShape(16.dp))
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            value,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.04 * 16).sp,
            color = Ink,
        )
        Text(label, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun PeerTable(peers: List<DashboardPeerRow>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Card, RoundedCornerShape(18.dp))
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .horizontalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HeaderCell("Username", 140.dp)
            HeaderCell("IP", 130.dp)
            HeaderCell("QUIC port", 90.dp)
            HeaderCell("Visibility", 120.dp)
            HeaderCell("Last seen", 190.dp)
            HeaderCell("Public key", 160.dp)
            HeaderCell("Public key hash", 160.dp)
        }
        PeerDivider()
        if (peers.isEmpty()) {
            Text(
                "No live peers",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(36.dp),
                textAlign = TextAlign.Center,
                color = Muted,
            )
        } else {
            peers.forEachIndexed { index, peer ->
                PeerRow(peer)
                if (index != peers.lastIndex) {
                    PeerDivider()
                }
            }
        }
    }
}

@Composable
private fun PeerDivider() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(Line))
}

@Composable
private fun HeaderCell(label: String, width: Dp) {
    Text(
        label.uppercase(),
        modifier = Modifier.widthIn(min = width),
        color = Muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.06.sp,
    )
}

@Composable
private fun PeerRow(peer: DashboardPeerRow) {
    val discoverable = peer.visibility.equals("DISCOVERABLE", ignoreCase = true)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "@${peer.username}",
            modifier = Modifier.widthIn(min = 140.dp),
            fontWeight = FontWeight.SemiBold,
            color = Ink,
        )
        Mono(peer.ip, 130.dp)
        Mono(peer.port.toString(), 90.dp)
        VisibilityBadge(discoverable, 120.dp)
        Mono(formatLastSeen(peer.lastSeenAt), 190.dp)
        Mono(shorten(peer.publicKey), 160.dp)
        Mono(shorten(peer.publicKeyHash), 160.dp)
    }
}

@Composable
private fun VisibilityBadge(discoverable: Boolean, width: Dp) {
    val bg = if (discoverable) CyanWash else AmberWash
    val fg = if (discoverable) CyanInk else AmberInk
    val label = if (discoverable) "Discoverable" else "Private"
    Box(modifier = Modifier.widthIn(min = width)) {
        Text(
            label,
            modifier = Modifier
                .background(bg, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 3.dp),
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun Mono(text: String, width: Dp) {
    Text(
        text,
        modifier = Modifier.widthIn(min = width),
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        color = Ink,
        maxLines = 1,
    )
}

internal fun formatUptime(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val remainder = safe % 60
    return "${hours}h ${minutes}m ${remainder}s"
}

internal fun formatLastSeen(iso: String): String {
    // Expect Instant.toString() like 2026-10-06T03:04:05Z
    val normalized = iso.removeSuffix("Z")
    val parts = normalized.split('T')
    if (parts.size != 2) return iso
    val time = parts[1].substringBefore('.').ifEmpty { parts[1] }
    return "${parts[0]} $time UTC"
}

internal fun shorten(value: String): String {
    if (value.length <= 16) return value
    return value.take(8) + "…" + value.takeLast(4)
}
