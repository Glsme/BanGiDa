package com.hsj.bangida.data.local

import android.content.Context
import android.content.SharedPreferences
import com.hsj.bangida.domain.repository.FcmTokenStore
import com.hsj.bangida.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.json.JSONObject

/** iOS UserDefaults 키를 그대로 쓴다. */
class PreferencesStore(context: Context) : UserPreferencesRepository, FcmTokenStore {
    private val prefs: SharedPreferences = context.getSharedPreferences("bangida", Context.MODE_PRIVATE)

    override fun getPetName(): String? = prefs.getString(KEY_NAME, null)
    override fun setPetName(name: String) = prefs.edit().putString(KEY_NAME, name).apply()
    override fun clearPetName() = prefs.edit().remove(KEY_NAME).apply()
    override fun isFirstLaunchCompleted(): Boolean = prefs.getBoolean(KEY_FIRST, false)
    override fun setFirstLaunchCompleted(completed: Boolean) = prefs.edit().putBoolean(KEY_FIRST, completed).apply()
    override fun storyAgreementVersion(): Int = prefs.getInt(KEY_STORY_AGREEMENT_VERSION, 0)
    override fun setStoryAgreementVersion(version: Int) =
        prefs.edit().putInt(KEY_STORY_AGREEMENT_VERSION, version).apply()

    override fun observePetName(): Flow<String?> = callbackFlow {
        trySend(getPetName())
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_NAME || key == null) trySend(getPetName())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override fun pendingToken(): String? = prefs.getString(KEY_PENDING_FCM, null)
    override fun setPendingToken(token: String?) =
        prefs.edit().apply { if (token == null) remove(KEY_PENDING_FCM) else putString(KEY_PENDING_FCM, token) }.apply()

    override fun storedToken(uid: String): String? =
        storedTokens().optString(uid).takeIf { it.isNotEmpty() }

    override fun store(token: String, uid: String) {
        val tokens = storedTokens().put(uid, token)
        prefs.edit().putString(KEY_STORED_FCM, tokens.toString()).apply()
    }

    private fun storedTokens(): JSONObject =
        runCatching { JSONObject(prefs.getString(KEY_STORED_FCM, "{}") ?: "{}") }.getOrDefault(JSONObject())

    /** 예약된 알람 ID 목록 (안드로이드는 예약 알람 전체 취소 API가 없어 직접 기록한다). */
    fun scheduledAlarmIds(): Set<String> = prefs.getStringSet(KEY_SCHEDULED_ALARMS, emptySet()).orEmpty()
    fun setScheduledAlarmIds(ids: Set<String>) = prefs.edit().putStringSet(KEY_SCHEDULED_ALARMS, ids).apply()

    var pendingAppIcon: String?
        get() = prefs.getString(KEY_PENDING_APP_ICON, null)
        set(value) = prefs.edit().putString(KEY_PENDING_APP_ICON, value).apply()

    companion object {
        const val KEY_FIRST = "first"
        const val KEY_NAME = "name"
        const val KEY_STORY_AGREEMENT_VERSION = "storyAgreementVersion"
        private const val KEY_PENDING_FCM = "pendingFCMToken"
        private const val KEY_STORED_FCM = "storedFCMTokensByUID"
        private const val KEY_SCHEDULED_ALARMS = "scheduledAlarmIds"
        private const val KEY_PENDING_APP_ICON = "pendingAppIcon"
    }
}
