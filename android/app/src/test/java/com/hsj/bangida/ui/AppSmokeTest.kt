package com.hsj.bangida.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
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
import com.hsj.bangida.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 에뮬레이터 없이 JVM(Robolectric)에서 실제 MainActivity를 띄워 주요 흐름이 죽지 않고 동작하는지 확인한다.
 * Firebase 설정이 없는 상태이므로 스토리 탭은 "서버 기능을 쓸 수 없음" 상태로 뜨는 것이 정상이다.
 * 화면 캡처는 app/build/smoke-screenshots/ 에 저장된다.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
class AppSmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    /**
     * 화면에 떠 있는 모든 윈도우(Activity + 다이얼로그)를 한 장으로 그린다.
     * 다이얼로그는 반투명 딤 위에 가운데 정렬로 그린다(스모크 확인용 근사치).
     */
    private fun capture(name: String) {
        rule.waitForIdle()
        val dir = File("build/smoke-screenshots").apply { mkdirs() }
        val global = Class.forName("android.view.WindowManagerGlobal")
        val instance = global.getMethod("getInstance").invoke(null)
        @Suppress("UNCHECKED_CAST")
        val views = (global.getMethod("getWindowViews").invoke(instance) as List<View>).filter { it.isShown }
        val base = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        base.draw(canvas)
        views.filter { it !== base && it.width > 0 && it.height > 0 }.forEach { view ->
            canvas.drawColor(0x66000000)
            canvas.save()
            canvas.translate((base.width - view.width) / 2f, (base.height - view.height) / 2f)
            view.draw(canvas)
            canvas.restore()
        }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun walkthroughWriteMemoAndVisitTabs() {
        // 첫 실행: 반려동물 이름 입력
        rule.onNodeWithText("반려동물의 이름을 알려주세요.").assertExists()
        capture("01_walkthrough")
        rule.onNode(hasSetTextAction()).performTextInput("초코")
        rule.onNodeWithText("저장").performClick()
        rule.waitUntilDoesNotExist(hasText("반려동물의 이름을 알려주세요."), 5_000)
        capture("02_home_empty")

        // 메모 작성
        rule.onNodeWithContentDescription("새 기록 작성").performClick()
        rule.onAllNodesWithText("메모").onFirst().performClick()
        rule.waitUntilExactlyOneExists(hasText("오늘 있었던 일을 적어주세요."), 5_000)
        rule.onNode(hasSetTextAction()).performTextInput("산책을 다녀왔어요")
        capture("03_write_memo")
        rule.onNodeWithContentDescription("저장").performClick()

        // 작성 화면이 닫히고 홈 목록에 방금 쓴 메모가 보인다
        rule.waitUntilDoesNotExist(hasSetTextAction(), 10_000)
        rule.waitUntilAtLeastOneExists(hasText("산책을 다녀왔어요"), 10_000)
        capture("04_home_with_memo")

        // 알람 작성 화면이 열린다
        rule.onNodeWithContentDescription("새 기록 작성").performClick()
        rule.onAllNodesWithText("알람").onFirst().performClick()
        rule.waitUntilAtLeastOneExists(hasText("알람 메모를 적어주세요."), 5_000)
        capture("05_alarm")
        rule.onNodeWithContentDescription("뒤로").performClick()

        rule.onNodeWithText("검색").performClick()
        rule.waitUntilAtLeastOneExists(hasText("산책을 다녀왔어요"), 10_000)
        capture("06_search")

        rule.onNodeWithText("스토리").performClick()
        capture("07_story")

        rule.onNodeWithText("설정").performClick()
        rule.waitUntilAtLeastOneExists(hasText("초코"), 5_000)
        rule.onNodeWithText("백업").assertExists()
        capture("08_setting")
    }
}
