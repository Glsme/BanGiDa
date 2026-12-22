package com.hsj.bangida.ui.write

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.util.DateFormats
import com.hsj.bangida.ui.common.EditorScaffold
import com.hsj.bangida.ui.common.LocalImage
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.common.appViewModel
import com.hsj.bangida.ui.common.color
import com.hsj.bangida.ui.common.rememberCroppedImagePicker
import com.hsj.bangida.ui.home.CalendarMath
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import androidx.compose.foundation.layout.BoxWithConstraints
import com.hsj.bangida.ui.adaptive.FoldAwareTwoPane
import com.hsj.bangida.ui.adaptive.PaneAxis
import com.hsj.bangida.ui.adaptive.WindowWidth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteScreen(category: Category, editingId: String?, initialDate: Long, onDone: () -> Unit) {
    val viewModel = appViewModel(key = "write-$editingId-$category") {
        WriteViewModel(it, category, editingId, initialDate)
    }
    val colors = BanGiDaTheme.colors
    var showDatePicker by remember { mutableStateOf(false) }
    val picker = rememberCroppedImagePicker { viewModel.newImage = it }

    LaunchedEffect(viewModel.isSaved) { if (viewModel.isSaved) onDone() }

    // 사진·날짜 영역
    val details: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            val imageModifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(2.dp, Palette.UltraLightGray, RoundedCornerShape(20.dp))
                .clickable { picker.launch() }
            val newImage = viewModel.newImage
            if (newImage != null) {
                Image(newImage.asImageBitmap(), null, imageModifier, contentScale = ContentScale.Crop)
            } else {
                LocalImage(viewModel.existingImage, imageModifier)
            }
            TextButton(onClick = picker.launch) {
                Text(if (viewModel.hasImage) "이미지 편집" else "이미지 추가", color = Palette.UnaBlue, fontSize = 14.sp)
            }

            HorizontalDivider(color = Palette.UltraLightGray)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("날짜", fontSize = 16.sp, color = colors.memoDarkGray, modifier = Modifier.padding(start = 10.dp))
                Text(
                    DateFormats.day(viewModel.date),
                    fontSize = 16.sp,
                    color = colors.tint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(50.dp))
            }
            HorizontalDivider(color = Palette.UltraLightGray)
            Spacer(Modifier.height(12.dp))
        }
    }
    val memo: @Composable (Modifier) -> Unit = { modifier ->
        MemoField(
            value = viewModel.content,
            onValueChange = { viewModel.content = it },
            placeholder = viewModel.category.placeholder,
            category = viewModel.category,
            modifier = modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
        )
    }

    EditorScaffold(
        onBack = onDone,
        onSave = viewModel::save,
        saveEnabled = !viewModel.isSaving,
        title = viewModel.category.title,
        readableWidth = false,
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if (maxWidth >= WindowWidth.MEDIUM) {
                // 펼친 화면: 왼쪽 사진·날짜 / 오른쪽 메모 (세로 힌지가 있으면 힌지를 경계로)
                FoldAwareTwoPane(
                    axis = PaneAxis.SIDE_BY_SIDE,
                    defaultFraction = 0.45f,
                    first = { details(Modifier.fillMaxSize()) },
                    second = { memo(Modifier.fillMaxSize().padding(top = 12.dp)) },
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    // 사진·날짜는 내용 높이만큼, 메모는 날짜 아래부터 화면 끝까지
                    details(Modifier.fillMaxWidth())
                    memo(Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = CalendarMath.toUtcMillis(CalendarMath.fromMillis(viewModel.date)),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        viewModel.date = CalendarMath.toMillis(CalendarMath.fromUtcMillis(it))
                    }
                    showDatePicker = false
                }) { Text("선택") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("취소") } },
        ) { DatePicker(state = state) }
    }

    viewModel.message?.let { MessageDialog(it) { viewModel.message = null } }
}

/** 카테고리 색을 옅게 깐 메모 입력칸 (iOS textView). */
@Composable
fun MemoField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    category: Category,
    modifier: Modifier = Modifier,
) {
    val colors = BanGiDaTheme.colors
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(category.color.copy(alpha = 0.15f))
            .padding(10.dp),
    ) {
        if (value.isEmpty()) Text(placeholder, color = Palette.LightGray, fontSize = 16.sp)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontSize = 16.sp, color = colors.tint),
            cursorBrush = SolidColor(colors.tint),
            modifier = Modifier.fillMaxSize(),
        )
    }
}
