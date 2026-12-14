# 검증 기록 — OpenOBD 1.0.0

이 문서는 이 저장소의 1.0.0 커밋을 어떤 환경에서 어떻게 검증했는지 남긴 기록입니다.

## 0. 무엇을 만들었나

기존 개인용 앱(`work/car-scanner` 1.1.2, 커밋 `a029922`)에서 **개인 전용 가계부 연동(`money.leejimin.kr`)을
완전히 들어낸** 오픈소스·플레이스토어 출시용 프로젝트입니다. 순수 범용 OBD-II 스캐너 기능은 그대로 두고
이름·패키지·버전을 새로 잡았습니다.

- 앱 이름: **OpenOBD** (`strings.xml`의 `app_name`, 알림 제목, 홈 화면)
- 패키지/applicationId: `com.leejimin.openobd`
- `versionCode 1`, `versionName "1.0.0"` (minSdk 26 / targetSdk 35 / compileSdk 35)

## 1. 제거한 개인 연동 (코드·화면·설정·테스트 전부)

| 제거 항목 | 원래 하던 일 |
| --- | --- |
| `core/CarApi.kt` | `money.leejimin.kr/mobile/api.php` HTTP 호출, 64자 `X-Money-Token` |
| `core/CarSync.kt` | 차계부 연결(코드 승인·토큰), 주행 전송, 차량·연료·소모품 API |
| `core/SyncQueue.kt` | 오프라인 전송 대기열(SharedPreferences `car-scanner-sync`) |
| `core/CarModels.kt` | 서버 응답 모델(`CarVehicle`·`CarDashboard`·`CarBookParser`·`TripSnapshot`) |
| `core/Json.kt` | 위 API가 쓰던 JSON 인코더/파서 |
| `ui/CarBookActivity.kt` | 홈의 `📒 차계부 · 유지비` 화면 |
| `Prefs`의 `moneyServer`·`moneyToken`·`moneySecret`·`moneyAccount`·`carVehicleId`·`carVehicleName`·`autoUpload` | 서버 주소·토큰·차량 id·자동 전송 설정 |
| `Vehicle`의 `queueFinishedTrip`·`snapshot`·`enqueueTrip`·`saveTripNow`·`lastQueuedTripStart` | 연결 종료 시 주행을 서버로 보내던 경로 |
| `StatisticsActivity`의 `이 주행을 가계부에 저장` 버튼 | 수동 전송 |
| `SettingsActivity`의 `가계부 연동(차계부)` 카드 전체 | 연결·차량 선택/등록·토큰 직접 입력·자동 저장·서버 주소 |
| 테스트 `CarSyncTest` (13개) | JSON·스냅샷·대기열·차계부 응답 파싱 |

`money.leejimin.kr`·`moneyToken`·`CarBook`·`CarSync`·`carscanner` 문자열은 소스·리소스·빌드 산출물
어디에도 남아 있지 않습니다(아래 6절 검사 참고). 화면·알림·CSV 폴더 이름도 모두 `OpenOBD`로 바꿨습니다.

### 유지한 기능

Classic SPP · BLE · Wi-Fi · 데모 연결, 대시보드(아날로그 게이지), 실시간 데이터 + CSV 녹화, 모든 센서,
고장 코드(DTC) 읽기/삭제 + 한국어 사전, 프리즈 프레임, 배출가스 자가진단, 가속 테스트, 주행 통계,
HUD, RAW 터미널, `7C6` 계기판 총 주행거리, 백그라운드 연결 유지(포그라운드 서비스 + RPM·전압 알림),
MAF/Speed-Density 연비 계산. `INTERNET`·`ACCESS_NETWORK_STATE`는 Wi-Fi ELM327 어댑터 접속용으로 유지.

주행 통계 화면에는 원래 차계부에서만 보이던 **주행 중 배터리 전압(시동/충전)·냉각수 최고 온도·경고등·
고장 코드 수**를 기기 안에서 바로 보여 주도록 옮겼습니다(서버 없이 동작, `TripHealth`).

## 1-1. 특정 차종에 묶이지 않게 (2차 수정)

"모닝만 쓸 게 아니다"라는 요청에 따라 차종 고정 값을 걷어냈습니다.

| 항목 | 이전 | 지금 |
| --- | --- | --- |
| 기본 배기량 | 998 cc (특정 차량 값) | **1,600 cc** (사용자가 자기 차 배기량 입력, 300~8,000 cc 허용) |
| 연료 | 가솔린 고정(공연비 14.7 · 745 g/L · BSFC 227) | **가솔린 · 디젤 · LPG · 하이브리드** 선택. 연료별 공연비(14.7 / 14.5 / 15.6 / 14.7), 밀도(745 / 832 / 550 / 745 g/L), BSFC(227 / 195 / 240 / 227)로 연비·출력 추정 |
| 연비·출력 계산 | 가솔린 상수 하드코딩 | `FuelMath.FuelType`을 계산 함수에 전달(기본값 가솔린으로 기존 호출 호환) |
| 총 주행거리 | 표준 A6 → 없으면 무조건 `7C6` 조회 | 표준 `01 A6` **우선**. 없을 때만 현대·기아 계기판(`7C6` · `22 B0 02`) 조회. **설정에서 끄기 가능**, 응답이 2회 연속 없으면 그 연결에서는 **자동 중단**(다른 브랜드 ECU에 반복 질의하지 않음) |
| 데모 차량 | "2016 기아 더 뉴 모닝 1.0" 시뮬레이터, 기아 VIN, 998 cc | **1.6 L 가솔린 소형차** 시뮬레이터, 중립 VIN(`1ABCDEF0123456789`), 1,598 cc |
| 문서·주석·라벨 | 모닝·998 기준 설명 | 차종 중립 설명, 배기량 입력 예시 `예: 1600` |

설정 화면(연결 설정 → 고급 설정)에 **연료 선택 칩 4개**와 **"현대·기아 계기판 총주행거리 조회 (7C6)"**
스위치(기본 켬)를 추가했습니다. 표준 `01 A6`가 있는 차는 이 스위치와 무관하게 표준값을 씁니다.
RAW 터미널의 "계기판 총주행거리 읽기"는 사용자가 직접 누른 동작이라 스위치가 꺼져 있어도 그때 한 번만 시도합니다.

## 2. 빌드 환경

- Linux 컨테이너, JDK `17.0.21.1+2`, Android SDK Platform 35 / Build-Tools 35.0.0
- Gradle **8.11.1** (저장소에 `gradlew` · `gradle/wrapper` 포함), AGP **8.7.3**, Kotlin **2.0.21**
- 에뮬레이터·실기기·실차 ECU 없음

## 3. 단위 테스트 (JUnit 4.13.2) — 124개 전부 통과

```
./gradlew testDebugUnitTest
BUILD SUCCESSFUL
```

| 테스트 클래스 | 개수 | 검증 내용 |
| --- | --- | --- |
| `ProtocolTest` | 18 | hex 파싱/포맷, 에코·`SEARCHING...`·NUL·`?` 정리, 전압, 단일/다중 ECU 프레임, ISO-TP 멀티프레임, DTC·프리즈 프레임 |
| `PidAndDtcTest` | 25 | 주요 PID 디코딩, 지원 비트맵 왕복, DTC 문자 변환, 사전 |
| `AnalyticsTest` | 18 | MAF/Speed-Density 연비(1.6 L 기준), 출력 추정, **연료별 부피·출력 차이와 `FuelType` 파싱**, 트립 누적, 가속 타이머, 모니터 준비 상태 |
| `DemoSessionTest` | 13 | 데모 ELM327 AT 응답, 광고 PID 디코딩, VIN 멀티프레임, Mode 04 코드 소거, 클론 방어 |
| `DrivingLoopTest` | 9 | 46초 주행 루프 구간별 속도, 냉각수 워밍업, 연비 현실성 |
| `ClusterOdometerTest` | 16 | `62 B0 02` 파싱, `ATSH 7C6` → `22 B0 02` → `ATSH 7DF` 순서, 데모 92,810 km |
| `KeepAliveTest` | 21 | 폴링 모드/주기, 백그라운드 PID, 알림 문구(`1,850 RPM · 14.1V`, 제목 `OpenOBD · 연결 유지`), 스로틀, 침묵 정리 |
| `TripHealthTest` | 4 | 배터리 최저/충전 전압, 냉각수 최고, 범위 밖 값 무시, MIL·DTC 누적·삭제 |
| **합계** | **124** | 실패 0 · 오류 0 · 건너뜀 0 |

차계부 테스트 13개는 제거하고, 그중 주행 컨디션 누적 검증은 `TripHealthTest`(4개)로 옮겨 남겼습니다.

## 4. 빌드 결과

```
./gradlew clean testDebugUnitTest assembleDebug bundleRelease
BUILD SUCCESSFUL (82 tasks)
```

| 산출물 | 경로 | 크기 | SHA-256 |
| --- | --- | --- | --- |
| 디버그 APK | `app/build/outputs/apk/debug/app-debug.apk` | 1,135,679 B | `2a7fdfbe92884f99ccf2562bbef471ab1b79c1e4ce51862d24554edb01ca4943` |
| 릴리스 AAB (미서명) | `app/build/outputs/bundle/release/app-release.aab` | 889,206 B | `b14eadad92dfacf2550178b7ba87276b6d36205a7df6aeb9bb2cd6213d12c844` |
| 릴리스 APK (미서명) | `app/build/outputs/apk/release/app-release-unsigned.apk` | 887,561 B | — |

`aapt2 dump badging` (디버그 APK):

```
package: name='com.leejimin.openobd' versionCode='1' versionName='1.0.0'
targetSdkVersion:'35'
uses-permission: BLUETOOTH(maxSdk 30), BLUETOOTH_ADMIN(maxSdk 30), ACCESS_FINE_LOCATION(maxSdk 30),
                 BLUETOOTH_SCAN(neverForLocation), BLUETOOTH_CONNECT, INTERNET, ACCESS_NETWORK_STATE,
                 FOREGROUND_SERVICE, FOREGROUND_SERVICE_CONNECTED_DEVICE, POST_NOTIFICATIONS
application-label:'OpenOBD'
launchable-activity: com.leejimin.openobd.ui.MainActivity
```

AAB 검증 (`bundletool 1.18.3 validate`): `exit 0`, base 모듈에 dex·리소스·매니페스트 정상.
`bundletool dump manifest`: `versionCode="1" versionName="1.0.0" package="com.leejimin.openobd"`,
액티비티 12개 + `VehicleKeepAliveService` — 제거된 `CarBookActivity`는 없습니다.
AAB에 `META-INF/*.SF`·`*.RSA`가 없는 **미서명 번들**임을 확인했습니다(서명 정보 없이 빌드한 경우의 정상 동작).

## 5. 릴리스 서명 설정 검증

임시 키스토어(`keytool -genkeypair`, 별칭 `openobd`)와 `keystore.properties`를 만들어
`./gradlew bundleRelease`를 실행했습니다. 결과 AAB에 `META-INF/OPENOBD.SF`·`META-INF/OPENOBD.RSA`가
생겨 **`signingConfigs.release`가 의도대로 동작**함을 확인했습니다. 검증에 쓴 임시 키스토어와
`keystore.properties`는 확인 직후 삭제했고, 저장소에는 `keystore.properties.example`만 남겼습니다.
환경 변수(`OPENOBD_KEYSTORE` 등) 경로도 같은 값을 읽도록 구현했습니다.

## 6. 개인정보·잔여 문자열 검사

- 소스·XML·Gradle·문서에서 `leejimin.kr`, `moneyToken`, `CarBook`, `CarSync`, `carscanner`, `Car Scanner`,
  `myucheu`, `지민`, `모닝`, `가계부`, `차계부` 검색 결과 **0건**
- 빌드 산출물(APK `classes.dex`·`resources.arsc`, AAB `dex`)에서 `leejimin.kr`·`money`·`CarBook`·
  `CarSync` 바이트 검색 결과 **0건**
- 기본 차량 이름 `내 차량`, 데모 차량 표기 `데모 차량 · 1.0L 가솔린`, 알림 제목 `OpenOBD · 연결 유지`
- `.github/workflows/` 없음 — 사용자 GitHub 설정의 Actions 쓰기 권한이 꺼져 있어 워크플로는 넣지 않았습니다.

## 7. 아직 검증하지 못한 것 (정직한 보고)

1. **실기기·실차 미검증** — 에뮬레이터와 차량 ECU가 없어 블루투스 SPP/BLE·Wi-Fi 연결, 알림이 실제로
   뜨는지, 화면 렌더링은 직접 확인하지 못했습니다. 컴파일·단위 테스트·DEX·서명·매니페스트까지만 확인했습니다.
2. **플레이스토어 업로드 미검증** — 실제 업로드용 키와 Play 콘솔 심사는 이 환경에서 다룰 수 없습니다.
3. **`7C6` 계기판 응답** — 공개 사례 기반 구현이며, 실제 차종에서의 응답은 확인하지 못했습니다.
4. **서명된 릴리스 AAB의 실기기 설치** — 서명 설정은 임시 키로 검증했지만 Play 배포는 하지 않았습니다.
5. **연료 종류별 실측** — 가솔린·디젤·LPG·하이브리드 계산은 공연비·밀도·BSFC 문헌값 기반 추정이며, 실차 ECU의
   분사량과 비교해 보정하지는 못했습니다.
6. **다른 브랜드 차량에서의 `7C6` 동작** — 표준 `01 A6` 우선·2회 실패 시 자동 중단 로직은 코드와 단위 테스트로만
   확인했습니다. 실차에서 "총 주행거리"가 비어 보이는 것이 정상 동작입니다.

## 8. 앱 내 개인정보처리방침 화면 추가 (2026-12-14)

1.0.0 커밋 이후 추가한 변경입니다. 스토어 심사와 사용자 안내를 위해 방침을 앱 안에서 읽을 수 있게 했습니다.

| 항목 | 내용 |
| --- | --- |
| 화면 | `ui/PrivacyActivity` — 요약 카드 → 10개 조항(권한 표 포함) → 바깥 링크 → MIT 라이선스 전문(접기/펼치기) → 앱 정보 |
| 본문 | `core/PrivacyPolicy` — `PRIVACY.md` 한국어판을 화면용 마크업(`##`, `-`, `| 표 |`, `>`)으로 옮긴 사본과 이를 블록으로 나누는 `PrivacyMarkup` 파서(안드로이드 비의존, JVM 테스트) |
| 진입 경로 | 홈 하단 `🔒 개인정보처리방침` 행, 연결 설정 맨 아래 `앱 정보` 카드의 `개인정보처리방침` 버튼 |
| 매니페스트 | `.ui.PrivacyActivity` `android:exported="false"` (다른 앱이 띄울 필요 없음) |
| 문서 | `PRIVACY.md`·`README.md`에 앱 내 열람 경로 한 줄 추가 |

검증 내용:

- `./gradlew testDebugUnitTest assembleDebug bundleRelease` 통과 — 단위 테스트 **133개**(기존 124 + 신규 9) 전부 통과
- 신규 `PrivacyPolicyTest` — 절 10개 순서, 권한 표 6행·2열, 매니페스트가 요청하는 권한 10종이 모두 방침에 등장,
  `allowBackup=false`·`Downloads/OpenOBD/`·`neverForLocation`·"위치를 읽지도, 저장하지도, 전송하지도" 문장 존재,
  마크업(`##`·`|`)이 렌더링 문장에 남지 않음, 파서의 표 구분줄 무시·셀 분리, 라이선스 문단 펴기
- APK 매니페스트(`aapt2 dump xmltree`)에서 `com.leejimin.openobd.ui.PrivacyActivity` `exported=false` 확인
- **화면 렌더 검증(저장소 밖 임시 프로젝트, Robolectric 4.14.1 NATIVE 그래픽, 1080×2340 xxhdpi·ko-rKR)**
  - `PrivacyActivity` 생성 → 레이아웃 → 래스터라이즈: 본문 높이 9,823 px, 스크롤 5장 캡처, 넘친 뷰/빈 TextView **0건**
  - `SettingsActivity` 맨 아래 버튼 클릭 → `PrivacyActivity` 시작 인텐트 확인
  - `MainActivity` 하단 행 클릭 → `PrivacyActivity` 시작 인텐트 확인
  - 방침 화면의 GitHub Pages 링크 행 클릭 → `ACTION_VIEW` + `https://samdasoo1076.github.io/open-obd/privacy.html`
  - `라이선스 전문 보기` → 전문 표시, 다시 누르면 접힘
  - 캡처: `downloads/openobd-privacy-*.png`

아직 검증하지 못한 것:

- 실기기(S23) 설치 후의 실제 렌더·폰트(이모지 🔒, 산세리프 한글)와 스크롤 성능은 확인하지 못했습니다.
- 링크가 기기의 기본 브라우저로 실제 열리는 동작은 인텐트까지만 확인했습니다.
- 접근성(스크린리더 순서)·다크/라이트 테마 전환은 다루지 않았습니다(앱 전체가 다크 고정).
