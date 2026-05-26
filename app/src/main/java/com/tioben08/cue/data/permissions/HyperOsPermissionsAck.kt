package com.tioben08.cue.data.permissions

import android.content.Context
import android.content.SharedPreferences
import com.tioben08.cue.domain.permissions.MissingPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HyperOsPermissionsAck @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Set<MissingPermission> =
        prefs.getStringSet(KEY_ACKNOWLEDGED, emptySet())
            ?.mapNotNullTo(mutableSetOf()) { name ->
                runCatching { MissingPermission.valueOf(name) }.getOrNull()
                    ?.takeIf { it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE }
            }
            ?: emptySet()

    fun add(perm: MissingPermission) {
        require(perm.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE) {
            "add() solo acepta CRITICAL_UNVERIFIABLE; ${perm.name} es ${perm.severity}"
        }
        val updated = (load() + perm).map { it.name }.toSet()
        prefs.edit().putStringSet(KEY_ACKNOWLEDGED, updated).apply()
    }

    fun remove(perm: MissingPermission) {
        val updated = (load() - perm).map { it.name }.toSet()
        prefs.edit().putStringSet(KEY_ACKNOWLEDGED, updated).apply()
    }

    private companion object {
        const val PREFS_NAME = "hyperos_perms"
        const val KEY_ACKNOWLEDGED = "acknowledged"
    }
}
