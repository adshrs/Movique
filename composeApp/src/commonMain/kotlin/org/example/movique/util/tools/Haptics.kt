package org.example.movique.util.tools

import androidx.compose.runtime.Composable

/**
 * Haptics for picking a value step by step (the rating stars). Compose's generic
 * HapticFeedbackType.SegmentTick is silent on many Samsung phones, so each platform uses the
 * effect its own pickers use. All of them respect the system "touch feedback" setting.
 */
interface StepHaptics {
	/** A deliberate tap that picks a value. */
	fun click()
	/** Crossing into the next value while sliding. */
	fun tick()
	/** The value was saved. */
	fun confirm()
	/** A popup / context menu opened (quick actions). */
	fun popup()
}

@Composable
expect fun rememberStepHaptics(): StepHaptics
