package com.tioben08.cue

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication

/**
 * Runner instrumentado que sustituye [CueApplication] (la real, con `@HiltAndroidApp`)
 * por [HiltTestApplication] generada por Hilt para tests. Permite usar `@HiltAndroidTest`
 * y `HiltAndroidRule` en tests instrumentados sin interferir con la app de producción.
 *
 * Configurado vía `testInstrumentationRunner = "com.tioben08.cue.HiltTestRunner"` en
 * `app/build.gradle.kts`.
 */
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        cl: ClassLoader?,
        name: String?,
        context: Context?,
    ): Application = super.newApplication(cl, HiltTestApplication::class.java.name, context)
}
