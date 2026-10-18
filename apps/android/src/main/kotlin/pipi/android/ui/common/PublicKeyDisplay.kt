package pipi.android.ui.common

/** Shorten a hex SHA-256 for display; protocol still uses the full hash. */
fun shortenPublicKeyHash(hash: String): String {
    if (hash.length <= 16) return hash
    return "${hash.take(8)}…${hash.takeLast(8)}"
}

/**
 * Format a `username#publicKeyHash` token for UI preview.
 * Returns null when the token has no `#` separator.
 */
fun formatDirectAddPreview(token: String): String? {
    val trimmed = token.trim()
    val separator = trimmed.indexOf('#')
    if (separator < 0) return null
    val username = trimmed.substring(0, separator).trim()
    val hash = trimmed.substring(separator + 1).trim()
    if (username.isEmpty() || hash.isEmpty()) return null
    return "$username # ${shortenPublicKeyHash(hash)}"
}
