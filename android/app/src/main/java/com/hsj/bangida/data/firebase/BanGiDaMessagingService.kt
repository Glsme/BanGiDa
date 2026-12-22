package com.hsj.bangida.data.firebase

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.hsj.bangida.BanGiDaApplication
import com.hsj.bangida.MainActivity
import com.hsj.bangida.R
import com.hsj.bangida.data.notification.NotificationChannels
import kotlinx.coroutines.launch

/**
 * 댓글 푸시(Cloud Functions `onStoryCommentCreated`)를 받는다.
 * 백그라운드에서는 시스템이 notification 페이로드를 표시하고, 눌렀을 때 data(type, storyID)가
 * MainActivity 인텐트 extra로 전달된다. 포그라운드에서는 여기서 직접 표시한다.
 */
class BanGiDaMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val container = (application as BanGiDaApplication).container
        container.appScope.launch {
            runCatching { container.updateFCMTokenUseCase(token) }
                .onFailure { container.analyticsRepository.recordError(it, mapOf("function" to "onNewToken")) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        message.data.forEach { (key, value) -> intent.putExtra(key, value) }
        val pending = PendingIntent.getActivity(
            this,
            message.messageId?.hashCode() ?: 0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val built = NotificationCompat.Builder(this, NotificationChannels.COMMENT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(this).notify(message.messageId?.hashCode() ?: 0, built)
    }
}
