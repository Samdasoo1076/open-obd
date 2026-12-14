package com.leejimin.openobd.core

/**
 * Fuel consumption maths, for any car and any of the common fuels.
 *
 * When the ECU reports MAF the air mass is used directly. Otherwise (MAP-only / Speed-Density cars,
 * which includes many small engines) the intake air mass is modelled from MAP, RPM and intake
 * temperature and the engine displacement the user entered. The stoichiometric ratio, fuel density
 * and BSFC differ per fuel, so [FuelType] carries them and every conversion takes the fuel as a
 * defaulted parameter.
 */
object FuelMath {

    /** Gasoline at lambda = 1 (kept for callers that only need the reference values). */
    const val STOICHIOMETRIC_AFR = 14.7
    const val GASOLINE_GRAMS_PER_LITER = 745.0
    const val BSFC_GRAMS_PER_HP_HOUR = 227.0
    const val DEFAULT_VOLUMETRIC_EFFICIENCY = 0.85
    const val AIR_GAS_CONSTANT = 287.05

    /**
     * Fuel properties used by the estimates.
     *
     * - [stoichiometricAfr] — air/fuel mass ratio at lambda = 1
     * - [gramsPerLiter] — liquid fuel density, for turning grams into litres
     * - [bsfcGramsPerHpHour] — brake-specific fuel consumption, for the rough horsepower estimate
     */
    enum class FuelType(
        val label: String,
        val stoichiometricAfr: Double,
        val gramsPerLiter: Double,
        val bsfcGramsPerHpHour: Double
    ) {
        GASOLINE("가솔린", 14.7, 745.0, 227.0),
        DIESEL("디젤", 14.5, 832.0, 195.0),
        LPG("LPG", 15.6, 550.0, 240.0),
        HYBRID("하이브리드", 14.7, 745.0, 227.0);

        companion object {
            /** Reads the stored name; anything unknown falls back to gasoline. */
            fun parse(value: String?): FuelType =
                entries.firstOrNull { it.name == value?.trim()?.uppercase() } ?: GASOLINE
        }
    }

    /** Air mass flow (g/s) from MAP/RPM/IAT for a four-stroke engine. */
    fun airMassGramsPerSecond(
        mapKpa: Double,
        rpm: Double,
        intakeTempC: Double,
        displacementCc: Double,
        volumetricEfficiency: Double = DEFAULT_VOLUMETRIC_EFFICIENCY
    ): Double? {
        if (mapKpa <= 0 || rpm <= 0 || displacementCc <= 0) return null
        if (intakeTempC < -60 || intakeTempC > 150) return null
        val pressurePa = mapKpa * 1000.0
        val tempK = intakeTempC + 273.15
        val density = pressurePa / (AIR_GAS_CONSTANT * tempK)          // kg/m3
        val cyclesPerSecond = rpm / 120.0                               // 2 revolutions per cycle
        val displacementM3 = displacementCc / 1_000_000.0
        val kgPerSecond = density * cyclesPerSecond * displacementM3 * volumetricEfficiency
        return kgPerSecond * 1000.0
    }

    /** Fuel volume (L/h) for an air mass flow at stoichiometry. */
    fun litersPerHourFromAir(
        airGramsPerSecond: Double?,
        fuel: FuelType = FuelType.GASOLINE
    ): Double? {
        if (airGramsPerSecond == null || airGramsPerSecond <= 0) return null
        val fuelGramsPerSecond = airGramsPerSecond / fuel.stoichiometricAfr
        return fuelGramsPerSecond * 3600.0 / fuel.gramsPerLiter
    }

    fun litersPerHourFromMaf(
        mafGramsPerSecond: Double?,
        fuel: FuelType = FuelType.GASOLINE
    ): Double? = litersPerHourFromAir(mafGramsPerSecond, fuel)

    fun litersPerHourFromSpeedDensity(
        mapKpa: Double?,
        rpm: Double?,
        intakeTempC: Double?,
        displacementCc: Double,
        volumetricEfficiency: Double = DEFAULT_VOLUMETRIC_EFFICIENCY,
        fuel: FuelType = FuelType.GASOLINE
    ): Double? {
        if (mapKpa == null || rpm == null || intakeTempC == null) return null
        return litersPerHourFromAir(
            airMassGramsPerSecond(mapKpa, rpm, intakeTempC, displacementCc, volumetricEfficiency),
            fuel
        )
    }

    enum class Source(val label: String) { MAF("MAF"), SPEED_DENSITY("MAP"), NONE("없음") }

    data class Rate(val litersPerHour: Double, val source: Source)

    /** Chooses MAF when the car reports it, otherwise Speed-Density. */
    fun fuelRate(
        mafGramsPerSecond: Double?,
        mapKpa: Double?,
        rpm: Double?,
        intakeTempC: Double?,
        displacementCc: Double,
        fuel: FuelType = FuelType.GASOLINE
    ): Rate? {
        litersPerHourFromMaf(mafGramsPerSecond, fuel)?.let { return Rate(it, Source.MAF) }
        litersPerHourFromSpeedDensity(mapKpa, rpm, intakeTempC, displacementCc, fuel = fuel)?.let {
            return Rate(it, Source.SPEED_DENSITY)
        }
        return null
    }

    /** km/L, null when the car is standing still (division by a zero fuel-per-distance). */
    fun kilometersPerLiter(speedKmh: Double?, litersPerHour: Double?): Double? {
        if (speedKmh == null || litersPerHour == null) return null
        if (speedKmh < 1.0 || litersPerHour <= 0.001) return null
        return speedKmh / litersPerHour
    }

    fun litersPer100Km(speedKmh: Double?, litersPerHour: Double?): Double? {
        if (speedKmh == null || litersPerHour == null) return null
        if (speedKmh < 1.0) return null
        return litersPerHour * 100.0 / speedKmh
    }

    /** Rough crank horsepower from fuel flow (BSFC estimate), null at idle-level flow. */
    fun horsepower(litersPerHour: Double?, fuel: FuelType = FuelType.GASOLINE): Double? {
        if (litersPerHour == null || litersPerHour <= 0.05) return null
        val gramsPerHour = litersPerHour * fuel.gramsPerLiter
        return gramsPerHour / fuel.bsfcGramsPerHpHour
    }

    /** Litres consumed at a given instantaneous rate for a time slice. */
    fun litersForSlice(litersPerHour: Double, seconds: Double): Double =
        if (litersPerHour <= 0 || seconds <= 0) 0.0 else litersPerHour * seconds / 3600.0
}
