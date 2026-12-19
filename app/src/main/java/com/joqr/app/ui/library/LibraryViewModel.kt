// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joqr.app.data.qr.ExportFormat
import com.joqr.app.data.qr.ExportManager
import com.joqr.app.data.qr.LogoImageLoader
import com.joqr.app.domain.model.Design
import com.joqr.app.domain.model.QrRenderRequest
import com.joqr.app.domain.model.QrStyle
import com.joqr.app.domain.repository.DesignRepository
import com.joqr.app.domain.usecase.BuildQrPayloadUseCase
import com.joqr.app.domain.usecase.ParseBatchCsvUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class LibraryUiState(
    val designs: List<Design> = emptyList(),
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val lastDeleted: Design? = null,
    val isBatchBusy: Boolean = false
)

sealed interface LibraryEvent {
    data class Message(val text: String) : LibraryEvent
    data class Share(val intent: Intent) : LibraryEvent
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DesignRepository,
    private val buildPayload: BuildQrPayloadUseCase,
    private val parseBatchCsv: ParseBatchCsvUseCase,
    private val exportManager: ExportManager,
    private val logoImageLoader: LogoImageLoader
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val favoritesOnly = MutableStateFlow(false)
    private val lastDeleted = MutableStateFlow<Design?>(null)
    private val isBatchBusy = MutableStateFlow(false)

    private val _events = MutableSharedFlow<LibraryEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<LibraryEvent> = _events.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<LibraryUiState> = combine(query, favoritesOnly) { q, fav -> q to fav }
        .flatMapLatest { (q, fav) ->
            val source = if (fav) repository.observeFavorites() else repository.observeDesigns()
            source.map { list ->
                list.filter { design ->
                    q.isBlank() ||
                        design.name.contains(q, true) ||
                        design.content.type.label.contains(q, true) ||
                        runCatching { buildPayload(design.content) }.getOrDefault("").contains(q, true)
                }
            }
        }
        .combine(lastDeleted) { list, deleted -> list to deleted }
        .combine(isBatchBusy) { (list, deleted), busy ->
            LibraryUiState(
                designs = list,
                query = query.value,
                favoritesOnly = favoritesOnly.value,
                lastDeleted = deleted,
                isBatchBusy = busy
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    fun setQuery(value: String) = query.update { value }

    fun setFavoritesOnly(value: Boolean) = favoritesOnly.update { value }

    fun toggleFavorite(design: Design) = viewModelScope.launch(Dispatchers.IO) {
        repository.setFavorite(design.id, !design.isFavorite)
    }

    fun duplicate(design: Design) = viewModelScope.launch(Dispatchers.IO) {
        repository.duplicateDesign(design.id)
    }

    fun delete(design: Design) = viewModelScope.launch(Dispatchers.IO) {
        repository.deleteDesign(design)
        lastDeleted.update { design }
    }

    fun deleteAll() = viewModelScope.launch(Dispatchers.IO) {
        repository.deleteAllDesigns()
        lastDeleted.update { null }
        _events.tryEmit(LibraryEvent.Message("Library cleared"))
    }

    fun undoDelete() = viewModelScope.launch(Dispatchers.IO) {
        val design = lastDeleted.value ?: return@launch
        repository.saveDesign(design.copy(id = 0L, thumbnailPath = null))
        lastDeleted.update { null }
    }

    fun shareDesign(design: Design) = viewModelScope.launch {
        val intent = withContext(Dispatchers.IO) {
            val payload = buildPayload(design.content)
            val logo = logoImageLoader.load(design.style.logo)
            exportManager.shareIntent(
                ExportFormat.PNG,
                QrRenderRequest(payload, design.style),
                1024,
                logo,
                design.name
            )
        }
        _events.tryEmit(LibraryEvent.Share(intent))
    }

    fun readCsvText(uri: Uri, onLoaded: (String) -> Unit) = viewModelScope.launch {
        val text = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
        }
        if (text != null) onLoaded(text)
        else _events.tryEmit(LibraryEvent.Message("Could not read CSV file"))
    }

    fun countCsvEntries(csvText: String): Int = parseBatchCsv(csvText).entries.size

    fun exportBatchZip(
        csvText: String,
        style: QrStyle = QrStyle(),
        format: ExportFormat = ExportFormat.PNG,
        resolution: Int = 1024
    ) = viewModelScope.launch {
        val parsed = parseBatchCsv(csvText)
        if (parsed.entries.isEmpty()) {
            _events.tryEmit(LibraryEvent.Message("No valid rows found in CSV"))
            return@launch
        }
        isBatchBusy.update { true }
        val (uri, exportedCount) = withContext(Dispatchers.IO) {
            exportManager.exportBatchZip(
                entries = parsed.entries,
                style = style,
                format = format,
                sizePx = resolution,
                logoBitmap = null
            )
        }
        isBatchBusy.update { false }
        val message = if (uri != null && exportedCount > 0) {
            "Exported $exportedCount QR code(s) as ZIP to Downloads/JoQR"
        } else {
            "Could not export batch ZIP"
        }
        _events.tryEmit(LibraryEvent.Message(message))
    }
}
