# OpenOBD

**ELM327 OBD-II 스캐너** — 안드로이드용 오픈소스 차량 진단 앱.

계정도, 로그인도, 서버도 없습니다. ELM327 계열 어댑터(블루투스 클래식 · BLE · Wi-Fi)를 폰에 붙여
엔진 데이터를 읽고, 고장 코드를 확인하고, 주행 통계와 가속 측정을 보여 줍니다. 읽은 값은 기기 안에만
남습니다. 광고·분석·추적 도구는 넣지 않았습니다.

> 이 앱은 차량 제조사나 `Car Scanner ELM OBD2` 등 다른 상용 앱과 제휴하거나 대리하지 않는 독립 구현입니다.
> ELM327 AT 명령과 공개된 OBD-II 규격(PID, ISO 15765-4 등)만 사용했습니다.

## 주요 기능

- **연결** — 블루투스 클래식(SPP), 블루투스 LE(UART), Wi-Fi TCP(`192.168.0.10:35000` 기본), 그리고 어댑터 없이 모든 화면을 볼 수 있는 **데모 모드**
  - 저가 클론 대응: `ATZ` 생략 옵션, `?`/에코/NUL/`SEARCHING...` 방어, 명령 간격 조절(기본 30 ms), ISO-TP 멀티프레임 대기
- **대시보드** — Canvas 아날로그 게이지(RPM·속도·냉각수·부하 등)
- **실시간 데이터** — 센서 목록과 **CSV 녹화**(기기 `Downloads/OpenOBD/`)
- **모든 센서** — 차량이 지원한다고 알려 준 PID 전체와 지원 비트맵
- **고장 코드(DTC)** — Mode 03/07/0A 읽기, 한국어 설명 사전, 코드 삭제
- **프리즈 프레임** — 고장이 났던 순간의 스냅샷
- **배출가스 자가진단** — MIL·모니터 준비 상태
- **가속 테스트** — 0-60 km/h, 0-100 km/h, 200 m, 400 m (최고 기록 저장)
- **주행 통계** — 주행 시간·거리·평균/최고 속도·평균 연비·소모 연료, 주행 중 배터리 전압·냉각수 최고 온도·경고등·고장 코드 수
  - MAF 차량은 MAF로, MAP만 있는 차량(Speed-Density)은 설정한 배기량으로 연비 계산
- **차종·연료 제한 없음** — 배기량은 직접 입력(기본 1,600 cc), 연료는 **가솔린 · 디젤 · LPG · 하이브리드** 중 선택. 연료별 공연비·밀도·연료소비율(BSFC)로 연비와 출력 추정값을 계산합니다.
- **HUD 모드** — 앞유리에 비춰 보는 좌우 반전 화면
- **백그라운드 연결 유지** — 내비게이션을 보는 동안에도 연결을 놓지 않고, 상단 알림에 **RPM·전압**을 표시
- **총 주행거리** — 모든 차에 있는 표준 `01 A6`를 먼저 읽고, 그 값이 없는 차에서만 현대·기아 계기판(`7C6` → `22 B0 02`)을 한 번 더 조회합니다. 이 확장 조회는 설정에서 끌 수 있고, 응답이 두 번 연속 없으면 앱이 스스로 멈춰 다른 브랜드 차의 ECU에 계속 묻지 않습니다.
- **RAW 터미널** — AT 명령을 직접 보내고 응답을 확인, 로그 복사
- **앱 내 개인정보처리방침** — 홈 화면 아래 '🔒 개인정보처리방침' 또는 연결 설정 맨 아래 버튼에서 방침 전문을 앱 안에서 바로 열람. GitHub Pages 링크와 MIT 라이선스 전문도 같은 화면에 있습니다

화면은 한국어입니다(1.0.0 기준). 특정 제조사·차종에 묶이지 않으며, 차종별 확장 기능은 기본값이
"표준 우선"이고 설정에서 끌 수 있습니다.

## 요구 사항

- 안드로이드 8.0 (API 26) 이상
- 빌드: JDK 17, Android SDK Platform 35 / Build-Tools 35.0.0
- 어댑터: ELM327 계열 (블루투스 클래식 · BLE · Wi-Fi)

## 빌드

```bash
# 단위 테스트
./gradlew testDebugUnitTest

# 디버그 APK → app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebug

# 플레이스토어 업로드용 AAB → app/build/outputs/bundle/release/app-release.aab
./gradlew bundleRelease
```

`local.properties`에 SDK 경로를 적거나 `ANDROID_HOME`을 지정하세요.

```properties
# local.properties (git에 올리지 않습니다)
sdk.dir=/path/to/Android/sdk
```

처음 빌드할 때 Gradle이 AGP·Kotlin 플러그인을 내려받기 때문에 인터넷 연결이 필요합니다.
테스트는 JUnit 4로 돌며, 에뮬레이터나 실차 없이 프로토콜 파싱 · PID 디코딩 · 연비 계산 · 데모 세션 ·
계기판 주행거리 파싱 · 백그라운드 연결 유지 로직을 검증합니다.

## 릴리스 서명 (플레이스토어)

키스토어는 저장소에 넣지 않습니다. 저장소 루트에 `keystore.properties`를 만들거나 환경 변수를 쓰세요.

```properties
# keystore.properties  (git-ignored; keystore.properties.example 참고)
storeFile=release.jks
storePassword=…
keyAlias=openobd
keyPassword=…
```

```bash
# 또는 환경 변수 (CI에 편함)
export OPENOBD_KEYSTORE=/secure/release.jks
export OPENOBD_STORE_PASSWORD=…
export OPENOBD_KEY_ALIAS=openobd
export OPENOBD_KEY_PASSWORD=…
./gradlew bundleRelease
```

서명 정보가 없으면 `bundleRelease`는 **서명되지 않은 AAB**를 만듭니다. 플레이스토어는 첫 업로드 시
Play 앱 서명을 쓰는 것을 권장하므로, 업로드용 키는 한 번 잘 보관하세요.

## 개인정보

- 정책 문서: [PRIVACY.md](PRIVACY.md) (한국어·영어)
- 앱 내 화면: 홈 하단 '개인정보처리방침' · 연결 설정 맨 아래 '개인정보처리방침' → `ui/PrivacyActivity`
- 웹 페이지: [docs/privacy.html](docs/privacy.html) — GitHub Pages를 `/docs`로 켜면
  `https://samdasoo1076.github.io/open-obd/privacy.html` 로 열립니다. 플레이스토어 콘솔의 개인정보처리방침 URL에 이 주소를 넣으세요.
- 요약: 계정·서버·광고·분석이 없고, 주행/진단 데이터는 기기 안에만 저장됩니다. `INTERNET` 권한은
  Wi-Fi ELM327 어댑터(사용자가 입력한 로컬 주소)에 붙기 위한 것입니다.

## 프로젝트 구조

```
app/src/main/java/com/leejimin/openobd/
  core/   ELM327 세션·전송(SPP/BLE/Wi-Fi/데모)·PID·DTC·연비·트립·계기판 주행거리·연결 유지 로직
  ui/     화면(액티비티)과 공용 위젯
app/src/test/java/com/leejimin/openobd/   JUnit 단위 테스트
docs/privacy.html                        GitHub Pages용 개인정보처리방침
```

핵심은 Android 프레임워크에 거의 기대지 않는 순수 Kotlin 코어입니다. 프로토콜·계산 로직은 전부
JVM 단위 테스트로 검증하고, 화면만 Android API를 씁니다.

## 알려진 제한

- 단위 테스트와 **데모 어댑터**로 검증했으며, 실제 차량/어댑터 조합에 따라 응답이 다를 수 있습니다.
  값이 이상하면 RAW 터미널에서 원본 응답을 확인하세요.
- `7C6` 계기판 총 주행거리는 현대·기아 일부 차종의 공개 사례를 바탕으로 한 **추가** 기능입니다. 표준
  `01 A6`를 먼저 읽으므로 다른 브랜드 차량에는 영향이 없고, 응답이 없으면 자동으로 멈춥니다. 필요 없으면
  연결 설정 → 고급 설정에서 끄세요.
- Wi-Fi 어댑터 기본 주소는 `192.168.0.10:35000`이며 설정에서 바꿀 수 있습니다.
- 연비·출력은 정상 연소(λ=1), 체적효율 0.85 가정의 계산값이며, 연료(가솔린/디젤/LPG/하이브리드)에 따라
  공연비·밀도·BSFC를 달리 적용합니다. 실제 ECU의 분사량과는 차이가 있을 수 있습니다.
- MAP(Speed-Density) 차량의 연비는 **설정한 배기량**에 의존합니다. 차량 제원의 배기량을 정확히 넣어 주세요.

## 기여

이슈와 풀 리퀘스트를 환영합니다. 버그를 알려 주실 때는 차종·연식, 어댑터 종류(클래식/BLE/Wi-Fi),
그리고 RAW 터미널의 원본 응답을 함께 적어 주시면 큰 도움이 됩니다.

## 라이선스

[MIT](LICENSE) © 2026 Lee Jimin

## 안전 안내

OBD-II 진단 값은 참고용입니다. 주행 중 화면 조작은 위험합니다. 안전한 곳에 정차한 뒤 사용하세요.
