package com.specttre404.lastxwave.ui.common

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.LocalTime

@Immutable
data class GreetingBannerState(
    val headline: String,
    val subtitle: String,
    val festivalName: String? = null,
    val badgeLabel: String? = null,
    val isFestive: Boolean = false,
    val accentHex: Long = 0xFF00E5FF,
)

object FestiveGreetingEngine {

    data class FestivalRule(
        val festivalName: String,
        val greetingPrefix: String,
        val subtitle: String,
        val badgeLabel: String,
        val accentHex: Long,
        val matchesDate: (LocalDate) -> Boolean,
    )

    private val festivalCalendar: List<FestivalRule> = listOf(
        FestivalRule(
            festivalName = "New Year's Day",
            greetingPrefix = "Happy New Year",
            subtitle = "May your year be filled with vibrant music and harmony",
            badgeLabel = "NEW YEAR 2025-2028",
            accentHex = 0xFFFFD700,
            matchesDate = { it.monthValue == 1 && it.dayOfMonth == 1 },
        ),
        FestivalRule(
            festivalName = "Makar Sankranti / Pongal",
            greetingPrefix = "Happy Makar Sankranti",
            subtitle = "Wishing you joy, harvest prosperity, and festive warmth",
            badgeLabel = "SANKRANTI & PONGAL",
            accentHex = 0xFFFF7A00,
            matchesDate = { it.monthValue == 1 && (it.dayOfMonth in 14..15) },
        ),
        FestivalRule(
            festivalName = "Republic Day",
            greetingPrefix = "Happy Republic Day",
            subtitle = "Celebrating unity, culture, and musical heritage",
            badgeLabel = "REPUBLIC DAY",
            accentHex = 0xFF00FF7F,
            matchesDate = { it.monthValue == 1 && it.dayOfMonth == 26 },
        ),
        FestivalRule(
            festivalName = "Basant Panchami",
            greetingPrefix = "Happy Basant Panchami",
            subtitle = "Welcoming spring with wisdom, art, and sweet melodies",
            badgeLabel = "BASANT PANCHAMI",
            accentHex = 0xFFFFD700,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 2 && date.dayOfMonth == 2
                    2026 -> date.monthValue == 1 && date.dayOfMonth == 23
                    2027 -> date.monthValue == 2 && date.dayOfMonth == 11
                    2028 -> date.monthValue == 1 && date.dayOfMonth == 31
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Maha Shivaratri",
            greetingPrefix = "Happy Maha Shivaratri",
            subtitle = "Awakening spiritual rhythm and peaceful vibrations",
            badgeLabel = "MAHA SHIVARATRI",
            accentHex = 0xFF7F52FF,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 2 && date.dayOfMonth == 26
                    2026 -> date.monthValue == 2 && date.dayOfMonth == 15
                    2027 -> date.monthValue == 3 && date.dayOfMonth == 6
                    2028 -> date.monthValue == 2 && date.dayOfMonth == 24
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Holi",
            greetingPrefix = "Happy Holi",
            subtitle = "May your life be painted with colors of joy and rhythms",
            badgeLabel = "FESTIVAL OF COLORS",
            accentHex = 0xFFFF2E93,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 3 && date.dayOfMonth == 14
                    2026 -> date.monthValue == 3 && date.dayOfMonth == 3
                    2027 -> date.monthValue == 3 && date.dayOfMonth == 22
                    2028 -> date.monthValue == 3 && date.dayOfMonth == 11
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Eid-ul-Fitr",
            greetingPrefix = "Eid Mubarak",
            subtitle = "Wishing you peace, happiness, and melodious celebrations",
            badgeLabel = "EID UL-FITR",
            accentHex = 0xFF00E5FF,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 3 && date.dayOfMonth == 31
                    2026 -> date.monthValue == 3 && date.dayOfMonth == 20
                    2027 -> date.monthValue == 3 && date.dayOfMonth == 9
                    2028 -> date.monthValue == 2 && date.dayOfMonth == 26
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Ram Navami",
            greetingPrefix = "Happy Ram Navami",
            subtitle = "May truth and harmony resonate through your music",
            badgeLabel = "RAM NAVAMI",
            accentHex = 0xFFFF7A00,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 4 && date.dayOfMonth == 6
                    2026 -> date.monthValue == 3 && date.dayOfMonth == 27
                    2027 -> date.monthValue == 4 && date.dayOfMonth == 15
                    2028 -> date.monthValue == 4 && date.dayOfMonth == 3
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Baisakhi",
            greetingPrefix = "Happy Baisakhi",
            subtitle = "Celebrating harvest rhythms, prosperity, and joy",
            badgeLabel = "BAISAKHI CELEBRATION",
            accentHex = 0xFFFFD700,
            matchesDate = { it.monthValue == 4 && (it.dayOfMonth in 13..14) },
        ),
        FestivalRule(
            festivalName = "Buddha Purnima",
            greetingPrefix = "Happy Buddha Purnima",
            subtitle = "May peace, enlightenment, and harmony guide your day",
            badgeLabel = "BUDDHA PURNIMA",
            accentHex = 0xFF00FF7F,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 5 && date.dayOfMonth == 12
                    2026 -> date.monthValue == 5 && date.dayOfMonth == 31
                    2027 -> date.monthValue == 5 && date.dayOfMonth == 20
                    2028 -> date.monthValue == 5 && date.dayOfMonth == 8
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Eid-ul-Adha",
            greetingPrefix = "Eid-ul-Adha Mubarak",
            subtitle = "Wishing you devotion, peace, and festive harmony",
            badgeLabel = "EID UL-ADHA",
            accentHex = 0xFF00E5FF,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 6 && (date.dayOfMonth in 6..7)
                    2026 -> date.monthValue == 5 && (date.dayOfMonth in 26..27)
                    2027 -> date.monthValue == 5 && (date.dayOfMonth in 16..17)
                    2028 -> date.monthValue == 5 && (date.dayOfMonth in 4..5)
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Independence Day",
            greetingPrefix = "Happy Independence Day",
            subtitle = "Honoring freedom, unity, and timeless melodies",
            badgeLabel = "INDEPENDENCE DAY",
            accentHex = 0xFFFF9933,
            matchesDate = { it.monthValue == 8 && it.dayOfMonth == 15 },
        ),
        FestivalRule(
            festivalName = "Raksha Bandhan",
            greetingPrefix = "Happy Raksha Bandhan",
            subtitle = "Celebrating eternal bonds of love, care, and melodies",
            badgeLabel = "RAKSHA BANDHAN",
            accentHex = 0xFFFF2E93,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 8 && date.dayOfMonth == 9
                    2026 -> date.monthValue == 8 && date.dayOfMonth == 28
                    2027 -> date.monthValue == 8 && date.dayOfMonth == 17
                    2028 -> date.monthValue == 8 && date.dayOfMonth == 5
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Janmashtami",
            greetingPrefix = "Happy Janmashtami",
            subtitle = "Celebrating divine music, joy, and playful rhythms",
            badgeLabel = "JANMASHTAMI",
            accentHex = 0xFF7F52FF,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 8 && date.dayOfMonth == 16
                    2026 -> date.monthValue == 9 && date.dayOfMonth == 4
                    2027 -> date.monthValue == 8 && date.dayOfMonth == 25
                    2028 -> date.monthValue == 8 && date.dayOfMonth == 13
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Ganesh Chaturthi",
            greetingPrefix = "Ganpati Bappa Morya",
            subtitle = "Wishing you wisdom, prosperity, and festive beats",
            badgeLabel = "GANESH CHATURTHI",
            accentHex = 0xFFFF7A00,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 8 && date.dayOfMonth == 27
                    2026 -> date.monthValue == 9 && date.dayOfMonth == 14
                    2027 -> date.monthValue == 9 && date.dayOfMonth == 4
                    2028 -> date.monthValue == 8 && date.dayOfMonth == 23
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Onam",
            greetingPrefix = "Happy Onam",
            subtitle = "Wishing you harvest joy, unity, and traditional melodies",
            badgeLabel = "ONAM CELEBRATION",
            accentHex = 0xFFFFD700,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 9 && date.dayOfMonth == 5
                    2026 -> date.monthValue == 8 && date.dayOfMonth == 26
                    2027 -> date.monthValue == 9 && date.dayOfMonth == 12
                    2028 -> date.monthValue == 8 && date.dayOfMonth == 31
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Navratri / Durga Puja",
            greetingPrefix = "Shubho Sharadiya",
            subtitle = "Celebrating divine rhythm, energy, and festive devotion",
            badgeLabel = "DURGA PUJA & NAVRATRI",
            accentHex = 0xFFFF2E93,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 9 && (date.dayOfMonth in 22..30)
                    2026 -> date.monthValue == 10 && (date.dayOfMonth in 11..19)
                    2027 -> (date.monthValue == 9 && date.dayOfMonth == 30) || (date.monthValue == 10 && date.dayOfMonth in 1..8)
                    2028 -> date.monthValue == 9 && (date.dayOfMonth in 18..26)
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Dussehra / Vijayadashami",
            greetingPrefix = "Happy Dussehra",
            subtitle = "Celebrating the victory of good, light, and harmony",
            badgeLabel = "VIJAYADASHAMI",
            accentHex = 0xFFFF9933,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 10 && date.dayOfMonth == 2
                    2026 -> date.monthValue == 10 && date.dayOfMonth == 20
                    2027 -> date.monthValue == 10 && date.dayOfMonth == 9
                    2028 -> date.monthValue == 9 && date.dayOfMonth == 28
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Diwali / Deepavali",
            greetingPrefix = "Happy Diwali",
            subtitle = "May your life be illuminated with lights, peace, and music",
            badgeLabel = "FESTIVAL OF LIGHTS",
            accentHex = 0xFFFFD700,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 10 && (date.dayOfMonth in 19..21)
                    2026 -> date.monthValue == 11 && (date.dayOfMonth in 7..9)
                    2027 -> date.monthValue == 10 && (date.dayOfMonth in 28..30)
                    2028 -> date.monthValue == 10 && (date.dayOfMonth in 16..18)
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Chhath Puja",
            greetingPrefix = "Happy Chhath Puja",
            subtitle = "Honoring nature, light, and devotional melodies",
            badgeLabel = "CHHATH PUJA",
            accentHex = 0xFFFF7A00,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 10 && date.dayOfMonth == 27
                    2026 -> date.monthValue == 11 && date.dayOfMonth == 15
                    2027 -> date.monthValue == 11 && date.dayOfMonth == 4
                    2028 -> date.monthValue == 10 && date.dayOfMonth == 23
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Guru Nanak Jayanti",
            greetingPrefix = "Happy Gurpurab",
            subtitle = "May divine wisdom, peace, and kirtan enrich your day",
            badgeLabel = "GURU NANAK JAYANTI",
            accentHex = 0xFFFFD700,
            matchesDate = { date ->
                when (date.year) {
                    2025 -> date.monthValue == 11 && date.dayOfMonth == 5
                    2026 -> date.monthValue == 11 && date.dayOfMonth == 24
                    2027 -> date.monthValue == 11 && date.dayOfMonth == 14
                    2028 -> date.monthValue == 11 && date.dayOfMonth == 2
                    else -> false
                }
            },
        ),
        FestivalRule(
            festivalName = "Christmas",
            greetingPrefix = "Merry Christmas",
            subtitle = "Wishing you warmth, festive cheer, and harmony",
            badgeLabel = "CHRISTMAS SEASON",
            accentHex = 0xFF00FF7F,
            matchesDate = { it.monthValue == 12 && (it.dayOfMonth in 24..25) },
        ),
        FestivalRule(
            festivalName = "New Year's Eve",
            greetingPrefix = "Happy New Year's Eve",
            subtitle = "Counting down to new beginnings with your soundtrack",
            badgeLabel = "NYE CELEBRATION",
            accentHex = 0xFF7F52FF,
            matchesDate = { it.monthValue == 12 && it.dayOfMonth == 31 },
        ),
    )

    fun resolve(
        userName: String,
        date: LocalDate = LocalDate.now(),
        hour: Int = LocalTime.now().hour,
        festiveEnabled: Boolean = true,
    ): GreetingBannerState {
        val name = userName.trim().ifBlank { "Listener" }

        if (festiveEnabled) {
            val matchedFestival = festivalCalendar.firstOrNull { it.matchesDate(date) }
            if (matchedFestival != null) {
                return GreetingBannerState(
                    headline = "${matchedFestival.greetingPrefix}, $name!",
                    subtitle = matchedFestival.subtitle,
                    festivalName = matchedFestival.festivalName,
                    badgeLabel = matchedFestival.badgeLabel,
                    isFestive = true,
                    accentHex = matchedFestival.accentHex,
                )
            }
        }

        val timeGreeting = when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Late Night Session"
        }

        val timeSub = when (hour) {
            in 5..11 -> "Start your day with high-fidelity sound"
            in 12..16 -> "Keep your momentum going with your favorite tracks"
            in 17..20 -> "Unwind and relax with pure audiophile playback"
            else -> "Peaceful midnight listening in bit-perfect quality"
        }

        return GreetingBannerState(
            headline = "$timeGreeting, $name",
            subtitle = timeSub,
            festivalName = null,
            badgeLabel = null,
            isFestive = false,
            accentHex = 0xFF00E5FF,
        )
    }
}
