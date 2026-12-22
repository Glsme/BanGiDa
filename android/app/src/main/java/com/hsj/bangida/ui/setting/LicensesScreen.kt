package com.hsj.bangida.ui.setting

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.adaptive.ReadableWidth

private data class Library(val name: String, val license: String, val url: String)

private val libraries = listOf(
    Library("AndroidX (Core, Activity, Lifecycle, Navigation, Room, ExifInterface)", "Apache License 2.0", "https://developer.android.com/jetpack/androidx"),
    Library("Jetpack Compose / Material 3", "Apache License 2.0", "https://developer.android.com/jetpack/compose"),
    Library("Jetpack WindowManager", "Apache License 2.0", "https://developer.android.com/jetpack/androidx/releases/window"),
    Library("Kotlin / kotlinx.coroutines", "Apache License 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    Library("Firebase Android SDK", "Apache License 2.0", "https://github.com/firebase/firebase-android-sdk"),
    Library("Coil", "Apache License 2.0", "https://github.com/coil-kt/coil"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val colors = BanGiDaTheme.colors
    val context = LocalContext.current
    Scaffold(
        containerColor = colors.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("오픈소스 라이브러리", color = colors.tint) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = colors.tint) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = colors.background),
            )
        },
    ) { padding ->
        ReadableWidth(Modifier.padding(padding)) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(libraries) { library ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(library.url))) }
                            .padding(16.dp),
                    ) {
                        Text(library.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.tint)
                        Text(library.license, fontSize = 13.sp, color = colors.memoDarkGray)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
