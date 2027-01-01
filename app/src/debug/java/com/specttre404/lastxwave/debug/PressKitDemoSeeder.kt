package com.specttre404.lastxwave.debug

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import com.specttre404.lastxwave.data.audio.ParametricEqParser
import com.specttre404.lastxwave.data.audio.PeqProfile
import com.specttre404.lastxwave.data.local.SettingsPreferences
import com.specttre404.lastxwave.util.PrivacyAndAdShield
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

data class PressKitTrackSeed(
    val title: String,
    val artist: String,
    val album: String,
    val codecPill: String,
    val durationLabel: String,
    val positionLabel: String,
    val progress: Float,
)

data class PressKitLyricSeed(
    val primary: String,
    val secondary: String,
    val isActive: Boolean = false,
)

data class PressKitSeedBundle(
    val coverBitmap: Bitmap,
    val coverFile: File,
    val heroTrack: PressKitTrackSeed,
    val peqProfile: PeqProfile,
    val lyrics: List<PressKitLyricSeed>,
    val smartCrates: List<Pair<String, String>>,
    val feedTracks: List<PressKitTrackSeed>,
    val blockedHosts: List<String>,
)

/**
 * Debug-only, 100% original CC-safe press-kit data & procedural Harmonious Prism
 * cover generator. Never packaged into `app-release.apk`.
 */
object PressKitDemoSeeder {

    private const val COVER_FILE_NAME = "presskit_cover.png"

    private const val DEMO_AUTOEQ_TXT = """
        Preamp: -4.2 dB
        Filter 1: ON LSC Fc 85 Hz Gain 3.8 dB Q 0.71
        Filter 2: ON PK Fc 190 Hz Gain -1.6 dB Q 1.10
        Filter 3: ON PK Fc 520 Hz Gain 0.9 dB Q 1.40
        Filter 4: ON PK Fc 1250 Hz Gain 2.1 dB Q 1.65
        Filter 5: ON PK Fc 2900 Hz Gain -2.4 dB Q 2.10
        Filter 6: ON PK Fc 4800 Hz Gain 1.8 dB Q 1.90
        Filter 7: ON HSC Fc 9500 Hz Gain 3.1 dB Q 0.71
        Filter 8: ON PK Fc 13200 Hz Gain 1.5 dB Q 2.40
        Filter 9: ON PK Fc 45 Hz Gain 1.4 dB Q 0.90
        Filter 10: ON PK Fc 320 Hz Gain -0.8 dB Q 1.80
        Filter 11: ON PK Fc 820 Hz Gain 0.6 dB Q 2.20
        Filter 12: ON PK Fc 1950 Hz Gain 1.2 dB Q 2.00
        Filter 13: ON PK Fc 6400 Hz Gain -1.3 dB Q 2.60
        Filter 14: ON PK Fc 8100 Hz Gain 0.7 dB Q 2.30
        Filter 15: ON PK Fc 11400 Hz Gain 1.0 dB Q 1.70
        Filter 16: ON PK Fc 15800 Hz Gain -0.5 dB Q 1.50
    """

    fun buildSeedBundle(context: Context): PressKitSeedBundle {
        val cover = generateProceduralPrismCover(context)
        val peq = ParametricEqParser.parseAutoEqTxt(DEMO_AUTOEQ_TXT, fallbackName = "AutoEQ · Studio Reference .txt")
        val hosts = listOf(
            "ads.doubleclick.net",
            "analytics.example",
            "metrics.tracker.test",
            "telemetry.adserv.net",
            "pixel.snoop.test",
            "beacon.analytics.example",
        )
        return PressKitSeedBundle(
            coverBitmap = cover.first,
            coverFile = cover.second,
            heroTrack = PressKitTrackSeed(
                title = "Orbital Drift (24-Bit Studio Master)",
                artist = "Kairo Vex",
                album = "Prism Sessions · Vol. IV",
                codecPill = "FLAC · 96 kHz / 24-bit · Oboe Lock-Free",
                durationLabel = "04:18",
                positionLabel = "01:52",
                progress = 0.44f,
            ),
            peqProfile = peq,
            lyrics = listOf(
                PressKitLyricSeed("Quiet wires humming in the glass tonight", "Shizuka na hari ga hikaru yoru"),
                PressKitLyricSeed("Zero snoops tracing where the needle falls", "Kage mo oto mo keshita mama"),
                PressKitLyricSeed("Orbital drift across a prism floor", "Hikari no umi wo tadayotte iru", isActive = true),
                PressKitLyricSeed("Every sub-harmonic locked inside the rail", "Shinzou no koe to kasanaru"),
                PressKitLyricSeed("Keep the vault local when the feeds go cold", "Koko ni nokosu yo, hontou no oto"),
            ),
            smartCrates = listOf(
                "24-Bit Studio Heat" to "18 FLAC · >= 96 kHz",
                "Unspun Lossless Vault" to "12 Fresh · Zero Snoops",
            ),
            feedTracks = listOf(
                PressKitTrackSeed("Orbital Drift (24-Bit Studio Master)", "Kairo Vex", "Prism Sessions", "FLAC 96/24", "04:18", "01:52", 0.44f),
                PressKitTrackSeed("Sub-Bass Refraction", "Mina Solis", "Quiet Signal", "FLAC 48/24", "03:46", "00:00", 0f),
                PressKitTrackSeed("Velvet Oscilloscope", "Devon Hale", "Night Rig Tape", "OPUS 256", "05:02", "00:00", 0f),
                PressKitTrackSeed("Copper Wire Lullaby", "Renji Takahashi", "Ananta Cuts", "FLAC 96/24", "04:09", "00:00", 0f),
            ),
            blockedHosts = hosts,
        )
    }

    suspend fun hydrateLiveStores(
        settingsPreferences: SettingsPreferences,
        bundle: PressKitSeedBundle,
    ) = withContext(Dispatchers.IO) {
        val _ = runCatching {
            settingsPreferences.setPeqEnabled(true)
            settingsPreferences.setPeqProfileJson(ParametricEqParser.encodeProfile(bundle.peqProfile))
            settingsPreferences.setDohProviderName("CLOUDFLARE")
            settingsPreferences.setGlassClarity(0.56f)
            settingsPreferences.setShowLyricsTranslation(true)
            settingsPreferences.setShowLyricsPhonetic(true)
            settingsPreferences.setScreenPrivacyLock(false)
            settingsPreferences.setFlagSecureAlwaysOn(false)
            settingsPreferences.setIncognitoMode(false)
        }
        PrivacyAndAdShield.clearBlockedDomainLog()
        val now = System.currentTimeMillis()
        bundle.blockedHosts.forEachIndexed { idx, host ->
            PrivacyAndAdShield.recordBlockedUrl("https://$host/collect?id=$idx", now - idx * 14_000L)
        }
    }

    /**
     * Renders a crisp 1024×1024 procedural Harmonious Prism disc cover (obsidian core,
     * cyan/violet/amber caustic arcs, concentric waveform rings) with zero copyrighted art.
     */
    fun generateProceduralPrismCover(context: Context): Pair<Bitmap, File> {
        val size = 1024
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = size * 0.5f
        val cy = size * 0.5f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(Color.rgb(8, 12, 24), Color.rgb(22, 14, 42), Color.rgb(6, 20, 32)),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        val orbCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.28f, size * 0.26f, size * 0.55f,
                intArrayOf(Color.argb(175, 0, 216, 238), Color.argb(0, 0, 216, 238)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(size * 0.28f, size * 0.26f, size * 0.55f, orbCyan)

        val orbAmber = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.78f, size * 0.76f, size * 0.48f,
                intArrayOf(Color.argb(165, 245, 158, 11), Color.argb(0, 245, 158, 11)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(size * 0.78f, size * 0.76f, size * 0.48f, orbAmber)

        val orbViolet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.72f, size * 0.25f, size * 0.42f,
                intArrayOf(Color.argb(150, 99, 102, 241), Color.argb(0, 99, 102, 241)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(size * 0.72f, size * 0.25f, size * 0.42f, orbViolet)

        // Obsidian acoustic disc with specular sweep ring
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.34f,
                intArrayOf(Color.rgb(24, 30, 46), Color.rgb(6, 9, 16)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, size * 0.33f, discPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            shader = SweepGradient(
                cx, cy,
                intArrayOf(
                    Color.argb(230, 0, 216, 238),
                    Color.argb(190, 255, 255, 255),
                    Color.argb(220, 245, 158, 11),
                    Color.argb(210, 99, 102, 241),
                    Color.argb(230, 0, 216, 238),
                ),
                null,
            )
        }
        canvas.drawCircle(cx, cy, size * 0.33f, ringPaint)

        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        for (i in 1..6) {
            groovePaint.color = Color.argb(24 + i * 7, 255, 255, 255)
            canvas.drawCircle(cx, cy, size * (0.14f + i * 0.028f), groovePaint)
        }

        // Crisp procedural acoustic wave burst in center
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 255, 255)
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 7f
        }
        val barCount = 24
        for (i in 0 until barCount) {
            val angle = (i.toDouble() / barCount) * Math.PI * 2.0
            val mag = 0.055 + 0.045 * kotlin.math.abs(sin(i * 0.78))
            val r0 = size * 0.075f
            val r1 = size * (0.075f + mag.toFloat())
            canvas.drawLine(
                cx + (cos(angle) * r0).toFloat(),
                cy + (sin(angle) * r0).toFloat(),
                cx + (cos(angle) * r1).toFloat(),
                cy + (sin(angle) * r1).toFloat(),
                barPaint,
            )
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0, 216, 238) }
        canvas.drawCircle(cx, cy, size * 0.032f, corePaint)

        val file = File(context.cacheDir, COVER_FILE_NAME)
        val _ = runCatching {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        }
        return bitmap to file
    }
}
