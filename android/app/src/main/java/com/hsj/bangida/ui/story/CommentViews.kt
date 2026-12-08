package com.hsj.bangida.ui.story

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowCircleUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.ReportTarget
import com.hsj.bangida.domain.policy.CommentPolicy
import com.hsj.bangida.ui.common.ConfirmDialog
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.common.appContainer
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette

@Composable
fun AuthorBadge() {
    Text(
        "작성자",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = Palette.GreenBlue,
        modifier = Modifier
            .clip(CircleShape)
            .background(Palette.GreenBlue.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

/** 피드 카드 하단의 최근 댓글 2개 미리보기. */
@Composable
fun CommentPreview(comments: List<Comment>, commentCount: Int, storyWriterUID: String, onTap: () -> Unit) {
    val colors = BanGiDaTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onTap),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (commentCount == 0) {
            Text("첫 댓글을 남겨보세요", fontSize = 14.sp, color = colors.memoDarkGray)
        } else {
            HorizontalDivider()
            comments.take(CommentPolicy.PREVIEW_COUNT).forEach { comment ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(comment.authorNickname, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.tint)
                    if (comment.authorUID == storyWriterUID) AuthorBadge()
                    Text(comment.text, fontSize = 14.sp, color = colors.tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (commentCount > CommentPolicy.PREVIEW_COUNT) {
                Text("댓글 ${commentCount}개 모두 보기 ›", fontSize = 14.sp, color = colors.tint)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentSheet(
    storyID: String,
    storyWriterUID: String,
    initialCommentCount: Int,
    onCommentsChanged: (Int, List<Comment>) -> Unit,
    onDismiss: () -> Unit,
) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val state = remember(storyID) {
        CommentSheetState(container, scope, storyID, storyWriterUID, initialCommentCount, onCommentsChanged)
    }
    val colors = BanGiDaTheme.colors
    LaunchedEffect(storyID) { state.loadInitial() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = colors.background,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxSize(0.9f)
                .imePadding(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("댓글 ${state.commentCount}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.tint)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "댓글 시트 닫기", tint = Color.Gray) }
            }
            HorizontalDivider()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading && state.comments.isEmpty() ->
                        CircularProgressIndicator(Modifier.align(Alignment.Center), color = Palette.GreenBlue)
                    state.comments.isEmpty() ->
                        Text(
                            "아직 댓글이 없어요. 첫 댓글을 남겨보세요",
                            fontSize = 14.sp,
                            color = colors.memoDarkGray,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                        items(state.comments, key = { it.id }) { comment ->
                            LaunchedEffect(comment.id) { state.loadMoreIfNeeded(comment.id) }
                            CommentRow(
                                comment = comment,
                                isStoryAuthor = comment.authorUID == storyWriterUID,
                                isMine = state.isMine(comment),
                                onDelete = { state.delete(comment) },
                                onBlock = { state.block(comment) },
                            )
                            HorizontalDivider()
                        }
                        if (state.isLoading) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(Modifier.size(24.dp), color = Palette.GreenBlue)
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            CommentInputBar(
                text = state.inputText,
                onTextChange = { state.inputText = it.take(CommentPolicy.MAX_LENGTH) },
                isSending = state.isSending,
                onSend = state::send,
            )
        }
    }

    state.errorMessage?.let { MessageDialog(it, title = "댓글을 처리하지 못했어요") { state.errorMessage = null } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommentRow(
    comment: Comment,
    isStoryAuthor: Boolean,
    isMine: Boolean,
    onDelete: () -> Unit,
    onBlock: () -> Unit,
) {
    val colors = BanGiDaTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = {}, onLongClick = { menuExpanded = true }, onLongClickLabel = "댓글 메뉴")
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(comment.authorNickname, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.tint)
                    if (isStoryAuthor) AuthorBadge()
                }
                Text(comment.displayTime, fontSize = 12.sp, color = colors.memoDarkGray)
            }
            Text(comment.text, fontSize = 14.sp, color = colors.tint)
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            if (isMine) {
                DropdownMenuItem(text = { Text("삭제", color = Color.Red) }, onClick = {
                    menuExpanded = false
                    confirmDelete = true
                })
            } else {
                DropdownMenuItem(text = { Text("신고") }, onClick = {
                    menuExpanded = false
                    showReport = true
                })
                DropdownMenuItem(text = { Text("차단", color = Color.Red) }, onClick = {
                    menuExpanded = false
                    onBlock()
                })
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "댓글을 삭제할까요?",
            message = "삭제한 댓글은 되돌릴 수 없어요.",
            confirmText = "삭제",
            onConfirm = onDelete,
            onDismiss = { confirmDelete = false },
        )
    }
    if (showReport) {
        ReportSheet(
            target = ReportTarget.CommentTarget(comment.storyID, comment.id),
            targetAuthorUID = comment.authorUID,
            contentSnapshot = comment.text,
            onDismiss = { showReport = false },
        )
    }
}

@Composable
private fun CommentInputBar(text: String, onTextChange: (String) -> Unit, isSending: Boolean, onSend: () -> Unit) {
    val colors = BanGiDaTheme.colors
    val remaining = CommentPolicy.MAX_LENGTH - text.length
    val canSend = text.isNotBlank() && !isSending
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.memoBackground)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (text.isEmpty()) Text("댓글을 입력해 주세요", fontSize = 14.sp, color = Palette.LightGray)
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    maxLines = 4,
                    textStyle = TextStyle(fontSize = 14.sp, color = colors.tint),
                    cursorBrush = SolidColor(colors.tint),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (text.length >= CommentPolicy.MAX_LENGTH - 30) {
                Text("$remaining", fontSize = 11.sp, color = if (remaining == 0) Color.Red else colors.memoDarkGray)
            }
        }
        Spacer(Modifier.width(10.dp))
        IconButton(onClick = onSend, enabled = canSend) {
            if (isSending) {
                CircularProgressIndicator(Modifier.size(24.dp), color = Palette.GreenBlue, strokeWidth = 2.dp)
            } else {
                Icon(
                    Icons.Filled.ArrowCircleUp,
                    contentDescription = "댓글 전송",
                    tint = Palette.GreenBlue.copy(alpha = if (canSend) 1f else 0.45f),
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}
