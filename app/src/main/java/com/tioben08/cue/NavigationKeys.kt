package com.tioben08.cue

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Pantalla "Ahora" — home de la app post-onboarding. */
@Serializable data object Main : NavKey

/** Lista de rutinas con switches on/off (US3). */
@Serializable data object RoutineList : NavKey

/** Detalle de una rutina específica (US6). */
@Serializable data class RoutineDetail(val routineId: Long) : NavKey

/** Vista del día completo con timeline (US5). */
@Serializable data object DayTimeline : NavKey
