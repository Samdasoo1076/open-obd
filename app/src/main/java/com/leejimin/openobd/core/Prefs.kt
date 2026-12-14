package com.leejimin.openobd.core

import android.content.Context

/** Everything chosen in 연결 설정, persisted between launches. */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("openobd", Context.MODE_PRIVATE)

    var transport: String
        get() = sp.getString("transport", TransportKind.CLASSIC.name) ?: TransportKind.CLASSIC.name
        set(value) { sp.edit().putString("transport", value).apply() }

    var deviceAddress: String
        get() = sp.getString("device_address", "") ?: ""
        set(value) { sp.edit().putString("device_address", value).apply() }

    var deviceName: String
        get() = sp.getString("device_name", "") ?: ""
        set(value) { sp.edit().putString("device_name", value).apply() }

    var wifiHost: String
        get() = sp.getString("wifi_host", "192.168.0.10") ?: "192.168.0.10"
        set(value) { sp.edit().putString("wifi_host", value).apply() }

    var wifiPort: Int
        get() = sp.getInt("wifi_port", 35000)
        set(value) { sp.edit().putInt("wifi_port", value).apply() }

    var skipAtz: Boolean
        get() = sp.getBoolean("skip_atz", false)
        set(value) { sp.edit().putBoolean("skip_atz", value).apply() }

    var gapMs: Int
        get() = sp.getInt("gap_ms", 30)
        set(value) { sp.edit().putInt("gap_ms", value.coerceIn(0, 500)).apply() }

    /** Engine displacement for MAP (Speed-Density) cars. Any car: the user types their own. */
    var displacementCc: Int
        get() = sp.getInt("displacement_cc", 1600)
        set(value) { sp.edit().putInt("displacement_cc", value.coerceIn(300, 8000)).apply() }

    /** 가솔린 · 디젤 · LPG · 하이브리드 — 연비·출력 추정에 쓰는 연료 특성. */
    var fuelType: FuelMath.FuelType
        get() = FuelMath.FuelType.parse(sp.getString("fuel_type", FuelMath.FuelType.GASOLINE.name))
        set(value) { sp.edit().putString("fuel_type", value.name).apply() }

    /**
     * 표준 `01 A6`가 없는 차에서 현대·기아 계기판(`7C6` · `22 B0 02`)에 총 주행거리를 묻을지.
     * 다른 브랜드에서는 `NO DATA`만 오므로 설정에서 끌 수 있다(응답이 계속 없으면 앱이 스스로 멈춘다).
     */
    var clusterOdometer: Boolean
        get() = sp.getBoolean("cluster_odometer", true)
        set(value) { sp.edit().putBoolean("cluster_odometer", value).apply() }

    var vehicleName: String
        get() = sp.getString("vehicle_name", "내 차량") ?: "내 차량"
        set(value) { sp.edit().putString("vehicle_name", value).apply() }

    var adapterName: String
        get() = sp.getString("adapter_name", "OBD2") ?: "OBD2"
        set(value) { sp.edit().putString("adapter_name", value).apply() }

    var lastProtocol: String
        get() = sp.getString("last_protocol", "") ?: ""
        set(value) { sp.edit().putString("last_protocol", value).apply() }

    /**
     * 연결 유지(포그라운드 서비스 + 상단 알림).
     * 기본값은 켬 — 차에서 T맵을 보는 동안 연결이 끊기는 문제를 막는 기능이다.
     */
    var keepAlive: Boolean
        get() = sp.getBoolean("keep_alive", true)
        set(value) { sp.edit().putBoolean("keep_alive", value).apply() }

    /**
     * 마지막으로 확인한 누적 주행거리(km). -1이면 아직 모른다.
     * 표준 `01 A6`를 광고하지 않는 차에서도 앱을 다시 열면 지난번 값에서 이어 보여 준다.
     */
    var odometerBase: Int
        get() = sp.getInt("odometer_base", -1)
        set(value) { sp.edit().putInt("odometer_base", value).apply() }

    fun odometer(): Int? = odometerBase.takeIf { it >= 0 }

    fun bestResult(test: AccelerationTimer.Test): Double? =
        sp.getFloat("best_" + test.name, -1f).takeIf { it > 0 }?.toDouble()

    fun saveBest(test: AccelerationTimer.Test, seconds: Double) {
        val current = bestResult(test)
        if (current == null || seconds < current) {
            sp.edit().putFloat("best_" + test.name, seconds.toFloat()).apply()
        }
    }

    fun spec(): TransportSpec = TransportSpec(
        kind = runCatching { TransportKind.valueOf(transport) }.getOrDefault(TransportKind.CLASSIC),
        address = deviceAddress,
        deviceName = deviceName,
        wifiHost = wifiHost,
        wifiPort = wifiPort,
        skipAtz = skipAtz,
        gapMs = gapMs
    )
}

data class TransportSpec(
    val kind: TransportKind,
    val address: String = "",
    val deviceName: String = "",
    val wifiHost: String = "192.168.0.10",
    val wifiPort: Int = 35000,
    val skipAtz: Boolean = false,
    val gapMs: Int = 30
) {
    fun describe(): String = when (kind) {
        TransportKind.CLASSIC -> "블루투스 · ${deviceName.ifBlank { address.ifBlank { "기기 미선택" } }}"
        TransportKind.BLE -> "BLE · ${deviceName.ifBlank { address.ifBlank { "기기 미선택" } }}"
        TransportKind.WIFI -> "Wi-Fi · $wifiHost:$wifiPort"
        TransportKind.DEMO -> "데모 모드"
    }
}

fun createTransport(context: Context, spec: TransportSpec): ObdTransport = when (spec.kind) {
    TransportKind.CLASSIC -> {
        if (spec.address.isBlank()) throw IllegalStateException("연결 설정에서 블루투스 기기를 먼저 선택해 주세요")
        BluetoothClassicTransport(context, spec.address, spec.deviceName)
    }
    TransportKind.BLE -> {
        if (spec.address.isBlank()) throw IllegalStateException("연결 설정에서 BLE 기기를 먼저 선택해 주세요")
        BluetoothLeTransport(context, spec.address, spec.deviceName)
    }
    TransportKind.WIFI -> WifiTcpTransport(spec.wifiHost, spec.wifiPort)
    TransportKind.DEMO -> DemoTransport()
}
