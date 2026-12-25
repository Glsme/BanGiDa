package com.hsj.bangida.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.hsj.bangida.domain.model.Story
import com.hsj.bangida.ui.story.StoryRow
import com.hsj.bangida.ui.theme.BanGiDaTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * 스토리 카드의 사진 영역 확인. 네트워크 대신 정해진 크기의 그림을 돌려주는 이미지 로더를 끼워,
 * 사진 비율과 화면 크기에 따라 사진·HOT 배지·신고 버튼이 어디에 놓이는지 본다.
 * 화면 캡처는 app/build/smoke-screenshots/ 에 저장된다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoryRowLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    /** "test://가로x세로" 주소를 그 크기의 단색 그림으로 바꿔 준다. */
    @Before
    fun installFakeImageLoader() {
        val context = rule.activity.applicationContext
        val loader = ImageLoader.Builder(context)
            .components {
                add(
                    Interceptor { chain ->
                        val (width, height) = chain.request.data.toString().removePrefix("test://").split("x").map { it.toInt() }
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(200, 170, 120)) }
                        SuccessResult(BitmapDrawable(context.resources, bitmap), chain.request, DataSource.MEMORY)
                    },
                )
            }
            .build()
        Coil.setImageLoader(loader)
    }

    @After
    fun resetImageLoader() = Coil.reset()

    private fun story(imageWidth: Int, imageHeight: Int) = Story(
        id = "story",
        writerUID = "writer",
        imageURL = "test://${imageWidth}x$imageHeight",
        time = "방금 전",
        nickname = "초코",
        text = "산책 다녀왔어요",
        isHearted = false,
        heartCount = 3,
        commentCount = 0,
        previewComments = emptyList(),
    )

    private fun show(imageWidth: Int, imageHeight: Int, maxImageHeight: Dp) {
        rule.setContent {
            BanGiDaTheme {
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    StoryRow(
                        story = story(imageWidth, imageHeight),
                        showsHotBadge = true,
                        maxImageHeight = maxImageHeight,
                        onHeartTap = {},
                        onCommentsChanged = { _, _ -> },
                    )
                }
            }
        }
        // 그림을 불러오면 사진 영역이 그 비율로 다시 잡힌다.
        val expected = imageWidth.toFloat() / imageHeight
        rule.waitUntil(5_000) { image().let { abs(it.width / it.height - expected) < 0.02f } }
    }

    private fun image(): Rect = rule.onNodeWithContentDescription("초코님의 스토리 사진").fetchSemanticsNode().boundsInWindow
    private fun report(): Rect = rule.onNodeWithContentDescription("스토리 신고").fetchSemanticsNode().boundsInWindow
    private fun hot(): Rect = rule.onNodeWithText("HOT").fetchSemanticsNode().boundsInWindow
    private fun likes(): Rect = rule.onNodeWithContentDescription("좋아요").fetchSemanticsNode().boundsInWindow

    private fun assertOverlaysOnImage() {
        val image = image()
        assertTrue("HOT 배지가 사진 위에 있어야 한다", hot().left >= image.left && hot().right <= image.right && hot().top >= image.top)
        assertTrue("신고 버튼이 사진 위에 있어야 한다", report().left >= image.left && report().right <= image.right + 1 && report().top >= image.top)
        assertTrue("좋아요 줄은 사진 아래에 있어야 한다", likes().top >= image.bottom)
    }

    private fun contentWidth(): Float = rule.activity.window.decorView.width - 2 * 16 * rule.density.density

    private fun assertFillsWidth() {
        assertEquals("사진이 카드 너비를 꽉 채워야 한다", contentWidth(), image().width, 2f)
    }

    private fun assertCentered() {
        val image = image()
        val center = rule.activity.window.decorView.width / 2f
        assertEquals("좁게 그려진 사진은 가운데에 있어야 한다", center, image.center.x, 2f)
    }

    // 일반 폰(1열). 사진 최대 높이는 화면 높이쯤이다.

    @Test
    @Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
    fun phone_portraitPhoto_fillsWidth() {
        show(900, 1600, maxImageHeight = 760.dp)
        assertFillsWidth()
        assertOverlaysOnImage()
        rule.captureScreen("story_row_01_phone_portrait_photo")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
    fun phone_landscapePhoto_fillsWidth() {
        show(1600, 900, maxImageHeight = 760.dp)
        assertFillsWidth()
        assertOverlaysOnImage()
        rule.captureScreen("story_row_02_phone_landscape_photo")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
    fun phone_smallSquarePhoto_isScaledUpToWidth() {
        show(300, 300, maxImageHeight = 760.dp)
        assertFillsWidth()
        assertOverlaysOnImage()
        rule.captureScreen("story_row_03_phone_small_photo")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
    fun phone_veryTallPhoto_isLimitedByHeightAndCentered() {
        show(400, 1600, maxImageHeight = 760.dp)
        assertEquals(760 * rule.density.density, image().height, 2f)
        assertCentered()
        assertOverlaysOnImage()
        rule.captureScreen("story_row_04_phone_very_tall_photo")
    }

    // 펼친 폴드에서 1열로 넓게 그릴 때: 세로 사진이 높이에 걸려 카드보다 좁아지는 경우.

    @Test
    @Config(sdk = [35], qualifiers = "w673dp-h841dp-xhdpi")
    fun wide_portraitPhoto_keepsOverlaysOnPhoto() {
        show(900, 1600, maxImageHeight = 760.dp)
        assertTrue("사진이 카드보다 좁아야 한다", image().width < contentWidth() - 10)
        assertCentered()
        assertOverlaysOnImage()
        rule.captureScreen("story_row_05_wide_portrait_photo")
    }
}
