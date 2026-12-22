package uz.tayanch.candy.engine

/**
 * The six garden pieces. Every piece is told apart by colour and by silhouette,
 * so the board stays readable for colour-blind players. The engine only knows
 * identities; colours and shapes belong to the UI layer.
 */
enum class PieceType {
    POMEGRANATE,
    GRAPE,
    APRICOT,
    LEMON,
    CHERRY,
    PLUM,
}
