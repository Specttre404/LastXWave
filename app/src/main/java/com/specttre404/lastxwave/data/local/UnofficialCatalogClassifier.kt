package com.specttre404.lastxwave.data.local

enum class CatalogVariant(val id: String, val label: String) {
    OFFICIAL("official", "Studio / Official"),
    LIVE_SET("live_set", "Live Set"),
    REMIX("remix", "Remix"),
    COVER("cover", "Cover"),
    BOOTLEG("bootleg", "Bootleg"),
}

/**
 * Pure local tag/title/album/folder classifier separating clean studio releases
 * from live sets, remixes, covers, and bootlegs.
 */
object UnofficialCatalogClassifier {
    private val liveRegex = Regex("""\b(live at|live from|live session|tiny desk|concert|mtv unplugged|live version|\(live\)|\[live\])\b""", RegexOption.IGNORE_CASE)
    private val remixRegex = Regex("""\b(remix|rework|flip|edit|club mix|vip mix|dub mix|sped up|slowed|reverb|mashup)\b""", RegexOption.IGNORE_CASE)
    private val coverRegex = Regex("""\b(cover|tribute|karaoke|acoustic cover|piano cover|rendered by)\b""", RegexOption.IGNORE_CASE)
    private val bootlegRegex = Regex("""\b(bootleg|demo tape|unreleased|leak|rip|rough mix|radio rip)\b""", RegexOption.IGNORE_CASE)

    fun classify(
        title: String,
        album: String = "",
        folderPath: String = "",
    ): CatalogVariant {
        val hay = "$title $album $folderPath"
        return when {
            bootlegRegex.containsMatchIn(hay) -> CatalogVariant.BOOTLEG
            liveRegex.containsMatchIn(hay) -> CatalogVariant.LIVE_SET
            coverRegex.containsMatchIn(hay) -> CatalogVariant.COVER
            remixRegex.containsMatchIn(hay) -> CatalogVariant.REMIX
            else -> CatalogVariant.OFFICIAL
        }
    }

    fun isUnofficial(variant: CatalogVariant): Boolean = variant != CatalogVariant.OFFICIAL

    fun <T> filterByVariants(
        items: List<T>,
        allowedVariants: Set<CatalogVariant>,
        classifyItem: (T) -> CatalogVariant,
    ): List<T> = items.filter { classifyItem(it) in allowedVariants }
}
