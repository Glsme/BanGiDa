package com.hsj.bangida

import com.hsj.bangida.data.backup.BackupCodec
import com.hsj.bangida.data.notification.AlarmTimeCalculator
import com.hsj.bangida.domain.model.AlarmRepeat
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

class AlarmTimeCalculatorTest {
    private val zone = ZoneId.of("Asia/Seoul")
    private fun ms(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()
    private fun next(base: String, rule: AlarmRepeat, now: String) =
        AlarmTimeCalculator.nextTrigger(ms(base), rule, ms(now), zone)

    @Test fun oneShotFiresOnceOnlyInFuture() {
        assertEquals(ms("2026-12-10T09:30"), next("2026-12-10T09:30", AlarmRepeat.NONE, "2026-12-08T12:00"))
        assertNull(next("2026-12-01T09:30", AlarmRepeat.NONE, "2026-12-08T12:00"))
    }

    @Test fun dailyUsesNextMatchingTime() {
        assertEquals(ms("2026-12-09T09:30"), next("2026-01-01T09:30", AlarmRepeat.DAILY, "2026-12-08T12:00"))
        assertEquals(ms("2026-12-08T13:00"), next("2026-01-01T13:00", AlarmRepeat.DAILY, "2026-12-08T12:00"))
    }

    @Test fun weeklyMatchesWeekday() {
        // 2026-12-07은 월요일, 2026-12-08은 화요일
        assertEquals(ms("2026-12-14T09:00"), next("2026-12-07T09:00", AlarmRepeat.WEEKLY, "2026-12-08T12:00"))
    }

    @Test fun monthlySkipsMonthsWithoutTheDay() {
        assertEquals(ms("2026-12-31T08:00"), next("2026-10-31T08:00", AlarmRepeat.MONTHLY, "2026-12-08T12:00"))
        assertEquals(ms("2027-03-31T08:00"), next("2026-10-31T08:00", AlarmRepeat.MONTHLY, "2027-01-31T09:00"))
    }

    @Test fun yearlyOnLeapDayWaitsForLeapYear() {
        assertEquals(ms("2028-02-29T07:00"), next("2024-02-29T07:00", AlarmRepeat.YEARLY, "2026-12-08T12:00"))
    }
}

class BackupCodecTest {
    private val codec = BackupCodec(TimeZone.getTimeZone("Asia/Seoul"))

    @Test fun decodesIosBackupJson() {
        val json = """
            [{"objectId":"64b0c1d2e3f4a5b6c7d8e9f0","type":4,"date":"2026-12-08_09:30:00",
              "regDate":"2026-12-08_10:00:00","animalName":"초코","content":"병원",
              "photo":null,"alarmTitle":null,"repeatRule":0},
             {"objectId":"64b0c1d2e3f4a5b6c7d8e9f1","type":null,"date":"2026-12-08_09:30:00",
              "regDate":"2026-12-08_10:00:00","animalName":"초코","content":"메모","photo":"a.jpg"}]
        """.trimIndent()
        val entries = codec.decode(json)
        assertEquals(Category.HOSPITAL, entries[0].category)
        assertEquals("64b0c1d2e3f4a5b6c7d8e9f0.jpg", entries[0].photoFileName)
        assertEquals(Category.MEMO, entries[1].category)
        assertEquals("a.jpg", entries[1].photoFileName)
        assertEquals(AlarmRepeat.NONE, entries[1].repeatRule)
        val expected = LocalDateTime.parse("2026-12-08T09:30").atZone(ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli()
        assertEquals(expected, entries[0].date)
    }

    @Test fun roundTripsAndUsesIosKeys() {
        val entry = DiaryEntry(
            id = "64b0c1d2e3f4a5b6c7d8e9f2",
            category = Category.ALARM,
            date = 1_765_000_000_000,
            registeredDate = 1_765_000_000_000,
            animalName = "초코",
            content = "산책",
            photoFileName = null,
            alarmTitle = "산책 시간",
            repeatRule = AlarmRepeat.WEEKLY,
        )
        val json = codec.encode(listOf(entry))
        val obj = JSONArray(json).getJSONObject(0)
        assertEquals(1, obj.getInt("type"))
        assertEquals(2, obj.getInt("repeatRule"))
        assertEquals(true, obj.getString("date").matches(Regex("""\d{4}-\d{2}-\d{2}_\d{2}:\d{2}:\d{2}""")))
        val decoded = codec.decode(json).single()
        assertEquals(entry.copy(photoFileName = "${entry.id}.jpg"), decoded)
    }
}
