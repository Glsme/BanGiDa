package com.hsj.bangida.domain.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** iOS 화면과 같은 표기("yyyy.MM.dd EE", "yyyy.MM.dd EE hh:mm a")를 쓴다. */
object DateFormats {
    fun day(millis: Long): String = SimpleDateFormat("yyyy.MM.dd EE", Locale.KOREAN).format(Date(millis))
    fun dayAndTime(millis: Long): String =
        SimpleDateFormat("yyyy.MM.dd EE hh:mm a", Locale.KOREAN).format(Date(millis))
    fun month(millis: Long): String = SimpleDateFormat("yyyy.MM", Locale.KOREAN).format(Date(millis))

    fun startOfDay(millis: Long): Long = Calendar.getInstance().run {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        timeInMillis
    }

    fun endOfDay(millis: Long): Long = Calendar.getInstance().run {
        timeInMillis = startOfDay(millis)
        add(Calendar.DAY_OF_MONTH, 1)
        timeInMillis
    }
}
