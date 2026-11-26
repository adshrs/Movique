package org.example.movique

import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIStatusBarStyle
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewController
import platform.UIKit.addChildViewController
import platform.UIKit.didMoveToParentViewController

/**
 * Root view controller that hosts the Compose view controller and owns the status bar style.
 * On iOS only the root view controller decides the status bar style, so Compose sets it through this parent
 * (see `SetSystemBarsAppearance` in Theme.ios.kt).
 */
class StatusBarHostViewController(
	private val content: UIViewController
) : UIViewController(nibName = null, bundle = null) {

	var darkStatusBarIcons: Boolean = false
		set(value) {
			if (field != value) {
				field = value
				setNeedsStatusBarAppearanceUpdate()
			}
		}

	@OptIn(ExperimentalForeignApi::class)
	override fun viewDidLoad() {
		super.viewDidLoad()
		addChildViewController(content)
		content.view.setFrame(view.bounds)
		content.view.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
		view.addSubview(content.view)
		content.didMoveToParentViewController(this)
	}

	override fun preferredStatusBarStyle(): UIStatusBarStyle =
		if (darkStatusBarIcons) UIStatusBarStyleDarkContent else UIStatusBarStyleLightContent
}
