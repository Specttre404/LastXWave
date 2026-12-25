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
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# 3. AndroidX Media3 / ExoPlayer Services & Renderers
-keep class androidx.media3.exoplayer.MediaLibraryService { *; }
-keep class androidx.media3.session.MediaSessionService { *; }
-keep class androidx.media3.session.MediaSession { *; }
-keep class androidx.media3.exoplayer.audio.AudioSink { *; }
-keep class androidx.media3.exoplayer.audio.DefaultAudioSink { *; }
-dontwarn androidx.media3.**

# 4. Coil Image Loader
-keep class coil.ImageLoader { *; }
-keep class coil.request.ImageRequest { *; }
-keep class io.coil_kt.coil3.** { *; }
-dontwarn coil.**
-dontwarn io.coil_kt.coil3.**

# 5. OkHttp / Retrofit / Room / Hilt / NewPipe / InnerTubeX
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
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

# 6. Glance AppWidgets & Quick Settings TileService
-keep class com.lastwave.app.ui.widget.** { *; }
-keep class com.lastwave.app.service.SongRecognitionTileService { *; }
-keep class androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }


