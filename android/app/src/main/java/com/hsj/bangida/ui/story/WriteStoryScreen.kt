package com.hsj.bangida.ui.story

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsj.bangida.AppContainer
import com.hsj.bangida.R
import com.hsj.bangida.domain.policy.FirebaseNotConfiguredException
import com.hsj.bangida.domain.policy.StoryPolicy
import com.hsj.bangida.domain.policy.UserError
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.common.ImageUtils
import com.hsj.bangida.ui.common.appViewModel
import com.hsj.bangida.ui.common.rememberCroppedImagePicker
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import com.hsj.bangida.ui.adaptive.FoldAwareTwoPane
import com.hsj.bangida.ui.adaptive.PaneAxis
import com.hsj.bangida.ui.adaptive.WindowWidth

class WriteStoryViewModel(private val container: AppContainer) : ViewModel() {
    var image by mutableStateOf<Bitmap?>(null)
    var text by mutableStateOf("")
        private set
    var isSharing by mutableStateOf(false)
        private set
    var didFinish by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)

    val isShareEnabled: Boolean get() = !isSharing && image != null && text.isNotBlank()

    fun updateText(value: String) {
        text = value.take(StoryPolicy.MAX_TEXT_LENGTH)
    }

    fun share() {
        val bitmap = image ?: return
        if (!isShareEnabled) return
        isSharing = true
        viewModelScope.launch {
            try {
                val data = withContext(Dispatchers.Default) { ImageUtils.jpeg(bitmap, 70) }
                container.writeStoryUseCase(data, text)
                container.analyticsRepository.logEvent("Write_Story")
                didFinish = true
            } catch (error: Exception) {
                container.analyticsRepository.recordError(error, mapOf("function" to "WriteStoryViewModel.share"))
                errorMessage = when (error) {
                    is UserError, is FirebaseNotConfiguredException -> error.message
                    else -> "스토리를 공유하지 못했어요. 다시 시도해 주세요."
                }
            } finally {
                isSharing = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteStoryScreen(onClose: () -> Unit, onShared: () -> Unit) {
    val viewModel = appViewModel { WriteStoryViewModel(it) }
    val colors = BanGiDaTheme.colors
    val picker = rememberCroppedImagePicker { viewModel.image = it }

    LaunchedEffect(viewModel.didFinish) { if (viewModel.didFinish) onShared() }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "닫기", tint = colors.tint) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = colors.background),
            )
        },
    ) { padding ->
        // 사진 영역
        val photoPart: @Composable ColumnScope.() -> Unit = {
            val imageModifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
            val bitmap = viewModel.image
            if (bitmap != null) {
                Image(bitmap.asImageBitmap(), contentDescription = "선택한 사진", modifier = imageModifier, contentScale = ContentScale.FillWidth)
            } else {
                Image(painterResource(R.drawable.basic_dog), contentDescription = null, modifier = imageModifier, contentScale = ContentScale.FillWidth)
            }
            OutlinedButton(
                onClick = picker.launch,
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.2f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color.Black),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("앨범에서 선택", fontSize = 12.sp)
            }

        }
        // 글·공유 영역
        val textPart: @Composable ColumnScope.() -> Unit = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.memoBackground)
                    .padding(12.dp),
            ) {
                if (viewModel.text.isEmpty()) Text("반려동물 이야기를 들려주세요.", fontSize = 12.sp, color = Palette.LightGray)
                BasicTextField(
                    value = viewModel.text,
                    onValueChange = viewModel::updateText,
                    textStyle = TextStyle(fontSize = 12.sp, color = colors.tint),
                    cursorBrush = SolidColor(colors.tint),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                )
            }
            Text(
                "${viewModel.text.length}/${StoryPolicy.MAX_TEXT_LENGTH}",
                fontSize = 12.sp,
                color = colors.tint.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
            Button(
                onClick = viewModel::share,
                enabled = viewModel.isShareEnabled,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Palette.GreenBlue,
                    contentColor = Color.White,
                    disabledContainerColor = Color.Gray,
                    disabledContentColor = Color.White,
                ),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                if (viewModel.isSharing) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("공유하기", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        val column: @Composable (Modifier, @Composable ColumnScope.() -> Unit) -> Unit = { modifier, part ->
            Column(
                modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = part,
            )
        }
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            if (maxWidth >= WindowWidth.MEDIUM) {
                // 펼친 화면: 왼쪽 사진 / 오른쪽 글 (세로 힌지가 있으면 힌지를 경계로)
                FoldAwareTwoPane(
                    axis = PaneAxis.SIDE_BY_SIDE,
                    first = { column(Modifier.fillMaxSize()) { photoPart() } },
                    second = { column(Modifier.fillMaxSize()) { textPart() } },
                )
            } else {
                column(Modifier.fillMaxSize()) {
                    photoPart()
                    textPart()
                }
            }
        }
    }

    viewModel.errorMessage?.let { MessageDialog(it) { viewModel.errorMessage = null } }
}
