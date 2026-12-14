package com.leejimin.openobd

import com.leejimin.openobd.core.AccelerationTimer
import com.leejimin.openobd.core.FuelMath
import com.leejimin.openobd.core.MonitorStatus
import com.leejimin.openobd.core.TripComputer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsTest {

    @Test
    fun mafFuelFlowUsesStoichiometricRatio() {
        // 14.7 g/s of air is 1 g/s of fuel: 3600 g/h / 745 g/L = 4.83 L/h
        assertEquals(4.83, FuelMath.litersPerHourFromMaf(14.7)!!, 0.01)
    }

    @Test
    fun speedDensityAirMassIsPlausibleForSixteenHundredCc() {
        val air = FuelMath.airMassGramsPerSecond(100.0, 3000.0, 20.0, 1600.0, 0.85)!!
        assertTrue("air=$air", air in 35.0..47.0)
    }

    @Test
    fun speedDensityFuelFlowIsPlausible() {
        val lph = FuelMath.litersPerHourFromSpeedDensity(45.0, 2500.0, 30.0, 1600.0)!!
        assertTrue("lph=$lph", lph in 1.5..6.5)
    }

    @Test
    fun speedDensityRejectsImpossibleInput() {
        assertNull(FuelMath.airMassGramsPerSecond(0.0, 3000.0, 20.0, 1600.0))
        assertNull(FuelMath.airMassGramsPerSecond(45.0, 0.0, 20.0, 1600.0))
        assertNull(FuelMath.airMassGramsPerSecond(45.0, 3000.0, 400.0, 1600.0))
    }

    @Test
    fun prefersMafOverSpeedDensity() {
        val rate = FuelMath.fuelRate(14.7, 45.0, 2500.0, 30.0, 1600.0)!!
        assertEquals(FuelMath.Source.MAF, rate.source)
        val fallback = FuelMath.fuelRate(null, 45.0, 2500.0, 30.0, 1600.0)!!
        assertEquals(FuelMath.Source.SPEED_DENSITY, fallback.source)
    }

    @Test
    fun computesEconomyBothWays() {
        assertEquals(12.0, FuelMath.kilometersPerLiter(60.0, 5.0)!!, 0.001)
        assertEquals(8.333, FuelMath.litersPer100Km(60.0, 5.0)!!, 0.01)
    }

    @Test
    fun economyIsUnknownWhileStanding() {
        assertNull(FuelMath.kilometersPerLiter(0.0, 0.8))
        assertNull(FuelMath.litersPer100Km(0.0, 0.8))
        assertNull(FuelMath.kilometersPerLiter(60.0, 0.0))
    }

    @Test
    fun estimatesHorsepowerFromFuelFlow() {
        assertEquals(16.41, FuelMath.horsepower(5.0)!!, 0.05)
        assertNull(FuelMath.horsepower(0.01))
    }

    @Test
    fun fuelTypeChangesVolumeAndPowerEstimates() {
        // 같은 공기량(14.7 g/s)이라도 연료가 다르면 부피가 달라진다.
        val gasoline = FuelMath.litersPerHourFromMaf(14.7, FuelMath.FuelType.GASOLINE)!!
        val diesel = FuelMath.litersPerHourFromMaf(14.7, FuelMath.FuelType.DIESEL)!!
        val lpg = FuelMath.litersPerHourFromMaf(14.7, FuelMath.FuelType.LPG)!!
        assertEquals(4.83, gasoline, 0.01)
        assertTrue("diesel=$diesel", diesel < gasoline)      // 디젤은 공연비가 낮고 밀도가 높다
        assertTrue("lpg=$lpg", lpg > gasoline)               // LPG는 밀도가 낮아 부피가 크다
        // 디젤은 열효율(BSFC)이 좋아 같은 부피에서 출력 추정이 더 크다.
        assertTrue(FuelMath.horsepower(5.0, FuelMath.FuelType.DIESEL)!! > FuelMath.horsepower(5.0)!!)
        assertEquals(FuelMath.Source.SPEED_DENSITY,
            FuelMath.fuelRate(null, 45.0, 2500.0, 30.0, 1600.0, FuelMath.FuelType.LPG)!!.source)
    }

    @Test
    fun fuelTypeParsesStoredNameAndFallsBackToGasoline() {
        assertEquals(FuelMath.FuelType.DIESEL, FuelMath.FuelType.parse("diesel"))
        assertEquals(FuelMath.FuelType.LPG, FuelMath.FuelType.parse(" LPG "))
        assertEquals(FuelMath.FuelType.HYBRID, FuelMath.FuelType.parse("HYBRID"))
        assertEquals(FuelMath.FuelType.GASOLINE, FuelMath.FuelType.parse(null))
        assertEquals(FuelMath.FuelType.GASOLINE, FuelMath.FuelType.parse(""))
        assertEquals(FuelMath.FuelType.GASOLINE, FuelMath.FuelType.parse("hydrogen"))
    }

    @Test
    fun tripAccumulatesDistanceAndFuel() {
        val trip = TripComputer()
        trip.reset(0)
        var now = 0L
        for (i in 0..360) {
            now = i * 10_000L
            trip.onSample(60.0, 2500.0, 5.0, 10.0, now)
        }
        assertTrue("distance=${trip.distanceKm}", trip.distanceKm in 59.0..60.0)
        assertEquals(5.0, trip.fuelLiters, 0.05)
        assertEquals(12.0, trip.averageKilometersPerLiter!!, 0.1)
        assertEquals(60.0, trip.averageSpeedKmh!!, 0.5)
        assertEquals(2500.0, trip.maxRpm, 0.001)
        assertEquals(60.0, trip.maxSpeedKmh, 0.001)
    }

    @Test
    fun tripResetClearsEverything() {
        val trip = TripComputer()
        trip.onSample(50.0, 3000.0, 4.0, 1.0, 1000)
        trip.reset(2000)
        assertEquals(0.0, trip.distanceKm, 0.0001)
        assertEquals(0.0, trip.fuelLiters, 0.0001)
        assertEquals(0, trip.sampleCount)
    }

    @Test
    fun accelerationMeasuresZeroToSixtyAndHundred() {
        val timer = AccelerationTimer()
        timer.arm(0)
        assertEquals(AccelerationTimer.State.ARMED, timer.update(0.0, 500).state)
        timer.update(1.0, 1000)                              // launch
        timer.update(50.0, 5100)                             // 1 -> 50 in 5 s
        val progress = timer.update(100.0, 10100)            // 50 -> 100 in 5 s
        // Launch detected at 1 km/h on the 1 s sample; 60 km/h falls 1.0 s into the 50→100 ramp.
        assertEquals(5.1, progress.results[AccelerationTimer.Test.ZERO_60]!!, 0.02)
        assertEquals(9.1, progress.results[AccelerationTimer.Test.ZERO_100]!!, 0.02)
    }

    @Test
    fun accelerationMeasuresQuarterMileDistance() {
        val timer = AccelerationTimer()
        timer.arm(0)
        timer.update(1.0, 0)
        var t = 0L
        var speed = 1.0
        var result: AccelerationTimer.Progress? = null
        while (t < 30_000 && result?.results?.containsKey(AccelerationTimer.Test.METERS_400) != true) {
            t += 500
            speed += 3.5
            result = timer.update(speed, t)
        }
        assertNotNull(result!!.results[AccelerationTimer.Test.METERS_200])
        assertNotNull(result.results[AccelerationTimer.Test.METERS_400])
        assertTrue(result.distanceMeters >= 400.0)
    }

    @Test
    fun accelerationIgnoresMovementBeforeArming() {
        val timer = AccelerationTimer()
        timer.update(80.0, 1000)
        assertEquals(AccelerationTimer.State.IDLE, timer.currentState)
        timer.arm(2000)
        // Arming while already rolling starts the run on the next sample.
        assertEquals(AccelerationTimer.State.RUNNING, timer.update(80.0, 2100).state)
    }

    @Test
    fun monitorReportReadsMilAndReadiness() {
        val report = MonitorStatus.parse(intArrayOf(0x82, 0x00, 0x9A, 0x44))!!
        assertTrue(report.milOn)
        assertEquals(2, report.dtcCount)
        val catalyst = report.items.first { it.name == "촉매 정화" }
        val evap = report.items.first { it.name == "증발가스 시스템" }
        val o2 = report.items.first { it.name == "O2 센서" }
        val heater = report.items.first { it.name == "O2 센서 히터" }
        val egr = report.items.first { it.name == "EGR 시스템" }
        assertEquals(MonitorStatus.State.PASS, catalyst.state)
        assertEquals(MonitorStatus.State.INCOMPLETE, evap.state)
        assertEquals(MonitorStatus.State.PASS, o2.state)
        assertEquals(MonitorStatus.State.INCOMPLETE, heater.state)
        assertEquals(MonitorStatus.State.NOT_SUPPORTED, egr.state)
        assertEquals(11, report.items.size)
    }

    @Test
    fun monitorShowsPassWhenEverythingCompleted() {
        val report = MonitorStatus.parse(intArrayOf(0x00, 0x00, 0x00, 0x00))!!
        assertTrue(!report.milOn)
        assertEquals(0, report.dtcCount)
        assertTrue(report.items.all { it.state == MonitorStatus.State.PASS })
    }

    @Test
    fun monitorRejectsShortData() {
        assertNull(MonitorStatus.parse(intArrayOf(0x00, 0x00)))
    }
}
