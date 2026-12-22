package uz.tayanch.candy.ui.game.board

/**
 * Timing, motion and effect numbers of the board. Lengths are in cells (or fractions of a
 * cell), so everything scales with the screen; times are in milliseconds. Gameplay numbers
 * stay in the engine's GameConfig.
 */
object BoardConfig {
    // Step animations.
    const val SWAP_MILLIS = 180f
    const val REJECT_MILLIS = 240f
    const val CLEAR_MILLIS = 200f
    const val APPEAR_MILLIS = 220f
    const val PULSE_MILLIS = 220f
    const val BLOCKER_MILLIS = 120f
    const val SHUFFLE_MILLIS = 450f

    /** A rejected swap moves the pieces this far towards each other before they return. */
    const val REJECT_REACH_CELLS = 0.5f

    /** A piece turning into a special grows by this share of its size and back. */
    const val PULSE_GROWTH = 0.25f

    /** Pieces hit by a special vanish one after another, this much later per cell of distance. */
    const val CLEAR_DELAY_PER_CELL_MILLIS = 18f

    /** Overshoot of a new piece popping in (the usual "back" easing constant). */
    const val APPEAR_OVERSHOOT = 1.70158f

    // Falling: every piece of a step shares one clock that starts slow and speeds up.
    const val FALL_START_SPEED_CELLS_PER_SECOND = 4f
    const val FALL_ACCELERATION_CELLS_PER_SECOND_SQUARED = 70f
    const val FALL_MAX_SPEED_CELLS_PER_SECOND = 20f
    const val LANDING_BOUNCE_MILLIS = 140f
    const val LANDING_BOUNCE_CELLS = 0.1f

    // Frame loop and input.
    /** After a long frame (or a return from the background) time moves on at most this much. */
    const val MAX_FRAME_MILLIS = 50f
    const val SWIPE_THRESHOLD_CELLS = 0.3f
    const val SELECTED_SCALE = 1.08f

    // Hint.
    const val HINT_DELAY_MILLIS = 5_000L

    /** During a tutorial step its move starts to wiggle almost at once. */
    const val GUIDE_HINT_DELAY_MILLIS = 600f

    /** Length of one glow of the ring around a tutorial move's pieces. */
    const val GUIDE_PULSE_MILLIS = 900f

    /** Ring width as a share of a cell, and its faintest alpha while it glows. */
    const val GUIDE_STROKE = 0.08f
    const val GUIDE_MIN_ALPHA = 0.35f
    const val HINT_ANGLE_DEGREES = 9f
    const val HINT_PERIOD_MILLIS = 520f

    // Board drawing, as fractions of a cell.
    const val TILE_GAP = 0.04f
    const val TILE_CORNER = 0.18f
    const val SELECTION_STROKE = 0.07f

    // Particles.
    const val PARTICLE_POOL_SIZE = 360
    const val PARTICLES_PER_PIECE = 6
    const val PARTICLES_PER_BLOCKER = 8
    const val PARTICLE_LIFE_MILLIS = 560f
    const val PARTICLE_MIN_SPEED_CELLS = 1.2f
    const val PARTICLE_MAX_SPEED_CELLS = 3.6f
    const val PARTICLE_GRAVITY_CELLS = 7f
    const val PARTICLE_MIN_RADIUS = 0.04f
    const val PARTICLE_MAX_RADIUS = 0.09f

    // Special effects.
    const val FLASH_POOL_SIZE = 48
    const val BEAM_MILLIS = 320f
    const val BEAM_THICKNESS = 0.42f
    const val BEAM_CORE_THICKNESS = 0.14f
    const val WAVE_MILLIS = 380f
    const val WAVE_STROKE = 0.14f
    const val RAY_MILLIS = 380f
    const val RAY_WIDTH = 0.09f

    // Score popups.
    const val POPUP_POOL_SIZE = 24
    const val POPUP_MILLIS = 850f
    const val POPUP_RISE_CELLS = 0.9f

    // Screen shake on a combination of two specials.
    const val SHAKE_MILLIS = 320f
    const val SHAKE_AMPLITUDE_CELLS = 0.07f
    const val SHAKE_FREQUENCY_X_HZ = 23f
    const val SHAKE_FREQUENCY_Y_HZ = 29f
}
