# OpenOBD 개인정보처리방침 · Privacy Policy

최종 수정일 / Last updated: 2026-12-14
적용 버전 / Applies to: OpenOBD 1.0.0 (`com.leejimin.openobd`)

## 한국어

> 이 방침은 앱 안에서도 볼 수 있습니다 — 홈 화면 아래 **개인정보처리방침**, 또는 연결 설정 맨 아래 버튼.

### 1. 요약

OpenOBD는 ELM327 계열 OBD-II 어댑터로 차량 진단 데이터를 읽는 안드로이드 앱입니다.
**계정도, 로그인도, 서버도 없습니다.** 앱이 읽은 주행·진단 데이터는 기기 안에만 남고,
어떤 값도 개발자나 제3자에게 전송되지 않습니다. 광고·분석·추적 도구를 넣지 않았습니다.

### 2. 앱이 사용하는 권한과 이유

| 권한 | 사용 목적 |
| --- | --- |
| `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` (Android 12+) | 블루투스 ELM327 어댑터 찾기·연결. `neverForLocation` 플래그로 위치 추정에 쓰지 않음을 선언합니다. |
| `BLUETOOTH`, `BLUETOOTH_ADMIN` (Android 11 이하) | 위와 같은 목적의 구형 권한입니다. |
| `ACCESS_FINE_LOCATION` (Android 11 이하 전용) | 안드로이드 11 이하에서는 블루투스 기기 검색이 위치 권한을 요구합니다. **앱은 위치를 읽지도, 저장하지도, 전송하지도 않습니다.** Android 12 이상에서는 이 권한을 요청하지 않습니다. |
| `POST_NOTIFICATIONS` (Android 13+) | 백그라운드 연결 유지 중 상단 알림에 RPM·전압을 표시. 거부해도 진단 기능은 그대로 동작합니다. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` | 내비게이션 등 다른 앱을 쓰는 동안에도 어댑터 연결이 끊기지 않게 유지. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | **Wi-Fi ELM327 어댑터**에 붙기 위한 것입니다. 사용자가 직접 입력한 로컬 주소(기본 `192.168.0.10:35000`)의 TCP 포트로만 접속하며, 인터넷의 어떤 서버와도 통신하지 않습니다. |

### 3. 기기에 남는 데이터

- **설정값**: 어댑터 이름·주소, 차량 이름, 엔진 배기량, 명령 간격, 화면 설정 등 — 앱 내부 저장소(SharedPreferences)에만 저장됩니다.
- **주행 통계·주행 중 차량 상태**: 연결되어 있는 동안 메모리에만 쌓이고, 앱을 종료하면 사라집니다.
- **CSV 기록**: 사용자가 [CSV 녹화]를 켠 경우에만, 사용자가 중지할 때 기기 `Downloads/OpenOBD/` 폴더에 파일로 저장됩니다. 이 파일은 사용자가 직접 다루는 것이며 앱이 업로드하지 않습니다.

앱은 위 데이터를 외부로 전송하는 코드를 갖고 있지 않습니다. 업로드·동기화·클라우드 백업 기능이 없으며, 안드로이드 자동 백업도 꺼져 있습니다(`allowBackup="false"`).

### 4. 수집하지 않는 것

- 이름·이메일·전화번호·계정 정보
- 위치 정보
- 차대번호(VIN)로 개인을 식별하는 정보 — VIN은 진단 정보로 화면에 표시될 수 있지만 기기 밖으로 나가지 않습니다.
- 광고 식별자, 사용 분석(analytics), 오류 수집(crash reporting)

### 5. 제3자 제공

제공하지 않습니다. 앱에는 광고·분석·추적 SDK가 포함되어 있지 않고, 네트워크 권한은 Wi-Fi 어댑터 접속에만 쓰입니다.

### 6. 보관 및 삭제

- 설정값은 앱 데이터 삭제 또는 앱 제거로 지워집니다.
- 내보낸 CSV 파일은 `Downloads/OpenOBD/` 폴더에서 직접 삭제하시면 됩니다.
- 개발자는 사용자의 데이터를 보관하지 않으므로, 개발자에게 삭제를 요청할 데이터가 존재하지 않습니다.

### 7. 아동의 개인정보

앱은 아동을 대상으로 하지 않으며, 어떤 개인정보도 수집하지 않습니다.

### 8. 안전 안내

OBD-II 진단 값은 참고용입니다. 주행 중에는 화면을 조작하지 마시고, 안전한 곳에 정차한 뒤 사용하세요. 이 앱은 차량 제조사나 `Car Scanner` 등 다른 앱과 제휴하거나 대리하지 않습니다.

### 9. 방침 변경

방침이 바뀌면 이 문서를 갱신하고 저장소에 커밋합니다. 중요한 변경은 릴리스 노트에 함께 적습니다.

### 10. 문의

GitHub 저장소의 Issues(<https://github.com/Samdasoo1076/open-obd/issues>)로 문의해 주세요.

---

## English

> The same policy is available inside the app — the **Privacy policy** row at the bottom of the home
> screen, or the button at the bottom of Connection settings.

### 1. Summary

OpenOBD is an Android app that reads vehicle diagnostics through ELM327-compatible OBD-II adapters.
**There is no account, no sign-in, and no server.** Trip and diagnostic data stays on your device;
nothing is sent to the developer or to any third party. The app contains no ads, analytics, or trackers.

### 2. Permissions and why they are needed

| Permission | Purpose |
| --- | --- |
| `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` (Android 12+) | Find and connect to a Bluetooth ELM327 adapter. Declared with `neverForLocation`, so it is not used to derive location. |
| `BLUETOOTH`, `BLUETOOTH_ADMIN` (Android 11 and below) | The same purpose on older Android versions. |
| `ACCESS_FINE_LOCATION` (Android 11 and below only) | Android 11 and below require a location permission to discover Bluetooth devices. **The app never reads, stores, or transmits your location.** It is not requested on Android 12+. |
| `POST_NOTIFICATIONS` (Android 13+) | Shows RPM and voltage in the ongoing notification while the connection is kept alive. If denied, diagnostics still work. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Keeps the adapter connection alive while you use navigation or other apps. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Only for **Wi-Fi ELM327 adapters**: the app opens a TCP connection to the local address you enter (default `192.168.0.10:35000`). It does not talk to any server on the internet. |

### 3. Data kept on the device

- **Settings**: adapter name/address, vehicle name, engine displacement, command gap, screen options — stored only in the app's private SharedPreferences.
- **Trip statistics and trip-time vehicle condition**: held in memory while connected and gone when the app closes.
- **CSV logs**: only if you turn on [CSV recording]; written to `Downloads/OpenOBD/` on your device when you stop recording. You own those files; the app never uploads them.

The app contains no code that sends this data anywhere. There is no upload, sync, or cloud backup feature, and Android auto-backup is disabled (`allowBackup="false"`).

### 4. What is not collected

- Name, email, phone number, account data
- Location
- Any identifier derived from the VIN — the VIN may be displayed as diagnostic information, but it never leaves the device
- Advertising ID, usage analytics, crash reporting

### 5. Sharing with third parties

None. No ad, analytics, or tracking SDK is bundled, and the network permission is used only to reach a Wi-Fi adapter.

### 6. Retention and deletion

- Settings are removed when you clear the app's data or uninstall it.
- Exported CSV files can be deleted from `Downloads/OpenOBD/`.
- The developer holds no copy of your data, so there is nothing to request deletion of.

### 7. Children

The app is not directed to children and collects no personal information.

### 8. Safety

OBD-II readings are for reference. Do not operate the screen while driving; stop in a safe place first. This app is not affiliated with any vehicle manufacturer or with other apps such as `Car Scanner`.

### 9. Changes

If this policy changes, this document is updated and committed to the repository, and significant changes are noted in the release notes.

### 10. Contact

Please open an issue at <https://github.com/Samdasoo1076/open-obd/issues>.
