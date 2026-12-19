package com.example.model

enum class NewsTickerThemeStyle(
    val id: String,
    val labelAr: String,
    val badgeBgHex: Long,
    val badgeFgHex: Long,
    val barBgHex: Long,
    val barFgHex: Long,
    val accentHex: Long
) {
    BREAKING_RED(
        id = "breaking_red",
        labelAr = "عاجل أحمر",
        badgeBgHex = 0xFFE11D2E,
        badgeFgHex = 0xFFFFFFFF,
        barBgHex = 0xE614090B,
        barFgHex = 0xFFFFFFFF,
        accentHex = 0xFFFF3B4D
    ),
    ALJAZEERA_GOLD(
        id = "aljazeera_gold",
        labelAr = "ذهبي إخباري",
        badgeBgHex = 0xFFF5A623,
        badgeFgHex = 0xFF0B0E17,
        barBgHex = 0xE60B1528,
        barFgHex = 0xFFF8FAFC,
        accentHex = 0xFFF5A623
    ),
    BBC_CLASSIC(
        id = "bbc_classic",
        labelAr = "كلاسيكي أبيض",
        badgeBgHex = 0xFFB80000,
        badgeFgHex = 0xFFFFFFFF,
        barBgHex = 0xF5F5F7FA,
        barFgHex = 0xFF111827,
        accentHex = 0xFFB80000
    ),
    CYBER_DARK(
        id = "cyber_dark",
        labelAr = "ليلي تقني",
        badgeBgHex = 0xFF00C2D9,
        badgeFgHex = 0xFF04141A,
        barBgHex = 0xE6090D16,
        barFgHex = 0xFFE9EEF8,
        accentHex = 0xFF22D9F0
    ),
    SPORTS_GREEN(
        id = "sports_green",
        labelAr = "رياضي مباشر",
        badgeBgHex = 0xFF16A34A,
        badgeFgHex = 0xFFFFFFFF,
        barBgHex = 0xE6081B11,
        barFgHex = 0xFFF0FDF4,
        accentHex = 0xFF22E584
    );

    companion object {
        fun fromId(id: String?): NewsTickerThemeStyle =
            entries.find { it.id == id } ?: BREAKING_RED
    }
}

data class NewsSourcePreset(
    val id: String,
    val nameAr: String,
    val rssUrl: String,
    val websiteUrl: String,
    val badgeLabel: String,
    val accentHex: Long,
    val categoryAr: String,
    val isCustom: Boolean = false
)

data class NewsHeadlineItem(
    val id: String,
    val title: String,
    val sourceName: String,
    val sourceBadge: String,
    val publishedAt: String = "",
    val linkUrl: String = ""
)

data class LiveNewsTickerSettings(
    val enabled: Boolean = false,
    val style: NewsTickerThemeStyle = NewsTickerThemeStyle.BREAKING_RED,
    val badgeText: String = "عاجل",
    val showClock: Boolean = true,
    val showSourceTag: Boolean = true,
    val speedDpPerSec: Float = 56f,
    val heightDp: Float = 34f,
    val selectedSourceIds: List<String> = listOf("aljazeera_ar", "bbc_ar", "skynews_ar"),
    val customSources: List<NewsSourcePreset> = emptyList(),
    val headlines: List<NewsHeadlineItem> = emptyList(),
    val customHeadlineText: String = "",
    val isFetching: Boolean = false,
    val lastUpdatedAtMs: Long = 0L,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

object BuiltInNewsSources {
    val all: List<NewsSourcePreset> = listOf(
        NewsSourcePreset(
            id = "aljazeera_ar",
            nameAr = "الجزيرة نت",
            rssUrl = "https://www.aljazeera.net/xml/rss/all.xml",
            websiteUrl = "https://www.aljazeera.net",
            badgeLabel = "الجزيرة",
            accentHex = 0xFFE89D0C,
            categoryAr = "عربي وعالمي"
        ),
        NewsSourcePreset(
            id = "bbc_ar",
            nameAr = "BBC عربي",
            rssUrl = "https://feeds.bbci.co.uk/arabic/rss.xml",
            websiteUrl = "https://www.bbc.com/arabic",
            badgeLabel = "BBC",
            accentHex = 0xFFB80000,
            categoryAr = "عالمي"
        ),
        NewsSourcePreset(
            id = "skynews_ar",
            nameAr = "سكاي نيوز عربية",
            rssUrl = "https://www.skynewsarabia.com/rss.xml",
            websiteUrl = "https://www.skynewsarabia.com",
            badgeLabel = "سكاي نيوز",
            accentHex = 0xFFD6001C,
            categoryAr = "أخبار عاجلة"
        ),
        NewsSourcePreset(
            id = "france24_ar",
            nameAr = "فرانس 24 عربي",
            rssUrl = "https://www.france24.com/ar/rss",
            websiteUrl = "https://www.france24.com/ar",
            badgeLabel = "فرانس 24",
            accentHex = 0xFF00A7E1,
            categoryAr = "دولي"
        ),
        NewsSourcePreset(
            id = "alarabiya_ar",
            nameAr = "العربية",
            rssUrl = "https://www.alarabiya.net/.mrss/ar/rss.xml",
            websiteUrl = "https://www.alarabiya.net",
            badgeLabel = "العربية",
            accentHex = 0xFF7B1FA2,
            categoryAr = "الشرق الأوسط"
        ),
        NewsSourcePreset(
            id = "cnn_ar",
            nameAr = "CNN بالعربية",
            rssUrl = "https://arabic.cnn.com/api/v1/rss/rss.xml",
            websiteUrl = "https://arabic.cnn.com",
            badgeLabel = "CNN",
            accentHex = 0xFFCC0000,
            categoryAr = "عالمي"
        ),
        NewsSourcePreset(
            id = "rt_ar",
            nameAr = "RT عربي",
            rssUrl = "https://arabic.rt.com/rss/",
            websiteUrl = "https://arabic.rt.com",
            badgeLabel = "RT",
            accentHex = 0xFF76B900,
            categoryAr = "دولي"
        ),
        NewsSourcePreset(
            id = "dw_ar",
            nameAr = "DW عربي",
            rssUrl = "https://rss.dw.com/rdf/rss-ar-all",
            websiteUrl = "https://www.dw.com/ar",
            badgeLabel = "DW",
            accentHex = 0xFF0097D7,
            categoryAr = "أوروبي ودولي"
        ),
        NewsSourcePreset(
            id = "aljazeera_en",
            nameAr = "Al Jazeera EN",
            rssUrl = "https://www.aljazeera.com/xml/rss/all.xml",
            websiteUrl = "https://www.aljazeera.com",
            badgeLabel = "AJ EN",
            accentHex = 0xFFF5A623,
            categoryAr = "English"
        )
    )
}
