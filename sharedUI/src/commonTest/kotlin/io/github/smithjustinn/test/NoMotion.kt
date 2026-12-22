package io.github.smithjustinn.test

import androidx.compose.ui.MotionDurationScale

/** The system's reduced-motion setting, for the `effectContext` of a UI test. */
object NoMotion : MotionDurationScale {
    override val scaleFactor: Float = 0f
}
