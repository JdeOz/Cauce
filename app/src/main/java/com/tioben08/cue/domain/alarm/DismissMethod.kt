package com.tioben08.cue.domain.alarm

import kotlinx.serialization.Serializable

@Serializable
sealed interface DismissMethod {

    @Serializable
    data object ButtonTap : DismissMethod
}
