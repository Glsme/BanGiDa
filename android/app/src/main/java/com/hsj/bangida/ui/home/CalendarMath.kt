package com.hsj.bangida.ui.home

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class CalendarScope { MONTH, WEEK }

/** 일요일 시작 캘린더 계산 (iOS CalendarDateMath 대응). */
object CalendarMath {
    const val CENTER_PAGE = 1200
    const val PAGE_COUNT = CENTER_PAGE * 2 + 1

    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))

    /** 달력 격자. 해당 월이 아닌 칸은 null. */
    fun weeks(month: YearMonth): List<List<LocalDate?>> {
        val first = month.atDay(1)
        val start = weekStart(first)
        val weeks = mutableListOf<List<LocalDate?>>()
        var cursor = start
        while (!cursor.isAfter(month.atEndOfMonth())) {
            weeks += (0 until 7).map { offset ->
                cursor.plusDays(offset.toLong()).takeIf { YearMonth.from(it) == month }
            }
            cursor = cursor.plusWeeks(1)
        }
        return weeks
    }

    fun week(start: LocalDate): List<LocalDate> = (0 until 7).map { start.plusDays(it.toLong()) }

    fun monthForPage(page: Int, today: LocalDate): YearMonth = YearMonth.from(today).plusMonths((page - CENTER_PAGE).toLong())

    fun pageForMonth(date: LocalDate, today: LocalDate): Int =
        CENTER_PAGE + ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.from(date)).toInt()

    fun weekStartForPage(page: Int, today: LocalDate): LocalDate = weekStart(today).plusWeeks((page - CENTER_PAGE).toLong())

    fun pageForWeek(date: LocalDate, today: LocalDate): Int =
        CENTER_PAGE + ChronoUnit.WEEKS.between(weekStart(today), weekStart(date)).toInt()

    fun toMillis(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    fun fromMillis(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    /** Material DatePicker는 UTC 자정 millis를 쓴다. */
    fun toUtcMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    fun fromUtcMillis(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
}
