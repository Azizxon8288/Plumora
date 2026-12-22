package uz.tayanch.candy.ads

import platform.UIKit.UIView

/** Google's banner view, written in Swift (AppleBannerFactory) and handed to Kotlin at start. */
interface IosBannerFactory {

    /** Height, in points, of the large anchored adaptive banner for [width] points. */
    fun adaptiveHeight(width: Double): Double

    /** A new banner [width] points wide. Each of its loads ends in [onLoaded] or [onFailed], on the main thread. */
    fun createBanner(width: Double, onLoaded: () -> Unit, onFailed: () -> Unit): UIView

    fun load(banner: UIView)
}
