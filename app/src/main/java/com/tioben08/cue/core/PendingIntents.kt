package com.tioben08.cue.core

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object PendingIntents {

    fun activity(
        context: Context,
        requestCode: Int,
        intent: Intent,
        flags: Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    ): PendingIntent {
        val bundle = ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            )
            .toBundle()
        return PendingIntent.getActivity(context, requestCode, intent, flags, bundle)
    }
}
