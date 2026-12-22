package uz.tayanch.candy.ads

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * [AdsManager] on top of a native [AdPlatform]. Order at start: consent (and the iOS tracking
 * request), then the SDK starts only if consent allows ads, then interstitial and rewarded ads
 * load. A failed load is tried again after each wait of [AdConfig.RETRY_DELAYS_MILLIS]; after
 * the last one it waits for the next [preload].
 *
 * Runs on [scope], whose dispatcher must be the main thread, like the platform's callbacks.
 */
class SdkAdsManager(
    private val platform: AdPlatform,
    private val scope: CoroutineScope,
) : AdsManager {

    private val ready = MutableStateFlow(false)
    private val rewardedReady = MutableStateFlow(false)
    private val privacyRequired = MutableStateFlow(false)
    private val loaders = mutableMapOf<Format, Job>()
    private var interstitialLoaded = false
    private var initializing = false
    private var starting = false
    private var showing = false

    override val isReady: StateFlow<Boolean> = ready.asStateFlow()
    override val isRewardedReady: StateFlow<Boolean> = rewardedReady.asStateFlow()
    override val isInterstitialReady: Boolean get() = interstitialLoaded && !showing
    override val isPrivacyOptionsRequired: StateFlow<Boolean> = privacyRequired.asStateFlow()

    override fun initialize() {
        if (initializing) return
        initializing = true
        scope.launch {
            awaitOnce<Unit> { done -> platform.gatherConsent { done(Unit) } }
            privacyRequired.value = platform.isPrivacyOptionsRequired()
            startIfAllowed()
        }
    }

    override fun preload() {
        if (!ready.value) return
        if (!interstitialLoaded) load(Format.INTERSTITIAL)
        if (!rewardedReady.value) load(Format.REWARDED)
    }

    override suspend fun showRewarded(): RewardedResult {
        if (showing || !rewardedReady.value) return RewardedResult.NOT_READY
        showing = true
        rewardedReady.value = false
        var earned = false
        val shown = try {
            awaitOnce<Boolean> { done ->
                platform.showRewarded(onEarned = { earned = true }, onDismissed = { done(true) }, onFailed = { done(false) })
            }
        } finally {
            showing = false
            load(Format.REWARDED)
        }
        return when {
            earned -> RewardedResult.EARNED
            shown -> RewardedResult.NOT_EARNED
            else -> RewardedResult.FAILED
        }
    }

    override suspend fun showInterstitial(): Boolean {
        if (!isInterstitialReady) return false
        showing = true
        interstitialLoaded = false
        return try {
            awaitOnce { done -> platform.showInterstitial(onDismissed = { done(true) }, onFailed = { done(false) }) }
        } finally {
            showing = false
            load(Format.INTERSTITIAL)
        }
    }

    override fun showPrivacyOptions() {
        scope.launch {
            awaitOnce<Unit> { done -> platform.showPrivacyOptions { done(Unit) } }
            privacyRequired.value = platform.isPrivacyOptionsRequired()
            // A player who now allows ads gets them without restarting the app.
            startIfAllowed()
        }
    }

    private suspend fun startIfAllowed() {
        if (ready.value || starting || !platform.canRequestAds()) return
        starting = true
        awaitOnce<Unit> { done -> platform.startSdk { done(Unit) } }
        starting = false
        ready.value = true
        preload()
    }

    private fun load(format: Format) {
        if (!ready.value || loaders[format]?.isActive == true) return
        loaders[format] = scope.launch {
            var failures = 0
            while (!loadOnce(format)) {
                failures++
                delay(AdRetry.delayAfter(failures) ?: return@launch)
            }
            when (format) {
                Format.INTERSTITIAL -> interstitialLoaded = true
                Format.REWARDED -> rewardedReady.value = true
            }
        }
    }

    private suspend fun loadOnce(format: Format): Boolean = awaitOnce { done ->
        when (format) {
            Format.INTERSTITIAL -> platform.loadInterstitial(onLoaded = { done(true) }, onFailed = { done(false) })
            Format.REWARDED -> platform.loadRewarded(onLoaded = { done(true) }, onFailed = { done(false) })
        }
    }

    /** Waits for a callback-style call; a callback that comes twice is ignored the second time. */
    private suspend fun <T> awaitOnce(start: (done: (T) -> Unit) -> Unit): T = suspendCancellableCoroutine { continuation ->
        var finished = false
        start { value ->
            if (!finished) {
                finished = true
                if (continuation.isActive) continuation.resume(value)
            }
        }
    }

    private enum class Format { INTERSTITIAL, REWARDED }
}
