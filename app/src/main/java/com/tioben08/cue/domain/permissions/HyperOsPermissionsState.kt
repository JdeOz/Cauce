package com.tioben08.cue.domain.permissions

data class HyperOsPermissionsState(
    val verifiable: Map<MissingPermission, Boolean>,
    val acknowledgedUnverifiable: Set<MissingPermission>,
) {
    init {
        require(verifiable.keys.all { it.severity == MissingPermission.Severity.CRITICAL }) {
            "verifiable solo acepta permisos CRITICAL"
        }
        require(acknowledgedUnverifiable.all { it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE }) {
            "acknowledgedUnverifiable solo acepta permisos CRITICAL_UNVERIFIABLE"
        }
    }

    val allGranted: Boolean
        get() {
            val verifiableOk = verifiable.values.all { it }
            val unverifiableOk = MissingPermission.entries
                .filter { it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE }
                .all { acknowledgedUnverifiable.contains(it) }
            return verifiableOk && unverifiableOk
        }

    fun missingForOnboarding(): List<MissingPermission> {
        val notVerified = verifiable.filterValues { !it }.keys
        val notAcknowledged = MissingPermission.entries
            .filter { it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE }
            .filterNot { acknowledgedUnverifiable.contains(it) }
        return (notVerified + notAcknowledged).toList()
    }
}
