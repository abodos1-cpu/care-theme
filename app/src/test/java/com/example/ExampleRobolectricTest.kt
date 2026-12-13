package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.isSafeAudioStreamUrl
import com.example.data.audio.isSafeLocalAudioUri
import com.example.data.update.ApkInstallStatusBus
import com.example.data.update.ApkInstallStatusReceiver
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateInstaller
import com.example.data.update.UpdateCheckState
import com.example.ui.components.isAllowedWebMapNavigation
import com.example.ui.components.isAllowedWebMapOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("car-launcher", appName)
    }

    @Test
    fun appUpdateReleaseJsonParsingWorks() {
        val newerReleaseJson = """
            {
              "tag_name": "v3.3-b16",
              "html_url": "https://github.com/abodos1-cpu/care-theme/releases/tag/v3.3-b16",
              "body": "تحديث جديد",
              "assets": [
                {
                  "name": "car-launcher.apk",
                  "browser_download_url": "https://github.com/abodos1-cpu/care-theme/releases/download/v3.3-b16/car-launcher.apk"
                }
              ]
            }
        """.trimIndent()
        val updateAvailable = AppUpdateChecker.parseReleaseJson(newerReleaseJson, "3.3", 15)
        assertTrue(updateAvailable is UpdateCheckState.UpdateAvailable)
        val avail = updateAvailable as UpdateCheckState.UpdateAvailable
        assertEquals(16, avail.latestVersionCode)
        assertEquals(
            "https://github.com/abodos1-cpu/care-theme/releases/download/v3.3-b16/car-launcher.apk",
            avail.apkDownloadUrl
        )

        val sameReleaseJson = """
            {
              "tag_name": "v3.3-b15",
              "html_url": "https://github.com/abodos1-cpu/care-theme/releases/tag/v3.3-b15",
              "assets": []
            }
        """.trimIndent()
        val upToDate = AppUpdateChecker.parseReleaseJson(sameReleaseJson, "3.3", 15)
        assertTrue(upToDate is UpdateCheckState.UpToDate)
    }

    @Test
    fun apkFileProviderUriAndInstallStatusReceiverWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val updatesDir = java.io.File(context.filesDir, "updates").apply { mkdirs() }
        val dummyApk = java.io.File(updatesDir, "car-launcher.apk").apply {
            writeText("PK\u0003\u0004dummy-apk")
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            dummyApk
        )
        assertTrue(uri.toString().contains("apk_files/car-launcher.apk"))

        val receiver = com.example.data.update.ApkInstallStatusReceiver()
        val testIntent = android.content.Intent("${context.packageName}.ACTION_APK_INSTALL_STATUS").apply {
            putExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, android.content.pm.PackageInstaller.STATUS_SUCCESS)
        }
        receiver.onReceive(context, testIntent)
        val emitted = com.example.data.update.ApkInstallStatusBus.events.replayCache.lastOrNull()
        assertEquals(
            android.content.pm.PackageInstaller.STATUS_SUCCESS,
            emitted?.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, -1)
        )

        // Spoofed/mismatched action broadcast must be ignored
        val spoofIntent = Intent("com.evil.SPOOFED_ACTION").apply {
            putExtra("spoof_marker", "untrusted_payload")
        }
        receiver.onReceive(context, spoofIntent)
        assertTrue(
            ApkInstallStatusBus.events.replayCache.none {
                it.getStringExtra("spoof_marker") == "untrusted_payload"
            }
        )
    }

    @Test
    fun webMapConfinementAudioSchemesAndInstallerFileGuardsWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // WebView origin and navigation confinement
        assertTrue(isAllowedWebMapOrigin("https://localhost"))
        assertTrue(isAllowedWebMapOrigin("https://localhost/"))
        assertFalse(isAllowedWebMapOrigin("http://localhost"))
        assertFalse(isAllowedWebMapOrigin("https://localhost:8080"))
        assertFalse(isAllowedWebMapOrigin("https://evil.com"))
        assertFalse(isAllowedWebMapOrigin("file:///"))

        assertTrue(isAllowedWebMapNavigation(Uri.parse("https://localhost/index.html")))
        assertFalse(isAllowedWebMapNavigation(Uri.parse("https://evil.example/phish")))
        assertFalse(isAllowedWebMapNavigation(Uri.parse("file:///etc/passwd")))
        assertFalse(isAllowedWebMapNavigation(Uri.parse("javascript:alert(1)")))

        // Audio HTTPS & URI scheme validation
        assertTrue(isSafeAudioStreamUrl("https://backup.qurango.net/radio/makkah"))
        assertFalse(isSafeAudioStreamUrl("http://insecure.example/stream.mp3"))
        assertFalse(isSafeAudioStreamUrl("file:///sdcard/evil.mp3"))
        assertFalse(isSafeAudioStreamUrl("https://example.com/a b.mp3"))

        assertTrue(isSafeLocalAudioUri(Uri.parse("content://media/external/audio/media/42")))
        assertTrue(isSafeLocalAudioUri(Uri.parse("android.resource://com.example/raw/bell")))
        assertFalse(isSafeLocalAudioUri(Uri.parse("file:///data/data/com.example/files/secret")))
        assertFalse(isSafeLocalAudioUri(Uri.parse("http://example.com/audio.mp3")))

        // APK filename sanitization & file:// prompt intent rejection
        assertEquals("car-launcher-v3.4.apk", AppUpdateInstaller.sanitizeExportFileName("../../car-launcher-v3.4"))
        assertEquals("update_1.apk", AppUpdateInstaller.sanitizeExportFileName("../evil dir/update?1.apk"))

        val unsafePrompt = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("file:///sdcard/Download/fake.apk"), AppUpdateInstaller.APK_MIME_TYPE)
        }
        assertFalse(AppUpdateInstaller.isSafePackageInstallerPromptIntent(context, unsafePrompt))
    }
}
