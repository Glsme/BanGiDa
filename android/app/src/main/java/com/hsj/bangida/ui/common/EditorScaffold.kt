package com.hsj.bangida.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Jalnan
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import com.hsj.bangida.ui.adaptive.WindowWidth

/** 작성 화면 공통 틀: 뒤로가기 + 저장 버튼. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScaffold(
    onBack: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean = true,
    title: String = "",
    /** true면 넓은 화면에서 본문을 읽기 좋은 너비로 가운데 정렬한다. 2분할을 직접 그리는 화면은 false. */
    readableWidth: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = BanGiDaTheme.colors
    Scaffold(
        containerColor = colors.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontFamily = Jalnan, fontSize = 20.sp, color = colors.tint) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로", tint = colors.tint)
                    }
                },
                actions = {
                    IconButton(onClick = onSave, enabled = saveEnabled) {
                        Icon(Icons.Outlined.Save, contentDescription = "저장", tint = colors.tint)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = colors.background),
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .fillMaxHeight()
                    .then(if (readableWidth) Modifier.widthIn(max = WindowWidth.READABLE) else Modifier)
                    .fillMaxWidth(),
                content = content,
            )
        }
    }
}
