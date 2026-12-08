package com.hsj.bangida.ui.common

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** 화면 좌표의 정사각 크롭 영역을 원본 이미지 픽셀 좌표로 바꾼다. 순수 계산이라 테스트한다. */
object CropMath {
    data class Rect(val left: Int, val top: Int, val size: Int)

    fun coverScale(imageWidth: Int, imageHeight: Int, cropSide: Float): Float =
        max(cropSide / imageWidth, cropSide / imageHeight)

    /** 크롭 영역이 항상 이미지로 채워지도록 이동량을 제한한다. */
    fun clampOffset(offset: Offset, imageWidth: Int, imageHeight: Int, scale: Float, cropSide: Float): Offset {
        val maxX = max(0f, (imageWidth * scale - cropSide) / 2f)
        val maxY = max(0f, (imageHeight * scale - cropSide) / 2f)
        return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
    }

    fun cropRect(imageWidth: Int, imageHeight: Int, scale: Float, offset: Offset, cropSide: Float): Rect {
        // 크롭 영역 중심 = 이미지 중심 - offset (화면 좌표) → 이미지 좌표로 환산
        val side = min((cropSide / scale).roundToInt(), min(imageWidth, imageHeight))
        val centerX = imageWidth / 2f - offset.x / scale
        val centerY = imageHeight / 2f - offset.y / scale
        val left = (centerX - side / 2f).roundToInt().coerceIn(0, imageWidth - side)
        val top = (centerY - side / 2f).roundToInt().coerceIn(0, imageHeight - side)
        return Rect(left, top, side)
    }
}

@Composable
fun ImageCropScreen(bitmap: Bitmap, onCropped: (Bitmap) -> Unit, onCancel: () -> Unit) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cropSide = min(widthPx, heightPx) * 0.9f
        val baseScale = CropMath.coverScale(bitmap.width, bitmap.height, cropSide)
        val scale = baseScale * zoom

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(bitmap) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                        offset = CropMath.clampOffset(offset + pan, bitmap.width, bitmap.height, baseScale * zoom, cropSide)
                    }
                },
        ) {
            val drawWidth = bitmap.width * scale
            val drawHeight = bitmap.height * scale
            drawImage(
                image = imageBitmap,
                dstOffset = IntOffset(
                    (size.width / 2 - drawWidth / 2 + offset.x).roundToInt(),
                    (size.height / 2 - drawHeight / 2 + offset.y).roundToInt(),
                ),
                dstSize = IntSize(drawWidth.roundToInt(), drawHeight.roundToInt()),
            )
            val topLeft = Offset((size.width - cropSide) / 2, (size.height - cropSide) / 2)
            val hole = Path().apply { addRect(androidx.compose.ui.geometry.Rect(topLeft, Size(cropSide, cropSide))) }
            clipPath(hole, clipOp = ClipOp.Difference) { drawRect(Color.Black.copy(alpha = 0.6f)) }
            drawRect(Color.White, topLeft, Size(cropSide, cropSide), style = Stroke(width = 2.dp.toPx()))
        }

        Row(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
        ) {
            TextButton(onClick = onCancel) { Text("취소", color = Color.White) }
            Box(Modifier.weight(1f))
            TextButton(onClick = {
                val rect = CropMath.cropRect(bitmap.width, bitmap.height, scale, offset, cropSide)
                val cropped = Bitmap.createBitmap(bitmap, rect.left, rect.top, rect.size, rect.size)
                val output = if (rect.size > MAX_OUTPUT) Bitmap.createScaledBitmap(cropped, MAX_OUTPUT, MAX_OUTPUT, true) else cropped
                onCropped(output)
            }) { Text("완료", color = Color.White) }
        }
        Text(
            "두 손가락으로 확대하고, 끌어서 위치를 맞춰 주세요.",
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(16.dp),
        )
    }
}

private const val MAX_OUTPUT = 1080

class CroppedImagePicker(val launch: () -> Unit)

/** 사진 선택기 → 정사각 크롭 → 결과 콜백. 권한 요청이 필요 없는 Photo Picker를 쓴다. */
@Composable
fun rememberCroppedImagePicker(onCropped: (Bitmap) -> Unit): CroppedImagePicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Bitmap?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                pending = withContext(Dispatchers.IO) { ImageUtils.decode(context, uri) }
            }
        }
    }
    pending?.let { bitmap ->
        Dialog(
            onDismissRequest = { pending = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            ImageCropScreen(
                bitmap = bitmap,
                onCropped = {
                    pending = null
                    onCropped(it)
                },
                onCancel = { pending = null },
            )
        }
    }
    return remember(launcher) {
        CroppedImagePicker {
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
}
