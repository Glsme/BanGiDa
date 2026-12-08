package com.hsj.bangida.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.hsj.bangida.domain.model.Category

val Category.color: Color
    get() = when (this) {
        Category.MEMO -> Color(133, 204, 204)
        Category.ALARM -> Color(252, 200, 141)
        Category.GROWTH -> Color(169, 223, 225)
        Category.SHOWER -> Color(250, 227, 175)
        Category.HOSPITAL -> Color(168, 215, 177)
        Category.ABNORMAL -> Color(228, 167, 180)
    }

val Category.icon: ImageVector
    get() = when (this) {
        Category.MEMO -> Icons.AutoMirrored.Outlined.Notes
        Category.ALARM -> Icons.Outlined.Alarm
        Category.GROWTH -> Icons.AutoMirrored.Outlined.MenuBook
        Category.SHOWER -> Icons.Outlined.WaterDrop
        Category.HOSPITAL -> Icons.Outlined.MedicalServices
        Category.ABNORMAL -> Icons.Outlined.Healing
    }
