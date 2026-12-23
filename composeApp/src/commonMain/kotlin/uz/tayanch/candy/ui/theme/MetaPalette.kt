package uz.tayanch.candy.ui.theme

import androidx.compose.ui.graphics.Color

/** Colours of the meta game's icons (lives, coins, stars, boosters). */
internal object GameIconPalette {
    val Heart = Color(0xFFD62F45)
    val Shine = Color(0x66FFFFFF)
    val Coin = Color(0xFFE3A81F)
    val CoinLight = Color(0xFFFFE08A)
    val CoinDark = Color(0xFFA8720C)
    val Star = Color(0xFFF2B630)
    val StarOff = Color(0xFFE6DCC6)
    val StarOutline = Color(0xFF8C6411)
    val Lock = Color(0xFF8A7A62)
    val Gift = Color(0xFF2E8B7E)
    val GiftLid = Color(0xFF3AA597)
    val Ribbon = Color(0xFFE24C5B)
    val Wood = Color(0xFF9A6A3C)
    val Metal = Color(0xFF9FA8B0)
    val MetalDark = Color(0xFF6C757D)
    val Shuffle = GardenTeal
    val Gear = WalnutMuted
    val GearHole = Ivory
}

/** Colours of the garden map: lawn, stone path, bushes and level stones. */
internal object MapPalette {
    val LawnTop = Color(0xFFDCEFD0)
    val LawnBottom = Color(0xFFF4EAD2)
    val Path = Color(0xFFEEDFBE)
    val PathEdge = Color(0xFFCBB68C)
    val Bush = Color(0xFF7FB069)
    val BushDark = Color(0xFF5E8F4D)
    val Blossom = Color(0xFFF2A0B2)
    val NodeDone = GardenTeal
    val NodeCurrent = Pomegranate
    val NodeLocked = Color(0xFFD9CEB7)
    val NodeRing = White
    val NodeText = White
}

/**
 * Colours of the dialogs: a warm parchment card in a gold double frame, girih ornaments, and
 * the medallion on the card's top edge in one of the garden's glazes.
 */
internal object DialogPalette {
    val CardTop = IvorySurface
    val CardBottom = Color(0xFFF7ECD6)
    val FrameLight = Color(0xFFF5D477)
    val FrameDark = Color(0xFFB57F17)
    val InnerFrame = Color(0x66C3922B)
    val Ornament = Color(0xFFCF9C2E)
    val Stud = Color(0xFFFFF1C4)
    val Shine = Color(0x4DFFFFFF)
    val RaysCenter = Color(0x8CF6C95A)
    val GardenLight = Color(0xFF3FA39B)
    val GardenDark = Color(0xFF165753)
    val SaffronLight = Color(0xFFFAD27A)
    val SaffronDark = Color(0xFFCB8A12)
    val PomegranateLight = Color(0xFFE0566C)
    val PomegranateDark = Color(0xFF8E1A2F)
    val IvoryLight = White
    val IvoryDark = Color(0xFFE8D9BA)
    val Emblem = White
    val Tile = Color(0xFFF4E9D3)
    val TileBorder = Color(0xFFE0CFAA)
    val HeartEmpty = Color(0xFFE3D6BF)
    val PricePill = SaffronContainer
}

/** Colours of the raised game buttons: a gradient face on a darker base. */
internal object ButtonPalette {
    val Shine = Color(0x40FFFFFF)
    val PrimaryTop = Color(0xFF2C857F)
    val PrimaryBottom = GardenTeal
    val PrimaryEdge = Color(0xFF12504C)
    val PrimaryContent = White
    val PrimaryTextShadow = Color(0x66103E3B)
    val SecondaryTop = IvorySurface
    val SecondaryBottom = Ivory
    val SecondaryEdge = Color(0xFFD5C39D)
    val SecondaryBorder = GardenTeal
    val SecondaryContent = GardenTeal
    val AccentTop = Color(0xFFF9D272)
    val AccentBottom = Color(0xFFE3A81F)
    val AccentEdge = Color(0xFFA8720C)
    val AccentContent = OnSaffron
    val AccentTextShadow = Color(0x80FFF4D6)
    val DisabledTop = Color(0xFFEDE5D5)
    val DisabledBottom = Color(0xFFE0D5C1)
    val DisabledEdge = Color(0xFFC6B9A0)
    val DisabledContent = Color(0xFF8A7C66)
}

/** Colours of the garden pieces on the map: stone, water, wood, leaves, fruit and tiles. */
internal object GardenArtPalette {
    val Shadow = Color(0x2E3B5D2A)
    val Stone = Color(0xFFEDE3CC)
    val StoneDark = Color(0xFFC2B190)
    val Water = Color(0xFF5DB8DA)
    val WaterLight = Color(0xFFBDEBFA)
    val Wood = Color(0xFF8A5A33)
    val WoodLight = Color(0xFFA8754A)
    val WoodDark = Color(0xFF6B4423)
    val Leaf = Color(0xFF6FAE52)
    val LeafDark = Color(0xFF4E8A3A)
    val LeafLight = Color(0xFF9ACD72)
    val Pomegranate = Color(0xFFC8283F)
    val PomegranateDark = Color(0xFF8E1A2F)
    val Grape = Color(0xFF6B3FA0)
    val GrapeLight = Color(0xFF9C74CF)
    val Apricot = Color(0xFFF39A2B)
    val ApricotLight = Color(0xFFFFD08A)
    val Blossom = Color(0xFFF5A3B5)
    val Roof = GardenTeal
    val RoofLight = Color(0xFF3FA39B)
    val RoofDark = Color(0xFF165753)
    val Gold = Color(0xFFE3A81F)
    val Rug = Pomegranate

    /** The star counter under a piece not restored yet. */
    val Chip = Color(0xE6FFFFFF)
}
