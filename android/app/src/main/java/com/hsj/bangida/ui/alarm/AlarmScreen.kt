package com.hsj.bangida.ui.alarm

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsj.bangida.domain.model.AlarmRepeat
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.util.DateFormats
import com.hsj.bangida.ui.common.CategoryHeader
import com.hsj.bangida.ui.common.EditorScaffold
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.common.appViewModel
import com.hsj.bangida.ui.home.CalendarMath
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import com.hsj.bangida.ui.write.MemoField
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(editingId: String?, onDone: () -> Unit) {
    val viewModel = appViewModel(key = "alarm-$editingId") { AlarmViewModel(it, editingId) }
    val colors = BanGiDaTheme.colors
    val context = LocalContext.current
    var pickerStep by remember { mutableStateOf(0) } // 0: 닫힘, 1: 날짜, 2: 시간
    var repeatExpanded by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf<java.time.LocalDate?>(null) }

    LaunchedEffect(viewModel.isSaved) { if (viewModel.isSaved) onDone() }

    EditorScaffold(onBack = onDone, onSave = viewModel::save) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            CategoryHeader(Category.ALARM, Modifier.padding(top = 12.dp, bottom = 8.dp))
            Text("알람이 울릴 시간을 선택해주세요", fontSize = 12.sp, color = Palette.LightGray)
            Text(
                DateFormats.dayAndTime(viewModel.date),
                fontSize = 16.sp,
                color = colors.tint,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { pickerStep = 1 }
                    .padding(vertical = 15.dp),
            )
            if (!viewModel.canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                    )
                }) {
                    Text(
                        "정확한 시간에 알람을 받으려면 '알람 및 리마인더' 권한을 허용해 주세요.",
                        fontSize = 12.sp,
                        color = Palette.UnaBlue,
                    )
                }
            }
            HorizontalDivider(color = Palette.UltraLightGray)
            Box(Modifier.padding(vertical = 15.dp, horizontal = 16.dp)) {
                Button(
                    onClick = { repeatExpanded = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.AlarmOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) { Text(viewModel.repeatRule.title, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                DropdownMenu(expanded = repeatExpanded, onDismissRequest = { repeatExpanded = false }) {
                    AlarmRepeat.entries.forEach { rule ->
                        DropdownMenuItem(text = { Text(rule.title) }, onClick = {
                            viewModel.repeatRule = rule
                            repeatExpanded = false
                        })
                    }
                }
            }
            HorizontalDivider(color = Palette.UltraLightGray)
            Box(Modifier.padding(vertical = 15.dp), contentAlignment = Alignment.Center) {
                if (viewModel.title.isEmpty()) {
                    Text("제목을 입력해주세요.", color = Palette.LightGray, fontSize = 16.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                BasicTextField(
                    value = viewModel.title,
                    onValueChange = { viewModel.title = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 16.sp, color = colors.tint, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(colors.tint),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            HorizontalDivider(color = Palette.UltraLightGray)
            Spacer(Modifier.height(15.dp))
        }
        MemoField(
            value = viewModel.content,
            onValueChange = { viewModel.content = it },
            placeholder = Category.ALARM.placeholder,
            category = Category.ALARM,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
        )
    }

    val current = LocalDateTime.ofInstant(Instant.ofEpochMilli(viewModel.date), ZoneId.systemDefault())
    if (pickerStep == 1) {
        val state = rememberDatePickerState(initialSelectedDateMillis = CalendarMath.toUtcMillis(current.toLocalDate()))
        DatePickerDialog(
            onDismissRequest = { pickerStep = 0 },
            confirmButton = {
                TextButton(onClick = {
                    pickedDate = state.selectedDateMillis?.let(CalendarMath::fromUtcMillis) ?: current.toLocalDate()
                    pickerStep = 2
                }) { Text("다음") }
            },
            dismissButton = { TextButton(onClick = { pickerStep = 0 }) { Text("취소") } },
        ) { DatePicker(state = state) }
    }
    if (pickerStep == 2) {
        val state = rememberTimePickerState(initialHour = current.hour, initialMinute = current.minute, is24Hour = false)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pickerStep = 0 },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    val day = pickedDate ?: current.toLocalDate()
                    viewModel.date = day.atTime(state.hour, state.minute)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    pickerStep = 0
                }) { Text("선택") }
            },
            dismissButton = { TextButton(onClick = { pickerStep = 0 }) { Text("취소") } },
        )
    }

    viewModel.message?.let { MessageDialog(it) { viewModel.message = null } }
}
