// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.create

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.joqr.app.R
import com.joqr.app.data.qr.ExportFormat
import com.joqr.app.data.qr.LogoPresets
import com.joqr.app.data.qr.persistLogoUri
import com.joqr.app.domain.model.DuotonePalettes
import com.joqr.app.domain.model.ErrorCorrection
import com.joqr.app.domain.model.EyeStyle
import com.joqr.app.domain.model.FrameConfig
import com.joqr.app.domain.model.FrameStyle
import com.joqr.app.domain.model.GradientType
import com.joqr.app.domain.model.LogoBackgroundMode
import com.joqr.app.domain.model.LogoShape
import com.joqr.app.domain.model.ModuleShape
import com.joqr.app.domain.model.QrStyle
import com.joqr.app.ui.components.ChoiceRow
import com.joqr.app.ui.components.ColorField
import com.joqr.app.ui.components.LabeledSlider
import com.joqr.app.ui.components.SectionTitle
import java.io.File
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ShapeTab(style: QrStyle, onStyle: (QrStyle) -> Unit) {
    SectionTitle(stringResource(R.string.module_shape_title))
    FeatureExplainerBanner(
        icon = Icons.Rounded.GridView,
        title = style.moduleShape.label,
        description = "${stringResource(R.string.module_shape_desc)} — ${style.moduleShape.description}"
    )
    Spacer(Modifier.height(10.dp))
    ModuleShapeGrid(
        selected = style.moduleShape,
        onSelect = { onStyle(style.copy(moduleShape = it)) }
    )

    Spacer(Modifier.height(8.dp))
    SectionTitle(stringResource(R.string.finder_eyes_title))
    FeatureExplainerBanner(
        icon = Icons.Rounded.CenterFocusStrong,
        title = style.eyeStyle.label,
        description = "${stringResource(R.string.finder_eyes_desc)} — ${style.eyeStyle.description}"
    )
    Spacer(Modifier.height(10.dp))
    FinderEyeGrid(
        selected = style.eyeStyle,
        onSelect = { onStyle(style.copy(eyeStyle = it)) }
    )

    Spacer(Modifier.height(10.dp))
    ColorField("Outer eye color (ARGB hex)", style.eyeOuterColor ?: style.foregroundColor) {
        onStyle(style.copy(eyeOuterColor = it))
    }
    Spacer(Modifier.height(8.dp))
    ColorField("Inner eye color (ARGB hex)", style.eyeInnerColor ?: style.foregroundColor) {
        onStyle(style.copy(eyeInnerColor = it))
    }
    if (style.eyeOuterColor != null || style.eyeInnerColor != null) {
        TextButton(onClick = { onStyle(style.copy(eyeOuterColor = null, eyeInnerColor = null)) }) {
            Text("Reset eye colors to match modules")
        }
    }
    LabeledSlider("Quiet zone (modules)", style.quietZone.toFloat(), 0f..12f, 11, "${style.quietZone}") {
        onStyle(style.copy(quietZone = it.toInt()))
    }
    LabeledSlider("Preview size", style.sizeDp.toFloat(), 200f..420f, 0, "${style.sizeDp} dp") {
        onStyle(style.copy(sizeDp = it.toInt()))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Elevated card preview", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = style.elevatedPreview, onCheckedChange = { onStyle(style.copy(elevatedPreview = it)) })
    }
    SectionTitle("Error correction")
    ChoiceRow("", ErrorCorrection.entries.map { it.name to it.label }, style.errorCorrection.name) { id ->
        onStyle(style.copy(errorCorrection = ErrorCorrection.valueOf(id)))
    }
    if (style.logo.enabled && style.logo.autoRaiseErrorCorrection) {
        Text("Raised to H while a logo is applied for reliable scanning.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun FeatureExplainerBanner(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ModuleShapeGrid(selected: ModuleShape, onSelect: (ModuleShape) -> Unit) {
    val shapes = ModuleShape.entries
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shapes.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { shape ->
                    val isSelected = shape == selected
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                            .clickable { onSelect(shape) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                ModuleShapeIcon(
                                    shape = shape,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    shape.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    shape.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FinderEyeGrid(selected: EyeStyle, onSelect: (EyeStyle) -> Unit) {
    val eyes = EyeStyle.entries
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        eyes.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { eye ->
                    val isSelected = eye == selected
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                            .clickable { onSelect(eye) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                FinderEyeIcon(
                                    eyeStyle = eye,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    eye.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    eye.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ModuleShapeIcon(shape: ModuleShape, tint: Color, modifier: Modifier = Modifier) {
    // 3x3 micro-pattern showcasing isolated + connected neighbor cells
    val pattern = remember {
        listOf(
            true, true, false,
            true, false, true,
            false, true, true
        )
    }
    Canvas(modifier = modifier) {
        val cell = size.minDimension / 3f
        fun active(c: Int, r: Int): Boolean =
            c in 0..2 && r in 0..2 && pattern[r * 3 + c]

        for (r in 0..2) {
            for (c in 0..2) {
                if (!active(c, r)) continue
                val left = c * cell
                val top = r * cell
                when (shape) {
                    ModuleShape.SQUARE -> drawRect(
                        color = tint,
                        topLeft = Offset(left + cell * 0.06f, top + cell * 0.06f),
                        size = Size(cell * 0.88f, cell * 0.88f)
                    )
                    ModuleShape.ROUNDED -> drawRoundRect(
                        color = tint,
                        topLeft = Offset(left + cell * 0.05f, top + cell * 0.05f),
                        size = Size(cell * 0.90f, cell * 0.90f),
                        cornerRadius = CornerRadius(cell * 0.30f)
                    )
                    ModuleShape.DOTS -> drawCircle(
                        color = tint,
                        center = Offset(left + cell / 2f, top + cell / 2f),
                        radius = cell * 0.44f
                    )
                    ModuleShape.MICRO_DOTS -> drawCircle(
                        color = tint,
                        center = Offset(left + cell / 2f, top + cell / 2f),
                        radius = cell * 0.32f
                    )
                    ModuleShape.DIAMOND -> {
                        val p = Path().apply {
                            moveTo(left + cell / 2f, top + cell * 0.05f)
                            lineTo(left + cell * 0.95f, top + cell / 2f)
                            lineTo(left + cell / 2f, top + cell * 0.95f)
                            lineTo(left + cell * 0.05f, top + cell / 2f)
                            close()
                        }
                        drawPath(p, color = tint)
                    }
                    ModuleShape.CLASSY -> drawRoundRect(
                        color = tint,
                        topLeft = Offset(left + cell * 0.10f, top + cell * 0.10f),
                        size = Size(cell * 0.80f, cell * 0.80f),
                        cornerRadius = CornerRadius(cell * 0.22f)
                    )
                    ModuleShape.LIQUID -> {
                        val up = active(c, r - 1)
                        val down = active(c, r + 1)
                        val lft = active(c - 1, r)
                        val rgt = active(c + 1, r)
                        val rad = cell * 0.45f
                        val bleed = cell * 0.02f
                        val rr = RoundRect(
                            rect = Rect(
                                left - if (lft) bleed else 0f,
                                top - if (up) bleed else 0f,
                                left + cell + if (rgt) bleed else 0f,
                                top + cell + if (down) bleed else 0f
                            ),
                            topLeft = CornerRadius(if (up || lft) 0f else rad),
                            topRight = CornerRadius(if (up || rgt) 0f else rad),
                            bottomRight = CornerRadius(if (down || rgt) 0f else rad),
                            bottomLeft = CornerRadius(if (down || lft) 0f else rad)
                        )
                        drawPath(Path().apply { addRoundRect(rr) }, color = tint)
                    }
                }
            }
        }
    }
}

@Composable
private fun FinderEyeIcon(eyeStyle: EyeStyle, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 7f
        val outer = Rect(0f, 0f, 7 * s, 7 * s)
        val hole = Rect(s, s, 6 * s, 6 * s)
        val inner = Rect(2 * s, 2 * s, 5 * s, 5 * s)
        val ring = Path().apply { fillType = PathFillType.EvenOdd }
        val dot = Path()

        when (eyeStyle) {
            EyeStyle.SQUARE -> {
                ring.addRect(outer); ring.addRect(hole); dot.addRect(inner)
            }
            EyeStyle.ROUNDED -> {
                ring.addRoundRect(RoundRect(outer, CornerRadius(1.8f * s)))
                ring.addRoundRect(RoundRect(hole, CornerRadius(1.1f * s)))
                dot.addRoundRect(RoundRect(inner, CornerRadius(0.8f * s)))
            }
            EyeStyle.SQUIRCLE -> {
                ring.addRoundRect(RoundRect(outer, CornerRadius(2.55f * s)))
                ring.addRoundRect(RoundRect(hole, CornerRadius(1.7f * s)))
                dot.addRoundRect(RoundRect(inner, CornerRadius(1.05f * s)))
            }
            EyeStyle.CIRCLE -> {
                ring.addOval(outer); ring.addOval(hole); dot.addOval(inner)
            }
            EyeStyle.LEAF -> {
                ring.addRoundRect(RoundRect(outer, CornerRadius(2.8f * s), CornerRadius(0.4f * s), CornerRadius(2.8f * s), CornerRadius(0.4f * s)))
                ring.addRoundRect(RoundRect(hole, CornerRadius(1.9f * s), CornerRadius(0.25f * s), CornerRadius(1.9f * s), CornerRadius(0.25f * s)))
                dot.addRoundRect(RoundRect(inner, CornerRadius(1.2f * s), CornerRadius(0.2f * s), CornerRadius(1.2f * s), CornerRadius(0.2f * s)))
            }
            EyeStyle.DOT_RING -> {
                ring.addRoundRect(RoundRect(outer, CornerRadius(2.1f * s)))
                ring.addRoundRect(RoundRect(hole, CornerRadius(1.4f * s)))
                val cx = 3.5f * s
                val r = 1.45f * s
                dot.addOval(Rect(cx - r, cx - r, cx + r, cx + r))
            }
        }
        drawPath(ring, color = tint)
        drawPath(dot, color = tint)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorTab(style: QrStyle, onStyle: (QrStyle) -> Unit) {
    SectionTitle("Modules & background")
    ColorField("Module color (ARGB hex)", style.foregroundColor) { onStyle(style.copy(foregroundColor = it)) }
    Spacer(Modifier.height(8.dp))
    ColorField("Background color (ARGB hex)", style.backgroundColor) { onStyle(style.copy(backgroundColor = it)) }
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Transparent background", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = style.transparentBackground, onCheckedChange = { onStyle(style.copy(transparentBackground = it)) })
    }

    Spacer(Modifier.height(8.dp))
    SectionTitle(stringResource(R.string.finder_eyes_title))
    ColorField("Outer eye color (ARGB hex)", style.eyeOuterColor ?: style.foregroundColor) {
        onStyle(style.copy(eyeOuterColor = it))
    }
    Spacer(Modifier.height(8.dp))
    ColorField("Inner eye color (ARGB hex)", style.eyeInnerColor ?: style.foregroundColor) {
        onStyle(style.copy(eyeInnerColor = it))
    }
    if (style.eyeOuterColor != null || style.eyeInnerColor != null) {
        TextButton(onClick = { onStyle(style.copy(eyeOuterColor = null, eyeInnerColor = null)) }) {
            Text("Reset eye colors to match modules")
        }
    }

    SectionTitle(stringResource(R.string.gradient_style_title))
    FeatureExplainerBanner(
        icon = Icons.Rounded.Gradient,
        title = style.foregroundGradient.type.label,
        description = "${stringResource(R.string.gradient_style_desc)} — ${style.foregroundGradient.type.description}"
    )
    Spacer(Modifier.height(10.dp))
    GradientTypeGrid(
        selected = style.foregroundGradient.type,
        style = style,
        onSelect = { type ->
            onStyle(style.copy(foregroundGradient = style.foregroundGradient.copy(type = type)))
        }
    )
    if (style.foregroundGradient.type != GradientType.NONE) {
        Spacer(Modifier.height(10.dp))
        ColorField("Gradient start", style.foregroundGradient.startColor) {
            onStyle(style.copy(foregroundGradient = style.foregroundGradient.copy(startColor = it)))
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("3-stop middle color", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = style.foregroundGradient.midColor != null,
                onCheckedChange = { enabled ->
                    onStyle(
                        style.copy(
                            foregroundGradient = style.foregroundGradient.copy(
                                midColor = if (enabled) 0xFF6366F1L else null
                            )
                        )
                    )
                }
            )
        }
        if (style.foregroundGradient.midColor != null) {
            ColorField("Gradient middle", style.foregroundGradient.midColor!!) {
                onStyle(style.copy(foregroundGradient = style.foregroundGradient.copy(midColor = it)))
            }
            Spacer(Modifier.height(8.dp))
        }
        ColorField("Gradient end", style.foregroundGradient.endColor) {
            onStyle(style.copy(foregroundGradient = style.foregroundGradient.copy(endColor = it)))
        }
        if (style.foregroundGradient.type == GradientType.LINEAR) {
            LabeledSlider("Angle", style.foregroundGradient.angleDegrees, 0f..360f, 0, "${style.foregroundGradient.angleDegrees.toInt()}°") {
                onStyle(style.copy(foregroundGradient = style.foregroundGradient.copy(angleDegrees = it)))
            }
        }
    }
    SectionTitle("Duotone palettes")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DuotonePalettes.all.forEach { pal ->
            val selected = style.foregroundGradient.type == GradientType.NONE &&
                style.foregroundColor == pal.foreground &&
                style.backgroundColor == pal.background &&
                !style.transparentBackground
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                ),
                modifier = Modifier.clickable {
                    onStyle(
                        style.copy(
                            foregroundColor = pal.foreground,
                            backgroundColor = pal.background,
                            eyeOuterColor = pal.eyeAccent,
                            eyeInnerColor = null,
                            transparentBackground = false,
                            foregroundGradient = style.foregroundGradient.copy(type = GradientType.NONE)
                        )
                    )
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(pal.foreground))
                            .border(2.5.dp, Color(pal.background), CircleShape)
                    )
                    Text(pal.name, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun GradientTypeGrid(
    selected: GradientType,
    style: QrStyle,
    onSelect: (GradientType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GradientType.entries.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { type ->
                    val isSelected = type == selected
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                            .clickable { onSelect(type) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                GradientTypeIcon(
                                    type = type,
                                    solidColor = Color(style.foregroundColor),
                                    startColor = Color(style.foregroundGradient.startColor),
                                    midColor = style.foregroundGradient.midColor?.let { Color(it) },
                                    endColor = Color(style.foregroundGradient.endColor),
                                    angleDegrees = style.foregroundGradient.angleDegrees,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    type.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    type.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GradientTypeIcon(
    type: GradientType,
    solidColor: Color,
    startColor: Color,
    midColor: Color?,
    endColor: Color,
    angleDegrees: Float,
    modifier: Modifier = Modifier
) {
    val stops = remember(startColor, midColor, endColor) {
        listOfNotNull(startColor, midColor, endColor)
    }
    Canvas(modifier = modifier) {
        val corner = CornerRadius(size.minDimension * 0.24f)
        val cx = size.width / 2f
        val cy = size.height / 2f
        when (type) {
            GradientType.NONE -> {
                drawRoundRect(color = solidColor, cornerRadius = corner)
                val dot = size.minDimension * 0.14f
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = dot, center = Offset(cx, cy))
            }
            GradientType.LINEAR -> {
                val rad = Math.toRadians(angleDegrees.toDouble())
                val dx = (cos(rad) * cx).toFloat()
                val dy = (sin(rad) * cy).toFloat()
                drawRoundRect(
                    brush = Brush.linearGradient(stops, start = Offset(cx - dx, cy - dy), end = Offset(cx + dx, cy + dy)),
                    cornerRadius = corner
                )
                val arrow = size.minDimension * 0.26f
                drawLine(
                    color = Color.White.copy(alpha = 0.9f),
                    start = Offset(cx - (cos(rad) * arrow).toFloat(), cy - (sin(rad) * arrow).toFloat()),
                    end = Offset(cx + (cos(rad) * arrow).toFloat(), cy + (sin(rad) * arrow).toFloat()),
                    strokeWidth = size.minDimension * 0.08f,
                    cap = StrokeCap.Round
                )
            }
            GradientType.RADIAL -> {
                drawRoundRect(
                    brush = Brush.radialGradient(stops, center = Offset(cx, cy), radius = size.minDimension * 0.62f),
                    cornerRadius = corner
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f),
                    radius = size.minDimension * 0.18f,
                    center = Offset(cx, cy),
                    style = Stroke(width = size.minDimension * 0.06f)
                )
            }
            GradientType.SWEEP -> {
                drawRoundRect(
                    brush = Brush.sweepGradient(stops + stops.first(), center = Offset(cx, cy)),
                    cornerRadius = corner
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.85f),
                    startAngle = -45f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(cx - size.minDimension * 0.22f, cy - size.minDimension * 0.22f),
                    size = Size(size.minDimension * 0.44f, size.minDimension * 0.44f),
                    style = Stroke(width = size.minDimension * 0.07f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogoTab(style: QrStyle, onStyle: (QrStyle) -> Unit) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Show logo", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = style.logo.enabled, onCheckedChange = { onStyle(style.copy(logo = style.logo.copy(enabled = it))) })
    }
    if (!style.logo.enabled) return

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val savedUri = persistLogoUri(context, uri)
            onStyle(style.copy(logo = style.logo.copy(uri = savedUri.toString(), presetId = null, enabled = true)))
        }
    }
    val externalFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val savedUri = persistLogoUri(context, uri)
            onStyle(style.copy(logo = style.logo.copy(uri = savedUri.toString(), presetId = null, enabled = true)))
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onStyle(style.copy(logo = style.logo.copy(uri = uri.toString(), presetId = null, enabled = true)))
        }
    }
    fun launchCamera() {
        val file = File(context.cacheDir, "images/joqr_logo_${System.currentTimeMillis()}.jpg").also { it.parentFile?.mkdirs() }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        camera.launch(uri)
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(context, "Camera permission is required to capture a logo", Toast.LENGTH_SHORT).show()
    }

    SectionTitle(stringResource(R.string.external_logo_title))
    if (style.logo.uri != null) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = Uri.parse(style.logo.uri),
                    contentDescription = "External logo preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Custom external logo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text("Centered over QR with EC H", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick = { onStyle(style.copy(logo = style.logo.copy(uri = null, presetId = "link"))) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove external logo")
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { gallery.launch("image/*") }, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(4.dp))
            Text("Gallery", maxLines = 1)
        }
        OutlinedButton(onClick = { externalFile.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(4.dp))
            Text(stringResource(R.string.browse_files), maxLines = 1)
        }
        OutlinedButton(onClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera()
            } else {
                cameraPermission.launch(Manifest.permission.CAMERA)
            }
        }, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(4.dp))
            Text("Camera", maxLines = 1)
        }
    }

    SectionTitle("Built-in icons")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        LogoPresets.all.forEach { preset ->
            val selected = style.logo.presetId == preset.id
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .size(width = 76.dp, height = 74.dp)
                    .clickable { onStyle(style.copy(logo = style.logo.copy(presetId = preset.id, uri = null, enabled = true))) }
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(preset.tint)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(preset.drawableRes),
                            contentDescription = preset.label,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(preset.label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }

    LabeledSlider("Logo size", style.logo.sizeFraction, 0.08f..0.38f, 0, "${(style.logo.sizeFraction * 100).toInt()}%") {
        onStyle(style.copy(logo = style.logo.copy(sizeFraction = it)))
    }
    if (style.logo.sizeFraction > 0.26f) {
        Text("Large logos can reduce scannability.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    ChoiceRow("Crop", LogoShape.entries.map { it.name to it.label }, style.logo.shape.name) { id ->
        onStyle(style.copy(logo = style.logo.copy(shape = LogoShape.valueOf(id))))
    }
    ChoiceRow("Logo backdrop", LogoBackgroundMode.entries.map { it.name to it.label }, style.logo.backgroundMode.name) { id ->
        onStyle(style.copy(logo = style.logo.copy(backgroundMode = LogoBackgroundMode.valueOf(id))))
    }
    LabeledSlider("Backdrop padding", style.logo.paddingPx, 0f..32f, 0, "${style.logo.paddingPx.toInt()} px") {
        onStyle(style.copy(logo = style.logo.copy(paddingPx = it)))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Auto-raise error correction to H", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = style.logo.autoRaiseErrorCorrection, onCheckedChange = { onStyle(style.copy(logo = style.logo.copy(autoRaiseErrorCorrection = it))) })
    }
}

@Composable
fun FrameTab(style: QrStyle, onStyle: (QrStyle) -> Unit) {
    SectionTitle(stringResource(R.string.frame_style_title))
    FeatureExplainerBanner(
        icon = Icons.Rounded.FilterFrames,
        title = style.frame.style.label,
        description = "${stringResource(R.string.frame_style_desc)} — ${style.frame.style.description}"
    )
    Spacer(Modifier.height(10.dp))
    FrameStyleGrid(
        selected = style.frame.style,
        onSelect = { onStyle(style.copy(frame = style.frame.copy(style = it))) }
    )
    if (style.frame.style == FrameStyle.NONE) return
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = style.frame.text,
        onValueChange = { onStyle(style.copy(frame = style.frame.copy(text = it))) },
        label = { Text("Call to action") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(6.dp))
    LabeledSlider(
        label = stringResource(R.string.frame_qr_size_label),
        value = style.frame.qrScale,
        valueRange = 0.68f..1.0f,
        steps = 0,
        displayValue = "${(style.frame.qrScale * 100f).roundToInt()}%"
    ) { onStyle(style.copy(frame = style.frame.copy(qrScale = it))) }
    Spacer(Modifier.height(6.dp))
    ColorField("Frame primary (ARGB hex)", style.frame.backgroundColor) {
        onStyle(style.copy(frame = style.frame.copy(backgroundColor = it)))
    }
    Spacer(Modifier.height(8.dp))
    ColorField("Frame accent (ARGB hex)", style.frame.accentColor) {
        onStyle(style.copy(frame = style.frame.copy(accentColor = it)))
    }
    Spacer(Modifier.height(8.dp))
    ColorField("Text color (ARGB hex)", style.frame.textColor) {
        onStyle(style.copy(frame = style.frame.copy(textColor = it)))
    }
}

@Composable
private fun FrameStyleGrid(selected: FrameStyle, onSelect: (FrameStyle) -> Unit) {
    val frames = FrameStyle.entries
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        frames.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { frame ->
                    val isSelected = frame == selected
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 68.dp)
                            .clickable { onSelect(frame) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                FrameStyleIcon(
                                    frameStyle = frame,
                                    primary = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    frame.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    frame.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FrameStyleIcon(
    frameStyle: FrameStyle,
    primary: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val qrSide = if (frameStyle == FrameStyle.NONE) w * 0.72f else w * 0.56f
        val qrLeft = (w - qrSide) / 2f
        val qrTop = if (frameStyle == FrameStyle.NONE) (h - qrSide) / 2f else h * 0.10f

        // Centered mini QR icon block
        val modTint = primary.copy(alpha = 0.78f)
        val eye = qrSide * 0.30f
        drawRoundRect(modTint, Offset(qrLeft, qrTop), Size(eye, eye), CornerRadius(2f))
        drawRoundRect(modTint, Offset(qrLeft + qrSide - eye, qrTop), Size(eye, eye), CornerRadius(2f))
        drawRoundRect(modTint, Offset(qrLeft, qrTop + qrSide - eye), Size(eye, eye), CornerRadius(2f))
        drawRoundRect(modTint, Offset(qrLeft + qrSide * 0.44f, qrTop + qrSide * 0.44f), Size(qrSide * 0.48f, qrSide * 0.48f), CornerRadius(2f))

        val barTop = qrTop + qrSide + h * 0.06f
        val barH = h - barTop - h * 0.06f
        when (frameStyle) {
            FrameStyle.NONE -> {
                val r = w * 0.34f
                drawCircle(primary, radius = r, center = Offset(w / 2f, h / 2f), style = Stroke(width = w * 0.08f))
                drawLine(primary, Offset(w * 0.26f, h * 0.26f), Offset(w * 0.74f, h * 0.74f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            }
            FrameStyle.SIMPLE -> {
                drawRoundRect(primary, Offset(w * 0.12f, h * 0.06f), Size(w * 0.76f, h * 0.88f), CornerRadius(w * 0.08f), style = Stroke(width = w * 0.06f))
                drawRect(primary, Offset(w * 0.12f, barTop), Size(w * 0.76f, h * 0.94f - barTop))
            }
            FrameStyle.TOP_BUBBLE -> {
                drawRoundRect(primary, Offset(w * 0.16f, h * 0.04f), Size(w * 0.68f, h * 0.20f), CornerRadius(h * 0.06f))
                val tri = Path().apply { moveTo(w * 0.5f, h * 0.33f); lineTo(w * 0.40f, h * 0.22f); lineTo(w * 0.60f, h * 0.22f); close() }
                drawPath(tri, primary)
                drawRoundRect(primary, Offset(w * 0.14f, h * 0.35f), Size(w * 0.72f, h * 0.59f), CornerRadius(w * 0.08f), style = Stroke(width = w * 0.06f))
            }
            FrameStyle.BOTTOM_BUBBLE -> {
                drawRoundRect(primary, Offset(w * 0.14f, h * 0.05f), Size(w * 0.72f, h * 0.58f), CornerRadius(w * 0.08f), style = Stroke(width = w * 0.06f))
                val tri = Path().apply { moveTo(w * 0.5f, h * 0.64f); lineTo(w * 0.40f, h * 0.75f); lineTo(w * 0.60f, h * 0.75f); close() }
                drawPath(tri, primary)
                drawRoundRect(primary, Offset(w * 0.16f, h * 0.73f), Size(w * 0.68f, h * 0.22f), CornerRadius(h * 0.06f))
            }
            FrameStyle.PILL_BADGE -> {
                drawRoundRect(primary, Offset(w * 0.14f, h * 0.05f), Size(w * 0.72f, h * 0.58f), CornerRadius(w * 0.08f), style = Stroke(width = w * 0.06f))
                drawRoundRect(primary, Offset(w * 0.10f, barTop), Size(w * 0.80f, barH), CornerRadius(barH / 2f))
                drawCircle(Color.White, radius = barH * 0.34f, center = Offset(w * 0.22f, barTop + barH / 2f))
            }
            FrameStyle.ENVELOPE -> {
                val env = Path().apply {
                    moveTo(w * 0.10f, h * 0.44f); lineTo(w * 0.5f, h * 0.66f); lineTo(w * 0.90f, h * 0.44f)
                    lineTo(w * 0.90f, h * 0.92f); lineTo(w * 0.10f, h * 0.92f); close()
                }
                drawPath(env, primary)
            }
            FrameStyle.SCRIPT_TEXT -> {
                val curve = Path().apply {
                    moveTo(w * 0.18f, h * 0.88f)
                    quadraticTo(w * 0.5f, h * 0.78f, w * 0.82f, h * 0.88f)
                }
                drawPath(curve, primary, style = Stroke(width = w * 0.065f, cap = StrokeCap.Round))
            }
            FrameStyle.CURVED_ARROW -> {
                val arrow = Path().apply {
                    moveTo(w * 0.22f, h * 0.80f)
                    quadraticTo(w * 0.04f, h * 0.54f, w * 0.18f, h * 0.28f)
                    moveTo(w * 0.08f, h * 0.34f); lineTo(w * 0.18f, h * 0.26f); lineTo(w * 0.24f, h * 0.38f)
                }
                drawPath(arrow, primary, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            FrameStyle.PLAIN_BOTTOM -> {
                drawRoundRect(primary, Offset(w * 0.12f, h * 0.06f), Size(w * 0.76f, h * 0.64f), CornerRadius(w * 0.08f), style = Stroke(width = w * 0.06f))
                drawLine(primary, Offset(w * 0.20f, h * 0.84f), Offset(w * 0.80f, h * 0.84f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
            }
            FrameStyle.SHOPPING_BAG -> {
                val handle = Path().apply {
                    moveTo(w * 0.34f, h * 0.26f)
                    cubicTo(w * 0.34f, h * 0.04f, w * 0.66f, h * 0.04f, w * 0.66f, h * 0.26f)
                }
                drawPath(handle, primary, style = Stroke(width = w * 0.065f, cap = StrokeCap.Round))
                drawRoundRect(primary, Offset(w * 0.16f, h * 0.24f), Size(w * 0.68f, h * 0.70f), CornerRadius(w * 0.08f), style = Stroke(width = w * 0.06f))
                drawRect(primary, Offset(w * 0.16f, barTop), Size(w * 0.68f, h * 0.94f - barTop))
            }
            FrameStyle.SPEED_LINES -> {
                drawLine(primary, Offset(w * 0.04f, h * 0.28f), Offset(w * 0.14f, h * 0.18f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
                drawLine(primary, Offset(w * 0.04f, h * 0.54f), Offset(w * 0.14f, h * 0.44f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
                drawLine(primary, Offset(w * 0.86f, h * 0.26f), Offset(w * 0.96f, h * 0.16f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
                drawLine(primary, Offset(w * 0.86f, h * 0.54f), Offset(w * 0.96f, h * 0.44f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
                drawRoundRect(primary, Offset(w * 0.18f, h * 0.08f), Size(w * 0.64f, h * 0.84f), CornerRadius(w * 0.07f), style = Stroke(width = w * 0.055f))
                drawRect(primary, Offset(w * 0.18f, barTop), Size(w * 0.64f, h * 0.92f - barTop))
            }
            FrameStyle.TAKEAWAY_BAG -> {
                drawRoundRect(primary, Offset(w * 0.05f, h * 0.42f), Size(w * 0.18f, h * 0.46f), CornerRadius(w * 0.03f), style = Stroke(width = w * 0.05f))
                drawRoundRect(primary, Offset(w * 0.26f, h * 0.18f), Size(w * 0.58f, h * 0.74f), CornerRadius(w * 0.06f), style = Stroke(width = w * 0.055f))
                drawRect(primary, Offset(w * 0.26f, h * 0.18f), Size(w * 0.58f, h * 0.10f))
                drawRect(primary, Offset(w * 0.26f, barTop), Size(w * 0.58f, h * 0.92f - barTop))
            }
            FrameStyle.GIFT_BOX -> {
                drawOval(primary, Offset(w * 0.22f, h * 0.06f), Size(w * 0.28f, h * 0.14f))
                drawOval(primary, Offset(w * 0.50f, h * 0.06f), Size(w * 0.28f, h * 0.14f))
                drawCircle(accent, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.15f))
                drawRoundRect(primary, Offset(w * 0.14f, h * 0.20f), Size(w * 0.72f, h * 0.16f), CornerRadius(w * 0.04f))
                drawRoundRect(primary, Offset(w * 0.20f, h * 0.36f), Size(w * 0.60f, h * 0.56f), CornerRadius(w * 0.06f), style = Stroke(width = w * 0.06f))
            }
            FrameStyle.COFFEE_CUP -> {
                drawRoundRect(primary, Offset(w * 0.20f, h * 0.24f), Size(w * 0.54f, h * 0.48f), CornerRadius(w * 0.10f), style = Stroke(width = w * 0.055f))
                drawArc(primary, -85f, 170f, false, Offset(w * 0.64f, h * 0.34f), Size(w * 0.22f, h * 0.24f), style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))
                drawRoundRect(primary, Offset(w * 0.12f, h * 0.74f), Size(w * 0.70f, h * 0.08f), CornerRadius(h * 0.04f))
            }
            FrameStyle.DELIVERY_SCOOTER -> {
                drawRoundRect(primary, Offset(w * 0.22f, h * 0.10f), Size(w * 0.56f, h * 0.56f), CornerRadius(w * 0.06f), style = Stroke(width = w * 0.055f))
                drawRect(primary, Offset(w * 0.22f, h * 0.52f), Size(w * 0.56f, h * 0.14f))
                drawCircle(primary, radius = w * 0.10f, center = Offset(w * 0.30f, h * 0.82f))
                drawCircle(primary, radius = w * 0.10f, center = Offset(w * 0.70f, h * 0.82f))
                drawRoundRect(primary, Offset(w * 0.22f, h * 0.71f), Size(w * 0.56f, h * 0.07f), CornerRadius(h * 0.035f))
            }
            FrameStyle.CHEF_HAT -> {
                drawCircle(primary, radius = w * 0.11f, center = Offset(w * 0.34f, h * 0.18f), style = Stroke(width = w * 0.05f))
                drawCircle(primary, radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.13f), style = Stroke(width = w * 0.05f))
                drawCircle(primary, radius = w * 0.11f, center = Offset(w * 0.66f, h * 0.18f), style = Stroke(width = w * 0.05f))
                drawRoundRect(primary, Offset(w * 0.20f, h * 0.28f), Size(w * 0.60f, h * 0.64f), CornerRadius(w * 0.06f), style = Stroke(width = w * 0.055f))
                drawRect(primary, Offset(w * 0.20f, barTop), Size(w * 0.60f, h * 0.92f - barTop))
            }
            FrameStyle.NOTCH_BAR -> {
                val tri = Path().apply { moveTo(w * 0.5f, h * 0.62f); lineTo(w * 0.38f, h * 0.74f); lineTo(w * 0.62f, h * 0.74f); close() }
                drawPath(tri, primary)
                drawRoundRect(primary, Offset(w * 0.10f, h * 0.72f), Size(w * 0.80f, h * 0.22f), CornerRadius(w * 0.06f))
            }
        }
    }
}

@Composable
fun ExportTab(
    format: ExportFormat,
    resolution: Int,
    onFormat: (ExportFormat) -> Unit,
    onResolution: (Int) -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onCopyImage: () -> Unit,
    onCopyPayload: () -> Unit,
    onSaveDesign: () -> Unit
) {
    SectionTitle("File format")
    ChoiceRow("", ExportFormat.entries.map { it.name to it.label }, format.name) { onFormat(ExportFormat.valueOf(it)) }
    SectionTitle("Resolution")
    ChoiceRow("", listOf(512, 1024, 2048, 4096).map { it.toString() to "${it}px" }, resolution.toString()) { onResolution(it.toInt()) }
    Spacer(Modifier.height(16.dp))
    Button(onClick = onShare, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
        Icon(Icons.Rounded.Share, contentDescription = null)
        Spacer(Modifier.size(8.dp))
        Text("Share QR")
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Rounded.Download, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Save")
        }
        OutlinedButton(onClick = onCopyImage, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Copy QR")
        }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = onCopyPayload, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp)) {
        Text("Copy encoded payload text")
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = onSaveDesign, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
        Text(stringResource(R.string.save_design))
    }
}
