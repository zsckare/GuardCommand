package com.modules.schedule.shift.hours_calculation.accumulator

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationBasis
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationContribution
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationSnapshot

/**
 * Accumulates worked and projected seconds independently.
 *
 * Acumula segundos worked y projected de forma independiente.
 *
 * Overtime thresholds are evaluated against the combined amount of
 * worked and projected time.
 *
 * Los thresholds de overtime se evalúan contra la cantidad combinada
 * de tiempo worked y projected.
 *
 * Keeping both values separated allows the calculation engine to know
 * how much accumulated time comes from actual work and how much comes
 * from future/projected scheduling.
 *
 * Mantener ambos valores separados permite que el motor de cálculo sepa
 * cuánto tiempo acumulado proviene de trabajo real y cuánto proviene de
 * scheduling futuro/proyectado.
 */
class ShiftHoursWorkedProjectedAccumulator(
    initialWorkedSeconds: Long = 0L,
    initialProjectedSeconds: Long = 0L,
) {

    var workedSeconds: Long =
        initialWorkedSeconds
        private set

    var projectedSeconds: Long =
        initialProjectedSeconds
        private set

    /**
     * Creates an immutable snapshot of the current accumulator state.
     *
     * Crea un snapshot inmutable del estado actual del acumulador.
     */
    fun snapshot(): ShiftHoursAccumulationSnapshot =
        ShiftHoursAccumulationSnapshot(
            workedSeconds =
                workedSeconds,
            projectedSeconds =
                projectedSeconds,
        )
    /**
     * Combined accumulated time used when evaluating overtime
     * thresholds.
     *
     * Tiempo acumulado combinado utilizado al evaluar thresholds
     * de overtime.
     */
    val accumulatedSeconds: Long
        get() =
            workedSeconds +
                    projectedSeconds

    init {

        require(
            initialWorkedSeconds >= 0L
        ) {
            "Initial worked seconds cannot be negative."
        }

        require(
            initialProjectedSeconds >= 0L
        ) {
            "Initial projected seconds cannot be negative."
        }
    }

    /**
     * Adds time to the accumulator according to its accumulation basis.
     *
     * Agrega tiempo al acumulador de acuerdo con su basis de
     * acumulación.
     */
    fun add(
        basis: ShiftHoursAccumulationBasis,
        seconds: Long,
    ) {

        require(
            seconds >= 0L
        ) {
            "Accumulated seconds cannot be negative."
        }

        when (
            basis
        ) {
            ShiftHoursAccumulationBasis.WORKED ->
                workedSeconds +=
                    seconds

            ShiftHoursAccumulationBasis.PROJECTED ->
                projectedSeconds +=
                    seconds
        }
    }

    /**
     * Adds multiple accumulation contributions.
     *
     * Agrega múltiples contribuciones de acumulación.
     *
     * This allows one calculation unit to contribute worked and projected
     * time independently without forcing the entire unit into one basis.
     *
     * Esto permite que una unidad de cálculo contribuya tiempo worked y
     * projected independientemente sin forzar toda la unidad a un solo
     * basis.
     */
    fun add(
        contributions: Iterable<ShiftHoursAccumulationContribution>,
    ) {
        contributions.forEach { contribution ->
            add(
                basis =
                    contribution.basis,
                seconds =
                    contribution.seconds,
            )
        }
    }
    /**
     * Adds actual worked time.
     *
     * Agrega tiempo trabajado real.
     *
     * This convenience method is kept so callers that explicitly know
     * they are handling worked time do not need to pass the enum.
     *
     * Este método de conveniencia se mantiene para que los callers que
     * explícitamente saben que manejan tiempo worked no necesiten pasar
     * el enum.
     */
    fun addWorked(
        seconds: Long,
    ) {
        add(
            basis =
                ShiftHoursAccumulationBasis.WORKED,
            seconds =
                seconds,
        )
    }

    /**
     * Adds projected time.
     *
     * Agrega tiempo proyectado.
     *
     * This convenience method is kept so callers that explicitly know
     * they are handling projected time do not need to pass the enum.
     *
     * Este método de conveniencia se mantiene para que los callers que
     * explícitamente saben que manejan tiempo projected no necesiten
     * pasar el enum.
     */
    fun addProjected(
        seconds: Long,
    ) {
        add(
            basis =
                ShiftHoursAccumulationBasis.PROJECTED,
            seconds =
                seconds,
        )
    }
}