package org.example.movique.util.tools

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

@Composable
actual fun rememberStepHaptics(): StepHaptics {
	val view = LocalView.current
	return remember(view) {
		object : StepHaptics {
			// VIRTUAL_KEY / CLOCK_TICK are the long-standing constants that every OEM implements
			// (Samsung's own pickers use CLOCK_TICK); the newer SEGMENT_TICK often isn't.
			override fun click() { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
			override fun tick() { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
			// The feedback Android gives when a context menu opens.
			override fun popup() { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
			override fun confirm() {
				view.performHapticFeedback(
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
					else HapticFeedbackConstants.VIRTUAL_KEY
				)
			}
		}
	}
}
