package com.laxmikantsah.arrowescape

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Static verification tests ensuring forward-compatibility guarantees:
 * 1. No Kotlin source file or composable calls Android platform APIs introduced above API 30
 *    without a Build.VERSION.SDK_INT guard.
 * 2. Manifest, permissions, and drawable resources follow forward-compatibility and vector-only rules.
 */
class ApiGuardVerificationTest {

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/src/main").exists()) cwd else cwd.parentFile
    }

    @Test
    fun `no composable or source file references API above 30 without SDK_INT guard`() {
        val root = resolveProjectRoot()
        val srcRoot = File(root, "app/src/main/java")
        assertTrue("Main source directory must exist", srcRoot.exists())

        val postApi30Symbols = listOf(
            "Build.VERSION_CODES.S",
            "Build.VERSION_CODES.S_V2",
            "Build.VERSION_CODES.TIRAMISU",
            "Build.VERSION_CODES.UPSIDE_DOWN_CAKE",
            "Build.VERSION_CODES.VANILLA_ICE_CREAM",
            "OnBackInvokedCallback",
            "OnBackInvokedDispatcher",
            "VibratorManager",
            "RenderEffect",
            "setOnExitAnimationListener",
            "SplashScreenView",
            "isAtLeastT",
            "isAtLeastU",
            "isAtLeastV"
        )

        val kotlinFiles = srcRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("Expected Kotlin source files", kotlinFiles.isNotEmpty())

        for (file in kotlinFiles) {
            val content = file.readText()
            val isComposableFile = "@Composable" in content

            assertFalse(
                "${file.name} must not suppress NewApi lint checks",
                "@SuppressLint(\"NewApi\")" in content
            )
            assertFalse(
                "${file.name} must not use deprecated startActivityForResult/onActivityResult",
                "startActivityForResult" in content || "onActivityResult" in content
            )
            assertFalse(
                "${file.name} must not hardcode targetSdk behavior",
                "targetSdk" in content
            )

            for (symbol in postApi30Symbols) {
                if (symbol in content) {
                    assertTrue(
                        "File ${file.name} (composable=$isComposableFile) references $symbol without a Build.VERSION.SDK_INT guard",
                        "Build.VERSION.SDK_INT" in content
                    )
                }
            }
        }
    }

    @Test
    fun `manifest and drawable resources comply with forward compatibility rules`() {
        val root = resolveProjectRoot()
        val manifestFile = File(root, "app/src/main/AndroidManifest.xml")
        assertTrue(manifestFile.exists())
        val manifest = manifestFile.readText()

        assertTrue(
            "Manifest must enable predictive back",
            "android:enableOnBackInvokedCallback=\"true\"" in manifest
        )
        assertTrue(
            "Manifest must declare VIBRATE permission",
            "android.permission.VIBRATE" in manifest
        )
        assertTrue(
            "Manifest must declare INTERNET permission for AdMob banner ads",
            "android.permission.INTERNET" in manifest
        )
        assertTrue(
            "Manifest must declare ACCESS_NETWORK_STATE permission for AdMob banner ads",
            "android.permission.ACCESS_NETWORK_STATE" in manifest
        )
        assertFalse(
            "Manifest must not declare storage permissions",
            "EXTERNAL_STORAGE" in manifest || "READ_MEDIA_" in manifest
        )
        assertFalse(
            "Manifest must not lock orientation or disable resizeability",
            "screenOrientation" in manifest || "resizeableActivity=\"false\"" in manifest
        )
        assertFalse(
            "Manifest must not use fitsSystemWindows",
            "fitsSystemWindows" in manifest
        )

        val resRoot = File(root, "app/src/main/res")
        val allowedLauncherRasterNames = setOf(
            "ic_launcher_art.png",
            "ic_launcher.png",
            "ic_launcher_round.png"
        )
        val unexpectedRasterResFiles = resRoot.walkTopDown()
            .filter {
                it.isFile &&
                    it.extension.lowercase() in setOf("png", "jpg", "jpeg") &&
                    it.name !in allowedLauncherRasterNames
            }
            .toList()
        assertTrue(
            "Non-launcher resources must be vector/XML, found: ${unexpectedRasterResFiles.map { it.relativeTo(resRoot).path }}",
            unexpectedRasterResFiles.isEmpty()
        )
    }
}
