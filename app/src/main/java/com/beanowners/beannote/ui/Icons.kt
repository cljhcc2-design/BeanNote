package com.beanowners.beannote.ui

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

/** 시세 탭 아이콘 (오르는 선 모양) */
val TrendIcon: ImageVector = materialIcon(name = "Filled.TrendUp") {
    materialPath {
        moveTo(16f, 6f)
        lineToRelative(2.29f, 2.29f)
        lineToRelative(-4.88f, 4.88f)
        lineToRelative(-4f, -4f)
        lineTo(2f, 16.59f)
        lineTo(3.41f, 18f)
        lineToRelative(6f, -6f)
        lineToRelative(4f, 4f)
        lineToRelative(6.3f, -6.29f)
        lineTo(22f, 12f)
        verticalLineTo(6f)
        close()
    }
}
