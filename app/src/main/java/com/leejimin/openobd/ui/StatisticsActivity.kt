package com.leejimin.openobd.ui

import android.app.AlertDialog
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView
import com.leejimin.openobd.core.Vehicle

/**
 * Trip summary accumulated while the app is connected.
 *
 * Values live in memory only; nothing is written to a server. The lower card shows what the
 * vehicle looked like during this trip (battery, coolant, warning lamp, trouble codes) so the
 * numbers are useful without any account.
 */
class StatisticsActivity : CarActivity() {

    override val title: String = "주행 통계"
    override val subtitle: String = "트립 요약"

    private lateinit var clock: TextView
    private lateinit var distance: TextView
    private lateinit var averageSpeed: TextView
    private lateinit var maxSpeed: TextView
    private lateinit var maxRpm: TextView
    private lateinit var samples: TextView
    private lateinit var averageEconomy: TextView
    private lateinit var fuel: TextView
    private lateinit var battery: TextView
    private lateinit var coolant: TextView
    private lateinit var warning: TextView
    private lateinit var codes: TextView
    private lateinit var batteryNote: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreateScreen() {
        metricRow("주행 시간", "주행 거리").let { clock = it.first; distance = it.second }
        body.addView(spacer(8f))
        metricRow("평균 속도", "최고 속도").let { averageSpeed = it.first; maxSpeed = it.second }
        body.addView(spacer(8f))
        metricRow("평균 연비", "소모 연료").let { averageEconomy = it.first; fuel = it.second }
        body.addView(spacer(8f))
        metricRow("최고 RPM", "표본 수").let { maxRpm = it.first; samples = it.second }
        body.addView(spacer(14f))
        body.addView(buildHealthCard())
        body.addView(spacer(14f))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(actionButton("지금 갱신", filled = false) { render() }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        actions.addView(hSpacer(8f))
        actions.addView(actionButton("트립 초기화", filled = false, accent = Palette.RED) { confirmReset() },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        body.addView(actions)
        body.addView(spacer(12f))
        body.addView(label("연결이 유지되는 동안 누적됩니다. 값은 이 기기 메모리에만 있고 어디로도 전송되지 않습니다.", 11f, Palette.DIM))
        render()
    }

    private fun buildHealthCard(): LinearLayout {
        val box = card(16f)
        box.addView(label("주행 중 차량 상태", 12f, Palette.DIM))
        box.addView(spacer(6f))
        battery = healthLine(box, "배터리")
        coolant = healthLine(box, "냉각수 최고")
        warning = healthLine(box, "경고등(MIL)")
        codes = healthLine(box, "고장 코드")
        batteryNote = label("", 11f, Palette.DIM).apply { setPadding(0, dp(6f), 0, 0) }
        box.addView(batteryNote)
        return box
    }

    private fun healthLine(parent: LinearLayout, name: String): TextView {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(label(name, 12f, Palette.DIM))
        val value = label("—", 13f, Palette.TEXT, bold = true)
        value.gravity = android.view.Gravity.END
        row.addView(value, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        parent.addView(row)
        return value
    }

    private fun metricRow(leftTitle: String, rightTitle: String): Pair<TextView, TextView> {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val left = cell(leftTitle)
        val right = cell(rightTitle)
        row.addView(left.first, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(4f) })
        row.addView(right.first, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(4f) })
        body.addView(row)
        return left.second to right.second
    }

    private fun cell(title: String): Pair<LinearLayout, TextView> {
        val box = card(16f)
        box.addView(label(title, 11f, Palette.DIM))
        val value = label("—", 22f, Palette.TEXT, bold = true)
        box.addView(value)
        return box to value
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun render() {
        if (!::clock.isInitialized) return
        val trip = Vehicle.trip
        val seconds = trip.elapsedSeconds.toLong()
        clock.text = "%02d:%02d:%02d".format(seconds / 3600, (seconds % 3600) / 60, seconds % 60)
        distance.text = "%.2f km".format(trip.distanceKm)
        averageSpeed.text = trip.averageSpeedKmh?.let { "%.0f km/h".format(it) } ?: "—"
        maxSpeed.text = "%.0f km/h".format(trip.maxSpeedKmh)
        maxRpm.text = "%.0f".format(trip.maxRpm)
        samples.text = "%d".format(trip.sampleCount)
        averageEconomy.text = trip.averageKilometersPerLiter?.let { "%.1f km/L".format(it) } ?: "—"
        fuel.text = "%.2f L".format(trip.fuelLiters)

        val health = Vehicle.health.snapshot()
        battery.text = health.batteryText.ifBlank { "—" }
        coolant.text = health.coolantMaxC?.let { "%.1f °C".format(it) } ?: "—"
        warning.text = when (health.milOn) {
            true -> "켜짐"
            false -> "꺼짐"
            null -> "—"
        }
        codes.text = "${health.dtcCount}건"
        batteryNote.text = health.batteryNote
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("트립 초기화")
            .setMessage("주행 시간·거리·연비 누적을 모두 지웁니다. 계속할까요?")
            .setNegativeButton("취소", null)
            .setPositiveButton("초기화") { _, _ ->
                Vehicle.resetTrip()
                Vehicle.health.reset()
                render()
                toast("트립을 초기화했습니다")
            }
            .show()
    }
}
