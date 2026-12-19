package com.hsj.bangida

import androidx.compose.ui.geometry.Offset
import com.hsj.bangida.data.local.AssetProfanityFilter
import com.hsj.bangida.domain.util.ObjectIdGenerator
import com.hsj.bangida.domain.util.RelativeTimeFormatter
import com.hsj.bangida.ui.common.CropMath
import com.hsj.bangida.ui.home.CalendarMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Date

class RelativeTimeFormatterTest {
    private val now = Date(1_700_000_000_000)
    private fun ago(seconds: Long) = Date(now.time - seconds * 1000)

    @Test fun formatsByElapsedTime() {
        assertEquals("방금 전", RelativeTimeFormatter.format(ago(59), now))
        assertEquals("1분 전", RelativeTimeFormatter.format(ago(60), now))
        assertEquals("59분 전", RelativeTimeFormatter.format(ago(3_599), now))
        assertEquals("1시간 전", RelativeTimeFormatter.format(ago(3_600), now))
        assertEquals("6일 전", RelativeTimeFormatter.format(ago(604_799), now))
    }

    @Test fun futureDatesAreTreatedAsNow() {
        assertEquals("방금 전", RelativeTimeFormatter.format(Date(now.time + 60_000), now))
    }

    @Test fun olderThanAWeekShowsDate() {
        assertTrue(RelativeTimeFormatter.format(ago(604_800), now).matches(Regex("""\d{4}\.\d{2}\.\d{2}""")))
    }
}

class ObjectIdGeneratorTest {
    @Test fun generatesUniqueValidIds() {
        val ids = List(1000) { ObjectIdGenerator.generate() }
        assertEquals(1000, ids.toSet().size)
        ids.forEach { assertTrue(ObjectIdGenerator.isValid(it)) }
    }

    @Test fun encodesTimestampInFirstFourBytes() {
        val id = ObjectIdGenerator.generate(epochSeconds = 0x6578_1234)
        assertTrue(id.startsWith("65781234"))
    }

    @Test fun rejectsInvalidIds() {
        assertFalse(ObjectIdGenerator.isValid("123"))
        assertFalse(ObjectIdGenerator.isValid("zzzzzzzzzzzzzzzzzzzzzzzz"))
        assertTrue(ObjectIdGenerator.isValid("64B0C1D2E3F4A5B6C7D8E9F0"))
    }
}

class AssetProfanityFilterTest {
    private val filter = AssetProfanityFilter { "# 주석\n바보\n\n  Bad Word  \n" }

    @Test fun parsesIgnoringCommentsAndBlankLines() {
        assertEquals(setOf("바보", "badword"), AssetProfanityFilter.parse("# 주석\n바보\n\n  Bad Word  \n"))
    }

    @Test fun detectsWordsHiddenWithSpacesOrSymbols() {
        assertTrue(filter.containsProhibitedWord("너 바 보 야"))
        assertTrue(filter.containsProhibitedWord("BAD-word!"))
        assertFalse(filter.containsProhibitedWord("귀여운 강아지"))
        assertFalse(filter.containsProhibitedWord("   "))
    }

    @Test fun emptyDictionaryAllowsEverything() {
        assertFalse(AssetProfanityFilter { null }.containsProhibitedWord("바보"))
    }
}

class CalendarMathTest {
    private val today = LocalDate.of(2026, 12, 8)

    @Test fun weekStartsOnSunday() {
        assertEquals(DayOfWeek.SUNDAY, CalendarMath.weekStart(today).dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 6), CalendarMath.weekStart(today))
    }

    @Test fun monthGridHasSevenColumnsAndAllDays() {
        val weeks = CalendarMath.weeks(YearMonth.of(2026, 2))
        weeks.forEach { assertEquals(7, it.size) }
        assertEquals(28, weeks.flatten().filterNotNull().size)
    }

    @Test fun pageMappingRoundTrips() {
        val date = LocalDate.of(2027, 3, 15)
        assertEquals(YearMonth.of(2027, 3), CalendarMath.monthForPage(CalendarMath.pageForMonth(date, today), today))
        assertEquals(CalendarMath.weekStart(date), CalendarMath.weekStartForPage(CalendarMath.pageForWeek(date, today), today))
        assertEquals(CalendarMath.CENTER_PAGE, CalendarMath.pageForMonth(today, today))
    }

    @Test fun millisRoundTrip() {
        assertEquals(today, CalendarMath.fromMillis(CalendarMath.toMillis(today)))
    }
}

class CropMathTest {
    @Test fun centeredCropOfLandscapeImage() {
        val scale = CropMath.coverScale(2000, 1000, 500f)
        assertEquals(0.5f, scale)
        assertEquals(CropMath.Rect(500, 0, 1000), CropMath.cropRect(2000, 1000, scale, Offset.Zero, 500f))
    }

    @Test fun offsetIsClampedSoCropStaysInsideImage() {
        val scale = CropMath.coverScale(2000, 1000, 500f)
        val clamped = CropMath.clampOffset(Offset(10_000f, 10_000f), 2000, 1000, scale, 500f)
        assertEquals(Offset(250f, 0f), clamped)
        // 오른쪽으로 끝까지 끌면 이미지 왼쪽 끝이 잘린다.
        assertEquals(CropMath.Rect(0, 0, 1000), CropMath.cropRect(2000, 1000, scale, clamped, 500f))
    }

    @Test fun zoomedCropIsSmaller() {
        val rect = CropMath.cropRect(1000, 1000, 1f, Offset.Zero, 500f)
        assertEquals(CropMath.Rect(250, 250, 500), rect)
        assertNotEquals(1000, rect.size)
    }
}
