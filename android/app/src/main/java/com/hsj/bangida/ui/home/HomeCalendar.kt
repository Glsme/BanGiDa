package com.hsj.bangida.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RowHeight = 46.dp
private val WeekdaySymbols = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

/**
 * FSCalendar를 대신하는 홈 캘린더 (iOS HomeCalendarView).
 * 좌우로 넘겨 월/주를 이동하고, 위로 끌면 주 단위, 아래로 끌면 월 단위로 바뀐다.
 */
@Composable
fun HomeCalendar(
    selected: LocalDate,
    today: LocalDate,
    eventDays: Set<LocalDate>,
    onSelect: (LocalDate) -> Unit,
    onTodayTap: () -> Unit,
    onPickDate: () -> Unit,
    modifier: Modifier = Modifier,
    /** false면 항상 월 단위로 보여준다(펼친 화면의 왼쪽 영역, 테이블탑 위 화면처럼 공간이 넉넉할 때). */
    collapsible: Boolean = true,
) {
    val colors = BanGiDaTheme.colors
    var savedScope by rememberSaveable { mutableStateOf(CalendarScope.MONTH) }
    val scope = if (collapsible) savedScope else CalendarScope.MONTH
    var dragTotal by remember { mutableFloatStateOf(0f) }

    Column(
        modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(colors.background)
            .then(
                if (collapsible) {
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { dragTotal = 0f },
                            onDragEnd = {
                                if (dragTotal < -40f) savedScope = CalendarScope.WEEK
                                if (dragTotal > 40f) savedScope = CalendarScope.MONTH
                            },
                            onVerticalDrag = { _, amount -> dragTotal += amount },
                        )
                    }
                } else {
                    Modifier
                },
            )
            .animateContentSize()
            .padding(bottom = 8.dp),
    ) {
        key(scope) {
            val initialPage = when (scope) {
                CalendarScope.MONTH -> CalendarMath.pageForMonth(selected, today)
                CalendarScope.WEEK -> CalendarMath.pageForWeek(selected, today)
            }
            val pagerState = rememberPagerState(initialPage = initialPage) { CalendarMath.PAGE_COUNT }
            LaunchedEffect(selected) {
                val target = when (scope) {
                    CalendarScope.MONTH -> CalendarMath.pageForMonth(selected, today)
                    CalendarScope.WEEK -> CalendarMath.pageForWeek(selected, today)
                }
                if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
            }
            val visibleMonth = when (scope) {
                CalendarScope.MONTH -> CalendarMath.monthForPage(pagerState.currentPage, today)
                CalendarScope.WEEK -> {
                    val start = CalendarMath.weekStartForPage(pagerState.currentPage, today)
                    YearMonth.from(if (selected in CalendarMath.week(start)) selected else start)
                }
            }

            CalendarHeader(visibleMonth, onPickDate, onTodayTap)
            Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                WeekdaySymbols.forEach {
                    Text(
                        it,
                        modifier = Modifier.weight(1f),
                        fontSize = 12.sp,
                        color = Palette.LightGray,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            HorizontalPager(state = pagerState, verticalAlignment = Alignment.Top) { page ->
                val weeks: List<List<LocalDate?>> = when (scope) {
                    CalendarScope.MONTH -> CalendarMath.weeks(CalendarMath.monthForPage(page, today))
                    CalendarScope.WEEK -> listOf(CalendarMath.week(CalendarMath.weekStartForPage(page, today)))
                }
                Column {
                    weeks.forEach { week ->
                        Row(Modifier.fillMaxWidth().height(RowHeight)) {
                            week.forEach { date ->
                                Box(Modifier.weight(1f)) {
                                    if (date != null) {
                                        DayCell(
                                            date = date,
                                            isSelected = date == selected,
                                            isToday = date == today,
                                            hasEvent = date in eventDays,
                                            onClick = { onSelect(date) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // 손잡이: 눌러서 월/주 전환 (드래그가 어려운 사용자를 위한 대안)
        if (collapsible) Box(
            Modifier
                .fillMaxWidth()
                .clickable {
                    savedScope = if (savedScope == CalendarScope.MONTH) CalendarScope.WEEK else CalendarScope.MONTH
                }
                .semantics { contentDescription = if (scope == CalendarScope.MONTH) "주 단위로 보기" else "월 단위로 보기" }
                .padding(top = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Palette.UltraLightGray),
            )
        }
    }
}

@Composable
private fun CalendarHeader(month: YearMonth, onPickDate: () -> Unit, onTodayTap: () -> Unit) {
    val formatter = remember { DateTimeFormatter.ofPattern("yyyy.MM", Locale.KOREAN) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            month.format(formatter),
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = BanGiDaTheme.colors.tint,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPickDate) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = "날짜 선택", tint = BanGiDaTheme.colors.memoDarkGray)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onTodayTap) { Text("Today", color = Palette.GreenBlue, fontSize = 14.sp) }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, isSelected: Boolean, isToday: Boolean, hasEvent: Boolean, onClick: () -> Unit) {
    val fill = when {
        isSelected -> Palette.PastelYellow
        isToday -> Palette.GreenBlue
        else -> Color.Transparent
    }
    val label = remember(date) { date.format(DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)) }
    Column(
        Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                selected = isSelected
                if (hasEvent) stateDescription = "기록 있음"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${date.dayOfMonth}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Light,
                color = if (isSelected || isToday) Color.White else BanGiDaTheme.colors.tint,
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (!hasEvent) Color.Transparent else if (isSelected) Palette.GreenBlue else Palette.DarkPink),
        )
        Spacer(Modifier.width(0.dp))
    }
}
