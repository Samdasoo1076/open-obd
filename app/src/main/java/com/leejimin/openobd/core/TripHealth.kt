package com.leejimin.openobd.core

/**
 * 주행 중 차량 컨디션 누적.
 *
 * 냉각수는 PID 05, 배터리는 주행 중 본 전압(최저=시동, 최고=충전)을 쓴다. 경고등·준비 상태는
 * 모니터 상태를 받은 그대로 남기고, 고장 코드는 화면에서 읽었을 때 목록으로 채운다.
 * 값은 기기 안에만 남고 어디로도 보내지 않는다.
 */
class TripHealth {

    @Volatile var batteryMinV: Double? = null; private set
    @Volatile var batteryChargeV: Double? = null; private set
    @Volatile var coolantMaxC: Double? = null; private set
    @Volatile var milOn: Boolean? = null; private set
    @Volatile var incompleteCount: Int? = null; private set
    @Volatile var reportedCount: Int = 0; private set

    private val codes = LinkedHashSet<String>()

    @Synchronized
    fun reset() {
        batteryMinV = null
        batteryChargeV = null
        coolantMaxC = null
        milOn = null
        incompleteCount = null
        reportedCount = 0
        codes.clear()
    }

    @Synchronized
    fun onSample(voltage: Double?, coolantC: Double?, monitor: MonitorStatus.Report?) {
        if (voltage != null && voltage in 6.0..20.0) {
            batteryMinV = batteryMinV?.let { minOf(it, voltage) } ?: voltage
            batteryChargeV = batteryChargeV?.let { maxOf(it, voltage) } ?: voltage
        }
        if (coolantC != null && coolantC in -40.0..150.0) {
            coolantMaxC = coolantMaxC?.let { maxOf(it, coolantC) } ?: coolantC
        }
        if (monitor != null) {
            milOn = monitor.milOn
            incompleteCount = monitor.incompleteCount
            if (monitor.dtcCount > reportedCount) reportedCount = monitor.dtcCount
        }
    }

    /** 고장 코드 화면이 읽은 목록. 삭제 뒤에는 비운다. */
    @Synchronized
    fun recordCodes(list: List<String>) {
        codes.clear()
        for (code in list) {
            val clean = code.trim().uppercase()
            if (clean.length == 5 && clean[0] in "PBCU" && clean.drop(1).all { it in "0123456789ABCDEF" }) codes.add(clean)
            if (codes.size >= 20) break
        }
        if (codes.size > reportedCount) reportedCount = codes.size
    }

    @Synchronized
    fun snapshot(): HealthSnapshot = HealthSnapshot(
        batteryMinV = batteryMinV?.let { round(it, 2) },
        batteryChargeV = batteryChargeV?.let { round(it, 2) },
        coolantMaxC = coolantMaxC?.let { round(it, 1) },
        milOn = milOn,
        incompleteCount = incompleteCount,
        dtcCount = maxOf(reportedCount, codes.size),
        dtcCodes = codes.toList()
    )
}

/** 주행 통계 화면이 보여 주는 주행 중 차량 상태 한 묶음. */
data class HealthSnapshot(
    val batteryMinV: Double? = null,
    val batteryChargeV: Double? = null,
    val coolantMaxC: Double? = null,
    val milOn: Boolean? = null,
    val incompleteCount: Int? = null,
    val dtcCount: Int = 0,
    val dtcCodes: List<String> = emptyList()
) {
    /** 시동 시 전압과 충전 전압을 한 줄로. 아직 잰 값이 없으면 빈 문자열. */
    val batteryText: String
        get() {
            val minimum = batteryMinV ?: return ""
            val charge = batteryChargeV
            return if (charge != null) "시동 %.1fV · 충전 %.1fV".format(minimum, charge)
            else "최저 %.1fV".format(minimum)
        }

    val batteryNote: String
        get() {
            val minimum = batteryMinV ?: return ""
            return when {
                minimum < 11.6 -> "시동 시 전압이 낮습니다. 배터리 점검이 필요해 보입니다."
                minimum < 12.0 -> "시동 시 전압이 조금 낮습니다."
                (batteryChargeV ?: 0.0) in 0.1..13.19 -> "주행 중 충전 전압이 낮습니다. 발전기·배선 점검을 권합니다."
                (batteryChargeV ?: 0.0) > 15.0 -> "충전 전압이 높습니다. 레귤레이터 점검을 권합니다."
                else -> "배터리 전압이 정상 범위입니다."
            }
        }
}

internal fun round(value: Double, digits: Int): Double {
    if (value.isNaN() || value.isInfinite()) return 0.0
    var factor = 1.0
    repeat(digits) { factor *= 10 }
    return Math.round(value * factor) / factor
}
