// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import com.joqr.app.domain.model.QrStyle

data class QrDrawSpec(
    val style: QrStyle,
    val logo: Any? = null,
    val logoPixelWidth: Int = 0,
    val logoPixelHeight: Int = 0
)
