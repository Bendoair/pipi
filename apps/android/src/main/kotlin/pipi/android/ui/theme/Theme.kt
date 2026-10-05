package pipi.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PipiDarkColorScheme = darkColorScheme(
    primary = PipiPrimary,
    onPrimary = PipiOnAccent,
    secondary = PipiSecondary,
    onSecondary = PipiOnNeutral,
    tertiary = PipiTertiary,
    onTertiary = PipiOnAccent,
    background = PipiNeutral,
    onBackground = PipiOnNeutral,
    surface = PipiNeutral,
    onSurface = PipiOnNeutral,
    surfaceVariant = PipiNeutral,
    onSurfaceVariant = PipiOnNeutral,
    surfaceContainerLowest = PipiNeutral,
    surfaceContainerLow = PipiNeutral,
    surfaceContainer = PipiNeutral,
    surfaceContainerHigh = PipiNeutral,
    surfaceContainerHighest = PipiNeutral,
    outline = PipiSecondary,
    outlineVariant = PipiSecondary,
)

@Composable
fun PipiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PipiDarkColorScheme,
        typography = PipiTypography,
        content = content,
    )
}
