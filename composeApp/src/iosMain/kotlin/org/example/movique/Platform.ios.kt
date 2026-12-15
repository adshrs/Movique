package org.example.movique

import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.currentLocale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import platform.UIKit.UIDevice

class IOSPlatform: Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
    override val bottomBarInsetCap: Dp = 20.dp
    override val cheapFades: Boolean = false
}

actual fun getPlatform(): Platform = IOSPlatform()

actual fun deviceRegion(): String =
	(NSLocale.currentLocale.objectForKey(NSLocaleCountryCode) as? String)?.takeIf { it.length == 2 }?.uppercase() ?: "US"