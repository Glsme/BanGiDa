package com.hsj.bangida.domain.usecase

import com.hsj.bangida.domain.model.AppIcon
import com.hsj.bangida.domain.repository.AppIconRemoteRepository

/**
 * 지난 실행에서 받아 둔 원격 설정을 활성화해 적용할 아이콘을 정하고,
 * 다음 실행을 위해 새 값을 미리 받아 둔다. (iOS SyncAppIconUseCase와 같은 흐름)
 * 실제 아이콘 교체는 앱이 백그라운드로 갈 때 한다 (런처 재시작을 피하기 위해).
 */
class SyncAppIconUseCase(private val remote: AppIconRemoteRepository) {
    suspend operator fun invoke(): AppIcon {
        val icon = remote.activateFetchedIcon()
        remote.fetchForNextLaunch()
        return icon
    }
}
