package com.hsj.bangida.ui.story

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Report
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hsj.bangida.R
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.ReportTarget
import com.hsj.bangida.domain.model.Story
import com.hsj.bangida.ui.theme.BanGiDaTheme

@Composable
fun StoryRow(
    story: Story,
    showsHotBadge: Boolean,
    maxImageHeight: Dp,
    onHeartTap: () -> Unit,
    onCommentsChanged: (Int, List<Comment>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BanGiDaTheme.colors
    var showReport by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 사진이 최대 높이에 걸려 카드보다 좁게 그려질 때도 HOT 배지와 신고 버튼이 사진 위에 놓이도록,
        // 불러온 사진의 비율로 영역을 사진 크기에 맞추고 가운데에 둔다.
        var aspectRatio by remember(story.imageURL) { mutableStateOf<Float?>(null) }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Box {
                AsyncImage(
                    model = story.imageURL,
                    contentDescription = "${story.nickname}님의 스토리 사진",
                    placeholder = painterResource(R.drawable.basic_dog),
                    error = painterResource(R.drawable.basic_dog),
                    contentScale = ContentScale.Fit,
                    onSuccess = { state ->
                        val size = state.painter.intrinsicSize
                        if (size.isSpecified && size.width > 0f && size.height > 0f) aspectRatio = size.width / size.height
                    },
                    modifier = Modifier
                        .heightIn(max = maxImageHeight)
                        .then(aspectRatio?.let { Modifier.aspectRatio(it) } ?: Modifier.fillMaxWidth())
                        .clip(RoundedCornerShape(12.dp)),
                )
                Row(Modifier.matchParentSize(), verticalAlignment = Alignment.Top) {
                    if (showsHotBadge) {
                        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color.Red, modifier = Modifier.size(20.dp))
                            Text("HOT", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { showReport = true }) {
                        Icon(Icons.Filled.Report, contentDescription = "스토리 신고", tint = Color.Gray)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
            IconButton(onClick = onHeartTap, modifier = Modifier.size(28.dp)) {
                Icon(
                    if (story.isHearted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (story.isHearted) "좋아요 취소" else "좋아요",
                    tint = if (story.isHearted) Color.Red else colors.tint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text("${story.heartCount}", fontSize = 14.sp, color = colors.tint)
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = { showComments = true }, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.AutoMirrored.Outlined.Chat,
                    contentDescription = "댓글 ${story.commentCount}개",
                    tint = colors.tint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text("${story.commentCount}", fontSize = 14.sp, color = colors.tint)
            Spacer(Modifier.weight(1f))
            Text(story.time, fontSize = 14.sp, color = colors.tint)
        }

        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(story.nickname) }
                append(" ")
                append(story.text)
            },
            fontSize = 14.sp,
            color = colors.tint,
            modifier = Modifier.padding(start = 2.dp),
        )

        CommentPreview(
            comments = story.previewComments,
            commentCount = story.commentCount,
            storyWriterUID = story.writerUID,
            onTap = { showComments = true },
        )
    }

    if (showReport) {
        ReportSheet(
            target = ReportTarget.StoryTarget(story.id),
            targetAuthorUID = story.writerUID,
            contentSnapshot = story.text,
            onDismiss = { showReport = false },
        )
    }
    if (showComments) {
        CommentSheet(
            storyID = story.id,
            storyWriterUID = story.writerUID,
            initialCommentCount = story.commentCount,
            onCommentsChanged = onCommentsChanged,
            onDismiss = { showComments = false },
        )
    }
}
