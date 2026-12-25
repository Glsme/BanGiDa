package com.hsj.bangida.ui

import android.graphics.Rect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.window.layout.FoldingFeature
import androidx.window.testing.layout.FoldingFeature
import androidx.window.testing.layout.TestWindowLayoutInfo
import androidx.window.testing.layout.WindowLayoutInfoPublisherRule
import com.hsj.bangida.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 폴더블 대응 확인. WindowManager 테스트 라이브러리로 실제 기기와 같은 FoldingFeature를 흘려 넣는다.
 * 크기는 갤럭시 Z 폴드 펼친 화면(약 690×830dp) 기준.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FoldableLayoutTest {
    private val publisher = WindowLayoutInfoPublisherRule()
    private val rule = createAndroidComposeRule<MainActivity>()

    @get:Rule val chain: RuleChain = RuleChain.outerRule(publisher).around(rule)

    private fun finishWalkthrough() {
        rule.onNode(hasSetTextAction()).performTextInput("초코")
        rule.onNodeWithText("저장").performClick()
        rule.waitUntilDoesNotExist(hasText("반려동물의 이름을 알려주세요."), 5_000)
    }

    private fun publishFold(state: FoldingFeature.State, orientation: FoldingFeature.Orientation) {
        val decor = rule.activity.window.decorView
        val fold = FoldingFeature(
            windowBounds = Rect(0, 0, decor.width, decor.height),
            state = state,
            orientation = orientation,
        )
        publisher.overrideWindowLayoutInfo(TestWindowLayoutInfo(listOf(fold)))
        rule.waitForIdle()
    }

    private fun bounds(text: String) = rule.onAllNodesWithText(text).onFirst().fetchSemanticsNode().boundsInWindow

    @Test
    @Config(sdk = [35], qualifiers = "w690dp-h830dp-xhdpi")
    fun unfolded_usesRailAndTwoPanes() {
        finishWalkthrough()
        val width = rule.activity.window.decorView.width

        // 왼쪽 내비게이션 레일
        assertTrue("탭이 왼쪽 레일에 있어야 한다", bounds("홈").right < width * 0.2f)
        // 홈: 캘린더(왼쪽)와 기록 목록(오른쪽)이 나란히
        val today = bounds("Today")
        val empty = bounds("이 날의 기록이 없어요.")
        assertTrue(today.right <= empty.left)
        rule.captureScreen("fold_01_unfolded_home")

        // 작성: 사진(왼쪽) / 메모(오른쪽)
        rule.onNodeWithContentDescription("새 기록 작성").performClick()
        rule.onAllNodesWithText("메모").onFirst().performClick()
        rule.waitUntilExactlyOneExists(hasText("오늘 있었던 일을 적어주세요."), 5_000)
        assertTrue(bounds("이미지 추가").right <= bounds("오늘 있었던 일을 적어주세요.").left)
        rule.onNode(hasSetTextAction()).performTextInput("펼친 화면에서 쓴 메모")
        rule.captureScreen("fold_02_unfolded_write")
        rule.onNodeWithContentDescription("저장").performClick()
        rule.waitUntilDoesNotExist(hasSetTextAction(), 10_000)
        rule.waitUntilAtLeastOneExists(hasText("펼친 화면에서 쓴 메모"), 10_000)
        rule.captureScreen("fold_03_unfolded_home_with_memo")

        rule.onNodeWithText("스토리").performClick()
        rule.captureScreen("fold_04_unfolded_story")
        rule.onNodeWithText("설정").performClick()
        rule.waitUntilAtLeastOneExists(hasText("백업"), 5_000)
        rule.captureScreen("fold_05_unfolded_setting")
    }

    /**
     * 폭 673dp 폴드(7.6인치, 420dpi)에서는 레일(80dp)을 빼면 본문이 600dp에 못 미친다.
     * 화면 구성은 창 전체 너비로 정하므로 이때도 레일과 함께 2분할이 되어야 한다.
     */
    @Test
    @Config(sdk = [35], qualifiers = "w673dp-h841dp-xhdpi")
    fun unfoldedNarrow_stillUsesTwoPanes() {
        finishWalkthrough()
        val width = rule.activity.window.decorView.width

        assertTrue("탭이 왼쪽 레일에 있어야 한다", bounds("홈").right < width * 0.2f)
        val today = bounds("Today")
        val empty = bounds("이 날의 기록이 없어요.")
        assertTrue("캘린더와 기록 목록이 나란히 있어야 한다", today.right <= empty.left)
        assertTrue("캘린더 머리글이 왼쪽 영역 안에 다 들어와야 한다", bounds("Sun").left >= bounds("홈").right && today.left > bounds("Sun").left)
        rule.captureScreen("fold_08_unfolded_narrow_home")

        rule.onNodeWithText("스토리").performClick()
        rule.captureScreen("fold_09_unfolded_narrow_story")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w690dp-h830dp-xhdpi")
    fun bookPosture_splitsAtHinge() {
        finishWalkthrough()
        publishFold(FoldingFeature.State.HALF_OPENED, FoldingFeature.Orientation.VERTICAL)
        val hingeX = rule.activity.window.decorView.width / 2f

        // 레일이 있어 화면 중앙(힌지)과 내용 영역 중앙은 다르지만, 분할선은 힌지에 맞아야 한다.
        assertTrue("캘린더가 힌지 왼쪽에 있어야 한다", bounds("Today").right <= hingeX + 1)
        assertTrue("기록 목록이 힌지 오른쪽에 있어야 한다", bounds("이 날의 기록이 없어요.").left >= hingeX - 1)
        rule.captureScreen("fold_06_book_home")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w830dp-h690dp-xhdpi")
    fun tabletopPosture_calendarAboveHinge() {
        finishWalkthrough()
        publishFold(FoldingFeature.State.HALF_OPENED, FoldingFeature.Orientation.HORIZONTAL)
        val hingeY = rule.activity.window.decorView.height / 2f

        assertTrue("캘린더는 위 화면", bounds("Today").bottom <= hingeY + 1)
        assertTrue("기록 목록은 아래 화면", bounds("이 날의 기록이 없어요.").top >= hingeY - 1)
        assertTrue("테이블탑에서는 하단 탭", bounds("홈").top > hingeY)
        rule.captureScreen("fold_07_tabletop_home")
    }
}
