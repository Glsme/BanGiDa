package com.hsj.bangida.domain.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RelativeTimeFormatter {
    fun format(createdAt: Date, now: Date = Date()): String {
        val seconds = maxOf(0L, (now.time - createdAt.time) / 1000)
        return when {
            seconds < 60 -> "방금 전"
            seconds < 3_600 -> "${seconds / 60}분 전"
            seconds < 86_400 -> "${seconds / 3_600}시간 전"
            seconds < 604_800 -> "${seconds / 86_400}일 전"
            else -> SimpleDateFormat("yyyy.MM.dd", Locale.KOREA).format(createdAt)
        }
    }
}
