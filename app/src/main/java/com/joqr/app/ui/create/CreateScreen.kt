// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.create

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joqr.app.R
import com.joqr.app.domain.model.ContentType
import com.joqr.app.ui.components.GlassCard
import com.joqr.app.ui.components.PrimaryButton
import com.joqr.app.ui.components.QrPreview

@Composable
fun CreateScreen(
    editDesignId: Long = 0L,
    prefillPayload: String? = null,
    onPrefillConsumed: () -> Unit = {},
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    viewModel: CreateViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    var nameDialog by remember { mutableStateOf(false) }
    var designName by remember { mutableStateOf("") }
    var expandPreview by remember { mutableStateOf(false) }

    LaunchedEffect(editDesignId) {
        if (editDesignId != 0L) viewModel.loadDesign(editDesignId)
    }
    LaunchedEffect(prefillPayload) {
        if (!prefillPayload.isNullOrBlank()) {
            viewModel.applyIncomingPayload(prefillPayload)
            onPrefillConsumed()
        }
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CreateEvent.Share -> runCatching {
                    context.startActivity(Intent.createChooser(event.intent, "Share QR code"))
                }
                is CreateEvent.Message -> Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
                is CreateEvent.Saved -> Unit
            }
        }
    }

    fun openSaveDialog() {
        designName = state.editingName.ifBlank { "${state.contentType.label} QR" }
        nameDialog = true
    }

    val isWide = widthSizeClass != WindowWidthSizeClass.Compact && state.step == 2

    BoxWithConstraints(modifier = Modifier.fillMaxSize().imePadding()) {
        val previewSize: Dp = when {
            isWide -> (maxHeight * 0.48f).coerceIn(180.dp, 280.dp)
            maxHeight < 640.dp -> 148.dp
            maxHeight < 780.dp -> 188.dp
            else -> 224.dp
        }

        Column(modifier = Modifier.fillMaxSize()) {
            StepIndicator(state.step, onStep = {
                if (state.settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.setStep(it)
            })

            if (isWide) {
                Row(
                    modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.45f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PinnedPreviewCard(
                            state = state,
                            previewSize = previewSize,
                            onExpand = { expandPreview = true }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(0.55f).fillMaxHeight().verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DesignStudio(state, viewModel, onSaveDesign = ::openSaveDialog)
                        Spacer(Modifier.height(16.dp))
                    }
                }
            } else {
                if (state.step == 2) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        PinnedPreviewCard(
                            state = state,
                            previewSize = previewSize,
                            onExpand = { expandPreview = true }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DesignStudio(state, viewModel, onSaveDesign = ::openSaveDialog)
                        Spacer(Modifier.height(16.dp))
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val viewportHeight = maxHeight
                        val formScrollState = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(formScrollState)
                                .padding(horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = viewportHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = state.step,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "create-step",
                                    modifier = Modifier
                                        .widthIn(max = 520.dp)
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                ) { step ->
                                    when (step) {
                                        0 -> TypePicker(
                                            selected = state.contentType,
                                            columns = if (widthSizeClass == WindowWidthSizeClass.Expanded) 4 else 3
                                        ) { type ->
                                            if (state.settings.hapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            viewModel.selectContentType(type)
                                        }
                                        1 -> CenteredContentFormCard(
                                            state = state,
                                            onChange = { viewModel.updateContent(it) }
                                        )
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.step > 0) {
                        TextButton(onClick = { viewModel.setStep(state.step - 1) }, modifier = Modifier.height(52.dp)) {
                            Text(stringResource(R.string.back))
                        }
                    }
                    PrimaryButton(
                        text = when (state.step) {
                            0 -> stringResource(R.string.continue_label)
                            1 -> stringResource(R.string.design_label)
                            else -> stringResource(R.string.save_design)
                        },
                        onClick = {
                            if (state.step < 2) viewModel.setStep(state.step + 1) else openSaveDialog()
                        },
                        enabled = state.step != 1 || state.isContentValid,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (expandPreview && state.geometry != null) {
        AlertDialog(
            onDismissRequest = { expandPreview = false },
            text = {
                QrPreview(
                    request = state.request,
                    geometry = state.geometry!!,
                    logoBitmap = state.logoBitmap,
                    report = state.report,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { expandPreview = false }) { Text("Close") }
            }
        )
    }

    if (nameDialog) {
        AlertDialog(
            onDismissRequest = { nameDialog = false },
            title = { Text(stringResource(R.string.save_design)) },
            text = {
                OutlinedTextField(
                    value = designName,
                    onValueChange = { designName = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.save(designName)
                    nameDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { nameDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PinnedPreviewCard(
    state: CreateUiState,
    previewSize: Dp,
    onExpand: () -> Unit
) {
    val geometry = state.geometry
    val bgColor = MaterialTheme.colorScheme.background
    val isLight = (0.299f * bgColor.red + 0.587f * bgColor.green + 0.114f * bgColor.blue) >= 0.35f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = if (isLight) Color.White else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        tonalElevation = 0.dp,
        shadowElevation = if (state.style.elevatedPreview) 3.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (geometry != null) {
                QrPreview(
                    request = state.request,
                    geometry = geometry,
                    logoBitmap = state.logoBitmap,
                    report = state.report,
                    modifier = Modifier
                        .size(previewSize)
                        .clickable(onClick = onExpand)
                )
            } else {
                Column(
                    modifier = Modifier.padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(44.dp))
                    Text(
                        "Enter valid ${state.contentType.label.lowercase()} content to preview",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private data class ContentTypeVisual(
    val icon: ImageVector,
    val accent: Color,
    val hint: String
)

private fun contentTypeVisual(type: ContentType): ContentTypeVisual = when (type) {
    ContentType.URL -> ContentTypeVisual(Icons.Rounded.Language, Color(0xFF4F46E5), "Web link")
    ContentType.TEXT -> ContentTypeVisual(Icons.Rounded.TextFields, Color(0xFF0284C7), "Plain note")
    ContentType.WIFI -> ContentTypeVisual(Icons.Rounded.Wifi, Color(0xFF0891B2), "Quick join")
    ContentType.VCARD -> ContentTypeVisual(Icons.Rounded.Person, Color(0xFF059669), "Contact card")
    ContentType.EMAIL -> ContentTypeVisual(Icons.Rounded.Email, Color(0xFFE11D48), "Mail draft")
    ContentType.PHONE -> ContentTypeVisual(Icons.Rounded.Phone, Color(0xFF0D9488), "Direct call")
    ContentType.SMS -> ContentTypeVisual(Icons.Rounded.Sms, Color(0xFF7C3AED), "Text SMS")
    ContentType.GEO -> ContentTypeVisual(Icons.Rounded.LocationOn, Color(0xFFD97706), "Map pin")
    ContentType.EVENT -> ContentTypeVisual(Icons.Rounded.CalendarMonth, Color(0xFFDB2777), "Calendar")
}

@Composable
private fun StepIndicator(step: Int, onStep: (Int) -> Unit) {
    val steps = listOf(
        stringResource(R.string.step_type) to Icons.Rounded.Category,
        stringResource(R.string.step_content) to Icons.Rounded.EditNote,
        stringResource(R.string.step_design) to Icons.Rounded.Palette
    )
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            steps.forEachIndexed { index, (label, icon) ->
                val selected = index == step
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    animationSpec = spring(),
                    label = "step-bg"
                )
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = bgColor,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onStep(index) }
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            "${index + 1}. $label",
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypePicker(selected: ContentType, columns: Int, onSelect: (ContentType) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.choose_encode),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.choose_encode_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ContentType.entries.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { type ->
                        val visual = contentTypeVisual(type)
                        val isSelected = selected == type
                        val cardBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
                            },
                            animationSpec = spring(),
                            label = "type-card"
                        )
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelect(type) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) visual.accent else visual.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = visual.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else visual.accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = type.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = visual.hint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredContentFormCard(
    state: CreateUiState,
    onChange: (com.joqr.app.domain.model.QrContent) -> Unit
) {
    val visual = contentTypeVisual(state.contentType)
    GlassCard(elevated = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(visual.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = "${state.contentType.label} QR",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.enter_content_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            ContentForm(state.content, onChange = onChange)
        }
    }
}

@Composable
private fun DesignStudio(
    state: CreateUiState,
    viewModel: CreateViewModel,
    onSaveDesign: () -> Unit
) {
    val tabs = listOf(
        stringResource(R.string.tab_shape),
        stringResource(R.string.tab_color),
        stringResource(R.string.tab_logo),
        stringResource(R.string.tab_frame),
        stringResource(R.string.tab_export)
    )
    ScrollableTabRow(selectedTabIndex = state.tab, edgePadding = 0.dp) {
        tabs.forEachIndexed { index, title ->
            Tab(selected = state.tab == index, onClick = { viewModel.setTab(index) }, text = { Text(title) })
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        when (state.tab) {
            0 -> ShapeTab(state.style) { updated -> viewModel.updateStyle { updated } }
            1 -> ColorTab(state.style) { updated -> viewModel.updateStyle { updated } }
            2 -> LogoTab(state.style) { updated -> viewModel.updateStyle { updated } }
            3 -> FrameTab(state.style) { updated -> viewModel.updateStyle { updated } }
            4 -> ExportTab(
                format = state.exportFormat,
                resolution = state.exportResolution,
                onFormat = viewModel::setExportFormat,
                onResolution = viewModel::setExportResolution,
                onShare = viewModel::export,
                onSave = viewModel::saveToGallery,
                onCopyImage = viewModel::copyQrImage,
                onCopyPayload = viewModel::copyPayloadText,
                onSaveDesign = onSaveDesign
            )
        }
    }
}
