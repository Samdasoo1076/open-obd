package com.leejimin.openobd.core

/**
 * 개인정보처리방침 본문과, 그 본문을 화면에 그리기 위한 아주 작은 마크업 파서.
 *
 * 본문은 저장소 루트의 `PRIVACY.md`(한국어)를 앱 화면용으로 옮긴 사본입니다. 방침을 고칠 때는
 * `PRIVACY.md`, `docs/privacy.html`, 이 파일의 [PrivacyPolicy.body]를 **함께** 고쳐 주세요.
 * (테스트가 권한 목록과 핵심 조항이 본문에 있는지 확인합니다.)
 *
 * 마크업은 사람이 읽기 쉬운 최소한만 씁니다.
 * - `## 제목`   절 제목
 * - `### 소제목` 절 안의 소제목
 * - `- 항목`    목록
 * - `| 셀 | 셀 |` 표. 첫 줄이 머리글, `| --- | --- |` 같은 구분줄은 무시
 * - `> 문장`    강조 안내
 * - 그 밖의 줄  문단(빈 줄로 구분)
 *
 * 파서는 안드로이드에 기대지 않는 순수 Kotlin이라 단위 테스트(JVM)에서 그대로 검증합니다.
 */
sealed class PrivacyBlock {
    data class Heading(val title: String) : PrivacyBlock()
    data class Subheading(val title: String) : PrivacyBlock()
    data class Paragraph(val text: String) : PrivacyBlock()
    data class Bullets(val items: List<String>) : PrivacyBlock()
    data class Table(val header: List<String>, val rows: List<List<String>>) : PrivacyBlock()
    data class Note(val text: String) : PrivacyBlock()
}

object PrivacyMarkup {

    /** 마크다운 표의 `---` 구분줄 셀. */
    private val SEPARATOR_CELL = Regex("^:?-{3,}:?$")

    fun parse(source: String): List<PrivacyBlock> {
        val blocks = mutableListOf<PrivacyBlock>()
        val paragraph = mutableListOf<String>()
        val bullets = mutableListOf<String>()
        val tableLines = mutableListOf<String>()

        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                blocks += PrivacyBlock.Paragraph(paragraph.joinToString(" ").trim())
                paragraph.clear()
            }
        }

        fun flushBullets() {
            if (bullets.isNotEmpty()) {
                blocks += PrivacyBlock.Bullets(bullets.toList())
                bullets.clear()
            }
        }

        fun flushTable() {
            if (tableLines.isNotEmpty()) {
                blocks += toTable(tableLines.toList())
                tableLines.clear()
            }
        }

        fun flushAll() {
            flushParagraph()
            flushBullets()
            flushTable()
        }

        for (raw in source.lines()) {
            val line = raw.trim()
            when {
                line.isEmpty() -> flushAll()
                line.startsWith("### ") -> {
                    flushAll()
                    blocks += PrivacyBlock.Subheading(line.removePrefix("### ").trim())
                }
                line.startsWith("## ") -> {
                    flushAll()
                    blocks += PrivacyBlock.Heading(line.removePrefix("## ").trim())
                }
                line.startsWith("> ") -> {
                    flushAll()
                    blocks += PrivacyBlock.Note(line.removePrefix("> ").trim())
                }
                line.startsWith("- ") -> {
                    flushParagraph()
                    flushTable()
                    bullets += line.removePrefix("- ").trim()
                }
                line.startsWith("|") -> {
                    flushParagraph()
                    flushBullets()
                    tableLines += line
                }
                else -> {
                    flushBullets()
                    flushTable()
                    paragraph += line
                }
            }
        }
        flushAll()
        return blocks
    }

    /** `| 가 | 나 |` 한 줄을 셀 목록으로 나눈다. */
    fun cells(line: String): List<String> =
        line.trim().trim('|').split('|').map { it.trim() }.filter { it.isNotEmpty() }

    private fun toTable(lines: List<String>): PrivacyBlock.Table {
        val parsed = lines.map { cells(it) }.filter { it.isNotEmpty() }
        val header = parsed.firstOrNull().orEmpty()
        val rows = parsed.drop(1).filterNot { row -> row.all { SEPARATOR_CELL.matches(it) } }
        return PrivacyBlock.Table(header, rows)
    }
}

object PrivacyPolicy {

    const val LAST_UPDATED = "2026-12-14"
    const val APP_VERSION = "1.0.0"
    const val PACKAGE = "com.leejimin.openobd"

    /** GitHub Pages에 올려 둔 같은 방침(영문 포함). 플레이스토어 콘솔에 넣는 주소와 같습니다. */
    const val GITHUB_PAGES = "https://samdasoo1076.github.io/open-obd/privacy.html"
    const val REPOSITORY = "https://github.com/Samdasoo1076/open-obd"
    const val ISSUES = "https://github.com/Samdasoo1076/open-obd/issues"

    const val LICENSE_NAME = "MIT License"
    const val LICENSE_COPYRIGHT = "Copyright (c) 2026 Lee Jimin"

    /** 화면 맨 위 요약 카드. */
    const val SUMMARY_TITLE = "계정도, 로그인도, 서버도 없습니다"
    const val SUMMARY_TEXT =
        "앱이 읽은 주행·진단 데이터는 기기 안에만 남고, 개발자나 제3자에게 전송되지 않습니다. " +
            "광고·분석·추적 도구도 넣지 않았습니다."

    /** 앱 화면에 보여 주는 한국어 방침 본문. 마크업 규칙은 [PrivacyMarkup] 참고. */
    val body: String = """

## 1. 요약

OpenOBD는 ELM327 계열 OBD-II 어댑터로 차량 진단 데이터를 읽는 안드로이드 앱입니다. 앱이 읽은 값은 기기 안에만 남고, 개발자나 제3자에게 전송되지 않습니다. 광고·분석·추적 도구는 넣지 않았습니다.

## 2. 사용하는 권한과 이유

앱이 요청하는 권한은 아래가 전부이며, 모두 어댑터에 연결해 진단값을 읽기 위한 것입니다.

| 권한 | 사용 목적 |
| --- | --- |
| BLUETOOTH_SCAN · BLUETOOTH_CONNECT (Android 12 이상) | 블루투스 ELM327 어댑터를 찾고 연결합니다. neverForLocation 플래그로 위치 추정에 쓰지 않음을 선언합니다. |
| BLUETOOTH · BLUETOOTH_ADMIN (Android 11 이하) | 같은 목적의 구형 권한입니다. |
| ACCESS_FINE_LOCATION (Android 11 이하 전용) | 안드로이드 11 이하에서는 블루투스 기기 검색에 위치 권한이 필요합니다. 앱은 위치를 읽지도, 저장하지도, 전송하지도 않습니다. Android 12 이상에서는 요청하지 않습니다. |
| POST_NOTIFICATIONS (Android 13 이상) | 백그라운드 연결 유지 중 상단 알림에 RPM·전압을 표시합니다. 거부해도 진단 기능은 그대로 동작합니다. |
| FOREGROUND_SERVICE · FOREGROUND_SERVICE_CONNECTED_DEVICE | 내비게이션 등 다른 앱을 쓰는 동안에도 어댑터 연결이 끊기지 않게 유지합니다. |
| INTERNET · ACCESS_NETWORK_STATE | Wi-Fi ELM327 어댑터에 붙기 위한 것입니다. 사용자가 직접 입력한 로컬 주소(기본 192.168.0.10:35000)로만 접속하며, 인터넷의 어떤 서버와도 통신하지 않습니다. |

## 3. 기기에 남는 데이터

- 설정값 — 어댑터 이름·주소, 차량 이름, 엔진 배기량, 연료, 명령 간격, 화면 설정. 앱 내부 저장소(SharedPreferences)에만 저장됩니다.
- 주행 통계와 주행 중 차량 상태 — 연결되어 있는 동안 메모리에만 쌓이고, 앱을 종료하면 사라집니다.
- CSV 기록 — 사용자가 [CSV 녹화]를 켠 경우에만, 중지할 때 기기의 Downloads/OpenOBD/ 폴더에 파일로 저장됩니다. 이 파일은 사용자 것이며 앱이 업로드하지 않습니다.

앱에는 이 데이터를 밖으로 보내는 코드가 없습니다. 업로드·동기화·클라우드 백업 기능이 없고, 안드로이드 자동 백업도 꺼져 있습니다(allowBackup=false).

## 4. 수집하지 않는 것

- 이름·이메일·전화번호·계정 정보
- 위치 정보
- 차대번호(VIN)로 개인을 식별하는 정보 — VIN은 진단 정보로 화면에 보일 수 있지만 기기 밖으로 나가지 않습니다.
- 광고 식별자, 사용 분석(analytics), 오류 수집(crash reporting)

## 5. 제3자 제공

제공하지 않습니다. 광고·분석·추적 SDK가 들어 있지 않고, 네트워크 권한은 Wi-Fi 어댑터 접속에만 씁니다.

## 6. 보관 및 삭제

- 설정값은 앱 데이터 삭제 또는 앱 제거로 지워집니다.
- 내보낸 CSV 파일은 Downloads/OpenOBD/ 폴더에서 직접 지우시면 됩니다.
- 개발자는 사용자의 데이터를 보관하지 않으므로, 삭제를 요청할 데이터가 개발자에게는 없습니다.

## 7. 아동의 개인정보

앱은 아동을 대상으로 하지 않으며, 어떤 개인정보도 수집하지 않습니다.

## 8. 안전 안내

> OBD-II 진단 값은 참고용입니다. 주행 중에는 화면을 조작하지 마시고, 안전한 곳에 정차한 뒤 사용하세요.

이 앱은 차량 제조사나 Car Scanner 등 다른 상용 앱과 제휴하거나 대리하지 않는 독립 구현입니다. ELM327 AT 명령과 공개된 OBD-II 규격만 사용했습니다.

## 9. 방침 변경

방침이 바뀌면 저장소의 PRIVACY.md와 이 화면을 함께 갱신합니다. 중요한 변경은 릴리스 노트에 적습니다.

## 10. 문의

GitHub 저장소의 Issues로 알려 주세요. 아래 '바깥 링크'에서 바로 열 수 있습니다. 개발자는 사용자의 개인정보를 따로 보관하지 않으므로, 문의는 버그·오류 신고와 방침 질문 모두 같은 곳으로 받습니다.
""".trim()

    /** 파싱한 본문. 화면이 열릴 때 한 번만 만든다. */
    val blocks: List<PrivacyBlock> by lazy { PrivacyMarkup.parse(body) }

    /** 라이선스 전문(저장소의 LICENSE와 같은 내용). */
    const val LICENSE_TEXT = """MIT License

Copyright (c) 2026 Lee Jimin

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE."""

    /**
     * 라이선스 원문은 줄바꿈이 임의로 들어가 있어 그대로 그리면 화면 폭에서 어색하게 끊긴다.
     * 빈 줄로 나뉜 문단은 살리고, 문단 안의 줄바꿈만 공백으로 펴 둔다.
     */
    val licenseParagraphs: List<String> by lazy {
        LICENSE_TEXT.split(Regex("\\n\\s*\\n"))
            .map { paragraph -> paragraph.replace(Regex("\\s*\\n\\s*"), " ").trim() }
            .filter { it.isNotEmpty() }
    }
}
