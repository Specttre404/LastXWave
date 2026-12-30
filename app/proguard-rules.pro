# 1. Native C++ JNI Audio Engine
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.lastwave.app.playback.NativeAudioEngine { *; }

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
-keep class com.lastwave.app.service.SongRecognitionTileService { *; }
-keep class com.lastwave.app.service.tiles.** { *; }

# 7. Wave V2.8A R8 Full Mode JNI, Alias & Serializable Keeps
-keep class com.lastwave.app.data.ringtone.** { *; }
-keep class com.lastwave.app.data.metadata.** { *; }
-keep class com.lastwave.app.playback.NativeAudioEngine { *; }
-keep class com.lastwave.app.playback.AudioOutputType { *; }
-keep class com.lastwave.app.playback.AudioFocusMode { *; }
-keep class com.lastwave.app.playback.OutputAudioProfile { *; }
-keep class com.lastwave.app.playback.ReplayGainMode { *; }
-keep class com.lastwave.app.util.BlockedDomainEntry { *; }
-keep class com.lastwave.app.data.filter.QuarantinedTrackEntry { *; }
-keep class com.lastwave.app.network.DohProvider { *; }
-keep class com.lastwave.app.network.ProxyType { *; }
-keep class com.lastwave.app.network.PrivacyNetworkConfig { *; }
-keep class com.lastwave.app.data.sponsorblock.SponsorBlockCategory { *; }
-keep class com.lastwave.app.ui.theme.AppIconStyle { *; }
-keep class com.lastwave.app.ui.theme.fusion.GlassPerformanceMode { *; }
-keep class com.lastwave.app.ui.theme.fusion.PrismCornerScale { *; }
-keep class com.lastwave.app.ui.theme.fusion.UiDensityMode { *; }
-keep class com.lastwave.app.ui.theme.fusion.SymbioteSpeedStyle { *; }
-keep class com.lastwave.app.ui.theme.fusion.CodecPillStyle { *; }
-keep class com.lastwave.app.ui.common.TrackSwipeAction { *; }
-keep class com.lastwave.app.ui.player.LyricsEnhancements { *; }
-keep class com.lastwave.app.data.audio.PeqFilterType { *; }
-keep class com.lastwave.app.data.audio.PeqBand { *; }
-keep class com.lastwave.app.data.audio.PeqProfile { *; }
-keep class com.lastwave.app.data.audio.TrackTrimRange { *; }
-keep class com.lastwave.app.data.audio.TrackBookmark { *; }
-keep class com.lastwave.app.playback.CrossfadeCurve { *; }
-keep class com.lastwave.app.playback.MediaButtonAction { *; }
-keep class com.lastwave.app.playback.RadioDiscoveryBias { *; }
-keep class com.lastwave.app.playback.PersistedQueueTrack { *; }
-keep class com.lastwave.app.playback.QueuePersistenceSnapshot { *; }
-keep class com.lastwave.app.data.lyrics.LrclibCandidate { *; }
-keep class com.lastwave.app.data.local.SmartCratePreset { *; }
-keep class com.lastwave.app.data.local.SmartCrateRule { *; }
-keep class com.lastwave.app.data.local.CueTrackEntry { *; }
-keep class com.lastwave.app.data.metadata.CoverArtCandidate { *; }
-keep class com.lastwave.app.data.stats.PlayEventSample { *; }
-keep class com.lastwave.app.data.stats.RecapRankItem { *; }
-keep class com.lastwave.app.data.stats.PulseRecapSnapshot { *; }
-keep class com.lastwave.app.ui.theme.AppFontFamily { *; }
-keep class com.lastwave.app.MainActivity*Alias { *; }
-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    public static ** INSTANCE;
}
