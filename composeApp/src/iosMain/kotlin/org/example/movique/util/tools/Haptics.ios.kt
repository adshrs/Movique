package org.example.movique.util.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UISelectionFeedbackGenerator

@Composable
actual fun rememberStepHaptics(): StepHaptics = remember {
	object : StepHaptics {
		private val impact = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
		private val selection = UISelectionFeedbackGenerator()
		private val notification = UINotificationFeedbackGenerator()
		private val medium = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)

		// The same feedback iOS pickers and sliders give.
		override fun click() = impact.impactOccurred()
		override fun tick() {
			selection.selectionChanged()
			selection.prepare() // keeps the Taptic Engine ready so rapid ticks while sliding aren't late
		}
		// The feedback iOS gives when a context menu opens.
		override fun popup() = medium.impactOccurred()
		override fun confirm() =
			notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
	}
}
