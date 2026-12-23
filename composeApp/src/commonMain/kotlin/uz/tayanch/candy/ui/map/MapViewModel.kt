package uz.tayanch.candy.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.tayanch.candy.ads.AdService
import uz.tayanch.candy.data.level.CatalogLevel
import uz.tayanch.candy.data.level.LevelRepository
import uz.tayanch.candy.data.progress.Clock
import uz.tayanch.candy.data.progress.DailyRewardState
import uz.tayanch.candy.data.progress.GardenFeature
import uz.tayanch.candy.data.progress.GardenProgress
import uz.tayanch.candy.data.progress.LevelRecord
import uz.tayanch.candy.data.progress.PlayerProgress
import uz.tayanch.candy.data.progress.ProgressConfig
import uz.tayanch.candy.data.progress.ProgressRepository
import uz.tayanch.candy.data.progress.Reward
import uz.tayanch.candy.data.settings.SettingsRepository
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.ui.theme.UiConfig

/** One stone on the garden path; the last stone of a chapter has its [garden] piece beside it. */
data class MapNode(
    val number: Int,
    val stars: Int,
    val isUnlocked: Boolean,
    val isCurrent: Boolean,
    val garden: GardenProgress? = null,
)

/** What the level start dialog shows. */
data class LevelPreview(val number: Int, val level: Level, val record: LevelRecord?)

/** The daily gift dialog: the 7 gifts, the next one, and the gift just received, if any. */
data class DailyRewardUi(
    val rewards: List<Reward>,
    val nextIndex: Int,
    val canClaim: Boolean,
    val claimed: Reward?,
)

/** A garden piece's dialog: the [celebrate]d restoration with its coins, or what restoring it needs. */
data class GardenDialogUi(val garden: GardenProgress, val celebrate: Boolean)

data class MapUiState(
    /** `null` until the level file is read. */
    val nodes: List<MapNode>?,
    val currentLevel: Int,
    val coins: Int,
    val lives: Int,
    /** `null` when lives are full. */
    val millisToNextLife: Long?,
    val dailyRewardReady: Boolean,
    val reduceEffects: Boolean,
    val preview: LevelPreview?,
    val dailyReward: DailyRewardUi?,
    val garden: GardenDialogUi?,
    /** Consent allows ads and the SDK has started: the banner may load. */
    val adsReady: Boolean,
    val rewardedReady: Boolean,
    val rewardedBusy: Boolean,
)

/**
 * The map reads the stored progress and a clock that ticks every second, so the life timer
 * counts down and a refilled life appears without leaving the screen.
 */
class MapViewModel(
    private val levels: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val clock: Clock,
    settings: SettingsRepository,
    private val ads: AdService,
) : ViewModel() {

    private val catalog = MutableStateFlow<List<CatalogLevel>?>(null)
    private val progress = MutableStateFlow<PlayerProgress?>(null)
    private val now = MutableStateFlow(clock.nowMillis())
    private val selected = MutableStateFlow<Int?>(null)
    private val dailyOpen = MutableStateFlow(false)
    private val claimed = MutableStateFlow<Reward?>(null)
    private val gardenSelected = MutableStateFlow<GardenFeature?>(null)
    private val rewardedBusy = MutableStateFlow(false)
    private var nodeCache: NodeCache? = null

    val uiState: StateFlow<MapUiState> = combine(
        combine(catalog, progress, now, ::Triple),
        combine(selected, dailyOpen, claimed, gardenSelected, ::Dialogs),
        combine(ads.isReady, ads.isRewardedReady, rewardedBusy, ::AdState),
        settings.settings,
    ) { (levelList, stored, time), dialogs, adState, preferences ->
        state(levelList, stored, time, dialogs, preferences.reduceEffects, adState)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        initialValue = state(
            levelList = null,
            stored = null,
            time = now.value,
            dialogs = Dialogs(selection = null, daily = false, received = null, garden = null),
            reduceEffects = false,
            adState = AdState(ready = false, rewardedReady = false, busy = false),
        ),
    )

    init {
        viewModelScope.launch { catalog.value = levels.all() }
        viewModelScope.launch { progressRepository.progress.collect { progress.value = it } }
        viewModelScope.launch {
            // Lives refilled while the app was closed are stored at once; so is a refill timer
            // restarted because the device clock was moved back.
            progressRepository.update { it.withSettledLives(clock.nowMillis()) }
            ticks().collect { time ->
                now.value = time
                if (progress.value?.lives?.needsRestart(time) == true) {
                    progressRepository.update { it.withSettledLives(clock.nowMillis()) }
                }
            }
        }
    }

    /**
     * No life is left: a rewarded ad for one more. The life is added only when the SDK reports
     * the reward, once per ad; taps while an ad is on its way are ignored.
     */
    fun watchAdForLife() {
        if (rewardedBusy.value || (progress.value?.lives?.available(clock.nowMillis()) ?: 0) > 0) return
        rewardedBusy.value = true
        viewModelScope.launch {
            val earned = try {
                ads.watchRewarded()
            } finally {
                rewardedBusy.value = false
            }
            if (earned) progressRepository.update { it.withBonusLife(clock.nowMillis()) }
        }
    }

    /** Opens the start dialog of an open level. */
    fun select(levelNumber: Int) {
        val count = catalog.value?.size ?: return
        val stored = progress.value ?: return
        if (stored.isUnlocked(levelNumber, count)) selected.value = levelNumber
    }

    fun dismissPreview() {
        selected.value = null
    }

    /** `true` when the level can start now: it is open and there is a life to play with. */
    fun canPlay(levelNumber: Int): Boolean {
        val count = catalog.value?.size ?: return false
        val stored = progress.value ?: return false
        return stored.isUnlocked(levelNumber, count) && stored.lives.available(clock.nowMillis()) > 0
    }

    fun openDailyReward() {
        claimed.value = null
        dailyOpen.value = true
    }

    fun dismissDailyReward() {
        dailyOpen.value = false
        claimed.value = null
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val time = clock.nowMillis()
            val today = DailyRewardState.dayOf(time, clock.utcOffsetMillis(time))
            val result = progressRepository.updateWithResult { it.claimedDailyReward(today) }
            if (result != null) {
                progress.value = result.first
                claimed.value = result.second
            }
        }
    }

    /** Opens the dialog of a garden piece: what it needs, or its celebration when it has the stars. */
    fun selectGarden(feature: GardenFeature) {
        gardenSelected.value = feature
    }

    fun dismissGarden() {
        gardenSelected.value = null
    }

    /** The celebrated piece is restored and its coins given; asking twice gives them once. */
    fun restoreGarden(feature: GardenFeature) {
        gardenSelected.value = null
        viewModelScope.launch {
            progress.value = progressRepository.update { it.restoredGardenFeature(feature) ?: it }
        }
    }

    private fun state(
        levelList: List<CatalogLevel>?,
        stored: PlayerProgress?,
        time: Long,
        dialogs: Dialogs,
        reduceEffects: Boolean,
        adState: AdState,
    ): MapUiState {
        val (selection, daily, received, gardenFeature) = dialogs
        val player = stored ?: PlayerProgress()
        val count = levelList?.size ?: 0
        val current = player.unlockedLevel(count)
        val canClaim = stored != null && player.dailyReward.canClaim(today(time))
        val preview = selection?.let { number ->
            val level = levelList?.getOrNull(number - GameConfig.FIRST_LEVEL_NUMBER) ?: return@let null
            LevelPreview(number, level.level, player.record(number))
        }
        return MapUiState(
            nodes = nodes(levelList, stored),
            currentLevel = current,
            coins = player.coins,
            lives = player.lives.available(time),
            millisToNextLife = player.lives.millisToNextLife(time),
            dailyRewardReady = canClaim,
            reduceEffects = reduceEffects,
            preview = preview,
            dailyReward = if (!daily) null else DailyRewardUi(
                rewards = ProgressConfig.DAILY_REWARDS,
                // After a claim the dialog keeps pointing at the gift just received.
                nextIndex = if (received != null) {
                    (player.dailyReward.nextIndex - 1).mod(ProgressConfig.DAILY_REWARDS.size)
                } else {
                    player.dailyReward.nextIndex
                },
                canClaim = canClaim,
                claimed = received,
            ),
            garden = gardenDialog(levelList, stored, gardenFeature, othersOpen = preview != null || daily),
            adsReady = adState.ready,
            rewardedReady = adState.rewardedReady,
            rewardedBusy = adState.busy,
        )
    }

    /**
     * The garden dialog: the piece the player tapped, or else, while no other dialog is open, the
     * first piece whose chapter has the stars but that was not celebrated yet. That one opens by
     * itself, so a restoration is never missed.
     */
    private fun gardenDialog(
        levelList: List<CatalogLevel>?,
        stored: PlayerProgress?,
        selected: GardenFeature?,
        othersOpen: Boolean,
    ): GardenDialogUi? {
        if (levelList == null || stored == null) return null
        val garden = stored.garden()
        if (selected != null) {
            val piece = garden[selected.ordinal]
            return GardenDialogUi(piece, celebrate = piece.canRestore)
        }
        if (othersOpen) return null
        return garden.firstOrNull { it.canRestore }?.let { GardenDialogUi(it, celebrate = true) }
    }

    private data class Dialogs(val selection: Int?, val daily: Boolean, val received: Reward?, val garden: GardenFeature?)

    private data class AdState(val ready: Boolean, val rewardedReady: Boolean, val busy: Boolean)

    /**
     * The stones of the path. The clock ticks every second but the stones change only with
     * the progress, so the same list is handed out until then and the path is not redrawn.
     */
    private fun nodes(levelList: List<CatalogLevel>?, stored: PlayerProgress?): List<MapNode>? {
        if (levelList == null || stored == null) return null
        nodeCache?.let { cached -> if (cached.levels === levelList && cached.progress === stored) return cached.nodes }
        val current = stored.unlockedLevel(levelList.size)
        val nodes = levelList.map { level ->
            MapNode(
                number = level.number,
                stars = stored.record(level.number)?.stars ?: 0,
                isUnlocked = stored.isUnlocked(level.number, levelList.size),
                isCurrent = level.number == current,
                garden = GardenFeature.endingAt(level.number)?.let { feature -> stored.garden()[feature.ordinal] },
            )
        }
        nodeCache = NodeCache(levelList, stored, nodes)
        return nodes
    }

    private class NodeCache(val levels: List<CatalogLevel>, val progress: PlayerProgress, val nodes: List<MapNode>)

    private fun today(time: Long): Long = DailyRewardState.dayOf(time, clock.utcOffsetMillis(time))

    private fun ticks(): Flow<Long> = flow {
        while (true) {
            emit(clock.nowMillis())
            delay(UiConfig.ClockTickMillis)
        }
    }
}
