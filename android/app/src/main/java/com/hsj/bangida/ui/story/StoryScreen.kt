package com.hsj.bangida.ui.story

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import com.hsj.bangida.ui.adaptive.LocalFoldInfo
import com.hsj.bangida.ui.adaptive.PaneSplit
import com.hsj.bangida.ui.adaptive.WindowWidth
import com.hsj.bangida.ui.adaptive.layoutWidth
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryScreen(viewModel: StoryViewModel, onWriteStory: () -> Unit) {
    LaunchedEffect(Unit) { viewModel.loadInitialIfNeeded() }

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = viewModel.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier.fillMaxSize(),
        ) {
            val fold = LocalFoldInfo.current
            var gridOrigin by remember { mutableIntStateOf(0) }
            BoxWithConstraints(Modifier.fillMaxSize().onPlaced { gridOrigin = it.positionInWindow().x.roundToInt() }) {
                // 화면을 둘로 나누는 세로 힌지(책 자세 등)가 있으면 카드가 힌지에 걸치지 않도록 짝수 열을 쓴다.
                val splitHinge = fold?.takeIf { it.isVertical && it.isSeparating }?.bounds
                val columns = when {
                    maxWidth >= WindowWidth.EXPANDED && splitHinge == null -> 3
                    // 2열 전환은 레일을 뺀 너비가 아니라 창 전체 너비로 정한다(레일 전환 기준과 맞춘다).
                    layoutWidth(maxWidth) >= WindowWidth.MEDIUM -> 2
                    else -> 1
                }
                val maxImageHeight = if (columns > 1) maxHeight * 0.6f else maxHeight
                val density = LocalDensity.current
                val (hingeStartPad, hingeEndPad) = if (columns == 2 && splitHinge != null) {
                    val widthPx = with(density) { maxWidth.roundToPx() }
                    PaneSplit.gridPadding(gridOrigin, widthPx, splitHinge.left.roundToInt(), splitHinge.right.roundToInt())
                        .let { (start, end) -> with(density) { start.toDp() to end.toDp() } }
                } else {
                    0.dp to 0.dp
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = hingeStartPad, end = hingeEndPad, bottom = 96.dp),
                ) {
                    itemsIndexed(viewModel.stories, key = { _, story -> story.id }) { index, story ->
                        LaunchedEffect(story.id) { viewModel.loadMoreIfNeeded(story.id) }
                        Column {
                            StoryRow(
                                story = story,
                                showsHotBadge = index < 3 && story.heartCount > 0,
                                maxImageHeight = maxImageHeight,
                                onHeartTap = { viewModel.toggleLike(story.id) },
                                onCommentsChanged = { count, comments -> viewModel.updateComments(story.id, count, comments) },
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = if (index < columns) 16.dp else 44.dp,
                                    bottom = 44.dp,
                                ),
                            )
                            if (columns == 1) HorizontalDivider()
                        }
                    }
                    if (viewModel.isEnd && viewModel.stories.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                "더 이상 불러올 스토리가 없어요.",
                                fontSize = 13.sp,
                                color = BanGiDaTheme.colors.memoDarkGray,
                                modifier = Modifier.padding(vertical = 24.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                    if (!viewModel.isFirebaseAvailable) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                "스토리는 Firebase 설정(google-services.json)을 추가하면 사용할 수 있어요.",
                                fontSize = 14.sp,
                                color = BanGiDaTheme.colors.memoDarkGray,
                                modifier = Modifier.padding(32.dp),
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onWriteStory,
            containerColor = Palette.GreenBlue,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 24.dp)
                .size(56.dp),
        ) { Icon(Icons.Filled.Add, contentDescription = "스토리 작성") }

        if (viewModel.needsAgreement) StoryGuideOverlay(onAgree = viewModel::agree)
    }

    viewModel.errorMessage?.let { MessageDialog(it) { viewModel.errorMessage = null } }
}

@Composable
fun StoryGuideOverlay(onAgree: () -> Unit) {
    val colors = BanGiDaTheme.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            // 뒤의 피드를 누르지 못하게 막는다.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.background)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("스토리 이용 안내 🐶🐱", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.tint)
            Text("이 공간은 반려동물을 사랑하는 사람들을 위한 공간이에요.", fontSize = 14.sp, color = colors.tint)
            Text("모두가 즐겁게 이용할 수 있도록 다음 사항을 꼭 지켜주세요.", fontSize = 14.sp, color = colors.tint)
            Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "• 반려동물과 관련된 사진만 업로드해 주세요.",
                    "• 폭력적이거나 혐오감을 줄 수 있는 콘텐츠는 허용되지 않습니다.",
                    "• 신고된 게시물은 운영자가 검토 후 삭제될 수 있습니다.",
                    "• 댓글에서 서로를 존중해 주세요. 비방·욕설은 제재될 수 있습니다.",
                    "• 신고된 댓글은 운영자가 검토 후 삭제될 수 있습니다.",
                ).forEach { Text(it, fontSize = 12.sp, color = colors.tint) }
            }
            Text("서로를 배려하는 따뜻한 공간을 함께 만들어 주세요.", fontSize = 14.sp, color = colors.tint)
            Button(
                onClick = onAgree,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.GreenBlue, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("동의하고 시작하기", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
