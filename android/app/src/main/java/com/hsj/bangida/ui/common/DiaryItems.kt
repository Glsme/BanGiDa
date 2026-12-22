package com.hsj.bangida.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.hsj.bangida.R
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import com.hsj.bangida.domain.util.DateFormats
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Jalnan
import java.io.File

/** 카테고리 색 동그라미 + 제목 (iOS MemoHeaderView). */
@Composable
fun CategoryHeader(category: Category, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(category.color),
        )
        Spacer(Modifier.width(8.dp))
        Text(category.title, fontSize = 20.sp, fontFamily = Jalnan, color = BanGiDaTheme.colors.tint)
    }
}

/** 파일이 바뀌어도 새로 읽히도록 수정 시각을 캐시 키에 넣는다. */
@Composable
fun localImageRequest(file: File?): ImageRequest {
    val context = LocalContext.current
    val key = file?.let { "${it.path}:${it.lastModified()}" }
    return ImageRequest.Builder(context)
        .data(file?.takeIf { it.isFile })
        .memoryCacheKey(key)
        .diskCachePolicy(CachePolicy.DISABLED)
        .crossfade(true)
        .build()
}

@Composable
fun LocalImage(file: File?, modifier: Modifier = Modifier, contentDescription: String? = null) {
    AsyncImage(
        model = localImageRequest(file),
        contentDescription = contentDescription,
        placeholder = painterResource(R.drawable.basic_dog),
        error = painterResource(R.drawable.basic_dog),
        fallback = painterResource(R.drawable.basic_dog),
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
fun DiaryRow(
    entry: DiaryEntry,
    imageFile: (String) -> File,
    dateText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BanGiDaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(colors.memoBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (entry.category != Category.ALARM) {
            LocalImage(
                file = entry.photoFileName?.let(imageFile),
                modifier = Modifier
                    .size(70.dp)
                    .clip(RoundedCornerShape(5.dp)),
            )
            Spacer(Modifier.width(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(dateText, fontSize = 12.sp, color = colors.memoDarkGray)
            Text(
                text = if (entry.category == Category.ALARM) entry.alarmTitle ?: "알람" else entry.content,
                fontSize = 14.sp,
                color = colors.tint,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 왼쪽으로 밀어서 삭제 (iOS trailing swipe action). */
@Composable
fun SwipeToDelete(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            // 밀고 있을 때만 빨간 배경을 그린다(둥근 카드 모서리로 비치지 않도록).
            if (state.dismissDirection != SwipeToDismissBoxValue.EndToStart) return@SwipeToDismissBox
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Red)
                    .padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "삭제", tint = Color.White)
            }
        },
    ) { content() }
}

/** 카테고리별로 묶어 둥근 카드에 담는 목록 섹션 (iOS insetGrouped 테이블). */
@Composable
fun DiarySection(
    category: Category,
    entries: List<DiaryEntry>,
    imageFile: (String) -> File,
    onClick: (DiaryEntry) -> Unit,
    onDelete: (DiaryEntry) -> Unit,
    dateText: (DiaryEntry) -> String = { DateFormats.dayAndTime(it.registeredDate) },
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        CategoryHeader(category, Modifier.padding(start = 8.dp, top = 24.dp, bottom = 12.dp))
        Column(Modifier.clip(RoundedCornerShape(10.dp))) {
            entries.forEachIndexed { index, entry ->
                androidx.compose.runtime.key(entry.id) {
                    SwipeToDelete(onDelete = { onDelete(entry) }) {
                        DiaryRow(entry, imageFile, dateText(entry), onClick = { onClick(entry) })
                    }
                }
                if (index < entries.lastIndex) HorizontalDivider(color = BanGiDaTheme.colors.tint.copy(alpha = 0.15f))
            }
        }
    }
}
