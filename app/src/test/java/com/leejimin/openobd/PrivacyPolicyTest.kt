package com.leejimin.openobd

import com.leejimin.openobd.core.PrivacyBlock
import com.leejimin.openobd.core.PrivacyMarkup
import com.leejimin.openobd.core.PrivacyPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 앱 내 개인정보처리방침 화면이 쓰는 본문·파서 검증.
 *
 * 방침 본문은 앱 화면용 사본이라, 권한 목록이나 핵심 조항이 빠지면 스토어 심사와 사용자 안내가
 * 어긋나므로 여기서 고정해 둔다. 방침을 고칠 때 PRIVACY.md 와 함께 이 테스트도 갱신한다.
 */
class PrivacyPolicyTest {

    private val blocks = PrivacyPolicy.blocks

    @Test
    fun policyHasTenNumberedSections() {
        val headings = blocks.filterIsInstance<PrivacyBlock.Heading>().map { it.title }
        assertEquals(10, headings.size)
        headings.forEachIndexed { index, title ->
            assertTrue("절 번호가 순서대로 붙어야 한다: $title", title.startsWith("${index + 1}."))
        }
        assertEquals("1. 요약", headings.first())
        assertEquals("2. 사용하는 권한과 이유", headings[1])
        assertEquals("10. 문의", headings.last())
    }

    @Test
    fun permissionTableListsEveryPermissionWithPurpose() {
        val tables = blocks.filterIsInstance<PrivacyBlock.Table>()
        assertEquals(1, tables.size)
        val table = tables.single()
        assertEquals(listOf("권한", "사용 목적"), table.header)
        assertEquals(6, table.rows.size)
        for (row in table.rows) {
            assertEquals("권한과 목적 두 칸이어야 한다: $row", 2, row.size)
            assertTrue("권한 칸이 비면 안 된다", row[0].isNotBlank())
            assertTrue("목적 칸이 비면 안 된다", row[1].isNotBlank())
        }
    }

    @Test
    fun everyManifestPermissionAppearsInPolicy() {
        // AndroidManifest.xml 이 요청하는 권한. 매니페스트를 고치면 이 목록과 방침도 함께 고친다.
        val manifestPermissions = listOf(
            "BLUETOOTH",
            "BLUETOOTH_ADMIN",
            "ACCESS_FINE_LOCATION",
            "BLUETOOTH_SCAN",
            "BLUETOOTH_CONNECT",
            "INTERNET",
            "ACCESS_NETWORK_STATE",
            "FOREGROUND_SERVICE",
            "FOREGROUND_SERVICE_CONNECTED_DEVICE",
            "POST_NOTIFICATIONS"
        )
        for (permission in manifestPermissions) {
            assertTrue("방침에 $permission 사용 목적이 있어야 한다", PrivacyPolicy.body.contains(permission))
        }
    }

    @Test
    fun keyPromisesAreStated() {
        val body = PrivacyPolicy.body
        assertTrue("서버로 보내지 않는다는 문장", body.contains("어떤 서버와도 통신하지 않습니다"))
        assertTrue("자동 백업이 꺼져 있다는 문장", body.contains("allowBackup=false"))
        assertTrue("CSV 저장 위치", body.contains("Downloads/OpenOBD/"))
        assertTrue("위치를 읽지 않는다는 문장", body.contains("위치를 읽지도, 저장하지도, 전송하지도 않습니다"))
        assertTrue("neverForLocation 선언", body.contains("neverForLocation"))
        assertTrue("제3자 미제공", body.contains("제공하지 않습니다"))
        assertTrue("아동 대상 아님", body.contains("아동을 대상으로 하지 않으며"))
        assertTrue("안전 안내", body.contains("주행 중에는 화면을 조작하지 마시고"))
    }

    @Test
    fun noMarkupCharactersLeakIntoRenderedText() {
        fun check(text: String) {
            assertTrue("빈 블록이 있으면 안 된다", text.isNotBlank())
            assertFalse("렌더링된 문장에 마크업이 남으면 안 된다: $text", text.contains("##"))
            assertFalse("렌더링된 문장에 파이프가 남으면 안 된다: $text", text.contains("|"))
        }
        for (block in blocks) {
            when (block) {
                is PrivacyBlock.Heading -> check(block.title)
                is PrivacyBlock.Subheading -> check(block.title)
                is PrivacyBlock.Paragraph -> check(block.text)
                is PrivacyBlock.Note -> check(block.text)
                is PrivacyBlock.Bullets -> block.items.forEach { check(it) }
                is PrivacyBlock.Table -> {
                    block.header.forEach { check(it) }
                    block.rows.flatten().forEach { check(it) }
                }
            }
        }
    }

    @Test
    fun parserHandlesHeadingsBulletsTableNoteAndParagraphs() {
        val sample = """
            ## 1. 제목
            이어지는
            두 줄짜리 문단

            ### 소제목
            - 첫 항목
            - 둘째 항목

            | 이름 | 설명 |
            | --- | --- |
            | 가 | 나 |
            | 다 | 라 |

            > 강조 문장
        """.trimIndent()

        val parsed = PrivacyMarkup.parse(sample)
        assertEquals(
            listOf(
                PrivacyBlock.Heading("1. 제목"),
                PrivacyBlock.Paragraph("이어지는 두 줄짜리 문단"),
                PrivacyBlock.Subheading("소제목"),
                PrivacyBlock.Bullets(listOf("첫 항목", "둘째 항목")),
                PrivacyBlock.Table(
                    listOf("이름", "설명"),
                    listOf(listOf("가", "나"), listOf("다", "라"))
                ),
                PrivacyBlock.Note("강조 문장")
            ),
            parsed
        )
    }

    @Test
    fun parserSplitsCellsAndSkipsSeparatorRows() {
        assertEquals(listOf("가", "나"), PrivacyMarkup.cells("| 가 | 나 |"))
        assertEquals(listOf("하나"), PrivacyMarkup.cells("하나"))
        val table = PrivacyMarkup.parse("| 가 | 나 |\n| --- | --- |\n| 다 | 라 |")
            .filterIsInstance<PrivacyBlock.Table>()
            .single()
        assertEquals(listOf("가", "나"), table.header)
        assertEquals(1, table.rows.size)
        assertEquals(listOf("다", "라"), table.rows.single())
    }

    @Test
    fun licenseTextIsTheMitGrant() {
        val license = PrivacyPolicy.LICENSE_TEXT
        assertTrue(license.startsWith("MIT License"))
        assertTrue(license.contains(PrivacyPolicy.LICENSE_COPYRIGHT))
        assertTrue(license.contains("Permission is hereby granted, free of charge"))
        assertTrue(license.contains("THE SOFTWARE IS PROVIDED \"AS IS\""))
    }

    @Test
    fun licenseParagraphsAreFlowedForTheScreen() {
        val paragraphs = PrivacyPolicy.licenseParagraphs
        assertEquals(5, paragraphs.size)
        assertEquals("MIT License", paragraphs.first())
        assertEquals(PrivacyPolicy.LICENSE_COPYRIGHT, paragraphs[1])
        // 문단 안의 임의 줄바꿈은 공백으로 펴져 있어야 한다.
        assertTrue(paragraphs[2].startsWith("Permission is hereby granted, free of charge, to any person obtaining a copy"))
        assertTrue("줄바꿈이 남아 있으면 안 된다", paragraphs.none { it.contains("\n") })
        assertTrue("긴 문단이 한 덩어리로 이어져야 한다", paragraphs[2].contains("conditions:"))
    }

    @Test
    fun linksPointAtTheRepositoryAndPages() {
        assertEquals("https://github.com/Samdasoo1076/open-obd/issues", PrivacyPolicy.ISSUES)
        assertEquals("https://github.com/Samdasoo1076/open-obd", PrivacyPolicy.REPOSITORY)
        assertTrue(PrivacyPolicy.GITHUB_PAGES.startsWith("https://samdasoo1076.github.io/open-obd/"))
        assertTrue(PrivacyPolicy.GITHUB_PAGES.endsWith("privacy.html"))
    }
}
