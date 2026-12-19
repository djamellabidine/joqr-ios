// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.library

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.joqr.app.R
import com.joqr.app.data.qr.ExportFormat
import com.joqr.app.domain.model.Design
import com.joqr.app.domain.model.EyeStyle
import com.joqr.app.domain.model.ModuleShape
import com.joqr.app.domain.model.QrStyle
import com.joqr.app.ui.components.ChoiceRow
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onEdit: (Long) -> Unit, viewModel: LibraryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var selected by remember { mutableStateOf<Design?>(null) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var confirmClearAll by remember { mutableStateOf(false) }

    LaunchedEffect(state.lastDeleted) {
        if (state.lastDeleted != null) {
            val result = snackbarHostState.showSnackbar("Design deleted", actionLabel = "Undo")
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LibraryEvent.Message -> Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
                is LibraryEvent.Share -> runCatching {
                    context.startActivity(Intent.createChooser(event.intent, "Share QR code"))
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_library)) },
                actions = {
                    if (state.designs.isNotEmpty()) {
                        IconButton(
                            onClick = { confirmClearAll = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear all designs")
                        }
                    }
                    TextButton(
                        onClick = { showBatchDialog = true },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Batch CSV")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                label = { Text(stringResource(R.string.search)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            FilterChip(
                selected = state.favoritesOnly,
                onClick = { viewModel.setFavoritesOnly(!state.favoritesOnly) },
                label = { Text(stringResource(R.string.favorites)) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            )
            Spacer(Modifier.height(8.dp))
            if (state.designs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "${stringResource(R.string.empty_library)}\n${stringResource(R.string.empty_library_hint)}",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(156.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.designs, key = { it.id }) { design ->
                        SwipeToDismissBox(
                            state = rememberSwipeToDismissBoxState(
                                confirmValueChange = { direction ->
                                    if (direction == SwipeToDismissBoxValue.EndToStart) {
                                        viewModel.delete(design)
                                        true
                                    } else false
                                }
                            ),
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    Modifier.fillMaxSize().padding(12.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFB42318))
                                }
                            }
                        ) {
                            DesignCard(
                                design = design,
                                onClick = { selected = design },
                                onFavorite = { viewModel.toggleFavorite(design) },
                                onDelete = { viewModel.delete(design) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (selected != null) {
        val design = selected!!
        ModalBottomSheet(onDismissRequest = { selected = null }, sheetState = rememberModalBottomSheetState()) {
            ListItem(
                headlineContent = { Text(design.name) },
                supportingContent = { Text(design.content.type.label) },
                trailingContent = {
                    IconButton(onClick = { viewModel.toggleFavorite(design) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (design.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (design.isFavorite) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = {
                    onEdit(design.id)
                    selected = null
                }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Edit")
                }
                TextButton(onClick = {
                    viewModel.shareDesign(design)
                    selected = null
                }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.share))
                }
                TextButton(onClick = {
                    viewModel.duplicate(design)
                    selected = null
                }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Copy")
                }
                TextButton(onClick = {
                    viewModel.delete(design)
                    selected = null
                }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = Color(0xFFB42318), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Delete", color = Color(0xFFB42318))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("Remove all QR codes?") },
            text = { Text("This deletes all saved QR designs from your library.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAll()
                    confirmClearAll = false
                }) { Text("Remove all", color = Color(0xFFB42318)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text("Cancel") }
            }
        )
    }

    if (showBatchDialog) {
        BatchExportDialog(
            isBusy = state.isBatchBusy,
            countEntries = viewModel::countCsvEntries,
            onImportUri = { uri, onText -> viewModel.readCsvText(uri, onText) },
            onExport = { csv, moduleShape, eyeStyle, format, res ->
                viewModel.exportBatchZip(
                    csvText = csv,
                    style = QrStyle(moduleShape = moduleShape, eyeStyle = eyeStyle),
                    format = format,
                    resolution = res
                )
                showBatchDialog = false
            },
            onDismiss = { showBatchDialog = false }
        )
    }
}

@Composable
private fun BatchExportDialog(
    isBusy: Boolean,
    countEntries: (String) -> Int,
    onImportUri: (Uri, (String) -> Unit) -> Unit,
    onExport: (String, ModuleShape, EyeStyle, ExportFormat, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var csvText by remember {
        mutableStateOf("name,content\nJoQR,https://joqr.app\nContact,mailto:hello@joqr.app")
    }
    var moduleShape by remember { mutableStateOf(ModuleShape.ROUNDED) }
    var eyeStyle by remember { mutableStateOf(EyeStyle.SQUIRCLE) }
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var resolution by remember { mutableIntStateOf(1024) }

    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportUri(uri) { loaded -> csvText = loaded }
    }
    val entryCount = remember(csvText) { countEntries(csvText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Batch QR Export (CSV -> ZIP)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { csvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("Import CSV file")
                }
                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it },
                    label = { Text("CSV rows (name,content)") },
                    minLines = 4,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("$entryCount valid row(s) detected", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                ChoiceRow(
                    label = "Module shape",
                    options = ModuleShape.entries.map { it.name to it.label },
                    selected = moduleShape.name
                ) { moduleShape = ModuleShape.valueOf(it) }
                ChoiceRow(
                    label = "Finder eyes",
                    options = EyeStyle.entries.map { it.name to it.label },
                    selected = eyeStyle.name
                ) { eyeStyle = EyeStyle.valueOf(it) }
                ChoiceRow(
                    label = "Format",
                    options = listOf(ExportFormat.PNG, ExportFormat.SVG, ExportFormat.PDF).map { it.name to it.label },
                    selected = format.name
                ) { format = ExportFormat.valueOf(it) }
                ChoiceRow(
                    label = "Resolution",
                    options = listOf(512, 1024, 2048).map { it.toString() to "${it}px" },
                    selected = resolution.toString()
                ) { resolution = it.toInt() }
            }
        },
        confirmButton = {
            Button(
                onClick = { onExport(csvText, moduleShape, eyeStyle, format, resolution) },
                enabled = entryCount > 0 && !isBusy
            ) {
                if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Export ZIP")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DesignCard(design: Design, onClick: () -> Unit, onFavorite: () -> Unit, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                if (design.thumbnailPath != null && File(design.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(design.thumbnailPath),
                        contentDescription = "QR preview for ${design.name}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    design.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onFavorite, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (design.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (design.isFavorite) "Remove favorite" else "Add favorite",
                        tint = if (design.isFavorite) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove QR design",
                        tint = Color(0xFFB42318)
                    )
                }
            }
        }
    }
}
