package com.tioben08.cue.domain.routine

/**
 * Variante de imagen demostrativa que puede acompañar a un paso (estiramientos
 * por ahora). El mapeo de cada variante a un drawable real vive en la capa
 * presentation; aquí solo está el contrato sealed para que el dominio se
 * mantenga libre de imports Android.
 *
 * Nuevas variantes futuras (más estiramientos, técnicas de respiración, etc.)
 * se añaden como nuevos `data object` sin tocar el resto del dominio.
 */
sealed interface DemonstrationImage {
    data object PectoralDoorway : DemonstrationImage
    data object ChinTucks : DemonstrationImage
    data object NeckLateral : DemonstrationImage
    data object WallAngels : DemonstrationImage
    data object ScapulaElevator : DemonstrationImage
    data object CalvesWall : DemonstrationImage
    data object Hamstrings : DemonstrationImage
    data object QuadricepsStanding : DemonstrationImage
}
