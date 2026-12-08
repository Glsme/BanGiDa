package com.hsj.bangida.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import com.hsj.bangida.ui.common.DiarySection
import com.hsj.bangida.ui.common.appViewModel
import com.hsj.bangida.ui.common.color
import com.hsj.bangida.ui.common.icon
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onWrite: (Category, LocalDate) -> Unit,
    onOpen: (DiaryEntry) -> Unit,
) {
    val viewModel = appViewModel { HomeViewModel(it) }
    val selected by viewModel.selectedDate.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()
    val eventDays by viewModel.eventDays.collectAsStateWithLifecycle()
    var menuExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }

    LaunchedEffect(Unit) { viewModel.logAppOpen() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item(key = "calendar") {
                HomeCalendar(
                    selected = selected,
                    today = today,
                    eventDays = eventDays,
                    onSelect = viewModel::select,
                    onTodayTap = { viewModel.select(LocalDate.now()) },
                    onPickDate = { showDatePicker = true },
                )
            }
            sections.forEach { (category, entries) ->
                item(key = "section-${category.name}") {
                    DiarySection(
                        category = category,
                        entries = entries,
                        imageFile = viewModel::imageFile,
                        onClick = onOpen,
                        onDelete = { viewModel.delete(it) },
                    )
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            FloatingActionButton(
                onClick = { menuExpanded = true },
                containerColor = Palette.GreenBlue,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "새 기록 작성")
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                Category.entries.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.title, color = BanGiDaTheme.colors.tint) },
                        leadingIcon = { Icon(category.icon, contentDescription = null, tint = category.color) },
                        onClick = {
                            menuExpanded = false
                            onWrite(category, selected)
                        },
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = CalendarMath.toUtcMillis(selected))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { viewModel.select(CalendarMath.fromUtcMillis(it)) }
                    showDatePicker = false
                }) { Text("선택 완료") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("취소") } },
        ) {
            DatePicker(state = state)
        }
    }
}
