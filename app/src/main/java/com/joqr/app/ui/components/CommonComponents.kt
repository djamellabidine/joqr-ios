// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.joqr.app.R
import com.joqr.app.domain.model.ColorHex
import com.joqr.app.domain.model.ScannabilityReport
import com.joqr.app.ui.theme.GlassDark
import com.joqr.app.ui.theme.GlassLight
import kotlin.math.roundToInt

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) GlassDark else Color.White,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.16f else 0.10f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (elevated) 4.dp else 0.dp),
        content = content
    )
}

private fun Color.luminance(): Float = (0.299f * red + 0.587f * green + 0.114f * blue)

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier.padding(top = 12.dp, bottom = 6.dp))
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    displayValue: String,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(displayValue, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange, steps = steps)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoiceRow(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    if (label.isNotBlank()) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        options.forEach { (id, text) ->
            FilterChip(
                selected = selected == id,
                onClick = { onSelect(id) },
                label = { Text(text) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            )
        }
    }
}

@Composable
fun ColorField(label: String, color: Long, modifier: Modifier = Modifier, onColorChange: (Long) -> Unit) {
    var text by remember { mutableStateOf(ColorHex.formatArgb(color)) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(color) {
        if (ColorHex.parseArgb(text) != color) {
            text = ColorHex.formatArgb(color)
        }
    }

    val parsedInput = ColorHex.parseArgb(text)
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            val sanitized = input.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(9)
            text = sanitized
            ColorHex.parseArgb(sanitized)?.let(onColorChange)
        },
        label = { Text(label) },
        placeholder = { Text("FF0F172A") },
        singleLine = true,
        isError = parsedInput == null,
        supportingText = if (parsedInput == null) {
            { Text("Use 6 or 8 hex digits (RRGGBB or AARRGGBB)") }
        } else null,
        leadingIcon = {
            CheckerboardColorSwatch(
                color = color,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .clickable { showPicker = true }
            )
        },
        trailingIcon = {
            IconButton(onClick = { showPicker = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = "Pick color")
            }
        },
        modifier = modifier.fillMaxWidth()
    )

    if (showPicker) {
        ColorPickerDialog(
            title = label,
            initialColor = color,
            onDismiss = { showPicker = false },
            onConfirm = { picked ->
                onColorChange(picked)
                text = ColorHex.formatArgb(picked)
                showPicker = false
            }
        )
    }
}

@Composable
private fun CheckerboardColorSwatch(color: Long, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cells = 4
        val cellW = size.width / cells
        val cellH = size.height / cells
        for (r in 0 until cells) {
            for (c in 0 until cells) {
                val light = (r + c) % 2 == 0
                drawRect(
                    color = if (light) Color(0xFFE2E8F0) else Color(0xFFCBD5E1),
                    topLeft = Offset(c * cellW, r * cellH),
                    size = Size(cellW + 0.5f, cellH + 0.5f)
                )
            }
        }
        drawRect(color = Color(color))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPickerDialog(
    title: String,
    initialColor: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var red by remember(initialColor) { mutableFloatStateOf(((initialColor shr 16) and 0xFF).toFloat()) }
    var green by remember(initialColor) { mutableFloatStateOf(((initialColor shr 8) and 0xFF).toFloat()) }
    var blue by remember(initialColor) { mutableFloatStateOf((initialColor and 0xFF).toFloat()) }
    var alpha by remember(initialColor) { mutableFloatStateOf(((initialColor shr 24) and 0xFF).toFloat()) }

    val currentColor = (alpha.roundToInt().toLong() shl 24) or
        (red.roundToInt().toLong() shl 16) or
        (green.roundToInt().toLong() shl 8) or
        blue.roundToInt().toLong()

    var hexText by remember(initialColor) { mutableStateOf(ColorHex.formatArgb(initialColor)) }
    LaunchedEffect(currentColor) {
        if (ColorHex.parseArgb(hexText) != currentColor) {
            hexText = ColorHex.formatArgb(currentColor)
        }
    }

    fun applyColor(argb: Long) {
        alpha = ((argb shr 24) and 0xFF).toFloat()
        red = ((argb shr 16) and 0xFF).toFloat()
        green = ((argb shr 8) and 0xFF).toFloat()
        blue = (argb and 0xFF).toFloat()
    }

    val palette = listOf(
        0xFF0F172AL, 0xFF000000L, 0xFFFFFFFFL, 0xFFF8FAFFL,
        0xFF4F46E5L, 0xFF06B6D4L, 0xFF22D3EEL, 0xFFA855F7L,
        0xFF10B981L, 0xFF059669L, 0xFF166534L, 0xFFF59E0BL,
        0xFFDB2777L, 0xFFBE123CL, 0xFFF97316L, 0xFF090D1AL
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 1) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CheckerboardColorSwatch(
                        color = currentColor,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(9)
                            hexText = clean
                            ColorHex.parseArgb(clean)?.let(::applyColor)
                        },
                        label = { Text("ARGB / Hex") },
                        prefix = { Text("#") },
                        singleLine = true,
                        isError = ColorHex.parseArgb(hexText) == null,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    palette.forEach { swatch ->
                        CheckerboardColorSwatch(
                            color = swatch,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (swatch == currentColor) 2.5.dp else 1.dp,
                                    color = if (swatch == currentColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { applyColor(swatch) }
                        )
                    }
                }
                ChannelSlider("Red", red) { red = it }
                ChannelSlider("Green", green) { green = it }
                ChannelSlider("Blue", blue) { blue = it }
                ChannelSlider("Alpha", alpha) { alpha = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(currentColor) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ChannelSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value.roundToInt().toString(), style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = value, onValueChange = onChange, valueRange = 0f..255f)
    }
}

@Composable
fun ScanStatusBadge(report: ScannabilityReport, modifier: Modifier = Modifier) {
    val ok = report.scannable
    val label = if (ok) stringResource(R.string.scannable) else stringResource(R.string.risky)
    var showDetail by remember { mutableStateOf(false) }
    val bgColor by animateColorAsState(
        targetValue = if (ok) Color(0xFF067647) else Color(0xFFB42318),
        animationSpec = spring(),
        label = "badge-color"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !ok && !report.reason.isNullOrBlank()) { showDetail = true }
            .semantics { contentDescription = if (ok) label else "$label: ${report.reason.orEmpty()}" },
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        contentColor = Color.White,
        shadowElevation = 4.dp
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.size(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }

    if (showDetail) {
        AlertDialog(
            onDismissRequest = { showDetail = false },
            title = { Text("Scannability warning") },
            text = { Text(report.reason ?: "This QR code may not scan reliably.") },
            confirmButton = {
                TextButton(onClick = { showDetail = false }) { Text("OK") }
            }
        )
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.height(52.dp), shape = RoundedCornerShape(16.dp)) {
        Text(text)
    }
}

@Composable
fun AnimatedHint(visible: Boolean, text: String) {
    AnimatedVisibility(visible) {
        Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

fun composeColorToLong(color: Color): Long = (color.toArgb().toLong() and 0xFFFFFFFFL)
