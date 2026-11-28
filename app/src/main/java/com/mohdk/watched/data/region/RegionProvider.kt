package com.mohdk.watched.data.region

import android.content.Context
import android.telephony.TelephonyManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject

/** The country whose streaming catalogues to show, as an upper case ISO code like "IN". */
fun interface RegionProvider {
    fun region(): String
}

/**
 * Takes the SIM's country first, then the mobile network's, then the language setting. The SIM
 * comes first because many phones are set to "English (United States)" wherever they are.
 * Neither telephony value needs a permission.
 */
class DeviceRegionProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : RegionProvider {

    override fun region(): String {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return listOf(telephony?.simCountryIso, telephony?.networkCountryIso, Locale.getDefault().country)
            .firstOrNull { it?.length == 2 }
            ?.uppercase(Locale.ROOT)
            ?: "US"
    }
}
