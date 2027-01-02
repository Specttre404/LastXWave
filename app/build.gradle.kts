import java.io.File
import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    id("org.cyclonedx.bom") version "2.2.0"
}

android {
    namespace = "com.specttre404.lastxwave"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    run {
        val props = Properties()
        val lp = rootProject.file("local.properties")
        if (lp.exists()) lp.inputStream().use { props.load(it) }
        val sdkPath = props.getProperty("sdk.dir") ?: System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
        if (sdkPath != null &&
            !File(sdkPath, "build-tools/37.0.0/source.properties").exists() &&
            File(sdkPath, "build-tools/38.0.0-rc2/source.properties").exists()
        ) {
            buildToolsVersion = "38.0.0-rc2"
        }
    }

    val localProps = Properties().apply {
        val keystorePropsFile = rootProject.file("keystore.properties")
        if (keystorePropsFile.exists()) {
            keystorePropsFile.inputStream().use { load(it) }
        }
        val localPropsFile = rootProject.file("local.properties")
        if (localPropsFile.exists()) {
            localPropsFile.inputStream().use { load(it) }

            localPropsFile.readLines().forEach { line ->
                if (line.trim().startsWith("RELEASE_STORE_FILE=")) {
                    setProperty("RELEASE_STORE_FILE", line.substringAfter("=").trim())
                }
            }
        }
        val envFile = rootProject.file(".env")
        if (envFile.exists()) {
            envFile.readLines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && trimmed.contains("=")) {
                    val parts = trimmed.split("=", limit = 2)
                    setProperty(parts[0].trim(), parts[1].trim())
                }
            }
        }
    }

    fun resolveSecret(vararg keys: String): String {
        for (key in keys) {
            val fromEnv = System.getenv(key)
            if (!fromEnv.isNullOrBlank()) return fromEnv.trim().replace("\r", "").replace("\n", "").replace("\"", "")
            val fromLocal = localProps.getProperty(key)
            if (!fromLocal.isNullOrBlank()) return fromLocal.trim().replace("\r", "").replace("\n", "").replace("\"", "")
            val fromGradle = project.findProperty(key) as? String
            if (!fromGradle.isNullOrBlank()) return fromGradle.trim().replace("\r", "").replace("\n", "").replace("\"", "")
        }
        return ""
    }

    val requireReleaseSigning = providers.gradleProperty("requireReleaseSigning")
        .map { it.toBoolean() }
        .orElse(System.getenv("CI").equals("true", ignoreCase = true))
        .get()
    val isReleasePackageRequested = gradle.startParameter.taskNames.any { task ->
        task.contains("assembleRelease", ignoreCase = true) ||
            task.contains("bundleRelease", ignoreCase = true) ||
            task.contains("packageRelease", ignoreCase = true)
    }

    signingConfigs {
        create("release") {
            val base64Key = resolveSecret("SIGNING_KEY")
            val storeFilePath = resolveSecret("RELEASE_STORE_FILE", "storeFile")
            val storePasswordProp = resolveSecret("RELEASE_STORE_PASSWORD", "KEY_STORE_PASSWORD", "storePassword")
            val keyAliasProp = resolveSecret("RELEASE_KEY_ALIAS", "ALIAS", "keyAlias").ifBlank { "lastwavex_release" }
            val keyPasswordProp = resolveSecret("RELEASE_KEY_PASSWORD", "KEY_PASSWORD", "keyPassword").ifBlank { storePasswordProp }

            val keystoreFile: File? = when {
                base64Key.isNotBlank() -> {
                    try {
                        val decodedBytes = Base64.getDecoder().decode(base64Key.trim())
                        val tempKeystore = layout.buildDirectory.file("signing/release.keystore").get().asFile
                        tempKeystore.parentFile.mkdirs()
                        tempKeystore.writeBytes(decodedBytes)
                        tempKeystore
                    } catch (_: Exception) {
                        null
                    }
                }
                storeFilePath.isNotBlank() -> file(storeFilePath)
                else -> null
            }

            val hasReleaseSigning = keystoreFile != null && keystoreFile.exists() && storePasswordProp.isNotBlank()
            if (hasReleaseSigning) {
                storeFile = keystoreFile
                storePassword = storePasswordProp
                keyAlias = keyAliasProp
                keyPassword = keyPasswordProp
            } else if (requireReleaseSigning && isReleasePackageRequested) {
                throw GradleException(
                    "Release signing keystore is required in CI / when -PrequireReleaseSigning=true. Refusing to sign with CN=Android Debug."
                )
            } else {
                initWith(getByName("debug"))
                if (isReleasePackageRequested) {
                    logger.warn("⚠️ Local release build using Android Debug fallback keystore — DO NOT publish to GitHub Releases.")
                }
            }
            enableV1Signing = false
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    defaultConfig {
        applicationId = "com.specttre404.lastxwave"
        minSdk = 35
        targetSdk = 37
        versionCode = 28
        versionName = "2.8"

        androidResources {
            localeFilters += listOf("en")
        }

        ndk {
            abiFilters += listOf("arm64-v8a")
        }

        val secretMask = listOf(0x5A, 0x3F, 0x7E, 0x1B, 0x92, 0x4C, 0xA1, 0x6D)
        fun obfuscateSecret(plainText: String): String {
            if (plainText.isEmpty()) return "new byte[] {}"
            val bytes = plainText.toByteArray(Charsets.UTF_8)
            val obfuscated = ArrayList<Byte>(bytes.size)
            for (idx in bytes.indices) {
                val b = bytes[idx]
                obfuscated.add((b.toInt() xor secretMask[idx % secretMask.size]).toByte())
            }
            return "new byte[] { " + obfuscated.joinToString(", ") { "(byte) $it" } + " }"
        }
        val maskLiteral = "new byte[] { " + secretMask.joinToString(", ") { "(byte) $it" } + " }"

        val losslessBackendUrl = resolveSecret(
            "LOSSLESS_BACKEND_URL",
            "LOSSLESS_BASE_URL",
            "BACKEND_BASE_URL"
        )
        buildConfigField("byte[]", "LOSSLESS_BACKEND_URL_BYTES", obfuscateSecret(losslessBackendUrl))

        val losslessApiKey = resolveSecret(
            "LOSSLESS_API_KEY",
            "LOSSLESS_AUTH_KEY",
            "API_AUTH_KEY"
        )
        buildConfigField("byte[]", "LOSSLESS_API_KEY_BYTES", obfuscateSecret(losslessApiKey))

        val lyricsApiKey = resolveSecret("LYRICS_API_KEY", "API_KEY", "LYRICS_AUTH_TOKEN")
        buildConfigField("byte[]", "LYRICS_API_KEY_BYTES", obfuscateSecret(lyricsApiKey))

        // Provider-module code key (AES-256, base64 of 32 bytes). Provisioned
        // per build via env / gradle property / local.properties / .env as
        // PROVIDER_MODULE_KEY — never committed. Empty = modules unloadable.
        val providerModuleKey = resolveSecret("PROVIDER_MODULE_KEY")
        buildConfigField("byte[]", "PROVIDER_MODULE_KEY_BYTES", obfuscateSecret(providerModuleKey))

        // No shared Last.fm key: bring-your-own-key model. Everyone creates
        // their own key at last.fm/api/account/create and pastes it in
        // Settings → Integrations / Scrobbling. Nothing Last.fm-related is
        // baked into the build.
        buildConfigField("byte[]", "SECRET_MASK_BYTES", maskLiteral)

        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DANDROID_STL=c++_shared",
                    // Android 15+ can boot with 16 KB memory pages; all native
                    // libraries must be built/aligned accordingly. Ignored
                    // harmlessly by NDK toolchains that predate the flag.
                    "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON",
                    "-DCMAKE_POLICY_VERSION_MINIMUM=3.5",
                )
                cppFlags += listOf("-std=c++20", "-O3", "-flto")
            }
        }
        proguardFiles()
        signingConfig = signingConfigs.getByName("release")
    }

    buildTypes {
        release {
            isDebuggable = false
            optimization {
                enable = true
            }
            signingConfig = signingConfigs.findByName("release")?.takeIf { it.storeFile?.exists() == true }
                ?: signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("devFast") {
            initWith(getByName("release"))
            isMinifyEnabled = false
            isShrinkResources = false
            optimization {
                enable = false
            }
            matchingFallbacks += listOf("release")
        }
        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
        prefab = true
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "4.1.2"
        }
    }

    packaging {
        resources {
            excludes += listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/INDEX.LIST",
                "META-INF/io.netty.versions.properties",
                "META-INF/DEPENDENCIES"
            )
        }
        jniLibs {
            useLegacyPackaging = false
        }
    }

    lint {
        checkReleaseBuilds = true
        abortOnError = false
        ignoreWarnings = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    ndkVersion = "31.0.16996043"
}

dependencies {
    // Media3 Alpha Line
    implementation(libs.androidx.media3.exoplayer)

    // Explicit Compose Canary/Alpha Overrides (Takes precedence over BOM)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.foundation)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.nav3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.browser)
    implementation(libs.haze)
    implementation(libs.haze.glass)
    implementation(libs.androidx.palette)

    // Required even in a Compose-only app: Theme.Material3.DayNight.NoActionBar
    // (used as the AndroidManifest/splash theme parent in themes.xml) is an XML
    // style resource shipped by this artifact. androidx.compose.material3 is
    // Compose-only Kotlin and contributes no AAPT-resolvable style/ resources,
    // so without this dependency that parent can never be found by the linker.
    implementation(libs.material)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.lifecycle.viewmodel.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)

    implementation(libs.room.runtime)
    implementation(libs.sqlite.bundled)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.tink.android)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil.network.httpengine)
    implementation(libs.lyrics.ui)
    implementation(libs.lyrics.core)
    // Installs the baseline profiles bundled inside Compose (and other
    // androidx) AARs so hot UI paths are AOT-compiled on device instead of
    // running through JIT on first use — a large, zero-code smoothness win
    // for scrolling and animations in release builds.
    implementation(libs.androidx.profileinstaller)

    // Native in-app audio playback, background service, system media
    // controls, Bluetooth/headset controls and a MediaController-backed UI.
    implementation(libs.media3.hls)
    // Segmented provider-module path: DASH chunk source + CDM decryption.
    implementation(libs.media3.dash)
    // MediaBrowserServiceCompat/MediaSessionCompat bridge used by Android
    // Auto to browse the LastWave library and control the same player.
    implementation("androidx.media:media:1.8.0")

    // Provider-module QuickJS runtime (pinned to the cached 1.0.12 line).
    implementation("io.github.dokar3:quickjs-kt-android:1.0.18")

    // GPLv3 Media3-matched FFmpeg software decoder (distribution must comply).
    // The renderer factory prefers FFmpeg for every codec it supports so all
    // devices decode through one deterministic, OEM-bug-free path; platform
    // decoders remain as automatic fallbacks.
    implementation("org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1")

    // Low-latency native output. Version 1.10 remains API-compatible with the
    // requested Oboe 1.8+ baseline and exposes its CMake target through Prefab.
    implementation(libs.oboe)

    // Metadata/search remains local InnerTube/NewPipe functionality; playback
    // resolves through InnerTubeX first and retains NewPipe as a fallback.
    implementation(libs.newpipe.extractor)

    // InnerTubeX is invoked through the compatibility adapter because its
    // current release is built with a newer Kotlin metadata version than the
    // app. Runtime-only keeps the app compiler on its existing Kotlin line.
    runtimeOnly(libs.innertubex)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)

    // Debug-only LeakCanary memory leak detector
    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")

    // Unit Testing & Architecture Guardrail dependencies
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.google.truth:truth:1.4.5")
    testImplementation("org.robolectric:robolectric:4.19-beta-1")
    testImplementation("io.mockk:mockk:1.14.12")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("app.cash.turbine:turbine:1.2.1")
    testImplementation(libs.sqlite.bundled)
    testImplementation("org.xerial:sqlite-jdbc:3.49.1.0")
    testImplementation(libs.ktor.mock)
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        optIn.add("androidx.compose.foundation.ExperimentalFoundationApi")
        optIn.add("kotlin.RequiresOptIn")
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
        optIn.add("androidx.compose.animation.ExperimentalSharedTransitionApi")
        freeCompilerArgs.addAll(listOf("-P", "plugin:androidx.compose.compiler.plugins.kotlin:stabilityConfigurationPath=" + project.file("compose_compiler_config.conf").absolutePath))
    }
}

// Pinned quickjs-kt line (1.0.18 compiles with 16 KB ELF page alignment on libquickjs.so).
configurations.all {
    resolutionStrategy {
        eachDependency {
            if (requested.group == "org.jetbrains.kotlin") {
                useVersion(libs.versions.kotlin.get())
            }
            if (requested.group == "io.github.dokar3" && requested.name.startsWith("quickjs-kt")) {
                useVersion("1.0.18")
            }
            if (requested.group == "com.squareup.okio") {
                useVersion(libs.versions.okio.get())
            }
            if (requested.group == "androidx.mediarouter" && requested.name == "mediarouter") {
                useVersion(libs.versions.mediarouter.get())
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

tasks.withType<Test> {
    maxHeapSize = "2048m"
}



