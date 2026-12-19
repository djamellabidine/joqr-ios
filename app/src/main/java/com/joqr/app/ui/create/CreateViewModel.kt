// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.create

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joqr.app.data.qr.CheckScannabilityUseCase
import com.joqr.app.data.qr.ExportFormat
import com.joqr.app.data.qr.ExportManager
import com.joqr.app.data.qr.LogoImageLoader
import com.joqr.app.data.qr.QrGeometry
import com.joqr.app.data.qr.QrRenderEngine
import com.joqr.app.data.qr.bitmapToImageData
import com.joqr.app.domain.model.ContentType
import com.joqr.app.domain.model.Design
import com.joqr.app.domain.model.QrContent
import com.joqr.app.domain.model.QrRenderRequest
import com.joqr.app.domain.model.QrStyle
import com.joqr.app.domain.model.ScannabilityReport
import com.joqr.app.domain.model.WifiEncryption
import com.joqr.app.domain.repository.AppSettings
import com.joqr.app.domain.repository.DesignRepository
import com.joqr.app.domain.repository.SettingsRepository
import com.joqr.app.domain.usecase.BuildQrPayloadUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class CreateUiState(
    val step: Int = 0,
    val contentType: ContentType = ContentType.URL,
    val content: QrContent = QrContent.Url(""),
    val isContentValid: Boolean = false,
    val style: QrStyle = QrStyle(),
    val tab: Int = 0,
    val request: QrRenderRequest = QrRenderRequest("", QrStyle()),
    val geometry: QrGeometry? = null,
    val report: ScannabilityReport? = null,
    val logoBitmap: Bitmap? = null,
    val settings: AppSettings = AppSettings(),
    val exportFormat: ExportFormat = ExportFormat.PNG,
    val exportResolution: Int = 1024,
    val editingId: Long = 0L,
    val editingFavorite: Boolean = false,
    val editingCreatedAt: Long = 0L,
    val editingName: String = "",
    val isBusy: Boolean = false
)

sealed interface CreateEvent {
    data class Share(val intent: Intent) : CreateEvent
    data class Message(val text: String) : CreateEvent
    data class Saved(val id: Long) : CreateEvent
}

@HiltViewModel
class CreateViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val designRepository: DesignRepository,
    private val buildPayload: BuildQrPayloadUseCase,
    private val renderEngine: QrRenderEngine,
    private val checkScannability: CheckScannabilityUseCase,
    private val logoImageLoader: LogoImageLoader,
    private val exportManager: ExportManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateUiState())
    val uiState: StateFlow<CreateUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CreateEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<CreateEvent> = _events.asSharedFlow()

    private var scanJob: Job? = null
    private var logoJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val style = _uiState.value.style.copy(
                sizeDp = settings.defaultSizeDp,
                errorCorrection = settings.defaultErrorCorrection
            )
            _uiState.update { it.copy(settings = settings, style = style) }
            refresh(style = style)
        }
    }

    fun setStep(step: Int) {
        val target = step.coerceIn(0, 2)
        if (target == 2 && !_uiState.value.isContentValid) {
            viewModelScope.launch { _events.emit(CreateEvent.Message("Please enter your content first")) }
            return
        }
        _uiState.update { it.copy(step = target) }
    }
    fun setTab(tab: Int) = _uiState.update { it.copy(tab = tab.coerceIn(0, 4)) }

    fun selectContentType(type: ContentType) {
        val content = defaultContent(type)
        _uiState.update {
            it.copy(
                contentType = type,
                content = content,
                isContentValid = buildPayload.isValid(content)
            )
        }
        refresh(content = content)
    }

    fun updateContent(content: QrContent) {
        _uiState.update {
            it.copy(
                content = content,
                contentType = content.type,
                isContentValid = buildPayload.isValid(content)
            )
        }
        refresh(content = content)
    }

    fun applyIncomingPayload(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        val content = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            QrContent.Url(trimmed)
        } else {
            QrContent.Text(trimmed)
        }
        _uiState.update {
            it.copy(
                step = 2,
                editingId = 0L,
                editingFavorite = false,
                editingCreatedAt = 0L,
                editingName = "",
                contentType = content.type,
                content = content,
                isContentValid = buildPayload.isValid(content)
            )
        }
        refresh(content = content)
    }

    fun updateStyle(transform: (QrStyle) -> QrStyle) {
        val old = _uiState.value.style
        val new = transform(old)
        _uiState.update { it.copy(style = new) }
        refresh(style = new)
        if (old.logo != new.logo) loadLogo(new)
    }

    fun setExportFormat(format: ExportFormat) = _uiState.update { it.copy(exportFormat = format) }
    fun setExportResolution(size: Int) = _uiState.update { it.copy(exportResolution = size) }

    fun save(name: String) {
        viewModelScope.launch {
            val state = _uiState.value
            if (!buildPayload.isValid(state.content)) {
                _events.tryEmit(CreateEvent.Message("Enter valid content first"))
                return@launch
            }
            _uiState.update { it.copy(isBusy = true) }
            val resolvedName = name.trim().ifBlank { "${state.content.type.label} QR" }
            val design = Design(
                id = state.editingId,
                name = resolvedName,
                content = state.content,
                style = state.style,
                isFavorite = state.editingFavorite,
                createdAt = if (state.editingId == 0L) System.currentTimeMillis() else state.editingCreatedAt
            )
            val id = withContext(Dispatchers.IO) { designRepository.saveDesign(design) }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    editingId = id,
                    editingName = resolvedName,
                    editingCreatedAt = design.createdAt
                )
            }
            _events.tryEmit(CreateEvent.Saved(id))
            _events.tryEmit(CreateEvent.Message("Saved to library"))
        }
    }

    fun loadDesign(id: Long) {
        viewModelScope.launch {
            val design = withContext(Dispatchers.IO) { designRepository.getDesign(id) } ?: return@launch
            _uiState.update {
                it.copy(
                    step = 2,
                    editingId = design.id,
                    editingFavorite = design.isFavorite,
                    editingCreatedAt = design.createdAt,
                    editingName = design.name,
                    contentType = design.content.type,
                    content = design.content,
                    isContentValid = buildPayload.isValid(design.content),
                    style = design.style,
                    isBusy = false
                )
            }
            loadLogo(design.style)
            refresh(design.content, design.style)
        }
    }

    fun export() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.request.payload.isBlank()) {
                _events.tryEmit(CreateEvent.Message("Enter valid content first"))
                return@launch
            }
            _uiState.update { it.copy(isBusy = true) }
            val intent = withContext(Dispatchers.Default) {
                exportManager.shareIntent(
                    state.exportFormat,
                    state.request,
                    state.exportResolution,
                    state.logoBitmap,
                    state.editingName.ifBlank { state.content.type.label }
                )
            }
            _uiState.update { it.copy(isBusy = false) }
            _events.tryEmit(CreateEvent.Share(intent))
        }
    }

    fun saveToGallery() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.request.payload.isBlank()) {
                _events.tryEmit(CreateEvent.Message("Enter valid content first"))
                return@launch
            }
            _uiState.update { it.copy(isBusy = true) }
            val uri = withContext(Dispatchers.IO) {
                exportManager.saveToGallery(
                    state.exportFormat,
                    state.request,
                    state.exportResolution,
                    state.logoBitmap,
                    state.editingName.ifBlank { state.content.type.label }
                )
            }
            _uiState.update { it.copy(isBusy = false) }
            _events.tryEmit(CreateEvent.Message(if (uri != null) "Saved to Downloads/JoQR" else "Could not save file"))
        }
    }

    fun copyQrImage() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.request.payload.isBlank()) {
                _events.tryEmit(CreateEvent.Message("Enter valid content first"))
                return@launch
            }
            _uiState.update { it.copy(isBusy = true) }
            val ok = withContext(Dispatchers.IO) {
                exportManager.copyQrToClipboard(state.request, state.exportResolution, state.logoBitmap)
            }
            _uiState.update { it.copy(isBusy = false) }
            _events.tryEmit(CreateEvent.Message(if (ok) "QR image copied to clipboard" else "Could not copy image"))
        }
    }

    fun copyPayloadText() {
        val payload = _uiState.value.request.payload
        if (payload.isBlank()) {
            _events.tryEmit(CreateEvent.Message("Nothing to copy"))
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("JoQR Payload", payload))
        _events.tryEmit(CreateEvent.Message("Payload copied"))
    }

    private fun refresh(content: QrContent = _uiState.value.content, style: QrStyle = _uiState.value.style) {
        val valid = buildPayload.isValid(content)
        val payload = if (valid) runCatching { buildPayload(content) }.getOrDefault("") else ""
        val request = QrRenderRequest(payload, style)
        val geometry = if (payload.isEmpty()) null else runCatching { renderEngine.geometryFor(request, 1000) }.getOrNull()
        _uiState.update {
            it.copy(
                isContentValid = valid,
                request = request,
                geometry = geometry,
                report = if (geometry == null) null else it.report
            )
        }
        if (geometry != null) scheduleScan(request)
    }

    private fun scheduleScan(request: QrRenderRequest) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            delay(140)
            val report = withContext(Dispatchers.Default) {
                val rendered = runCatching { renderEngine.render(request, 512, _uiState.value.logoBitmap) }.getOrNull()
                    ?: return@withContext ScannabilityReport(false, null, "Payload cannot be encoded")
                val checkBitmap = if (request.style.transparentBackground) {
                    exportManager.opaqueBitmap(rendered)
                } else {
                    rendered
                }
                try {
                    checkScannability(bitmapToImageData(checkBitmap), request.payload)
                } finally {
                    if (checkBitmap !== rendered) checkBitmap.recycle()
                    rendered.recycle()
                }
            }
            _uiState.update { it.copy(report = report) }
        }
    }

    private fun loadLogo(style: QrStyle) {
        logoJob?.cancel()
        logoJob = viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { logoImageLoader.load(style.logo) }
            _uiState.update { it.copy(logoBitmap = bitmap) }
            if (_uiState.value.geometry != null) {
                scheduleScan(_uiState.value.request)
            }
        }
    }

    private fun defaultContent(type: ContentType): QrContent = when (type) {
        ContentType.URL -> QrContent.Url("")
        ContentType.TEXT -> QrContent.Text("")
        ContentType.WIFI -> QrContent.Wifi("", "", WifiEncryption.WPA, false)
        ContentType.VCARD -> QrContent.VCard("")
        ContentType.EMAIL -> QrContent.Email("", "", "")
        ContentType.PHONE -> QrContent.Phone("")
        ContentType.SMS -> QrContent.Sms("", "")
        ContentType.GEO -> QrContent.Geo(0.0, 0.0, "")
        ContentType.EVENT -> QrContent.Event("", "", "", "", "")
    }
}
