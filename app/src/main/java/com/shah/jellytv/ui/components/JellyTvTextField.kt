package com.shah.jellytv.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp
import com.shah.jellytv.ui.theme.JellyTvColors

@Composable
fun JellyTvTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onFocusChange: ((Boolean) -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { hint -> { Text(hint) } },
        singleLine = true,
        visualTransformation = visualTransformation,
        textStyle = TextStyle(
            color = JellyTvColors.TextPrimary,
            fontSize = 18.sp,
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = JellyTvColors.TextPrimary,
            unfocusedTextColor = JellyTvColors.TextPrimary,
            focusedContainerColor = JellyTvColors.Surface,
            unfocusedContainerColor = JellyTvColors.Surface,
            focusedBorderColor = JellyTvColors.Accent,
            unfocusedBorderColor = JellyTvColors.SurfaceVariant,
            focusedLabelColor = JellyTvColors.Accent,
            unfocusedLabelColor = JellyTvColors.TextSecondary,
            focusedPlaceholderColor = JellyTvColors.TextSecondary,
            unfocusedPlaceholderColor = JellyTvColors.TextSecondary,
            cursorColor = JellyTvColors.Accent,
        ),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = modifier
            .onFocusChanged { state -> onFocusChange?.invoke(state.isFocused) }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
                    Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up)
                    else -> false
                }
            },
    )
}
