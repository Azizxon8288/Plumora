package uz.tayanch.candy.ads

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

/**
 * The activity on screen, which the consent form and full-screen ads need. Held weakly, so a
 * finished activity is never kept alive.
 */
class ForegroundActivity : Application.ActivityLifecycleCallbacks {

    private var activity = WeakReference<Activity>(null)

    val current: Activity? get() = activity.get()?.takeUnless { it.isFinishing || it.isDestroyed }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = remember(activity)

    override fun onActivityStarted(activity: Activity) = remember(activity)

    override fun onActivityResumed(activity: Activity) = remember(activity)

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (this.activity.get() === activity) this.activity = WeakReference(null)
    }

    private fun remember(activity: Activity) {
        // The SDK's own ad activity is not where the game presents things.
        if (activity.javaClass.name.startsWith(SDK_PACKAGE)) return
        this.activity = WeakReference(activity)
    }

    private companion object {
        const val SDK_PACKAGE = "com.google.android.gms"
    }
}
