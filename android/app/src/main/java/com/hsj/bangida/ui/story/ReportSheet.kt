package com.hsj.bangida.ui.story

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsj.bangida.domain.model.ReportTarget
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.common.appContainer
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(target: ReportTarget, targetAuthorUID: String, contentSnapshot: String, onDismiss: () -> Unit) {
    val container = appContainer()
    val colors = BanGiDaTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    var reason by remember { mutableStateOf("") }
    var completed by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("신고하기", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.tint)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "닫기", tint = Color.Gray) }
            }
            Text("신고 사유는 선택사항이에요.", fontSize = 13.sp, color = colors.memoDarkGray)
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .background(colors.memoBackground)
                    .padding(8.dp),
            ) {
                if (reason.isEmpty()) Text("신고 사유를 입력해 주세요 (선택)", fontSize = 13.sp, color = Palette.LightGray)
                BasicTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    textStyle = TextStyle(fontSize = 13.sp, color = colors.tint),
                    cursorBrush = SolidColor(colors.tint),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp),
                )
            }
            Button(
                onClick = {
                    keyboard?.hide()
                    // iOS와 같이 접수 안내를 바로 띄우고 전송은 백그라운드로 처리한다.
                    container.appScope.launch {
                        runCatching { container.reportUseCase(target, reason, targetAuthorUID, contentSnapshot) }
                            .onSuccess {
                                val event = if (target is ReportTarget.StoryTarget) "Report_Story" else "Report_Comment"
                                container.analyticsRepository.logEvent(event, mapOf("text" to reason))
                            }
                            .onFailure { container.analyticsRepository.recordError(it, mapOf("function" to "report")) }
                    }
                    completed = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red, contentColor = Color.White),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("신고 접수", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("취소", fontSize = 14.sp, color = Color.Gray)
            }
        }
    }

    if (completed) {
        MessageDialog(
            title = "신고가 접수되었습니다.",
            message = "해당 콘텐츠는 운영 정책에 따라\n24시간 이내에 운영자가 검토 후\n필요한 조치를 취할 예정입니다.",
        ) {
            completed = false
            onDismiss()
        }
    }
}
