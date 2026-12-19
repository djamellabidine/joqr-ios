// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.domain.usecase

import javax.inject.Inject

data class BatchEntry(
    val name: String,
    val payload: String
)

data class BatchParseResult(
    val entries: List<BatchEntry>,
    val skippedRows: Int
)

class ParseBatchCsvUseCase @Inject constructor() {
    operator fun invoke(csvText: String): BatchParseResult {
        val rows = parseCsvRows(csvText)
        if (rows.isEmpty()) return BatchParseResult(emptyList(), 0)

        var startIndex = 0
        val first = rows.first()
        if (first.size >= 2 &&
            first[0].trim().lowercase() in HEADER_NAME_ALIASES &&
            first[1].trim().lowercase() in HEADER_CONTENT_ALIASES
        ) {
            startIndex = 1
        }

        val entries = mutableListOf<BatchEntry>()
        val usedNames = mutableSetOf<String>()
        var skipped = 0

        for (i in startIndex until rows.size) {
            val cols = rows[i]
            if (cols.all { it.isBlank() }) continue

            val rawName: String
            val rawPayload: String
            if (cols.size >= 2) {
                rawName = cols[0].trim()
                rawPayload = cols[1].trim()
            } else {
                rawName = ""
                rawPayload = cols[0].trim()
            }

            if (rawPayload.isBlank()) {
                skipped++
                continue
            }

            val baseName = sanitizeFileName(rawName.ifBlank { "qr_${entries.size + 1}" })
            var uniqueName = baseName
            var suffix = 2
            while (!usedNames.add(uniqueName.lowercase())) {
                uniqueName = "${baseName}_$suffix"
                suffix++
            }
            entries += BatchEntry(name = uniqueName, payload = rawPayload)
        }

        return BatchParseResult(entries = entries, skippedRows = skipped)
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val normalized = text.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentCell = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < normalized.length) {
            val ch = normalized[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < normalized.length && normalized[i + 1] == '"') {
                            currentCell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentCell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow += currentCell.toString()
                    currentCell.setLength(0)
                }
                ch == '\r' || ch == '\n' -> {
                    if (ch == '\r' && i + 1 < normalized.length && normalized[i + 1] == '\n') i++
                    currentRow += currentCell.toString()
                    currentCell.setLength(0)
                    rows += currentRow.toList()
                    currentRow.clear()
                }
                else -> currentCell.append(ch)
            }
            i++
        }

        if (currentCell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += currentCell.toString()
            rows += currentRow.toList()
        }

        return rows
    }

    private fun sanitizeFileName(name: String): String =
        name.replace(Regex("[^A-Za-z0-9_-]"), "_").trim('_').ifBlank { "qr" }

    private companion object {
        val HEADER_NAME_ALIASES = setOf("name", "title", "label", "id", "filename")
        val HEADER_CONTENT_ALIASES = setOf("content", "payload", "url", "text", "value", "data")
    }
}
