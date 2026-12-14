package com.leejimin.openobd.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView
import com.leejimin.openobd.core.PrivacyBlock
import com.leejimin.openobd.core.PrivacyPolicy

/**
 * 앱 안에서 개인정보처리방침 전문을 읽는 화면.
 *
 * 본문은 [PrivacyPolicy.body]를 [com.leejimin.openobd.core.PrivacyMarkup]으로 나눈 블록을 그대로 그립니다.
 * 절마다 카드 하나, 표는 '권한 / 사용 목적' 두 줄짜리 행으로 펴서 좁은 폰에서도 읽히게 했습니다.
 * 아래쪽에 GitHub Pages·저장소·Issues 링크, MIT 라이선스 전문, 앱 정보를 붙입니다.
 *
 * 이 화면은 네트워크를 쓰지 않습니다. 링크는 사용자가 눌렀을 때만 브라우저로 넘깁니다.
 */
class PrivacyActivity : CarActivity() {

    override val title: String = "개인정보처리방침"
    override val subtitle: String = "계정도 서버도 없습니다"

    private var licenseExpanded = false
    private lateinit var licenseBody: TextView
    private lateinit var licenseButton: TextView

    override fun onCreateScreen() {
        body.addView(buildSummary(), fullWidth())

        var current: LinearLayout? = null
        for (block in PrivacyPolicy.blocks) {
            if (block is PrivacyBlock.Heading) {
                val section = card()
                section.addView(label(block.title, 12f, Palette.ACCENT, bold = true))
                body.addView(spacer(10f))
                body.addView(section, fullWidth())
                current = section
                continue
            }
            val section = current ?: card().also {
                body.addView(spacer(10f))
                body.addView(it, fullWidth())
                current = it
            }
            when (block) {
                is PrivacyBlock.Paragraph -> {
                    section.addView(spacer(8f))
                    section.addView(readable(label(block.text, 13f, Palette.TEXT)))
                }
                is PrivacyBlock.Subheading -> {
                    section.addView(spacer(8f))
                    section.addView(label(block.title, 12f, Palette.TEXT, bold = true))
                }
                is PrivacyBlock.Bullets -> block.items.forEach { section.addView(bullet(it)) }
                is PrivacyBlock.Table -> addTable(section, block)
                is PrivacyBlock.Note -> addNote(section, block.text)
                is PrivacyBlock.Heading -> Unit
            }
        }

        body.addView(spacer(14f))
        body.addView(buildLinks(), fullWidth())
        body.addView(spacer(10f))
        body.addView(buildLicense(), fullWidth())
        body.addView(spacer(10f))
        body.addView(buildAppInfo(), fullWidth())
        body.addView(spacer(14f))

        val footnote = label(
            "이 화면은 앱에 들어 있는 방침 사본입니다. 최신본과 영문본은 GitHub Pages에서 볼 수 있습니다.",
            10f,
            Palette.DIM
        )
        footnote.gravity = Gravity.CENTER
        body.addView(footnote, fullWidth())
    }

    private fun fullWidth(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)

    // ------------------------------------------------------------ 요약 · 조항

    private fun buildSummary(): LinearLayout {
        val box = card(18f, 0xFF0E1A22.toInt(), Palette.ACCENT)
        box.addView(label("🔒 " + PrivacyPolicy.SUMMARY_TITLE, 15f, Palette.TEXT, bold = true))
        box.addView(spacer(6f))
        box.addView(readable(label(PrivacyPolicy.SUMMARY_TEXT, 12f, Palette.DIM)))
        box.addView(spacer(10f))
        box.addView(infoRow("적용 버전", PrivacyPolicy.APP_VERSION, Palette.ACCENT))
        box.addView(infoRow("최종 수정", PrivacyPolicy.LAST_UPDATED, Palette.TEXT))
        box.addView(infoRow("패키지", PrivacyPolicy.PACKAGE, Palette.DIM))
        return box
    }

    /** 표는 좁은 화면에서 옆으로 넘치지 않게 머리글 한 줄 + 항목별 세로 배치로 그린다. */
    private fun addTable(section: LinearLayout, table: PrivacyBlock.Table) {
        section.addView(spacer(8f))
        section.addView(label(table.header.joinToString("  ·  "), 10f, Palette.DIM))
        for (row in table.rows) {
            section.addView(hDivider())
            section.addView(label(row.first(), 11f, Palette.ACCENT, mono = true))
            val meaning = row.drop(1).joinToString(" ").trim()
            if (meaning.isNotEmpty()) {
                section.addView(readable(label(meaning, 12f, Palette.TEXT)).apply {
                    setPadding(0, dp(3f), 0, 0)
                })
            }
        }
    }

    private fun addNote(section: LinearLayout, text: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12f).toFloat()
                setColor(Palette.SURFACE_2)
                setStroke(dp(1f), Palette.ORANGE)
            }
            setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8f) }
        }
        box.addView(label("읽어 주세요", 10f, Palette.ORANGE, bold = true))
        box.addView(readable(label(text, 12.5f, Palette.TEXT)).apply { setPadding(0, dp(4f), 0, 0) })
        section.addView(box)
    }

    private fun bullet(text: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(5f), 0, 0)
        }
        row.addView(label("•", 12f, Palette.ACCENT).apply { setPadding(0, 0, dp(8f), 0) })
        row.addView(readable(label(text, 12.5f, Palette.TEXT)), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        return row
    }

    // ------------------------------------------------------------ 링크 · 라이선스 · 앱 정보

    private fun buildLinks(): LinearLayout {
        val box = card()
        box.addView(label("바깥 링크", 12f, Palette.ACCENT, bold = true))
        box.addView(spacer(4f))
        box.addView(readable(label("최신 방침(영문 포함)과 소스 코드는 저장소에서 볼 수 있습니다. 누르면 브라우저로 열립니다.", 11f, Palette.DIM)))
        box.addView(linkRow("개인정보처리방침 최신본 · GitHub Pages", PrivacyPolicy.GITHUB_PAGES))
        box.addView(hDivider())
        box.addView(linkRow("소스 코드 · 저장소", PrivacyPolicy.REPOSITORY))
        box.addView(hDivider())
        box.addView(linkRow("문의 · Issues", PrivacyPolicy.ISSUES))
        return box
    }

    private fun linkRow(caption: String, url: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2f), dp(9f), dp(2f), dp(9f))
            isClickable = true
            setOnClickListener { openUrl(url) }
        }
        row.addView(label("$caption  ›", 13f, Palette.TEXT, bold = true))
        row.addView(label(url.removePrefix("https://"), 10f, Palette.DIM))
        return row
    }

    private fun buildLicense(): LinearLayout {
        val box = card()
        box.addView(label("오픈소스 라이선스", 12f, Palette.ACCENT, bold = true))
        box.addView(spacer(6f))
        box.addView(label(PrivacyPolicy.LICENSE_NAME, 14f, Palette.TEXT, bold = true))
        box.addView(label(PrivacyPolicy.LICENSE_COPYRIGHT, 11f, Palette.DIM))
        box.addView(spacer(6f))
        box.addView(readable(label("이 앱은 MIT 라이선스로 자유롭게 쓰고, 고치고, 다시 배포할 수 있습니다. 다만 저작권 고지와 허가 문구는 함께 넣어야 합니다.", 11f, Palette.DIM)))
        box.addView(spacer(8f))
        box.addView(label("함께 쓰인 구성 요소", 11f, Palette.DIM, bold = true))
        box.addView(bullet("Kotlin 표준 라이브러리 — Apache License 2.0"))
        box.addView(bullet("JUnit 4 — Eclipse Public License 1.0 (테스트 빌드에만 사용)"))
        box.addView(spacer(8f))
        licenseButton = actionButton("라이선스 전문 보기", filled = false) { toggleLicense() }
        box.addView(licenseButton)
        licenseBody = readable(label(licenseFlowing(), 11f, Palette.DIM))
        licenseBody.visibility = View.GONE
        licenseBody.setPadding(0, dp(10f), 0, 0)
        box.addView(licenseBody)
        return box
    }

    /** 라이선스 원문은 줄바꿈이 임의로 들어가 있어 그대로 쓰면 화면 폭에서 어색하게 끊긴다. */
    private fun licenseFlowing(): String = PrivacyPolicy.licenseParagraphs.joinToString("\n\n")

    private fun toggleLicense() {
        licenseExpanded = !licenseExpanded
        licenseBody.visibility = if (licenseExpanded) View.VISIBLE else View.GONE
        licenseButton.text = if (licenseExpanded) "라이선스 전문 접기" else "라이선스 전문 보기"
    }

    private fun buildAppInfo(): LinearLayout {
        val box = card()
        box.addView(label("앱 정보", 12f, Palette.ACCENT, bold = true))
        box.addView(spacer(6f))
        box.addView(infoRow("앱 이름", "OpenOBD", Palette.TEXT))
        box.addView(infoRow("버전", appVersion(), Palette.TEXT))
        box.addView(infoRow("패키지", PrivacyPolicy.PACKAGE, Palette.DIM))
        box.addView(infoRow("방침 최종 수정", PrivacyPolicy.LAST_UPDATED, Palette.DIM))
        box.addView(spacer(6f))
        box.addView(readable(label("권한 사용 목적, 기기에 남는 데이터, 삭제 방법은 위 조항에서 확인할 수 있습니다.", 10f, Palette.DIM)))
        return box
    }

    private fun appVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: PrivacyPolicy.APP_VERSION
    } catch (_: Exception) {
        PrivacyPolicy.APP_VERSION
    }

    // ------------------------------------------------------------ helpers

    /** 긴 문장을 화면 폭에서 읽기 좋게 줄간격을 조금 넓힌다. */
    private fun readable(view: TextView): TextView = view.apply {
        setLineSpacing(dp(3f).toFloat(), 1.1f)
    }

    private fun infoRow(name: String, value: String, valueColor: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4f), 0, dp(4f))
        }
        row.addView(label(name, 11f, Palette.DIM), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(label(value, 12f, valueColor, bold = true))
        return row
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            toast("이 기기에서 열 수 있는 브라우저를 찾지 못했습니다")
        }
    }

    override fun refresh() {
        // 연결 상태에 따라 부제가 바뀌지 않게 이 화면의 부제를 유지한다.
        subtitleView.text = subtitle
    }
}
