// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.scanner

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.joqr.app.domain.model.ScanRecord
import com.joqr.app.domain.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

data class ScannedItem(val value: String, val format: String)

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val repository: ScanRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {
    val history: StateFlow<List<ScanRecord>> = repository.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val scanner = BarcodeScanning.getClient()
    private var lastValue: String? = null
    private var lastTime = 0L

    fun onDetected(value: String, format: String) {
        val now = System.currentTimeMillis()
        if (value == lastValue && now - lastTime < 1500L) return
        lastValue = value
        lastTime = now
        viewModelScope.launch {
            repository.add(ScanRecord(value = value, format = format, timestamp = now))
        }
    }

    fun scanImage(uri: Uri, onResult: (List<ScannedItem>) -> Unit) = viewModelScope.launch {
        try {
            val image = InputImage.fromFilePath(context, uri)
            val barcodes = scan(image)
            val items = barcodes.mapNotNull { barcode ->
                barcode.rawValue?.let { ScannedItem(it, formatName(barcode.format)) }
            }
            items.forEach { onDetected(it.value, it.format) }
            onResult(items)
        } catch (_: Exception) {
            onResult(emptyList())
        }
    }

    fun deleteRecord(id: Long) = viewModelScope.launch { repository.delete(id) }

    fun clearHistory() = viewModelScope.launch { repository.clear() }

    override fun onCleared() {
        super.onCleared()
        scanner.close()
    }

    private suspend fun scan(image: InputImage): List<Barcode> = suspendCancellableCoroutine { cont ->
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                if (cont.isActive) cont.resume(barcodes)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(emptyList())
            }
    }

    private fun formatName(format: Int): String = when (format) {
        Barcode.FORMAT_QR_CODE -> "QR_CODE"
        Barcode.FORMAT_EAN_13 -> "EAN_13"
        Barcode.FORMAT_EAN_8 -> "EAN_8"
        Barcode.FORMAT_CODE_128 -> "CODE_128"
        Barcode.FORMAT_CODE_39 -> "CODE_39"
        Barcode.FORMAT_DATA_MATRIX -> "DATA_MATRIX"
        Barcode.FORMAT_PDF417 -> "PDF417"
        Barcode.FORMAT_AZTEC -> "AZTEC"
        Barcode.FORMAT_UPC_A -> "UPC_A"
        Barcode.FORMAT_UPC_E -> "UPC_E"
        Barcode.FORMAT_ITF -> "ITF"
        else -> "BARCODE"
    }
}
