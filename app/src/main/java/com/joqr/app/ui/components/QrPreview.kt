// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import com.joqr.app.data.qr.QrDrawSpec
import com.joqr.app.data.qr.QrGeometry
import com.joqr.app.domain.model.QrRenderRequest
import com.joqr.app.domain.model.ScannabilityReport

@Composable
fun QrPreview(
    request: QrRenderRequest,
    geometry: QrGeometry,
    logoBitmap: Bitmap?,
    report: ScannabilityReport?,
    modifier: Modifier = Modifier
) {
    var target by remember { mutableStateOf(1f) }
    val scale by animateFloatAsState(target, animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f), label = "qr-scale")
    LaunchedEffect(request.payload, request.style) {
        target = 0.965f
        target = 1f
    }

    val colorSpec = spring<Color>(dampingRatio = 0.8f, stiffness = 260f)
    val fg by animateColorAsState(Color(request.style.foregroundColor), colorSpec, label = "fg-color")
    val bg by animateColorAsState(Color(request.style.backgroundColor), colorSpec, label = "bg-color")
    val eyeOuter by animateColorAsState(Color(request.style.eyeOuterColor ?: request.style.foregroundColor), colorSpec, label = "eye-outer")
    val eyeInner by animateColorAsState(Color(request.style.eyeInnerColor ?: request.style.foregroundColor), colorSpec, label = "eye-inner")
    val gradStart by animateColorAsState(Color(request.style.foregroundGradient.startColor), colorSpec, label = "gradient-start")
    val gradMid by animateColorAsState(Color(request.style.foregroundGradient.midColor ?: request.style.foregroundGradient.startColor), colorSpec, label = "gradient-mid")
    val gradEnd by animateColorAsState(Color(request.style.foregroundGradient.endColor), colorSpec, label = "gradient-end")
    val frameBg by animateColorAsState(Color(request.style.frame.backgroundColor), colorSpec, label = "frame-bg")
    val frameAccent by animateColorAsState(Color(request.style.frame.accentColor), colorSpec, label = "frame-accent")
    val frameText by animateColorAsState(Color(request.style.frame.textColor), colorSpec, label = "frame-text")

    val animatedStyle = request.style.copy(
        foregroundColor = composeColorToLong(fg),
        backgroundColor = composeColorToLong(bg),
        eyeOuterColor = request.style.eyeOuterColor?.let { composeColorToLong(eyeOuter) },
        eyeInnerColor = request.style.eyeInnerColor?.let { composeColorToLong(eyeInner) },
        foregroundGradient = request.style.foregroundGradient.copy(
            startColor = composeColorToLong(gradStart),
            midColor = request.style.foregroundGradient.midColor?.let { composeColorToLong(gradMid) },
            endColor = composeColorToLong(gradEnd)
        ),
        frame = request.style.frame.copy(
            backgroundColor = composeColorToLong(frameBg),
            accentColor = composeColorToLong(frameAccent),
            textColor = composeColorToLong(frameText)
        )
    )
    val imageBitmap = remember(logoBitmap) { logoBitmap?.asImageBitmap() }
    val textMeasurer = rememberTextMeasurer()
    val spec = QrDrawSpec(
        style = animatedStyle,
        logo = imageBitmap,
        logoPixelWidth = logoBitmap?.width ?: 0,
        logoPixelHeight = logoBitmap?.height ?: 0
    )

    val statusDescription = when (report?.scannable) {
        true -> "QR code preview, scannable"
        false -> "QR code preview, risky scannability"
        null -> "QR code preview"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = statusDescription }
    ) {
        Canvas(modifier = Modifier.matchParentSize().graphicsLayer(scaleX = scale, scaleY = scale)) {
            drawStyledQr(spec, geometry, textMeasurer)
        }
    }
}
