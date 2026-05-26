package com.tioben08.cue.presentation.permissions

import android.content.Intent
import androidx.lifecycle.ViewModel
import com.tioben08.cue.data.permissions.HyperOsPermissionsChecker
import com.tioben08.cue.data.permissions.PermissionDeepLinkResolver
import com.tioben08.cue.domain.permissions.HyperOsPermissionsAck
import com.tioben08.cue.domain.permissions.HyperOsPermissionsState
import com.tioben08.cue.domain.permissions.MissingPermission
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class HyperOsPermissionsViewModel @Inject constructor(
    private val checker: HyperOsPermissionsChecker,
    private val ack: HyperOsPermissionsAck,
    private val deepLinkResolver: PermissionDeepLinkResolver,
) : ViewModel() {

    private val _state = MutableStateFlow(checker.check())
    val state: StateFlow<HyperOsPermissionsState> = _state.asStateFlow()

    fun refresh() {
        _state.value = checker.check()
    }

    fun acknowledgeUnverifiable(perm: MissingPermission) {
        if (perm.severity != MissingPermission.Severity.CRITICAL_UNVERIFIABLE) return
        ack.add(perm)
        refresh()
    }

    fun deepLinkFor(perm: MissingPermission): Intent = deepLinkResolver.resolveFor(perm)
}
