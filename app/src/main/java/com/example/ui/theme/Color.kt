package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * أوقات اليوم الأربعة. النهار فاتح، والباقي داكن بدرجات مختلفة.
 * المصدر المرجعي للقيم: design/tokens.json
 */
enum class TimeMode { DAY, FAJR, MAGHRIB, NIGHT }

/**
 * يحدد الوضع حسب تفضيل المستخدم والساعة.
 * الوضع الفاتح يبقى نهاراً دائماً. الوضع الداكن يتبدل بين فجر ومغرب وليل.
 * (ستُستبدل الساعات الثابتة بمواقيت الصلاة في المرحلة 7)
 */
fun resolveTimeMode(isDark: Boolean, hour: Int): TimeMode = when {
    !isDark -> TimeMode.DAY
    hour in 3..6 -> TimeMode.FAJR
    hour in 17..18 -> TimeMode.MAGHRIB
    else -> TimeMode.NIGHT
}

@Immutable
data class BaqiyatPalette(
    val isLight: Boolean,
    val background: Color,
    val backgroundDeep: Color,
    /** سطح زجاجي شبه شفاف يوضع فوق الخلفية. */
    val glass: Color,
    val glassHighlight: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val line: Color,
    val mint: Color,
    val onMint: Color,
    val buttonFrom: Color,
    val buttonTo: Color,
    val onButton: Color,
    val glow: Color,
    val success: Color,
    val warning: Color
)

val DayPalette = BaqiyatPalette(
    isLight = true,
    background = Color(0xFFFAFAF6),
    backgroundDeep = Color(0xFFE5EEE8),
    glass = Color(0xFFFFFFFF),
    glassHighlight = Color(0xFFFFFFFF),
    ink = Color(0xFF142F2A),
    muted = Color(0xFF486258),
    primary = Color(0xFF145C46),
    onPrimary = Color(0xFFFAFAF6),
    accent = Color(0xFF816027),
    line = Color(0x48254F43),
    mint = Color(0xFFDCE8E2),
    onMint = Color(0xFF142F2A),
    buttonFrom = Color(0xFF145C46),
    buttonTo = Color(0xFF217958),
    onButton = Color(0xFFFAFAF6),
    glow = Color(0x18C6A46B),
    success = Color(0xFF2E7D32),
    warning = Color(0xFF895510)
)

val FajrPalette = BaqiyatPalette(
    isLight = false,
    background = Color(0xFF193B34),
    backgroundDeep = Color(0xFF142F2A),
    glass = Color(0x20FFFFFF),
    glassHighlight = Color(0x35FFFFFF),
    ink = Color(0xFFFAFAF6),
    muted = Color(0xFFB6CDC4),
    primary = Color(0xFFA8C9BD),
    onPrimary = Color(0xFF142F2A),
    accent = Color(0xFFC6A46B),
    line = Color(0x4087ADA0),
    mint = Color(0xFFB7D0C7),
    onMint = Color(0xFF142F2A),
    buttonFrom = Color(0xFFA8C9BD),
    buttonTo = Color(0xFF87ADA0),
    onButton = Color(0xFF142F2A),
    glow = Color(0x18C6A46B),
    success = Color(0xFF9AD59A),
    warning = Color(0xFFF0B45A)
)

val MaghribPalette = BaqiyatPalette(
    isLight = false,
    background = Color(0xFF25382F),
    backgroundDeep = Color(0xFF142F2A),
    glass = Color(0x20FFF6E5),
    glassHighlight = Color(0x35FFF6E5),
    ink = Color(0xFFFAFAF6),
    muted = Color(0xFFD0C7B4),
    primary = Color(0xFFC6A46B),
    onPrimary = Color(0xFF142F2A),
    accent = Color(0xFFD5B77E),
    line = Color(0x40C6A46B),
    mint = Color(0xFFBFCEC0),
    onMint = Color(0xFF142F2A),
    buttonFrom = Color(0xFFC6A46B),
    buttonTo = Color(0xFFDBB97E),
    onButton = Color(0xFF142F2A),
    glow = Color(0x20C6A46B),
    success = Color(0xFFA6D58A),
    warning = Color(0xFFF2A65A)
)

val NightPalette = BaqiyatPalette(
    isLight = false,
    background = Color(0xFF142F2A),
    backgroundDeep = Color(0xFF10251F),
    glass = Color(0x2CFFFFFF),
    glassHighlight = Color(0x30FFFFFF),
    ink = Color(0xFFFAFAF6),
    muted = Color(0xFFB6CDC4),
    primary = Color(0xFF87ADA0),
    onPrimary = Color(0xFF142F2A),
    accent = Color(0xFFC6A46B),
    line = Color(0x3887ADA0),
    mint = Color(0xFFB7D0C7),
    onMint = Color(0xFF142F2A),
    buttonFrom = Color(0xFFA0C2B5),
    buttonTo = Color(0xFF87ADA0),
    onButton = Color(0xFF142F2A),
    glow = Color(0x18C6A46B),
    success = Color(0xFF9AD59A),
    warning = Color(0xFFF0B45A)
)

fun paletteFor(mode: TimeMode): BaqiyatPalette = when (mode) {
    TimeMode.DAY -> DayPalette
    TimeMode.FAJR -> FajrPalette
    TimeMode.MAGHRIB -> MaghribPalette
    TimeMode.NIGHT -> NightPalette
}

/**
 * ثيمات لون تُفتح بالشارات. الذهبي افتراضي ومفتوح دائماً.
 * unlockBadge = معرّف الشارة في Journey.kt.
 */
enum class AccentTheme(val key: String, val label: String, val unlockBadge: String?, val unlockHint: String) {
    GOLD("gold", "سكينة", null, ""),
    ROSE("rose", "وردي", "week", "تُفتح بشارة «أسبوع ثابت»"),
    SKY("sky", "سماوي", "tasbih1k", "تُفتح بشارة «ألف تسبيحة»"),
    VIOLET("violet", "بنفسجي", "month", "تُفتح بشارة «شهر من النور»");

    companion object {
        fun from(key: String): AccentTheme = entries.firstOrNull { it.key == key } ?: GOLD
    }
}

private class AccentSpec(
    val dark: Color, val darkTo: Color,
    val dayPrimary: Color, val dayTo: Color, val dayAccent: Color, val dayMint: Color
)

/** يستبدل ألوان التمييز (الأساسي والذهبي والأزرار) بلون الثيم، ويترك الخلفيات والنصوص. */
fun BaqiyatPalette.withAccent(theme: AccentTheme): BaqiyatPalette {
    val s = when (theme) {
        AccentTheme.GOLD -> return this
        AccentTheme.ROSE -> AccentSpec(Color(0xFFF2B6B0), Color(0xFFDC8C86), Color(0xFF8A3F46), Color(0xFFB05A60), Color(0xFFB8645F), Color(0xFFF5DEDC))
        AccentTheme.SKY -> AccentSpec(Color(0xFF9FD0F0), Color(0xFF6FB1DA), Color(0xFF1F5F8B), Color(0xFF3F82AD), Color(0xFF2F6F9A), Color(0xFFDCEBF5))
        AccentTheme.VIOLET -> AccentSpec(Color(0xFFC9B6F0), Color(0xFFA78BE0), Color(0xFF4B3A8C), Color(0xFF6A58B0), Color(0xFF6A58B0), Color(0xFFE6DFF5))
    }
    return if (isLight) {
        copy(
            primary = s.dayPrimary, accent = s.dayAccent,
            buttonFrom = s.dayPrimary, buttonTo = s.dayTo,
            mint = s.dayMint,
            line = s.dayPrimary.copy(alpha = 0.16f), glow = s.dayAccent.copy(alpha = 0.28f)
        )
    } else {
        copy(
            primary = s.dark, accent = s.dark,
            buttonFrom = s.dark, buttonTo = s.darkTo,
            mint = s.dark,
            line = s.dark.copy(alpha = 0.22f), glow = s.dark.copy(alpha = 0.2f)
        )
    }
}

val LocalBaqiyat = staticCompositionLocalOf { NightPalette }

/** وصول مختصر: `Baqiyat.colors.accent` */
object Baqiyat {
    val colors: BaqiyatPalette
        @androidx.compose.runtime.Composable
        @androidx.compose.runtime.ReadOnlyComposable
        get() = LocalBaqiyat.current
}
