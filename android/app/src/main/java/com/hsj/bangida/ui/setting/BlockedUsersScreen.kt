package com.hsj.bangida.ui.setting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsj.bangida.AppContainer
import com.hsj.bangida.domain.model.BlockedUser
import com.hsj.bangida.ui.common.MessageDialog
import com.hsj.bangida.ui.common.appViewModel
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.theme.Palette
import kotlinx.coroutines.launch
import com.hsj.bangida.ui.adaptive.ReadableWidth

class BlockedUsersViewModel(private val container: AppContainer) : ViewModel() {
    val users = mutableStateListOf<BlockedUser>()
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
    private var loaded = false

    fun loadIfNeeded() {
        if (loaded) return
        loaded = true
        viewModelScope.launch {
            isLoading = true
            runCatching { container.fetchBlockedUsersUseCase() }
                .onSuccess { users.clear(); users.addAll(it) }
                .onFailure { errorMessage = "차단 목록을 불러오지 못했어요. 다시 시도해 주세요." }
            isLoading = false
        }
    }

    fun unblock(user: BlockedUser) {
        val index = users.indexOf(user).takeIf { it >= 0 } ?: return
        users.removeAt(index)
        viewModelScope.launch {
            runCatching { container.unblockUserUseCase(user.id) }
                .onFailure {
                    users.add(minOf(index, users.size), user)
                    errorMessage = "차단을 해제하지 못했어요. 다시 시도해 주세요."
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedUsersScreen(onBack: () -> Unit) {
    val viewModel = appViewModel { BlockedUsersViewModel(it) }
    val colors = BanGiDaTheme.colors
    LaunchedEffect(Unit) { viewModel.loadIfNeeded() }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("차단 목록", color = colors.tint) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = colors.tint) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = colors.background),
            )
        },
    ) { padding ->
        ReadableWidth(Modifier.padding(padding)) {
            when {
                viewModel.isLoading && viewModel.users.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center), color = Palette.GreenBlue)
                viewModel.users.isEmpty() ->
                    Text("차단한 사용자가 없어요", fontSize = 14.sp, color = colors.memoDarkGray, modifier = Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    items(viewModel.users, key = { it.id }) { user ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(user.nickname, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.tint)
                                Text(user.displayTime, fontSize = 12.sp, color = colors.memoDarkGray)
                            }
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { viewModel.unblock(user) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colors.tint),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            ) { Text("차단 해제", fontSize = 13.sp, color = colors.tint) }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
    viewModel.errorMessage?.let { MessageDialog(it, title = "문제가 발생했어요") { viewModel.errorMessage = null } }
}
