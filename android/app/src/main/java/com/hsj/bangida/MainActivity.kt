package com.hsj.bangida

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.hsj.bangida.ui.BanGiDaApp
import com.hsj.bangida.ui.adaptive.LocalFoldInfo
import com.hsj.bangida.ui.adaptive.rememberFoldInfo
import com.hsj.bangida.ui.theme.BanGiDaTheme

class MainActivity : ComponentActivity() {
    private var storyOpenRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleNotification(intent)
        setContent {
            // 폴드 상태(힌지 위치·자세)를 화면 전체에 내려준다.
            val foldInfo by rememberFoldInfo(this)
            CompositionLocalProvider(LocalFoldInfo provides foldInfo) {
                BanGiDaTheme { BanGiDaApp(storyOpenRequest = storyOpenRequest) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotification(intent)
    }

    private fun handleNotification(intent: Intent?) {
        if (intent?.getStringExtra(EXTRA_TYPE) == TYPE_STORY_COMMENT) {
            storyOpenRequest++
            (application as BanGiDaApplication).container.analyticsRepository
                .logEvent("story_comment_notification_open", mapOf("storyID" to intent.getStringExtra("storyID")))
        }
    }

    companion object {
        const val EXTRA_TYPE = "type"
        const val TYPE_STORY_COMMENT = "story_comment"
    }
}
