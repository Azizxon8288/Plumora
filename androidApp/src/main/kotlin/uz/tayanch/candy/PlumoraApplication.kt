package uz.tayanch.candy

import android.app.Application
import uz.tayanch.candy.ads.AndroidAdUnits
import uz.tayanch.candy.di.startDependencies

class PlumoraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startDependencies(
            application = this,
            adUnits = AndroidAdUnits(
                banner = BuildConfig.ADMOB_BANNER_ID,
                interstitial = BuildConfig.ADMOB_INTERSTITIAL_ID,
                rewarded = BuildConfig.ADMOB_REWARDED_ID,
            ),
        )
    }
}
