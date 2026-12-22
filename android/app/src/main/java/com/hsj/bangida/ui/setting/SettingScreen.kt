package com.hsj.bangida.ui.setting

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hsj.bangida.BuildConfig
import com.hsj.bangida.ui.common.ConfirmDialog
import com.hsj.bangida.ui.common.LocalImage
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.common.appViewModel
import com.hsj.bangida.ui.common.rememberCroppedImagePicker
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import com.hsj.bangida.ui.walkthrough.WalkThroughDialog
import kotlinx.coroutines.launch
import com.hsj.bangida.ui.adaptive.ReadableWidth

private const val CONTACT_EMAIL = "glasses.str.man@gmail.com"

@Composable
fun SettingScreen(
    onOpenBlockedUsers: () -> Unit,
    onOpenLicenses: () -> Unit,
    onDataReset: () -> Unit,
    onDataRestored: () -> Unit,
) {
    val viewModel = appViewModel { SettingViewModel(it) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val petName by viewModel.petName.collectAsStateWithLifecycle()
    val colors = BanGiDaTheme.colors
    var showRename by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadCommentNotificationEnabled() }

    val profilePicker = rememberCroppedImagePicker { viewModel.saveProfileImage(it) }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                if (viewModel.restore { context.contentResolver.openInputStream(uri) }) onDataRestored()
            }
        }
    }

    fun backup() = scope.launch {
        val file = viewModel.createBackup() ?: return@launch
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/zip")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "백업 파일 내보내기"))
    }

    fun review() {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
        try {
            context.startActivity(market)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")),
            )
        }
    }

    fun contact() {
        val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(CONTACT_EMAIL))
            .putExtra(Intent.EXTRA_SUBJECT, "반기다 문의사항 -")
        try {
            context.startActivity(mail)
        } catch (_: ActivityNotFoundException) {
            viewModel.message = "메일 앱을 등록해주시거나 $CONTACT_EMAIL 으로 문의주세요."
        }
    }

    ReadableWidth {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    key(viewModel.profileVersion) {
                        LocalImage(
                            file = viewModel.profileFile,
                            contentDescription = "프로필 이미지",
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .border(2.dp, Palette.UltraLightGray, RoundedCornerShape(7.dp)),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        TextButton(onClick = { showRename = true }) {
                            Text(petName ?: "이름을 입력해주세요", fontSize = 18.sp, color = colors.tint)
                        }
                        TextButton(onClick = profilePicker.launch) {
                            Text("프로필 이미지 변경", fontSize = 14.sp, color = Palette.UnaBlue)
                        }
                    }
                }
            }
            item { SectionHeader("데이터") }
            item { SettingRow("백업", onClick = ::backup) }
            item { SettingRow("복구", onClick = { confirmRestore = true }) }
            item { SettingRow("초기화", onClick = { confirmReset = true }) }
            item { SectionHeader("서비스") }
            item { SettingRow("리뷰 남기기", onClick = ::review) }
            item { SettingRow("문의하기", onClick = ::contact) }
            item { SettingRow("차단 목록", onClick = onOpenBlockedUsers) }
            item {
                SettingRow("댓글 알림") {
                    Switch(
                        checked = viewModel.isCommentNotificationEnabled,
                        onCheckedChange = viewModel::changeCommentNotificationEnabled,
                        enabled = viewModel.isFirebaseAvailable,
                        colors = SwitchDefaults.colors(checkedTrackColor = Palette.GreenBlue),
                    )
                }
            }
            item { SectionHeader("앱 정보") }
            item { SettingRow("오픈소스 라이브러리", onClick = onOpenLicenses) }
            item {
                SettingRow("버전 정보") { Text(BuildConfig.VERSION_NAME, fontSize = 14.sp, color = colors.memoDarkGray) }
            }
        }
        if (viewModel.isWorking) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Palette.GreenBlue)
    }

    if (showRename) {
        WalkThroughDialog(
            title = "반려동물의 이름을 변경해주세요.",
            initialName = petName.orEmpty(),
            dismissible = true,
            onSave = {
                viewModel.rename(it)
                showRename = false
            },
            onDismiss = { showRename = false },
        )
    }
    if (confirmRestore) {
        ConfirmDialog(
            message = "데이터 복구 시 기존 데이터는 삭제됩니다. \n\n복구를 진행할까요?",
            onConfirm = { restorePicker.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) },
            onDismiss = { confirmRestore = false },
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            message = "데이터 초기화 시 기존 데이터는 전부 사라집니다. \n\n데이터 초기화를 진행할까요?",
            onConfirm = {
                scope.launch {
                    viewModel.reset()
                    onDataReset()
                }
            },
            onDismiss = { confirmReset = false },
        )
    }
    viewModel.message?.let { MessageDialog(it) { viewModel.message = null } }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = BanGiDaTheme.colors.tint,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingRow(
    title: String,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = BanGiDaTheme.colors
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, fontSize = 16.sp, color = colors.tint)
            when {
                trailing != null -> trailing()
                onClick != null -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Palette.LightGray)
            }
        }
        HorizontalDivider(Modifier.padding(start = 16.dp), color = colors.tint.copy(alpha = 0.1f))
    }
}
