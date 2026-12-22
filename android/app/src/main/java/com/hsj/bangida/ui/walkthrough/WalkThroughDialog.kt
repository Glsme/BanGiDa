package com.hsj.bangida.ui.walkthrough

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hsj.bangida.R
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * 반려동물 이름 등록/변경 화면 (iOS WalkThroughViewController).
 * 첫 실행에서는 닫을 수 없고, 설정에서 이름을 바꿀 때는 닫을 수 있다.
 */
@Composable
fun WalkThroughDialog(
    title: String,
    initialName: String = "",
    dismissible: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit = {},
) {
    var name by remember { mutableStateOf(initialName) }
    var showEmptyAlert by remember { mutableStateOf(false) }
    val colors = BanGiDaTheme.colors

    fun save() {
        if (name.isEmpty()) showEmptyAlert = true else onSave(name)
    }

    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            // 화면 전체를 덮는 창이라 시스템 바 영역까지 배경을 채운다(회색 딤이 비치지 않도록).
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        val darkTheme = isSystemInDarkTheme()
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                window.setDimAmount(0f)
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.color_dog), contentDescription = null, modifier = Modifier.size(120.dp))
                Column(
                    Modifier
                        .fillMaxWidth(0.8f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.memoBackground)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Text(title, fontSize = 14.sp, color = colors.tint, textAlign = TextAlign.Center)
                    Box(
                        Modifier
                            .fillMaxWidth(0.9f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.background)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (name.isEmpty()) Text("반려 동물 이름", fontSize = 14.sp, color = Palette.LightGray)
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = colors.tint, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(colors.tint),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { save() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    TextButton(onClick = ::save) { Text("저장", color = colors.tint, fontSize = 14.sp) }
                }
            }
        }
    }

    if (showEmptyAlert) MessageDialog("반려 동물 이름을 입력해주세요!") { showEmptyAlert = false }
}
