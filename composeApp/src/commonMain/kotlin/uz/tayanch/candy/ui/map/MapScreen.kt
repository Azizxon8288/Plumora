package uz.tayanch.candy.ui.map

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import uz.tayanch.candy.ads.AdBanner
import uz.tayanch.candy.ads.BannerAds
import uz.tayanch.candy.data.progress.GardenFeature
import uz.tayanch.candy.ui.components.ScreenContainer
import uz.tayanch.candy.ui.theme.MapPalette
import uz.tayanch.candy.ui.theme.UiConfig

/**
 * [openLevel] is a level the previous screen asked to show ("next level" after a win): its
 * start dialog opens once, as soon as the map knows the levels.
 */
@Composable
fun MapRoute(
    openLevel: Int?,
    onPlay: (levelNumber: Int) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: MapViewModel = koinViewModel(),
    banners: BannerAds = koinInject(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var openLevelShown by rememberSaveable { mutableStateOf(false) }
    val loaded = state.nodes != null
    LaunchedEffect(openLevel, loaded) {
        if (openLevel != null && loaded && !openLevelShown) {
            openLevelShown = true
            viewModel.select(openLevel)
        }
    }
    MapScreen(
        state = state,
        onSelect = viewModel::select,
        onPlay = { levelNumber ->
            if (viewModel.canPlay(levelNumber)) {
                viewModel.dismissPreview()
                onPlay(levelNumber)
            }
        },
        onDismissPreview = viewModel::dismissPreview,
        onOpenDailyReward = viewModel::openDailyReward,
        onClaimDailyReward = viewModel::claimDailyReward,
        onDismissDailyReward = viewModel::dismissDailyReward,
        onOpenSettings = onOpenSettings,
        onWatchAdForLife = viewModel::watchAdForLife,
        onSelectGarden = viewModel::selectGarden,
        onRestoreGarden = viewModel::restoreGarden,
        onDismissGarden = viewModel::dismissGarden,
        banner = { modifier -> AdBanner(banners, modifier) },
    )
}

@Composable
fun MapScreen(
    state: MapUiState,
    onSelect: (Int) -> Unit,
    onPlay: (Int) -> Unit,
    onDismissPreview: () -> Unit,
    onOpenDailyReward: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onDismissDailyReward: () -> Unit,
    onOpenSettings: () -> Unit,
    onWatchAdForLife: () -> Unit,
    onSelectGarden: (GardenFeature) -> Unit,
    onRestoreGarden: (GardenFeature) -> Unit,
    onDismissGarden: () -> Unit,
    banner: @Composable (Modifier) -> Unit,
) {
    ScreenContainer(
        contentPadding = 0.dp,
        background = Brush.verticalGradient(listOf(MapPalette.LawnTop, MapPalette.LawnBottom)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MapTopBar(
                lives = state.lives,
                millisToNextLife = state.millisToNextLife,
                coins = state.coins,
                dailyRewardReady = state.dailyRewardReady,
                onOpenDailyReward = onOpenDailyReward,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.padding(horizontal = UiConfig.GameScreenPadding),
            )
            state.nodes?.let { nodes ->
                GardenPath(
                    nodes = nodes,
                    currentLevel = state.currentLevel,
                    reduceEffects = state.reduceEffects,
                    onSelect = onSelect,
                    onSelectGarden = onSelectGarden,
                    modifier = Modifier.weight(1f),
                )
            }
            // The only banner of the game: under the path, apart from the level stones.
            if (state.adsReady) {
                banner(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = UiConfig.BannerGap),
                )
            }
        }
    }
    state.preview?.let { preview ->
        LevelStartDialog(
            preview = preview,
            lives = state.lives,
            millisToNextLife = state.millisToNextLife,
            rewardedReady = state.rewardedReady,
            rewardedBusy = state.rewardedBusy,
            onPlay = { onPlay(preview.number) },
            onWatchAdForLife = onWatchAdForLife,
            onDismiss = onDismissPreview,
        )
    }
    state.dailyReward?.let { daily ->
        DailyRewardDialog(
            state = daily,
            onClaim = onClaimDailyReward,
            onDismiss = onDismissDailyReward,
        )
    }
    state.garden?.let { garden ->
        GardenDialog(
            ui = garden,
            reduceEffects = state.reduceEffects,
            onRestore = { onRestoreGarden(garden.garden.feature) },
            onDismiss = onDismissGarden,
        )
    }
}
