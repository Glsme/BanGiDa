package com.hsj.bangida.data.firebase

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.hsj.bangida.BuildConfig
import com.hsj.bangida.domain.model.AppIcon
import com.hsj.bangida.domain.repository.AnalyticsRepository
import com.hsj.bangida.domain.repository.AppIconRemoteRepository
import kotlinx.coroutines.tasks.await

class FirebaseAnalyticsRepository(
    private val analytics: FirebaseAnalytics,
    private val crashlytics: FirebaseCrashlytics,
) : AnalyticsRepository {
    override fun logEvent(name: String, parameters: Map<String, Any?>?) {
        val bundle = Bundle()
        parameters?.forEach { (key, value) ->
            when (value) {
                is Int -> bundle.putLong(key, value.toLong())
                is Long -> bundle.putLong(key, value)
                is Double -> bundle.putDouble(key, value)
                null -> Unit
                else -> bundle.putString(key, value.toString())
            }
        }
        // Firebase 이벤트 이름은 영문/숫자/밑줄만 허용한다.
        analytics.logEvent(name.replace(Regex("[^A-Za-z0-9_]"), "_"), bundle)
    }

    override fun recordError(error: Throwable, info: Map<String, Any?>?) {
        info?.forEach { (key, value) -> crashlytics.setCustomKey(key, value.toString()) }
        crashlytics.recordException(error)
    }
}

/** google-services.json 없이 빌드했을 때 쓰는 대체 구현. */
object LogcatAnalyticsRepository : AnalyticsRepository {
    override fun logEvent(name: String, parameters: Map<String, Any?>?) {
        android.util.Log.d("BanGiDa", "event $name $parameters")
    }

    override fun recordError(error: Throwable, info: Map<String, Any?>?) {
        android.util.Log.w("BanGiDa", "error $info", error)
    }
}

class FirebaseAppIconRemoteRepository(private val remoteConfig: FirebaseRemoteConfig) : AppIconRemoteRepository {
    init {
        remoteConfig.setDefaultsAsync(mapOf(KEY to AppIcon.DEFAULT.remoteValue))
        if (BuildConfig.DEBUG) {
            remoteConfig.setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder().setMinimumFetchIntervalInSeconds(0).build(),
            )
        }
    }

    override suspend fun activateFetchedIcon(): AppIcon {
        runCatching { remoteConfig.activate().await() }
        return AppIcon.fromRemoteValue(remoteConfig.getString(KEY))
    }

    override suspend fun fetchForNextLaunch() {
        runCatching { remoteConfig.fetch().await() }
    }

    private companion object {
        const val KEY = "app_icon_name"
    }
}
