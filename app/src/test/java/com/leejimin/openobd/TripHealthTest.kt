package com.leejimin.openobd

import com.leejimin.openobd.core.MonitorStatus
import com.leejimin.openobd.core.TripHealth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 주행 중 차량 상태 누적(배터리·냉각수·경고등·고장 코드). 서버 없이 기기 안에서만 쓰인다. */
class TripHealthTest {

    @Test
    fun healthKeepsLowestAndHighestVoltage() {
        val health = TripHealth()
        health.onSample(12.0, 80.0, null)
        health.onSample(14.2, 91.5, null)
        health.onSample(13.6, 88.0, null)
        val snapshot = health.snapshot()
        assertEquals(12.0, snapshot.batteryMinV!!, 0.001)
        assertEquals(14.2, snapshot.batteryChargeV!!, 0.001)
        assertEquals(91.5, snapshot.coolantMaxC!!, 0.001)
        assertTrue(snapshot.batteryNote.contains("정상"))
        assertTrue(snapshot.batteryText.contains("시동 12.0V"))
        assertTrue(snapshot.batteryText.contains("충전 14.2V"))
        health.reset()
        assertNull(health.snapshot().batteryMinV)
        assertEquals("", health.snapshot().batteryText)
    }

    @Test
    fun healthWarnsAboutWeakBattery() {
        val health = TripHealth()
        health.onSample(11.2, null, null)
        assertTrue(health.snapshot().batteryNote.contains("배터리 점검"))
        health.reset()
        health.onSample(12.6, null, null)
        health.onSample(12.9, null, null)
        assertTrue(health.snapshot().batteryNote.contains("충전 전압이 낮습니다"))
    }

    @Test
    fun healthIgnoresImpossibleSamples() {
        val health = TripHealth()
        health.onSample(0.0, -200.0, null)
        health.onSample(25.0, 400.0, null)
        val snapshot = health.snapshot()
        assertNull(snapshot.batteryMinV)
        assertNull(snapshot.coolantMaxC)
    }

    @Test
    fun healthRecordsCodesAndMonitor() {
        val report = MonitorStatus.parse(intArrayOf(0x82, 0x07, 0x65, 0x00))
        assertNotNull(report)
        val health = TripHealth()
        health.onSample(null, null, report)
        assertEquals(true, health.snapshot().milOn)
        assertEquals(2, health.snapshot().dtcCount)          // PID 01 이 알려 준 확정 코드 수
        health.recordCodes(listOf("p0133", "P0171", "ZZ999", "P0133"))
        val snapshot = health.snapshot()
        assertEquals(listOf("P0133", "P0171"), snapshot.dtcCodes)
        assertEquals(2, snapshot.dtcCount)
        health.recordCodes(emptyList())
        assertEquals(0, health.snapshot().dtcCodes.size)
    }
}
