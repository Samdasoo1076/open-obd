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

## 2. 빌드 환경

- Linux 컨테이너, JDK `17.0.21.1+2`, Android SDK Platform 35 / Build-Tools 35.0.0
- Gradle **8.11.1** (저장소에 `gradlew` · `gradle/wrapper` 포함), AGP **8.7.3**, Kotlin **2.0.21**
- 에뮬레이터·실기기·실차 ECU 없음

## 3. 단위 테스트 (JUnit 4.13.2) — 122개 전부 통과

```
./gradlew testDebugUnitTest
BUILD SUCCESSFUL
```

| 테스트 클래스 | 개수 | 검증 내용 |
| --- | --- | --- |
| `ProtocolTest` | 18 | hex 파싱/포맷, 에코·`SEARCHING...`·NUL·`?` 정리, 전압, 단일/다중 ECU 프레임, ISO-TP 멀티프레임, DTC·프리즈 프레임 |
| `PidAndDtcTest` | 25 | 주요 PID 디코딩, 지원 비트맵 왕복, DTC 문자 변환, 사전 |
| `AnalyticsTest` | 16 | MAF/Speed-Density 연비, 출력 추정, 트립 누적, 가속 타이머, 모니터 준비 상태 |
| `DemoSessionTest` | 13 | 데모 ELM327 AT 응답, 광고 PID 디코딩, VIN 멀티프레임, Mode 04 코드 소거, 클론 방어 |
| `DrivingLoopTest` | 9 | 46초 주행 루프 구간별 속도, 냉각수 워밍업, 연비 현실성 |
| `ClusterOdometerTest` | 16 | `62 B0 02` 파싱, `ATSH 7C6` → `22 B0 02` → `ATSH 7DF` 순서, 데모 92,810 km |
| `KeepAliveTest` | 21 | 폴링 모드/주기, 백그라운드 PID, 알림 문구(`1,850 RPM · 14.1V`, 제목 `OpenOBD · 연결 유지`), 스로틀, 침묵 정리 |
| `TripHealthTest` | 4 | 배터리 최저/충전 전압, 냉각수 최고, 범위 밖 값 무시, MIL·DTC 누적·삭제 |
| **합계** | **122** | 실패 0 · 오류 0 · 건너뜀 0 |

차계부 테스트 13개는 제거하고, 그중 주행 컨디션 누적 검증은 `TripHealthTest`(4개)로 옮겨 남겼습니다.

## 4. 빌드 결과

```
./gradlew clean testDebugUnitTest assembleDebug bundleRelease
BUILD SUCCESSFUL (82 tasks)
```

| 산출물 | 경로 | 크기 | SHA-256 |
| --- | --- | --- | --- |
| 디버그 APK | `app/build/outputs/apk/debug/app-debug.apk` | 1,131,995 B | `2c8e710996eeac04db0f1079dfd8d1c2e38ee6d7b3f24ddf9f00afd23847f3e1` |
| 릴리스 AAB (미서명) | `app/build/outputs/bundle/release/app-release.aab` | 886,655 B | `828b11003c8a9c483bb78eb9dfeb51719589fdb7ed5f3b2ae025e996230b3826` |
| 릴리스 APK (미서명) | `app/build/outputs/apk/release/app-release-unsigned.apk` | 885,009 B | — |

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
