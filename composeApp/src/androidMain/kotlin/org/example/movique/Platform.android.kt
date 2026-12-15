package org.example.movique

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import org.koin.mp.KoinPlatform

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

/**
 * Where the phone is, not its language: the mobile network's country, then the SIM's, then the
 * time zone's (Australia/Sydney -> AU), and only then the locale, which is often "English (US)"
 * wherever the phone is.
 */
actual fun deviceRegion(): String {
	val telephony = runCatching {
		KoinPlatform.getKoin().get<Context>().getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
	}.getOrNull()
	val zone = runCatching { android.icu.util.TimeZone.getRegion(java.util.TimeZone.getDefault().id) }.getOrNull()
	return sequenceOf(
		runCatching { telephony?.networkCountryIso }.getOrNull(),
		runCatching { telephony?.simCountryIso }.getOrNull(),
		zone?.takeIf { it != "001" },
		java.util.Locale.getDefault().country
	).firstNotNullOfOrNull { code -> code?.takeIf { it.length == 2 }?.uppercase() } ?: "US"
}