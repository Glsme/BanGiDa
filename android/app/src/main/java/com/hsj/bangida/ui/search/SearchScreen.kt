package com.hsj.bangida.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hsj.bangida.AppContainer
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import com.hsj.bangida.domain.util.DateFormats
import com.hsj.bangida.ui.common.DiarySection
import com.hsj.bangida.ui.common.appViewModel
import com.hsj.bangida.ui.common.color
import com.hsj.bangida.ui.common.icon
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.hsj.bangida.ui.adaptive.ReadableWidth

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(private val container: AppContainer) : ViewModel() {
    private val _category = MutableStateFlow(Category.MEMO)
    val category: StateFlow<Category> = _category.asStateFlow()

    val entries: StateFlow<List<DiaryEntry>> = _category
        .flatMapLatest { container.diaryRepository.observeByCategory(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun select(category: Category) {
        _category.value = category
    }

    fun imageFile(name: String) = container.imageRepository.imageFile(name)

    fun delete(entry: DiaryEntry) = viewModelScope.launch {
        runCatching { container.deleteDiaryUseCase(entry) }
    }
}

/** 카테고리 필터로 지난 기록을 모아 본다 (iOS SearchViewController). */
@Composable
fun SearchScreen(onOpen: (DiaryEntry) -> Unit) {
    val viewModel = appViewModel { SearchViewModel(it) }
    val selected by viewModel.category.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()

    ReadableWidth {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Category.entries.forEach { category ->
                    val isSelected = category == selected
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) category.color else Palette.LightGray)
                            .selectable(selected = isSelected, role = Role.Tab) { viewModel.select(category) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(category.icon, contentDescription = category.title, tint = Color.White)
                    }
                }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    DiarySection(
                        category = selected,
                        entries = entries,
                        imageFile = viewModel::imageFile,
                        onClick = onOpen,
                        onDelete = { viewModel.delete(it) },
                        dateText = { DateFormats.day(it.date) },
                    )
                }
                if (entries.isEmpty()) {
                    item {
                        Text(
                            "아직 ${selected.title} 기록이 없어요.",
                            fontSize = 14.sp,
                            color = BanGiDaTheme.colors.memoDarkGray,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
            }
        }
    }
}
