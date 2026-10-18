package pipi.android.ui.common

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import pipi.android.ui.theme.PipiPrimary
import pipi.android.ui.theme.PipiSecondary

private val FieldShape = RoundedCornerShape(12.dp)
private val PlaceholderGrey = Color(0xFF94A3B8)

/**
 * Outlined text field with the label always floated top-left (including empty + unfocused).
 * Use [placeholder] for gray helper text when [value] is empty (e.g. auto defaults).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PipiOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    onDone: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PipiPrimary,
        unfocusedBorderColor = PipiSecondary,
        focusedLabelColor = PipiPrimary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
        cursorColor = PipiPrimary,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedPlaceholderColor = PlaceholderGrey,
        unfocusedPlaceholderColor = PlaceholderGrey,
    )
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        color = MaterialTheme.colorScheme.onSurface,
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        singleLine = singleLine,
        textStyle = textStyle,
        cursorBrush = SolidColor(PipiPrimary),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(
            onDone = { onDone?.invoke() },
        ),
        decorationBox = { innerTextField ->
            // Non-empty decoration value keeps the label floated when the real value is blank.
            OutlinedTextFieldDefaults.DecorationBox(
                value = value.ifEmpty { " " },
                innerTextField = {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (value.isEmpty() && !placeholder.isNullOrEmpty()) {
                            Text(
                                text = placeholder,
                                style = textStyle.copy(color = PlaceholderGrey),
                            )
                        }
                        innerTextField()
                    }
                },
                enabled = true,
                singleLine = singleLine,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                label = { Text(label) },
                colors = colors,
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = false,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = FieldShape,
                    )
                },
            )
        },
    )
}
