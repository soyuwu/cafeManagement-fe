package com.se114.cafe.feature.auth

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.se114.cafe.R
import com.se114.cafe.ui.theme.CafeRole
import com.se114.cafe.ui.theme.CafeTheme

@Composable
internal fun AuthForm(
    title: String,
    submitLabel: String,
    prompt: String,
    link: String,
    onSwitch: () -> Unit,
    onSubmit: () -> Unit,
    showBack: Boolean = false,
    fields: @Composable () -> Unit
) {
    CafeTheme(CafeRole.Customer) {
        val colors = MaterialTheme.colorScheme
        val focus = LocalFocusManager.current
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            Column(
                Modifier.imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AuthHeader(if (showBack) onSwitch else null)
                    Spacer(Modifier.height(24.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, colors.outline),
                        color = colors.surface
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(title, style = MaterialTheme.typography.headlineSmall)
                            fields()
                            AuthButton(submitLabel) {
                                focus.clearFocus()
                                onSubmit()
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.Center,
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(prompt, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        TextButton(onClick = onSwitch, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(link, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthHeader(onBack: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).size(48.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Quay lại đăng nhập")
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.LocalCafe, null,
                Modifier.size(72.dp).background(colors.secondaryContainer, CircleShape).padding(16.dp),
                tint = colors.primary
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
internal fun AuthTextField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    hint: String,
    icon: ImageVector,
    keyboard: KeyboardType = KeyboardType.Text,
    transformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    onDone: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focus = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().border(
                1.dp, if (focused) colors.primary else colors.outline, MaterialTheme.shapes.medium
            ).semantics { contentDescription = label },
            interactionSource = interaction,
            shape = MaterialTheme.shapes.medium,
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = { Text(hint, style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(icon, null) },
            trailingIcon = trailingIcon,
            singleLine = true,
            visualTransformation = transformation,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboard,
                imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = {
                focus.clearFocus()
                onDone?.invoke()
            })
        )
    }
}

@Composable
internal fun PasswordTextField(value: String, onChange: (String) -> Unit, onSubmit: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    AuthTextField(
        value, onChange, "Mật khẩu", "Nhập mật khẩu", Icons.Outlined.Lock,
        keyboard = KeyboardType.Password,
        transformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }, modifier = Modifier.size(48.dp)) {
                Icon(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    if (visible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                )
            }
        },
        onDone = onSubmit
    )
}

@Composable
private fun AuthButton(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = MaterialTheme.shapes.medium,
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(containerColor = if (pressed) colors.secondary else colors.primary),
        elevation = null
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
