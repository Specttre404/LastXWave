package com.specttre404.lastxwave

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.SystemClock
import com.specttre404.lastxwave.debug.PressKitSeedBridge
import java.io.File
import java.io.FileOutputStream

/**
 * Zero-dependency Android framework [Instrumentation] press-kit harvester.
 * Compiles cleanly with zero edits to `app/build.gradle.kts` and drives
 * [MainActivity] strictly via the debug-only [PressKitSeedBridge] scene hook.
 *
 * Invoke via:
 *  - `adb shell am instrument -w -e mode shots com.specttre404.lastxwave.test/com.specttre404.lastxwave.PressKitCaptureTest`
 *  - `adb shell am instrument -w -e mode venom com.specttre404.lastxwave.test/com.specttre404.lastxwave.PressKitCaptureTest`
 */
class PressKitCaptureTest : Instrumentation() {

    private var launchArgs: Bundle = Bundle()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        launchArgs = arguments ?: Bundle()
        start()
    }

    override fun onStart() {
        val result = Bundle()
        try {
            val mode = launchArgs.getString("mode") ?: "shots"
            when (mode.lowercase()) {
                "venom" -> recordVenomSymbioteFlip()
                else -> captureFiveUniversalShots()
            }
            result.putString("stream", "OK mode=$mode\n")
            finish(Activity.RESULT_OK, result)
        } catch (t: Throwable) {
            result.putString("stream", "FAIL ${t::class.java.simpleName}: ${t.message}\n")
            finish(Activity.RESULT_CANCELED, result)
        }
    }

    fun captureFiveUniversalShots() {
        val outDir = File(targetContext.filesDir, "presskit").apply { mkdirs() }
        val scenes = listOf(
            "shot1" to "1.png",
            "shot2" to "2.png",
            "shot3" to "3.png",
            "shot4" to "4.png",
            "shot5" to "5.png",
        )
        var activity = launchScene("shot1")
        SystemClock.sleep(2_200L)

        scenes.forEachIndexed { idx, (sceneKey, fileName) ->
            if (idx > 0) {
                dispatchScene(activity, sceneKey)
                // Allow real Haze 2.3.0 GPU blur & theme switch (shot4 Light Crystal) to settle.
                SystemClock.sleep(if (sceneKey == "shot4") 2_200L else 1_200L)
            }
            waitForIdleSync()
            SystemClock.sleep(400L)
            val shot = uiAutomation.takeScreenshot()
                ?: error("uiAutomation.takeScreenshot() returned null for $sceneKey")
            val dest = File(outDir, fileName)
            FileOutputStream(dest).use { out ->
                check(shot.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    "PNG compression failed for $fileName"
                }
            }
            shot.recycle()
            check(dest.exists() && dest.length() > 10_000L) {
                "Captured PNG too small for $fileName (${dest.length()} bytes)"
            }
        }
        activity.finish()
    }

    fun recordVenomSymbioteFlip() {
        val activity = launchScene("shot1")
        SystemClock.sleep(1_200L)
        waitForIdleSync()
        SystemClock.sleep(500L)

        // Trigger real outward Venom Symbiote Dark Prism -> Light Crystal morph.
        dispatchScene(activity, "venom_to_light")
        SystemClock.sleep(2_200L)

        // Trigger return outward Venom Symbiote Light Crystal -> Dark Prism morph.
        dispatchScene(activity, "venom_to_dark")
        SystemClock.sleep(1_800L)
        activity.finish()
    }

    private fun launchScene(sceneKey: String): Activity {
        val intent = Intent(targetContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(PressKitSeedBridge.EXTRA_SEED_ENABLED, true)
            putExtra(PressKitSeedBridge.EXTRA_SCENE, sceneKey)
        }
        return startActivitySync(intent)
    }

    private fun dispatchScene(activity: Activity, sceneKey: String) {
        val intent = Intent(targetContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(PressKitSeedBridge.EXTRA_SEED_ENABLED, true)
            putExtra(PressKitSeedBridge.EXTRA_SCENE, sceneKey)
        }
        runOnMainSync {
            PressKitSeedBridge.onLaunchIntent(activity, intent)
        }
    }
}
