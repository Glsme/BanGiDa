package com.hsj.bangida.ui.adaptive

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

/** 창 너비 기준 (Material 창 크기 클래스). */
object WindowWidth {
    /** 이 너비부터 펼친 폴드·태블릿으로 보고 내비게이션 레일과 2분할 화면을 쓴다. */
    val MEDIUM: Dp = 600.dp
    val EXPANDED: Dp = 840.dp

    /** 넓은 화면에서 한 줄 글이 너무 길어지지 않도록 하는 본문 최대 너비. */
    val READABLE: Dp = 720.dp
}

/**
 * 내비게이션 레일 등을 빼기 전, 창 전체 너비. 지정되지 않았으면 [Dp.Unspecified].
 * 레일이 본문 너비를 80dp쯤 가져가므로, 본문 너비로 화면 구성을 정하면 폭 673dp 안팎의
 * 폴드에서 레일만 뜨고 2분할은 안 되는 어긋남이 생긴다. 구성 전환은 이 값으로 판단한다.
 */
val LocalWindowWidth = compositionLocalOf { Dp.Unspecified }

/** 화면 구성을 정할 때 쓸 너비. 창 전체 너비를 알면 그 값을, 모르면 [contentWidth]를 쓴다. */
@Composable
fun layoutWidth(contentWidth: Dp): Dp = LocalWindowWidth.current.takeIf { it != Dp.Unspecified } ?: contentWidth

/**
 * 폴더블 기기의 접히는 부분(힌지) 정보.
 * @param bounds 윈도우 좌표(px) 기준 힌지 영역. 갤럭시 Z 폴드처럼 펼쳐져 있으면 폭이 0인 선이다.
 * @param isVertical 세로 힌지(책처럼 좌우로 접힘)인지
 * @param isSeparating 화면이 실제로 두 영역으로 나뉘는지(반쯤 접힘이거나 물리적 틈이 있음)
 * @param isHalfOpened 반쯤 접힌 자세인지
 */
@Immutable
data class FoldInfo(
    val bounds: Rect,
    val isVertical: Boolean,
    val isSeparating: Boolean,
    val isHalfOpened: Boolean,
) {
    /** 가로 힌지로 반쯤 접어 세운 자세(위: 화면, 아래: 받침). */
    val isTabletop: Boolean get() = isHalfOpened && !isVertical

    /** 세로 힌지로 반쯤 접은 책 자세. */
    val isBook: Boolean get() = isHalfOpened && isVertical
}

/** 현재 창의 폴드 정보. 폴더블이 아니거나 접힌(커버 화면) 상태면 null. */
val LocalFoldInfo = compositionLocalOf<FoldInfo?> { null }

fun FoldingFeature.toFoldInfo(): FoldInfo = FoldInfo(
    bounds = Rect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat()),
    isVertical = orientation == FoldingFeature.Orientation.VERTICAL,
    isSeparating = isSeparating,
    isHalfOpened = state == FoldingFeature.State.HALF_OPENED,
)

/** Jetpack WindowManager로 폴드 상태 변화를 구독한다. */
@Composable
fun rememberFoldInfo(activity: Activity): State<FoldInfo?> {
    val flow = remember(activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).map { info ->
            info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()?.toFoldInfo()
        }
    }
    return flow.collectAsStateWithLifecycle(initialValue = null)
}

enum class PaneAxis {
    /** 좌우로 나눈다 (세로 힌지와 맞춘다). */
    SIDE_BY_SIDE,

    /** 위아래로 나눈다 (가로 힌지, 테이블탑 자세와 맞춘다). */
    STACKED,
}

/** 두 영역의 크기를 정하는 순수 계산. 테스트 대상. */
object PaneSplit {
    data class Result(val firstSize: Int, val gap: Int)

    /**
     * 힌지가 컨테이너 안쪽 적당한 위치에 있으면 힌지를 경계로 나누고(힌지 폭만큼 띄운다),
     * 없거나 한쪽이 너무 좁아지면 [defaultFraction] 비율로 나눈다.
     * 모든 값은 같은 축의 윈도우 좌표(px)다.
     */
    fun compute(
        containerStart: Int,
        containerSize: Int,
        hingeStart: Int?,
        hingeEnd: Int?,
        defaultFraction: Float,
        minFraction: Float = 0.3f,
    ): Result {
        if (hingeStart != null && hingeEnd != null && hingeEnd >= hingeStart) {
            val first = hingeStart - containerStart
            val gap = hingeEnd - hingeStart
            val second = containerSize - first - gap
            val min = (containerSize * minFraction).roundToInt()
            if (first >= min && second >= min) return Result(first, gap)
        }
        return Result((containerSize * defaultFraction).roundToInt().coerceIn(0, containerSize), 0)
    }

    /**
     * 2열 그리드의 열 경계를 세로 힌지에 맞추기 위한 좌우 여백(px).
     * 힌지가 컨테이너 밖이면 (0, 0).
     */
    fun gridPadding(containerStart: Int, containerSize: Int, hingeStart: Int, hingeEnd: Int): Pair<Int, Int> {
        val hingeCenter = (hingeStart + hingeEnd) / 2f - containerStart
        if (hingeCenter <= 0f || hingeCenter >= containerSize) return 0 to 0
        val diff = (2 * hingeCenter - containerSize).roundToInt()
        return if (diff >= 0) diff to 0 else 0 to -diff
    }
}

/**
 * 두 화면을 나란히(또는 위아래로) 배치한다. 폴더블에서는 경계를 힌지에 맞춰
 * 내용이 접히는 부분에 걸치지 않게 한다.
 */
@Composable
fun FoldAwareTwoPane(
    axis: PaneAxis,
    modifier: Modifier = Modifier,
    defaultFraction: Float = 0.5f,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
) {
    val fold = LocalFoldInfo.current
    var origin by remember { mutableStateOf(IntOffset.Zero) }
    Layout(
        contents = listOf(first, second),
        modifier = modifier
            .fillMaxSize()
            .onPlaced { origin = it.positionInWindow().round() },
    ) { (firstMeasurables, secondMeasurables), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val sideBySide = axis == PaneAxis.SIDE_BY_SIDE
        val hinge = fold?.takeIf { it.isVertical == sideBySide }?.bounds
        val split = if (sideBySide) {
            PaneSplit.compute(origin.x, width, hinge?.left?.roundToInt(), hinge?.right?.roundToInt(), defaultFraction)
        } else {
            PaneSplit.compute(origin.y, height, hinge?.top?.roundToInt(), hinge?.bottom?.roundToInt(), defaultFraction)
        }
        val total = if (sideBySide) width else height
        val secondSize = (total - split.firstSize - split.gap).coerceAtLeast(0)
        fun fixed(size: Int) = if (sideBySide) Constraints.fixed(size, height) else Constraints.fixed(width, size)
        val firstPlaceables = firstMeasurables.map { it.measure(fixed(split.firstSize)) }
        val secondPlaceables = secondMeasurables.map { it.measure(fixed(secondSize)) }
        layout(width, height) {
            firstPlaceables.forEach { it.place(0, 0) }
            val offset = split.firstSize + split.gap
            secondPlaceables.forEach { if (sideBySide) it.place(offset, 0) else it.place(0, offset) }
        }
    }
}

/** 넓은 화면에서 본문을 읽기 좋은 너비로 가운데 정렬한다. 좁은 화면에서는 그대로 꽉 채운다. */
@Composable
fun ReadableWidth(
    modifier: Modifier = Modifier,
    maxWidth: Dp = WindowWidth.READABLE,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = maxWidth).fillMaxWidth().fillMaxHeight(), content = content)
    }
}
