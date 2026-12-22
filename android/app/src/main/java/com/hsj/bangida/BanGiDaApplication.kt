package com.hsj.bangida

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.firebase.messaging.FirebaseMessaging
import com.hsj.bangida.data.notification.NotificationChannels
import com.hsj.bangida.domain.model.AppIcon
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class BanGiDaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.register(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(AppLifecycleObserver())
        if (container.isFirebaseAvailable) {
            registerUser()
            syncAppIcon()
        }
    }

    /** iOS SceneDelegate.checkUserRegistration 대응: 익명 로그인 → 사용자 문서 → FCM 토큰 저장. */
    private fun registerUser() = container.appScope.launch {
        runCatching {
            container.ensureUserRegisteredUseCase()
            container.updateFCMTokenUseCase.flushPendingToken()
            val token = FirebaseMessaging.getInstance().token.await()
            container.updateFCMTokenUseCase(token)
        }.onFailure { container.analyticsRepository.recordError(it, mapOf("function" to "registerUser")) }
    }

    private fun syncAppIcon() = container.appScope.launch {
        runCatching { container.preferences.pendingAppIcon = container.syncAppIconUseCase().remoteValue }
    }

    /** 아이콘 교체는 앱이 백그라운드로 갈 때 적용한다 (사용 중 런처가 앱을 다시 그리는 것을 피한다). */
    private inner class AppLifecycleObserver : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
            val pending = container.preferences.pendingAppIcon ?: return
            runCatching { container.appIconRepository.apply(AppIcon.fromRemoteValue(pending)) }
        }

        override fun onStart(owner: LifecycleOwner) {
            container.notificationRepository.removeAllDelivered()
        }
    }
}
