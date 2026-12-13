# 🐶 반기다 Android

iOS 앱(`../BanGiDa`)과 같은 기능을 가진 네이티브 안드로이드 앱입니다.
같은 Firebase 프로젝트(Firestore·Storage·Cloud Functions)를 함께 쓰므로 iOS·안드로이드 사용자가 같은 스토리 피드와 댓글을 봅니다.

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| 언어 / UI | Kotlin, Jetpack Compose (Material 3), Navigation Compose |
| 구조 | Clean Architecture (domain / data / ui), MVVM, 수동 DI(`AppContainer`) |
| 로컬 저장 | Room (iOS Realm `Diary`와 같은 필드), 앱 내부 저장소 이미지 |
| 서버 | Firebase Auth(익명), Firestore, Storage, FCM, Analytics, Crashlytics, Remote Config |
| 기타 | Coil, AlarmManager, Photo Picker, Jetpack WindowManager(폴더블) |

`minSdk 26` / `targetSdk 36`

## 시작하기

1. Android Studio(Ladybug 이상) 또는 JDK 17+와 Android SDK 35를 준비합니다.
2. **Firebase 설정** (스토리·댓글·푸시를 쓰려면 필요)
   - Firebase 콘솔의 기존 반기다 프로젝트에 Android 앱을 추가합니다. 패키지 이름: `com.hsj.bangida`
   - 내려받은 `google-services.json`을 `android/app/`에 넣습니다. (git에는 올라가지 않도록 `.gitignore` 처리되어 있습니다)
   - 익명 로그인을 사용하므로 SHA 인증서 등록은 필요 없습니다.
3. 빌드 & 실행

```bash
cd android
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # 단위 테스트 + Robolectric 스모크 테스트
```

> `google-services.json`이 없어도 앱은 빌드·실행됩니다. 이때 다이어리·알람·백업 같은 로컬 기능은 모두 동작하고,
> 스토리/댓글/차단/댓글 알림 같은 서버 기능만 "Firebase 설정이 없어 사용할 수 없다"는 안내가 표시됩니다.

## 릴리스 서명 & Play 스토어

1. 업로드 키를 만들고(이미 있으면 생략) `android/keystore.properties`에 적습니다. 이 파일과 키는 git에 올라가지 않습니다.
   ```properties
   storeFile=/절대/경로/bangida-upload.jks
   storePassword=비밀번호
   keyAlias=upload
   keyPassword=비밀번호
   ```
2. `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`
3. 스토어 등록정보·데이터 보안 양식·아이콘·그래픽은 [`store/PLAY_STORE.md`](store/PLAY_STORE.md)에 정리되어 있습니다.
   개인정보처리방침: [`PRIVACY.md`](../PRIVACY.md)

> 업로드 키를 잃어버리면 Play Console에서 키 재설정을 요청해야 하니 안전한 곳에 따로 백업해 두세요.

## iOS 기능 대응표

| iOS | Android |
| --- | --- |
| 홈 – FSCalendar 월/주 전환, 날짜별 기록 | `ui/home` – 위아래로 끌어 월/주 전환, 이벤트 점 표시 |
| 메모·성장 일기·목욕·진료 기록/약·이상 증상 작성 | `ui/write` (사진 첨부 + 크롭) |
| 알람 (UNCalendarNotificationTrigger, 반복 안함/매일/매주/매월/매년) | `ui/alarm` + `AlarmManager`. 재부팅·시간대 변경 시 자동 재예약 |
| 검색 – 카테고리 필터 | `ui/search` |
| 스토리 피드 / 좋아요 / 신고 / 댓글 / 차단 | `ui/story` – 같은 Firestore 스키마와 페이지 규칙(인기 3개 + 최신순 10개씩) |
| 설정 – 백업/복구/초기화, 리뷰, 문의, 차단 목록, 댓글 알림, 프로필 | `ui/setting` |
| 계절별 앱 아이콘 (Remote Config `app_icon_name`) | `activity-alias` 전환 (`LauncherDefault/Winter/Autumn`) |
| 댓글 푸시 (Cloud Function `onStoryCommentCreated`) | `BanGiDaMessagingService` – 알림을 누르면 스토리 탭으로 이동 |

## 폴더블 · 태블릿 대응

| 상태 | 화면 구성 |
| --- | --- |
| 폰 / 폴드 커버 화면 (너비 600dp 미만) | 기존과 같음 (하단 탭) |
| 펼친 폴드 · 태블릿 | 왼쪽 **내비게이션 레일**, 홈은 **캘린더 \| 기록 목록**, 기록 작성·스토리 작성은 **사진 \| 글** 2분할, 스토리는 2~3열 |
| 책 자세 (세로로 반쯤 접음) | 2분할 경계를 **힌지 위치에 맞춰** 내용이 접히는 부분에 걸치지 않음. 스토리 2열 경계도 힌지에 맞춤 |
| 테이블탑 자세 (가로로 반쯤 접어 세움) | 위 화면에 캘린더, 아래 화면에 기록 목록과 하단 탭 |
| 검색 · 설정 · 차단 목록 등 | 넓은 화면에서 읽기 좋은 너비(최대 720dp)로 가운데 정렬 |

- 접기/펼치기, 화면 분할로 창 크기가 바뀌어도 Activity를 다시 만들지 않아(`configChanges`) 작성 중인 글, 사진 크롭, 열린 창이 그대로 유지됩니다.
- 힌지 정보는 `ui/adaptive/FoldLayout.kt`(`LocalFoldInfo`, `FoldAwareTwoPane`)에서 다룹니다.
- `FoldableLayoutTest`가 WindowManager 테스트 라이브러리로 펼침·책·테이블탑 자세를 흉내 내어 레이아웃을 검증합니다.

## 백업 호환

백업 파일(`BangiDa_yyMMdd_HHmmss.zip`)은 iOS와 같은 형식입니다(`encodedData.json` + `images/`).
기록 ID도 Realm ObjectId와 같은 24자리 16진수를 쓰므로 **iOS에서 만든 백업을 안드로이드에서, 안드로이드 백업을 iOS에서** 복구할 수 있습니다.

## iOS와 다른 점

- **사진 크롭**: 정사각형 크롭만 지원합니다(핀치 확대/이동).
- **정확한 알람**: Android 12 이상에서 "알람 및 리마인더" 권한이 꺼져 있으면 알람이 몇 분 늦게 울릴 수 있습니다. 알람 작성 화면에서 권한 설정으로 이동할 수 있습니다.
- **앱 아이콘 변경**: 런처가 아이콘을 다시 그리기까지 잠시 걸릴 수 있어, 앱이 백그라운드로 갈 때 적용합니다.
- **리뷰 남기기**: Play 스토어 등록 후 동작합니다(`market://details?id=com.hsj.bangida`).

## 폴더 구조

```
app/src/main/java/com/hsj/bangida/
├── domain/        # 모델, 정책, Repository 인터페이스, UseCase (안드로이드 의존 없음)
├── data/          # Room, 백업(zip), 알람, Firebase 구현
├── ui/            # Compose 화면 (home, write, alarm, search, story, setting, walkthrough, adaptive)
├── AppContainer.kt
├── BanGiDaApplication.kt
└── MainActivity.kt
```
