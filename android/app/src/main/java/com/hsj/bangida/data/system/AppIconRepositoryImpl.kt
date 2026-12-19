package com.hsj.bangida.data.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.hsj.bangida.domain.model.AppIcon
import com.hsj.bangida.domain.repository.AppIconRepository

/** AndroidManifest의 activity-alias 중 하나만 켜서 런처 아이콘을 바꾼다. */
class AppIconRepositoryImpl(private val context: Context) : AppIconRepository {
    private val packageManager = context.packageManager

    private fun component(icon: AppIcon) = ComponentName(context, "${context.packageName}.${aliasName(icon)}")

    override val currentIcon: AppIcon
        get() = AppIcon.entries.firstOrNull { icon ->
            when (packageManager.getComponentEnabledSetting(component(icon))) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> icon == AppIcon.DEFAULT
                else -> false
            }
        } ?: AppIcon.DEFAULT

    override fun apply(icon: AppIcon) {
        if (icon == currentIcon) return
        // 새 alias를 먼저 켜야 런처에서 앱이 잠깐 사라지는 일을 줄일 수 있다.
        packageManager.setComponentEnabledSetting(
            component(icon),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        AppIcon.entries.filter { it != icon }.forEach {
            packageManager.setComponentEnabledSetting(
                component(it),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    companion object {
        fun aliasName(icon: AppIcon) = when (icon) {
            AppIcon.DEFAULT -> "LauncherDefault"
            AppIcon.WINTER -> "LauncherWinter"
            AppIcon.AUTUMN -> "LauncherAutumn"
        }
    }
}
