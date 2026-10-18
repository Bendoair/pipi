package pipi.server.dashboard

import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import pipi.server.presence.PresenceSnapshot
import pipi.server.presence.StoredPeer
import pipi.shared.discovery.PeerVisibility

fun renderDashboard(snapshot: PresenceSnapshot, startedAt: Instant): String {
    val live = snapshot.peers.size
    val discoverable = snapshot.peers.count { it.visibility == PeerVisibility.DISCOVERABLE }
    val privatePeers = snapshot.peers.count { it.visibility == PeerVisibility.PRIVATE }
    val rows = if (snapshot.peers.isEmpty()) {
        """<tr class="empty"><td colspan="7">No live peers</td></tr>"""
    } else {
        snapshot.peers.joinToString(separator = "\n") { peer -> peerRow(peer) }
    }
    val uptime = formatUptime(Duration.between(startedAt, snapshot.now))
    return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width, initial-scale=1">
          <meta http-equiv="refresh" content="5">
          <title>pipi discovery</title>
          <style>
            :root {
              color-scheme: light;
              --bg: #f3efe6;
              --card: #fffcf7;
              --ink: #1c1915;
              --muted: #6d6458;
              --line: #e4dccf;
              --amber: #ffb300;
              --amber-ink: #7a4e00;
              --amber-wash: #fff3d1;
              --cyan-ink: #0b6778;
              --cyan-wash: #e5f8fc;
              --ok: #1f8a4c;
            }
            * { box-sizing: border-box; }
            body {
              margin: 0;
              min-height: 100vh;
              font-family: ui-sans-serif, system-ui, sans-serif;
              background:
                radial-gradient(900px 420px at 0% -10%, rgba(255, 179, 0, 0.28), transparent 60%),
                var(--bg);
              color: var(--ink);
            }
            .wrap { max-width: 1080px; margin: 0 auto; padding: 40px 24px 56px; }
            header {
              display: flex;
              justify-content: space-between;
              align-items: flex-end;
              gap: 24px;
              margin-bottom: 28px;
            }
            .brand { margin: 0; font-size: 2.4rem; letter-spacing: -0.05em; line-height: 1; }
            .brand span { color: #c48400; }
            .sub { margin: 8px 0 0; color: var(--muted); }
            .status {
              display: flex;
              align-items: center;
              gap: 10px;
              margin: 0;
              padding: 10px 14px;
              background: var(--card);
              border: 1px solid var(--line);
              border-radius: 999px;
              box-shadow: 0 1px 0 rgba(28, 25, 21, 0.04);
            }
            .dot {
              width: 9px;
              height: 9px;
              border-radius: 50%;
              background: var(--ok);
              box-shadow: 0 0 0 4px rgba(31, 138, 76, 0.15);
            }
            .uptime { color: var(--muted); }
            .stats {
              display: flex;
              flex-wrap: wrap;
              gap: 12px;
              margin: 0 0 22px;
              padding: 0;
              list-style: none;
            }
            .stat {
              flex: 1 1 150px;
              background: var(--card);
              border: 1px solid var(--line);
              border-radius: 16px;
              padding: 16px 16px 14px;
            }
            .stat-value {
              display: block;
              font-size: 1.8rem;
              font-weight: 650;
              letter-spacing: -0.04em;
              font-variant-numeric: tabular-nums;
            }
            .stat-label { color: var(--muted); font-size: 0.82rem; }
            .panel {
              background: var(--card);
              border: 1px solid var(--line);
              border-radius: 18px;
              overflow: auto;
            }
            table { width: 100%; border-collapse: collapse; }
            th {
              text-align: left;
              font-size: 0.72rem;
              letter-spacing: 0.06em;
              text-transform: uppercase;
              color: var(--muted);
              font-weight: 650;
              padding: 14px 16px;
              border-bottom: 1px solid var(--line);
              white-space: nowrap;
            }
            td {
              padding: 14px 16px;
              border-bottom: 1px solid var(--line);
              vertical-align: middle;
            }
            tr:last-child td { border-bottom: 0; }
            tbody tr:hover td { background: rgba(255, 179, 0, 0.06); }
            .user { font-weight: 650; }
            .mono {
              font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
              font-size: 0.84rem;
              white-space: nowrap;
            }
            .badge {
              display: inline-block;
              border-radius: 999px;
              padding: 3px 10px;
              font-size: 0.75rem;
              font-weight: 650;
            }
            .badge-discoverable { background: var(--cyan-wash); color: var(--cyan-ink); }
            .badge-private { background: var(--amber-wash); color: var(--amber-ink); }
            .empty td { text-align: center; color: var(--muted); padding: 36px 16px; }
            .foot { margin: 14px 4px 0; color: var(--muted); font-size: 0.82rem; }
            @media (max-width: 860px) {
              header { flex-direction: column; align-items: flex-start; }
              .stat { flex: 1 1 calc(50% - 12px); max-width: calc(50% - 6px); }
              thead { display: none; }
              table, tbody, tr, td { display: block; width: 100%; }
              tr { padding: 6px 16px 12px; border-bottom: 1px solid var(--line); }
              tr:last-child { border-bottom: 0; }
              td {
                display: flex;
                justify-content: space-between;
                align-items: center;
                gap: 16px;
                border: 0;
                padding: 5px 0;
              }
              td::before {
                content: attr(data-label);
                color: var(--muted);
                font-size: 0.72rem;
                letter-spacing: 0.06em;
                text-transform: uppercase;
                font-weight: 650;
              }
              .mono { white-space: normal; text-align: right; }
              .empty td { display: block; text-align: center; }
              .empty td::before { content: none; }
            }
          </style>
        </head>
        <body>
          <main class="wrap">
            <header>
              <div>
                <h1 class="brand">pi<span>pi</span></h1>
                <p class="sub">Discovery</p>
              </div>
              <p class="status"><span class="dot"></span> Status: up <span class="uptime">· $uptime</span></p>
            </header>
            <ul class="stats">
              ${stat(live, "Live peers")}
              ${stat(discoverable, "Discoverable")}
              ${stat(privatePeers, "Private")}
              ${stat(snapshot.heartbeatsAccepted, "Heartbeats accepted")}
              ${stat(snapshot.peersEvicted, "Peers evicted")}
            </ul>
            <div class="panel">
              <table>
                <thead>
                  <tr>
                    <th>Username</th>
                    <th>IP</th>
                    <th>QUIC port</th>
                    <th>Visibility</th>
                    <th>Last seen</th>
                    <th>Public key</th>
                    <th>Public key hash</th>
                  </tr>
                </thead>
                <tbody>
                  $rows
                </tbody>
              </table>
            </div>
            <p class="foot">Refreshes every 5 seconds.</p>
          </main>
        </body>
        </html>
    """.trimIndent()
}

private fun stat(value: Int, label: String): String =
    """<li class="stat"><span class="stat-value">$value</span><span class="stat-label">$label</span></li>"""

private fun stat(value: Long, label: String): String =
    """<li class="stat"><span class="stat-value">$value</span><span class="stat-label">$label</span></li>"""

private fun peerRow(peer: StoredPeer): String {
    val visibilityClass = when (peer.visibility) {
        PeerVisibility.DISCOVERABLE -> "badge-discoverable"
        PeerVisibility.PRIVATE -> "badge-private"
    }
    val visibilityLabel = when (peer.visibility) {
        PeerVisibility.DISCOVERABLE -> "Discoverable"
        PeerVisibility.PRIVATE -> "Private"
    }
    return """
        <tr>
          <td class="user" data-label="Username">@${escape(peer.username)}</td>
          <td class="mono" data-label="IP">${escape(peer.ip)}</td>
          <td class="mono" data-label="Port">${peer.port}</td>
          <td data-label="Visibility"><span class="badge $visibilityClass">${escape(visibilityLabel)}</span></td>
          <td class="mono" data-label="Last seen" title="${escape(peer.lastSeenAt.toString())}">${escape(formatLastSeen(peer.lastSeenAt))}</td>
          <td class="mono" data-label="Public key" title="${escape(peer.publicKey)}">${escape(shorten(peer.publicKey))}</td>
          <td class="mono" data-label="Key hash" title="${escape(peer.publicKeyHash)}">${escape(shorten(peer.publicKeyHash))}</td>
        </tr>
    """.trimIndent()
}

private val LAST_SEEN: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC)

private fun formatLastSeen(instant: Instant): String = LAST_SEEN.format(instant)

private fun formatUptime(duration: Duration): String {
    val seconds = duration.seconds.coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return "${hours}h ${minutes}m ${remainder}s"
}

private fun shorten(value: String): String {
    if (value.length <= 16) return value
    return value.take(8) + "…" + value.takeLast(4)
}

private fun escape(value: String): String = buildString(value.length) {
    value.forEach { char ->
        when (char) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            else -> append(char)
        }
    }
}
