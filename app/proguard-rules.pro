# 1. Native C++ JNI Audio Engine
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.specttre404.lastxwave.playback.NativeAudioEngine { *; }

# 2. JSON & Data Serialization Models
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep @kotlinx.serialization.Serializable class * { *; }

# 3. AndroidX Media3 / ExoPlayer Services & Renderers
-keep class androidx.media3.exoplayer.MediaLibraryService { *; }
-keep class androidx.media3.session.MediaSessionService { *; }
-keep class androidx.media3.session.MediaSession { *; }
-keep class androidx.media3.exoplayer.audio.AudioSink { *; }
-keep class androidx.media3.exoplayer.audio.DefaultAudioSink { *; }
-dontwarn androidx.media3.**

# 4. Coil 3 Image Loader
-keep class coil3.ImageLoader { *; }
-keep class coil3.request.ImageRequest { *; }
-keep class coil3.network.** { *; }
-dontwarn coil3.**

# 5. OkHttp / Room 3 / Hilt / NewPipe / InnerTubeX / Ktor
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

-keep @androidx.room3.Entity class * { *; }
-keep @androidx.room3.Dao interface * { *; }
-keep class * extends androidx.room3.RoomDatabase { *; }
-keep class androidx.room3.** { *; }
-dontwarn androidx.room3.**

-keep class dagger.hilt.internal.aggregatedroot.codegen.** { *; }
-keep class hilt_aggregated_deps.** { *; }

-keep class org.schabi.newpipe.extractor.** { *; }
-dontwarn org.schabi.newpipe.extractor.**
-keep class org.jsoup.** { *; }
-dontwarn org.jsoup.**
-dontwarn java.beans.**
-dontwarn org.mozilla.javascript.**
-dontwarn javax.script.**

-keep class com.metrolist.innertubex.** { *; }
-keep class io.ktor.client.HttpClientJvmKt { *; }
-keep class io.ktor.client.HttpClientKt { *; }
-keep class io.ktor.client.engine.okhttp.** { *; }
-keep class io.ktor.client.engine.cio.** { *; }

-dontwarn kotlin.**
-dontwarn kotlinx.io.**
-dontwarn kotlinx.coroutines.**
-dontwarn kotlinx.serialization.**
-dontwarn com.dokar.quickjs.**
-dontwarn com.metrolist.innertubex.**
-dontwarn io.ktor.**

# Strip Log.v, Log.d, Log.i in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# 6. Quick Settings TileService
-keep class com.specttre404.lastxwave.service.SongRecognitionTileService { *; }
-keep class com.specttre404.lastxwave.service.tiles.** { *; }

# 7. Wave V2.8A R8 Full Mode JNI, Alias & Serializable Keeps
-keep class com.specttre404.lastxwave.data.ringtone.** { *; }
-keep class com.specttre404.lastxwave.data.metadata.** { *; }
-keep class com.specttre404.lastxwave.playback.NativeAudioEngine { *; }
-keep class com.specttre404.lastxwave.playback.AudioOutputType { *; }
-keep class com.specttre404.lastxwave.playback.AudioFocusMode { *; }
-keep class com.specttre404.lastxwave.playback.OutputAudioProfile { *; }
-keep class com.specttre404.lastxwave.playback.ReplayGainMode { *; }
-keep class com.specttre404.lastxwave.util.BlockedDomainEntry { *; }
-keep class com.specttre404.lastxwave.data.filter.QuarantinedTrackEntry { *; }
-keep class com.specttre404.lastxwave.network.DohProvider { *; }
-keep class com.specttre404.lastxwave.network.ProxyType { *; }
-keep class com.specttre404.lastxwave.network.PrivacyNetworkConfig { *; }
-keep class com.specttre404.lastxwave.data.sponsorblock.SponsorBlockCategory { *; }
-keep class com.specttre404.lastxwave.ui.theme.AppIconStyle { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.EyeComfortMode { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.PrismSeedMode { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset { *; }
-keep class com.specttre404.lastxwave.ui.player.PrismSeekbarStyle { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.UiDensityMode { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.SymbioteSpeedStyle { *; }
-keep class com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle { *; }
-keep class com.specttre404.lastxwave.ui.common.TrackSwipeAction { *; }
-keep class com.specttre404.lastxwave.ui.player.LyricsEnhancements { *; }
-keep class com.specttre404.lastxwave.data.audio.PeqFilterType { *; }
-keep class com.specttre404.lastxwave.data.audio.PeqBand { *; }
-keep class com.specttre404.lastxwave.data.audio.PeqProfile { *; }
-keep class com.specttre404.lastxwave.data.audio.TrackTrimRange { *; }
-keep class com.specttre404.lastxwave.data.audio.TrackBookmark { *; }
-keep class com.specttre404.lastxwave.playback.CrossfadeCurve { *; }
-keep class com.specttre404.lastxwave.playback.MediaButtonAction { *; }
-keep class com.specttre404.lastxwave.playback.RadioDiscoveryBias { *; }
-keep class com.specttre404.lastxwave.playback.PersistedQueueTrack { *; }
-keep class com.specttre404.lastxwave.playback.QueuePersistenceSnapshot { *; }
-keep class com.specttre404.lastxwave.data.lyrics.LrclibCandidate { *; }
-keep class com.specttre404.lastxwave.data.local.SmartCratePreset { *; }
-keep class com.specttre404.lastxwave.data.local.SmartCrateRule { *; }
-keep class com.specttre404.lastxwave.data.local.CueTrackEntry { *; }
-keep class com.specttre404.lastxwave.data.metadata.CoverArtCandidate { *; }
-keep class com.specttre404.lastxwave.data.stats.PlayEventSample { *; }
-keep class com.specttre404.lastxwave.data.stats.RecapRankItem { *; }
-keep class com.specttre404.lastxwave.data.stats.PulseRecapSnapshot { *; }
-keep class com.specttre404.lastxwave.ui.theme.AppFontFamily { *; }
-keep class com.specttre404.lastxwave.MainActivity*Alias { *; }
-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    public static ** INSTANCE;
}
