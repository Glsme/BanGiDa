package com.hsj.bangida.data.notification

import com.hsj.bangida.domain.model.AlarmRepeat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * 다음 알람 시각을 계산한다. iOS UNCalendarNotificationTrigger의 매칭 규칙과 같다.
 * - 반복 안함: 지정 시각 (이미 지났으면 null)
 * - 매일/매주/매월/매년: 지정 시각의 시·분(+요일/일/월)과 일치하는 now 이후 첫 시각
 *   (매월 31일처럼 없는 날짜가 있는 달은 건너뛴다)
 */
object AlarmTimeCalculator {
    fun nextTrigger(
        baseMillis: Long,
        rule: AlarmRepeat,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        val base = LocalDateTime.ofInstant(Instant.ofEpochMilli(baseMillis), zone).withSecond(0).withNano(0)
        val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
        val today = now.toLocalDate()
        val time = base.toLocalTime()

        fun LocalDateTime.millis() = atZone(zone).toInstant().toEpochMilli()

        val next: LocalDateTime? = when (rule) {
            AlarmRepeat.NONE -> base.takeIf { it.isAfter(now) }
            AlarmRepeat.DAILY -> today.atTime(time).let { if (it.isAfter(now)) it else it.plusDays(1) }
            AlarmRepeat.WEEKLY -> today.with(TemporalAdjusters.nextOrSame(base.dayOfWeek)).atTime(time)
                .let { if (it.isAfter(now)) it else it.plusWeeks(1) }
            AlarmRepeat.MONTHLY -> (0..48L).asSequence()
                .map { today.withDayOfMonth(1).plusMonths(it) }
                .filter { base.dayOfMonth <= it.lengthOfMonth() }
                .map { it.withDayOfMonth(base.dayOfMonth).atTime(time) }
                .firstOrNull { it.isAfter(now) }
            AlarmRepeat.YEARLY -> (0..8L).asSequence()
                .map { today.year + it.toInt() }
                .mapNotNull { year -> runCatching { LocalDate.of(year, base.month, base.dayOfMonth) }.getOrNull() }
                .map { it.atTime(time) }
                .firstOrNull { it.isAfter(now) }
        }
        return next?.millis()
    }
}
