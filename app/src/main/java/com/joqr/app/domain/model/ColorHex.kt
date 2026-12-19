// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.domain.model

import java.util.Locale

object ColorHex {
    fun parseArgb(input: String): Long? {
        val cleaned = input.trim().removePrefix("#")
        if (cleaned.length != 6 && cleaned.length != 8) return null
        val parsed = cleaned.toLongOrNull(16) ?: return null
        return if (cleaned.length == 6) (0xFF000000L or parsed) else (parsed and 0xFFFFFFFFL)
    }

    fun formatArgb(argb: Long): String =
        String.format(Locale.US, "%08X", argb and 0xFFFFFFFFL)
}
