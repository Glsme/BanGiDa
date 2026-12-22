package com.hsj.bangida.data.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val ALARM = "alarm"
    const val COMMENT = "story_comment"

    fun register(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(ALARM, "알람", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "반려동물 기록에 설정한 알람"
                },
                NotificationChannel(COMMENT, "댓글 알림", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "내 스토리에 달린 새 댓글"
                },
            ),
        )
    }
}
