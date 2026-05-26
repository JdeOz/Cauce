package com.tioben08.cue.domain.permissions

/**
 * Persistencia del estado "el usuario marcó como concedidos" para permisos
 * `CRITICAL_UNVERIFIABLE` (HyperOS toggles sin API pública). Implementación
 * concreta en `data/`.
 */
interface HyperOsPermissionsAck {
    fun load(): Set<MissingPermission>
    fun add(perm: MissingPermission)
    fun remove(perm: MissingPermission)
}
