package com.hsj.bangida

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.storage.FirebaseStorage
import com.hsj.bangida.data.backup.BackupRepositoryImpl
import com.hsj.bangida.data.firebase.DefaultAppIconRemoteRepository
import com.hsj.bangida.data.firebase.FirebaseAnalyticsRepository
import com.hsj.bangida.data.firebase.FirebaseAppIconRemoteRepository
import com.hsj.bangida.data.firebase.FirebaseCommentRepository
import com.hsj.bangida.data.firebase.FirebaseStoryRepository
import com.hsj.bangida.data.firebase.FirebaseUserRepository
import com.hsj.bangida.data.firebase.LogcatAnalyticsRepository
import com.hsj.bangida.data.firebase.UnavailableCommentRepository
import com.hsj.bangida.data.firebase.UnavailableStoryRepository
import com.hsj.bangida.data.firebase.UnavailableUserRepository
import com.hsj.bangida.data.local.AssetProfanityFilter
import com.hsj.bangida.data.local.DiaryDatabase
import com.hsj.bangida.data.local.DiaryRepositoryImpl
import com.hsj.bangida.data.local.ImageRepositoryImpl
import com.hsj.bangida.data.local.PreferencesStore
import com.hsj.bangida.data.notification.AlarmScheduler
import com.hsj.bangida.data.system.AppIconRepositoryImpl
import com.hsj.bangida.domain.repository.AnalyticsRepository
import com.hsj.bangida.domain.repository.AppIconRemoteRepository
import com.hsj.bangida.domain.repository.BackupRepository
import com.hsj.bangida.domain.repository.CommentRepository
import com.hsj.bangida.domain.repository.DiaryRepository
import com.hsj.bangida.domain.repository.NotificationRepository
import com.hsj.bangida.domain.repository.StoryRepository
import com.hsj.bangida.domain.repository.UserRepository
import com.hsj.bangida.domain.usecase.BlockUserUseCase
import com.hsj.bangida.domain.usecase.CommentNotificationSettingsUseCase
import com.hsj.bangida.domain.usecase.DeleteCommentUseCase
import com.hsj.bangida.domain.usecase.DeleteDiaryUseCase
import com.hsj.bangida.domain.usecase.EnsureUserRegisteredUseCase
import com.hsj.bangida.domain.usecase.FetchBlockedUsersUseCase
import com.hsj.bangida.domain.usecase.FetchCommentsUseCase
import com.hsj.bangida.domain.usecase.FetchStoriesUseCase
import com.hsj.bangida.domain.usecase.ReportUseCase
import com.hsj.bangida.domain.usecase.ResetDataUseCase
import com.hsj.bangida.domain.usecase.RestoreNotificationsUseCase
import com.hsj.bangida.domain.usecase.SaveAlarmUseCase
import com.hsj.bangida.domain.usecase.SaveDiaryUseCase
import com.hsj.bangida.domain.usecase.SyncAppIconUseCase
import com.hsj.bangida.domain.usecase.ToggleStoryLikeUseCase
import com.hsj.bangida.domain.usecase.UnblockUserUseCase
import com.hsj.bangida.domain.usecase.UpdateAlarmUseCase
import com.hsj.bangida.domain.usecase.UpdateDiaryUseCase
import com.hsj.bangida.domain.usecase.UpdateFCMTokenUseCase
import com.hsj.bangida.domain.usecase.UpdateNicknameUseCase
import com.hsj.bangida.domain.usecase.WriteCommentUseCase
import com.hsj.bangida.domain.usecase.WriteStoryUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** 수동 DI 컨테이너 (iOS AppDIContainer 대응). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** google-services.json으로 Firebase가 초기화됐는지 여부. */
    val isFirebaseAvailable: Boolean = FirebaseApp.getApps(appContext).isNotEmpty()

    val preferences = PreferencesStore(appContext)
    private val database = DiaryDatabase.create(appContext)
    val diaryRepository: DiaryRepository = DiaryRepositoryImpl(database.diaryDao())
    val imageRepository = ImageRepositoryImpl(appContext.filesDir)
    val notificationRepository: NotificationRepository = AlarmScheduler(appContext, preferences)
    val backupRepository: BackupRepository = BackupRepositoryImpl(
        diaryRepository = diaryRepository,
        imageRepository = imageRepository,
        images = imageRepository,
        cacheDir = appContext.cacheDir,
        fetchAll = { database.diaryDao().fetchAll().map { it.toDomain() } },
    )
    val appIconRepository = AppIconRepositoryImpl(appContext)
    private val profanityFilter = AssetProfanityFilter {
        runCatching { appContext.assets.open("profanity-ko.txt").bufferedReader().use { it.readText() } }.getOrNull()
    }

    val analyticsRepository: AnalyticsRepository =
        if (isFirebaseAvailable) {
            FirebaseAnalyticsRepository(FirebaseAnalytics.getInstance(appContext), FirebaseCrashlytics.getInstance())
        } else {
            LogcatAnalyticsRepository
        }
    val userRepository: UserRepository =
        if (isFirebaseAvailable) {
            FirebaseUserRepository(FirebaseFirestore.getInstance(), FirebaseAuth.getInstance(), preferences)
        } else {
            UnavailableUserRepository(preferences)
        }
    private val storyRepository: StoryRepository =
        if (isFirebaseAvailable) {
            FirebaseStoryRepository(FirebaseFirestore.getInstance(), FirebaseStorage.getInstance())
        } else {
            UnavailableStoryRepository
        }
    private val commentRepository: CommentRepository =
        if (isFirebaseAvailable) FirebaseCommentRepository(FirebaseFirestore.getInstance()) else UnavailableCommentRepository
    private val appIconRemoteRepository: AppIconRemoteRepository =
        if (isFirebaseAvailable) {
            FirebaseAppIconRemoteRepository(FirebaseRemoteConfig.getInstance())
        } else {
            DefaultAppIconRemoteRepository
        }

    // Diary / Alarm
    val saveDiaryUseCase = SaveDiaryUseCase(diaryRepository, imageRepository, preferences)
    val updateDiaryUseCase = UpdateDiaryUseCase(diaryRepository, imageRepository)
    val deleteDiaryUseCase = DeleteDiaryUseCase(diaryRepository, imageRepository, notificationRepository)
    val saveAlarmUseCase = SaveAlarmUseCase(diaryRepository, notificationRepository, preferences)
    val updateAlarmUseCase = UpdateAlarmUseCase(diaryRepository, notificationRepository)
    val restoreNotificationsUseCase = RestoreNotificationsUseCase(diaryRepository, notificationRepository)
    val resetDataUseCase = ResetDataUseCase(diaryRepository, notificationRepository, preferences, imageRepository)

    // Story / Comment / User
    val fetchStoriesUseCase = FetchStoriesUseCase(storyRepository, commentRepository, userRepository)
    val writeStoryUseCase = WriteStoryUseCase(storyRepository, userRepository)
    val toggleStoryLikeUseCase = ToggleStoryLikeUseCase(storyRepository, userRepository)
    val reportUseCase = ReportUseCase(storyRepository, commentRepository, userRepository)
    val fetchCommentsUseCase = FetchCommentsUseCase(commentRepository, userRepository)
    val writeCommentUseCase = WriteCommentUseCase(commentRepository, userRepository, profanityFilter)
    val deleteCommentUseCase = DeleteCommentUseCase(commentRepository, userRepository)
    val blockUserUseCase = BlockUserUseCase(userRepository)
    val unblockUserUseCase = UnblockUserUseCase(userRepository)
    val fetchBlockedUsersUseCase = FetchBlockedUsersUseCase(userRepository)
    val commentNotificationSettingsUseCase = CommentNotificationSettingsUseCase(userRepository)
    val ensureUserRegisteredUseCase = EnsureUserRegisteredUseCase(userRepository)
    val updateNicknameUseCase = UpdateNicknameUseCase(userRepository)
    val updateFCMTokenUseCase = UpdateFCMTokenUseCase(userRepository, preferences)
    val syncAppIconUseCase = SyncAppIconUseCase(appIconRemoteRepository)
}
