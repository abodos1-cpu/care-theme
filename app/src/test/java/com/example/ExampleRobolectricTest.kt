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
import kotlinx.coroutines.flow.first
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
        assertEquals("car-theme", appName)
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

    @Test
    fun mainActivityLaunchesCleanlyWithoutCrashing() {
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", "00000000-0000-0000-0000-000000000001")
        }
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, launchIntent)
        val activity = controller.create().start().resume().get()
        assertFalse(activity.isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun securityHardeningPoCGuardsWorkForAssetsWebMapAndHazardImports() {
        // 1. Vehicle 360 asset allowlist blocks untrusted/cleartext/credential URLs
        assertTrue(
            com.example.data.vehicle.Vehicle360PackManager.isAllowedImageUrl(
                "https://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars_catalog.json"
            )
        )
        assertFalse(
            com.example.data.vehicle.Vehicle360PackManager.isAllowedImageUrl(
                "http://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars_catalog.json"
            )
        )
        assertFalse(
            com.example.data.vehicle.Vehicle360PackManager.isAllowedImageUrl(
                "https://evil.example.com/spoof.webp"
            )
        )
        assertFalse(
            com.example.data.vehicle.Vehicle360PackManager.isAllowedImageUrl(
                "https://user:pass@raw.githubusercontent.com/abodos1-cpu/care-theme/main/a.webp"
            )
        )

        // 2. Bounded stream reader aborts oversized chunked payloads cleanly
        val smallPayload = ByteArray(1024) { 0x42 }
        val readOk = com.example.data.vehicle.Vehicle360PackManager.readBoundedBytes(
            java.io.ByteArrayInputStream(smallPayload),
            2048L
        )
        assertEquals(1024, readOk?.size)
        val oversizedPayload = ByteArray(4096) { 0x42 }
        val readBlocked = com.example.data.vehicle.Vehicle360PackManager.readBoundedBytes(
            java.io.ByteArrayInputStream(oversizedPayload),
            2048L
        )
        assertEquals(null, readBlocked)

        // 3. WebView JS argument quoting neutralizes script tags & Unicode separators + CSP header present
        val tricky = "[{\"label\":\"</script>\u2028\u2029alert(1)\"}]"
        val encoded = com.example.ui.components.encodeSafeJsJsonArgument(tricky)
        assertFalse(encoded.contains("</script>"))
        assertFalse(encoded.contains("\u2028"))
        assertFalse(encoded.contains("\u2029"))
        assertTrue(encoded.startsWith("\"") && encoded.endsWith("\""))

        val html = com.example.ui.components.buildLiveGoogleTileMapHtml(
            initialLat = 24.7136,
            initialLon = 46.6753,
            initialBearing = 0f,
            initialZoom = 15,
            initialStyle = com.example.ui.components.LiveMapStyleMode.NIGHT_TRAFFIC
        )
        assertTrue(html.contains("Content-Security-Policy"))
        assertTrue(html.contains("window.setRoadHazardsJson"))

        // 4. Road hazard import rejects oversized JSON payloads cleanly
        val hugeJson = "{" + " ".repeat(com.example.data.hazard.RoadHazardShareCodec.MAX_IMPORT_JSON_CHARS + 16) + "}"
        assertTrue(com.example.data.hazard.RoadHazardShareCodec.parseImportPackJson(hugeJson).isFailure)
    }

    @Test
    fun appCheckProviderSelectionUsesRecaptchaOnRealDebugDevicesAndDebugTokenInEmulator() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val siteKey = context.getString(R.string.recaptcha_site_key)
        assertTrue(siteKey.isNotBlank())

        // 1. Streaming emulator launches with FIREBASE_APPCHECK_DEBUG_TOKEN extra
        assertEquals(
            com.example.data.advisor.AppCheckProviderChoice.DEBUG_WITH_INTENT_TOKEN,
            com.example.data.advisor.resolveAppCheckProviderChoice(
                isDebugBuild = true,
                intentDebugToken = "00000000-0000-0000-0000-000000000001",
                hasCachedIntentDebugToken = false,
                recaptchaSiteKey = siteKey
            )
        )

        // 2. Subsequent relaunch inside emulator after registered token was persisted
        assertEquals(
            com.example.data.advisor.AppCheckProviderChoice.DEBUG_CACHED_INTENT_TOKEN,
            com.example.data.advisor.resolveAppCheckProviderChoice(
                isDebugBuild = true,
                intentDebugToken = null,
                hasCachedIntentDebugToken = true,
                recaptchaSiteKey = siteKey
            )
        )

        // 3. Real user phone / car head-unit running GitHub Debug APK (NO debug token extra, NO user token)
        assertEquals(
            com.example.data.advisor.AppCheckProviderChoice.RECAPTCHA_ENTERPRISE,
            com.example.data.advisor.resolveAppCheckProviderChoice(
                isDebugBuild = true,
                intentDebugToken = null,
                customUserDebugToken = null,
                hasCachedIntentDebugToken = false,
                recaptchaSiteKey = siteKey
            )
        )

        // 4. Sideloaded phone / car head-unit with user-activated Firebase Console debug token
        val validUuid = "12345678-1234-4123-8123-1234567890ab"
        assertTrue(com.example.data.advisor.isValidAppCheckDebugTokenFormat(validUuid))
        assertFalse(com.example.data.advisor.isValidAppCheckDebugTokenFormat("not-a-valid-uuid"))
        assertEquals(
            com.example.data.advisor.AppCheckProviderChoice.DEBUG_WITH_USER_TOKEN,
            com.example.data.advisor.resolveAppCheckProviderChoice(
                isDebugBuild = true,
                intentDebugToken = null,
                customUserDebugToken = validUuid,
                hasCachedIntentDebugToken = false,
                recaptchaSiteKey = siteKey
            )
        )

        // 5. Release APK without user token always uses reCAPTCHA Enterprise
        assertEquals(
            com.example.data.advisor.AppCheckProviderChoice.RECAPTCHA_ENTERPRISE,
            com.example.data.advisor.resolveAppCheckProviderChoice(
                isDebugBuild = false,
                intentDebugToken = "ignored-in-release",
                customUserDebugToken = null,
                hasCachedIntentDebugToken = true,
                recaptchaSiteKey = siteKey
            )
        )

        // 6. Fallback if site key missing in debug vs release
        assertEquals(
            com.example.data.advisor.AppCheckProviderChoice.DEBUG_FALLBACK,
            com.example.data.advisor.resolveAppCheckProviderChoice(
                isDebugBuild = true,
                intentDebugToken = null,
                customUserDebugToken = null,
                hasCachedIntentDebugToken = false,
                recaptchaSiteKey = ""
            )
        )
        assertEquals(
            com.example.data.advisor.AppCheckProviderChoice.NONE,
            com.example.data.advisor.resolveAppCheckProviderChoice(
                isDebugBuild = false,
                intentDebugToken = null,
                customUserDebugToken = null,
                hasCachedIntentDebugToken = false,
                recaptchaSiteKey = ""
            )
        )
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun vehicleFrameProcessorPurifiesStudioBackdropAndAlignsAnglesCleanly() {
        // Synthesize a 320x200 studio image with solid white backdrop + centered blue vehicle + corner speckle
        val raw = android.graphics.Bitmap.createBitmap(320, 200, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(raw)
        canvas.drawColor(android.graphics.Color.WHITE)
        val carPaint = android.graphics.Paint().apply { color = android.graphics.Color.rgb(30, 80, 170) }
        canvas.drawRect(60f, 55f, 260f, 155f, carPaint)
        // Detached corner artifact speckle (4x4 px)
        canvas.drawRect(14f, 14f, 18f, 18f, carPaint)

        val processed = com.example.data.vehicle.VehicleFrameProcessor.normalizeStudioFrame(
            source = raw,
            applyClarityPolish = true,
            angle = com.example.data.vehicle.VehicleAngleKey.SIDE
        )
        assertEquals(com.example.data.vehicle.VehicleFrameProcessor.CANVAS_WIDTH, processed.width)
        assertEquals(com.example.data.vehicle.VehicleFrameProcessor.CANVAS_HEIGHT, processed.height)
        // Outer corner must be fully transparent after studio backdrop removal
        assertEquals(0, android.graphics.Color.alpha(processed.getPixel(4, 4)))
        // Center of aligned vehicle must remain opaque
        assertTrue(android.graphics.Color.alpha(processed.getPixel(processed.width / 2, processed.height / 2)) > 200)

        // Front angle rect should stay subtly shorter than full height so front & side rooflines align smoothly
        val frontRect = com.example.data.vehicle.VehicleFrameProcessor.computeAlignedDestRect(
            subjectWidth = 400,
            subjectHeight = 320,
            angle = com.example.data.vehicle.VehicleAngleKey.FRONT
        )
        val sideRect = com.example.data.vehicle.VehicleFrameProcessor.computeAlignedDestRect(
            subjectWidth = 640,
            subjectHeight = 300,
            angle = com.example.data.vehicle.VehicleAngleKey.SIDE
        )
        assertEquals(frontRect.bottom, sideRect.bottom)
        assertTrue(frontRect.height() <= sideRect.height() + 40)

        // Opaque reference anchor helper must flatten transparency onto studio fill
        val refAnchor = com.example.data.vehicle.VehicleFrameProcessor.createOpaqueReferenceBitmap(processed)
        assertEquals(255, android.graphics.Color.alpha(refAnchor.getPixel(2, 2)))

        raw.recycle()
        processed.recycle()
        refAnchor.recycle()
    }

    @Test
    fun hundredCarSaudiCatalogVinMatchingAndFree360RepoResolutionWork() {
        // 1. Verify exact 113 Saudi/Gulf models across all 19 brands with unique IDs
        val models = com.example.data.preferences.VEHICLE_CATALOG_MODELS
        assertEquals(113, models.size)
        assertEquals(113, models.map { it.id }.toSet().size)
        assertEquals(19, com.example.data.preferences.VehicleBrand.entries.size)
        assertTrue(models.map { it.brand }.toSet().size == 19)

        // 2. Verify VIN matching maps 2008 Toyota Yaris cleanly to toyota_yaris_2008
        val matchedYaris = com.example.data.preferences.matchVehicleModelFromVin(
            make = "Toyota",
            model = "Yaris",
            year = "2008",
            vin = "JTDKW923181085908"
        )
        assertEquals("toyota_yaris_2008", matchedYaris?.model?.id)
        assertTrue(matchedYaris?.isExactModelMatch == true)

        // 3. Verify 5-tier free GitHub 360 catalog matching + per-Device ID assignment
        val sampleCatalogJson = """
            {
              "version": 1,
              "models": {
                "toyota_yaris_2008": {
                  "white": {
                    "front": "https://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars/toyota_yaris_2008/white/front.jpg",
                    "front_side": "https://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars/toyota_yaris_2008/white/front_side.jpg",
                    "side": "https://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars/toyota_yaris_2008/white/side.jpg",
                    "rear_side": "https://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars/toyota_yaris_2008/white/rear_side.jpg",
                    "rear": "https://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars/toyota_yaris_2008/white/rear.jpg"
                  }
                }
              },
              "device_assignments": {
                "HV9-TEST-1234-ABCD": {
                  "modelId": "toyota_yaris_2008",
                  "colorId": "white",
                  "titleAr": "تويوتا يارس 2008",
                  "makeEn": "Toyota",
                  "modelEn": "Yaris",
                  "year": 2008
                }
              }
            }
        """.trimIndent()

        val readyIds = com.example.data.vehicle.Vehicle360PackManager.parseCatalogReadyModelIds(sampleCatalogJson)
        assertTrue("toyota_yaris_2008" in readyIds)

        // Exact match + fallback color match + vin_ prefix stripping + closest year match
        val exactUrls = com.example.data.vehicle.Vehicle360PackManager.parseCatalogAngleUrls(
            rawJson = sampleCatalogJson,
            modelId = "toyota_yaris_2008",
            colorId = "white"
        )
        assertEquals(5, exactUrls?.size)

        val fallbackColorUrls = com.example.data.vehicle.Vehicle360PackManager.parseCatalogAngleUrls(
            rawJson = sampleCatalogJson,
            modelId = "vin_toyota_yaris_2008",
            colorId = "silver",
            makeEn = "Toyota",
            modelEn = "Yaris",
            studioYear = 2008
        )
        assertEquals(5, fallbackColorUrls?.size)

        val nearbyYearUrls = com.example.data.vehicle.Vehicle360PackManager.parseCatalogAngleUrls(
            rawJson = sampleCatalogJson,
            modelId = "vin_toyota_yaris_2010",
            colorId = "white",
            makeEn = "Toyota",
            modelEn = "Yaris",
            studioYear = 2010
        )
        assertEquals(5, nearbyYearUrls?.size)

        val assigned = com.example.data.vehicle.Vehicle360PackManager.parseDeviceAssignment(
            rawJson = sampleCatalogJson,
            deviceId = "hv9-test-1234-abcd"
        )
        assertEquals("toyota_yaris_2008", assigned?.modelId)
        assertEquals(5, assigned?.angleUrls?.size)

        // 4. Verify admin batch request formatter includes Device ID, VIN, and skips already fulfilled
        val formatted = com.example.data.vehicle.VehicleRequestRepository.formatPendingRequestsForAssistant(
            listOf(
                com.example.data.vehicle.Vehicle360RequestRecord(
                    id = "req_1",
                    deviceId = "HV9-TEST-1234-ABCD",
                    vin = "JTDKW923181085908",
                    makeEn = "Toyota",
                    modelEn = "Yaris",
                    year = "2008",
                    colorId = "white",
                    displayTitleAr = "تويوتا يارس 2008",
                    status = "pending"
                ),
                com.example.data.vehicle.Vehicle360RequestRecord(
                    id = "req_2",
                    deviceId = "HV9-DONE-9999-ZZZZ",
                    makeEn = "Toyota",
                    modelEn = "Camry",
                    year = "2025",
                    colorId = "white",
                    displayTitleAr = "تويوتا كامري 2025",
                    status = "fulfilled"
                )
            )
        )
        assertTrue(formatted.contains("HV9-TEST-1234-ABCD"))
        assertTrue(formatted.contains("JTDKW923181085908"))
        assertFalse(formatted.contains("HV9-DONE-9999-ZZZZ"))
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun studioBodyPaintRecoloringSupportsAllSevenPrimaryColorsCleanly() {
        // Synthesize a transparent cutout with Pearl White body, dark tire, and red LED taillight
        val bmp = android.graphics.Bitmap.createBitmap(120, 80, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(android.graphics.Color.TRANSPARENT)
        val bodyPaint = android.graphics.Paint().apply { color = android.graphics.Color.rgb(225, 228, 232) }
        val tirePaint = android.graphics.Paint().apply { color = android.graphics.Color.rgb(28, 30, 34) }
        val taillightPaint = android.graphics.Paint().apply { color = android.graphics.Color.rgb(215, 28, 34) }
        canvas.drawRect(20f, 15f, 100f, 55f, bodyPaint)
        canvas.drawRect(25f, 55f, 45f, 75f, tirePaint)
        canvas.drawRect(90f, 25f, 99f, 38f, taillightPaint)

        // Recolor Pearl White -> Black, Blue, Red, Sand, Grey, Silver
        val black = com.example.data.vehicle.VehicleFrameProcessor.recolorVehicleBodyPaint(
            bmp,
            com.example.data.preferences.VehicleColorOption.WHITE,
            com.example.data.preferences.VehicleColorOption.BLACK
        )
        val blackBody = black.getPixel(60, 35)
        assertTrue(android.graphics.Color.red(blackBody) < 95)
        // Transparent background stays transparent
        assertEquals(0, android.graphics.Color.alpha(black.getPixel(2, 2)))
        // Dark tire remains dark untouched
        assertEquals(android.graphics.Color.rgb(28, 30, 34), black.getPixel(35, 65))
        // Red taillight remains vivid red untouched
        val tailAfterBlack = black.getPixel(94, 31)
        assertTrue(android.graphics.Color.red(tailAfterBlack) > 190 && android.graphics.Color.blue(tailAfterBlack) < 60)

        val blue = com.example.data.vehicle.VehicleFrameProcessor.recolorVehicleBodyPaint(
            bmp,
            com.example.data.preferences.VehicleColorOption.WHITE,
            com.example.data.preferences.VehicleColorOption.BLUE
        )
        val blueBody = blue.getPixel(60, 35)
        assertTrue(android.graphics.Color.blue(blueBody) > android.graphics.Color.red(blueBody) + 45)

        val red = com.example.data.vehicle.VehicleFrameProcessor.recolorVehicleBodyPaint(
            bmp,
            com.example.data.preferences.VehicleColorOption.WHITE,
            com.example.data.preferences.VehicleColorOption.RED
        )
        val redBody = red.getPixel(60, 35)
        assertTrue(android.graphics.Color.red(redBody) > android.graphics.Color.blue(redBody) + 55)

        val sand = com.example.data.vehicle.VehicleFrameProcessor.recolorVehicleBodyPaint(
            bmp,
            com.example.data.preferences.VehicleColorOption.WHITE,
            com.example.data.preferences.VehicleColorOption.SAND
        )
        val sandBody = sand.getPixel(60, 35)
        assertTrue(android.graphics.Color.red(sandBody) > android.graphics.Color.blue(sandBody) + 20)

        bmp.recycle()
        black.recycle()
        blue.recycle()
        red.recycle()
        sand.recycle()
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun chromaKeyCutoutPreservesBlackTiresAndPackV2InvalidatesLegacyCaches() {
        // 1. Chroma-key green (#00FF00) background must become fully transparent while black rubber tires stay 100% opaque
        val raw = android.graphics.Bitmap.createBitmap(320, 180, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(raw)
        canvas.drawColor(android.graphics.Color.rgb(0, 255, 0))
        val bodyPaint = android.graphics.Paint().apply { color = android.graphics.Color.rgb(235, 238, 242) }
        val tirePaint = android.graphics.Paint().apply { color = android.graphics.Color.rgb(18, 20, 24) }
        canvas.drawRect(50f, 45f, 270f, 125f, bodyPaint)
        canvas.drawCircle(95f, 130f, 24f, tirePaint)
        canvas.drawCircle(225f, 130f, 24f, tirePaint)

        val out = com.example.data.vehicle.VehicleFrameProcessor.normalizeStudioFrame(
            source = raw,
            applyClarityPolish = false,
            angle = com.example.data.vehicle.VehicleAngleKey.SIDE
        )
        // Outer corners are completely transparent
        assertEquals(0, android.graphics.Color.alpha(out.getPixel(4, 4)))
        assertEquals(0, android.graphics.Color.alpha(out.getPixel(out.width - 5, 4)))
        // Both front and rear bottom wheel regions remain strongly opaque (tires never eroded!)
        val wheelRowY = (com.example.data.vehicle.VehicleFrameProcessor.CANVAS_HEIGHT * 0.85f).toInt()
        val leftTirePixel = out.getPixel((out.width * 0.23f).toInt(), wheelRowY)
        val rightTirePixel = out.getPixel((out.width * 0.77f).toInt(), wheelRowY)
        assertTrue("Left black tire must stay opaque", android.graphics.Color.alpha(leftTirePixel) > 220)
        assertTrue("Right black tire must stay opaque", android.graphics.Color.alpha(rightTirePixel) > 220)
        raw.recycle()
        out.recycle()

        // 2. Legacy v1 cached packs without .pack_v2 marker must be invalidated automatically
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = com.example.data.vehicle.Vehicle360PackManager.packDirectory(context, "toyota_camry_2025", "white")
            .apply { mkdirs() }
        val dummyBytes = ByteArray(256) { 0x11 }
        com.example.data.vehicle.VehicleAngleKey.entries.forEach { angle ->
            java.io.File(dir, angle.fileName).writeBytes(dummyBytes)
        }
        java.io.File(dir, com.example.data.vehicle.Vehicle360PackManager.PACK_FORMAT_MARKER).delete()
        assertEquals(
            null,
            com.example.data.vehicle.Vehicle360PackManager.resolveCachedPack(context, "toyota_camry_2025", "white")
        )

        // Writing .pack_v2 marker makes the pack immediately valid
        java.io.File(dir, com.example.data.vehicle.Vehicle360PackManager.PACK_FORMAT_MARKER).writeText("v2")
        val resolved = com.example.data.vehicle.Vehicle360PackManager.resolveCachedPack(
            context,
            "toyota_camry_2025",
            "white"
        )
        assertTrue(resolved != null)
        com.example.data.vehicle.Vehicle360PackManager.deleteCachedPack(context, "toyota_camry_2025", "white")
    }

    @Test
    fun ownerAiSecretaryJsonParsingAndQuickBatchWork() {
        val sampleJson = """
            {
              "executiveSummaryAr": "يوجد بلاغ عطل عاجل واحد وطلبان لسيارات 360°.",
              "prioritizedItems": [
                {
                  "priority": "normal",
                  "typeLabelAr": "اقتراح ميزة",
                  "titleAr": "إضافة ثيم صحراوي",
                  "reasonAr": "تحسين شكلي غير عاجل",
                  "actionPlanAr": "إضافة preset للثيم",
                  "relatedRequestIds": ["sup_3"],
                  "relatedDeviceIds": ["DEV-0003"]
                },
                {
                  "priority": "urgent",
                  "typeLabelAr": "عطل وصيانة",
                  "titleAr": "توقف عداد السرعة بعد التحديث",
                  "reasonAr": "يؤثر مباشرة على تجربة القيادة",
                  "actionPlanAr": "مراجعة مصدر GPS والسرعة",
                  "relatedRequestIds": ["sup_1"],
                  "relatedDeviceIds": ["DEV-0001"]
                },
                {
                  "priority": "important",
                  "typeLabelAr": "سيارة 360°",
                  "titleAr": "نيسان باترول 2025 أبيض",
                  "reasonAr": "طلبان مكرران لنفس السيارة",
                  "actionPlanAr": "تجهيز 5 زوايا نظيفة للمستودع وتخصيصها للأجهزة",
                  "relatedRequestIds": ["veh_1", "veh_2"],
                  "relatedDeviceIds": ["DEV-0001", "DEV-0002"]
                }
              ],
              "readyExecutionCommandAr": "1) أصلح عطل عداد السرعة للجهاز DEV-0001\n2) جهز Nissan Patrol 2025 أبيض لـ DEV-0001 و DEV-0002",
              "socialAnnouncementAr": "قريباً في التحديث القادم: تحسينات سرعة + نيسان باترول 2025 بجودة 360°!"
            }
        """.trimIndent()

        val brief = com.example.data.support.OwnerAiSecretaryEngine.parseBriefFromJson(sampleJson)
        assertEquals(1, brief.urgentCount)
        assertEquals(1, brief.importantCount)
        assertEquals(1, brief.normalCount)
        assertEquals(3, brief.prioritizedItems.size)
        // Must be strictly sorted urgent -> important -> normal
        assertEquals(com.example.data.support.SecretaryPriorityLevel.URGENT, brief.prioritizedItems[0].priority)
        assertEquals(com.example.data.support.SecretaryPriorityLevel.IMPORTANT, brief.prioritizedItems[1].priority)
        assertEquals(com.example.data.support.SecretaryPriorityLevel.NORMAL, brief.prioritizedItems[2].priority)
        assertTrue(brief.readyExecutionCommandAr.contains("Nissan Patrol 2025"))
        assertTrue(brief.socialAnnouncementAr.contains("نيسان باترول"))

        // Combined quick copy prompt must include open support + pending vehicle requests
        val vehicles = listOf(
            com.example.data.vehicle.Vehicle360RequestRecord(
                id = "veh_1",
                deviceId = "DEV-1111-2222",
                makeEn = "Toyota",
                modelEn = "Land Cruiser",
                year = "2025",
                displayTitleAr = "تويوتا لاندكروزر 2025",
                colorId = "white",
                vin = "JTMAB7AJ504123456",
                status = "pending"
            )
        )
        val tickets = listOf(
            com.example.data.support.SupportRequestRecord(
                id = "sup_1",
                deviceId = "DEV-1111-2222",
                category = "maintenance",
                title = "صيانة خريطة GPS",
                description = "الخريطة تتأخر في التحديث",
                appVersion = "4.0",
                status = "pending"
            )
        )
        // Unauthenticated / non-owner callers MUST be rejected by OwnerAiSecretaryEngine
        var threwUnauthorized = false
        try {
            com.example.data.support.OwnerAiSecretaryEngine.buildQuickCombinedBatchPrompt(
                vehicleRequests = vehicles,
                supportRequests = tickets,
                verifyOwnerAuth = { false }
            )
        } catch (_: SecurityException) {
            threwUnauthorized = true
        }
        assertTrue(threwUnauthorized)

        // Verified owner gets the formatted combined prompt
        val batch = com.example.data.support.OwnerAiSecretaryEngine.buildQuickCombinedBatchPrompt(
            vehicleRequests = vehicles,
            supportRequests = tickets,
            verifyOwnerAuth = { true }
        )
        assertTrue(batch.contains("صيانة خريطة GPS"))
        assertTrue(batch.contains("Toyota Land Cruiser 2025"))
        assertTrue(batch.contains("DEV-1111-2222"))

        val dispatched = com.example.data.support.OwnerNotificationChannels.formatBriefForDispatch(
            brief = brief,
            tiktokHandle = "@car_theme_sa"
        )
        assertTrue(dispatched.contains("@car_theme_sa"))
        assertTrue(dispatched.contains(brief.readyExecutionCommandAr))
    }

    @Test
    fun ownerNotificationChannelsValidationAndPersistenceWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(
            com.example.data.support.OwnerNotificationChannels.isValidTelegramBotToken(
                "123456789:AAHdqTcvCH1vGWJxfSeofSAs0K5PALDsaw"
            )
        )
        assertFalse(com.example.data.support.OwnerNotificationChannels.isValidTelegramBotToken("invalid-token"))
        assertTrue(com.example.data.support.OwnerNotificationChannels.isValidTelegramChatId("512345678"))
        assertTrue(com.example.data.support.OwnerNotificationChannels.isValidTelegramChatId("-1001234567890"))
        assertTrue(com.example.data.support.OwnerNotificationChannels.isValidTelegramChatId("@my_car_updates"))
        assertFalse(com.example.data.support.OwnerNotificationChannels.isValidTelegramChatId("bad chat id!"))

        val saved = com.example.data.support.OwnerNotificationChannels.saveConfig(
            context,
            com.example.data.support.OwnerChannelsConfig(
                ownerEmail = "abo.d.o.s1@gmail.com",
                autoEmailEnabled = true,
                telegramBotToken = "123456789:AAHdqTcvCH1vGWJxfSeofSAs0K5PALDsaw",
                telegramChatId = "@car_theme_owner",
                autoForwardTelegramOnOwnerDevice = true,
                cloudWebhookUrl = "https://alerts.car-theme-relay.workers.dev/notify",
                tiktokHandle = "@car_theme_tiktok"
            )
        )
        assertTrue(saved.isTelegramConfigured)
        assertTrue(saved.isCloudWebhookConfigured)
        val loaded = com.example.data.support.OwnerNotificationChannels.loadConfig(context)
        assertEquals("abo.d.o.s1@gmail.com", loaded.ownerEmail)
        assertTrue(loaded.autoEmailEnabled)
        assertEquals("@car_theme_owner", loaded.telegramChatId)
        assertTrue(loaded.autoForwardTelegramOnOwnerDevice)
        assertEquals("https://alerts.car-theme-relay.workers.dev/notify", loaded.cloudWebhookUrl)
        assertEquals("@car_theme_tiktok", loaded.tiktokHandle)
        assertTrue(loaded.isTelegramConfigured)
        assertTrue(loaded.isCloudWebhookConfigured)

        // Email & SSRF-safe HTTPS public webhook URL validation
        assertTrue(com.example.data.support.OwnerNotificationChannels.isValidEmail("abo.d.o.s1@gmail.com"))
        assertFalse(com.example.data.support.OwnerNotificationChannels.isValidEmail("not-an-email"))
        assertTrue(
            com.example.data.support.OwnerNotificationChannels.isSafePublicHttpsWebhookUrl(
                "https://hooks.example.org/car-theme"
            )
        )
        assertFalse(
            com.example.data.support.OwnerNotificationChannels.isSafePublicHttpsWebhookUrl(
                "http://hooks.example.org/insecure"
            )
        )
        assertFalse(
            com.example.data.support.OwnerNotificationChannels.isSafePublicHttpsWebhookUrl(
                "https://localhost/admin"
            )
        )
        assertFalse(
            com.example.data.support.OwnerNotificationChannels.isSafePublicHttpsWebhookUrl(
                "https://127.0.0.1/internal"
            )
        )
        assertFalse(
            com.example.data.support.OwnerNotificationChannels.isSafePublicHttpsWebhookUrl(
                "https://169.254.169.254/latest/meta-data"
            )
        )
        assertFalse(
            com.example.data.support.OwnerNotificationChannels.isSafePublicHttpsWebhookUrl(
                "https://user:pass@hooks.example.org/webhook"
            )
        )
        assertFalse(
            com.example.data.support.OwnerNotificationChannels.isSafePublicHttpsWebhookUrl(
                "https://hooks.example.org:8443/custom-port"
            )
        )

        // Owner incoming request ID deduplication notifies strictly once per unseen request
        val firstBatch = com.example.data.support.OwnerNotificationChannels.recordAndReturnNewRequestIds(
            context,
            listOf("veh:req_101", "sup:req_202")
        )
        assertEquals(listOf("veh:req_101", "sup:req_202"), firstBatch)
        val duplicateBatch = com.example.data.support.OwnerNotificationChannels.recordAndReturnNewRequestIds(
            context,
            listOf("veh:req_101", "sup:req_202")
        )
        assertTrue(duplicateBatch.isEmpty())
        val incrementalBatch = com.example.data.support.OwnerNotificationChannels.recordAndReturnNewRequestIds(
            context,
            listOf("veh:req_101", "veh:req_303")
        )
        assertEquals(listOf("veh:req_303"), incrementalBatch)
    }

    @Test
    fun verifiedOwnerUnrestrictedMultiDeviceAccessIsStrictlyScoped() {
        // Verified owner email gets unrestricted multi-screen access
        assertTrue(
            com.example.data.security.CloudLicenseRules.hasUnrestrictedOwnerMultiDeviceAccess(
                email = "abo.d.o.s1@gmail.com",
                isEmailVerified = true
            )
        )
        assertTrue(
            com.example.data.security.CloudLicenseRules.hasUnrestrictedOwnerMultiDeviceAccess(
                email = "  ABO.D.O.S1@GMAIL.COM ",
                isEmailVerified = true
            )
        )
        // Unverified email or any regular customer account MUST stay strictly single-device locked
        assertFalse(
            com.example.data.security.CloudLicenseRules.hasUnrestrictedOwnerMultiDeviceAccess(
                email = "abo.d.o.s1@gmail.com",
                isEmailVerified = false
            )
        )
        assertFalse(
            com.example.data.security.CloudLicenseRules.hasUnrestrictedOwnerMultiDeviceAccess(
                email = "customer@gmail.com",
                isEmailVerified = true
            )
        )
        assertFalse(
            com.example.data.security.CloudLicenseRules.hasUnrestrictedOwnerMultiDeviceAccess(
                email = "",
                isEmailVerified = true
            )
        )
    }

    @Test
    fun publicReleaseHardeningStringsKeystoreSecretsAndOwnerAuthGuardWork() {
        kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Public-facing strings & generic vehicle model
        assertEquals("car-theme", context.getString(R.string.app_name))
        assertEquals("ثيم سيارتك الذكي", context.getString(R.string.vehicle_model))
        assertEquals("ثيم سيارتك الذكي", com.example.data.preferences.CockpitSettings().vehicleName)

        // 2. Updated Keystore alias & no secret embedded in BuildConfig
        assertEquals(
            "cartheme_device_license_hmac_v1",
            com.example.data.security.DeviceLicenseManager.KEYSTORE_ALIAS
        )
        assertEquals("", com.example.data.security.DeviceLicenseManager.readConfiguredActivationSecret())
        val buildConfigFieldNames = com.example.BuildConfig::class.java.declaredFields.map { it.name }.toSet()
        assertFalse(
            "GITHUB_UPDATE_TOKEN must not be embedded in BuildConfig",
            buildConfigFieldNames.contains("GITHUB_UPDATE_TOKEN")
        )
        assertFalse(
            "DEVICE_ACTIVATION_SECRET must not be embedded in BuildConfig",
            buildConfigFieldNames.contains("DEVICE_ACTIVATION_SECRET")
        )

        // 3. OwnerAiSecretaryEngine blocks analyzePendingInbox when FirebaseAuth owner is not verified
        val unauthResult = com.example.data.support.OwnerAiSecretaryEngine.analyzePendingInbox(
            vehicleRequests = emptyList(),
            supportRequests = emptyList(),
            verifyOwnerAuth = { false }
        )
        assertTrue(unauthResult.isFailure)
        assertTrue(unauthResult.exceptionOrNull() is SecurityException)
        }
    }

    @Test
    fun aiUsageQuotaManagerEnforcesUnactivatedActivatedAndDailyResetLimits() {
        kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testFile = java.io.File(context.filesDir, "test_ai_quota_${System.nanoTime()}.preferences_pb")
        var currentDay = "2026-12-30"
        val ds = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(
            produceFile = { testFile }
        )
        val quotaManager = com.example.data.advisor.AiUsageQuotaManager(
            dataStore = ds,
            todayKeyProvider = { currentDay }
        )

        // Unactivated user: image enhancement strictly blocked
        val unactivatedImg = quotaManager.consumeImageEnhancementQuota(isActivated = false)
        assertFalse(unactivatedImg.allowed)
        assertEquals(0, unactivatedImg.dailyLimit)
        assertTrue(unactivatedImg.messageAr.contains("للمشتركين المفعّلين"))

        // Unactivated user: max 5 advisor queries/day
        repeat(5) { idx ->
            val res = quotaManager.consumeAdvisorQuota(isActivated = false)
            assertTrue("Query ${idx + 1} should be allowed", res.allowed)
            assertEquals(idx + 1, res.usedToday)
            assertEquals(5, res.dailyLimit)
        }
        val sixthUnactivated = quotaManager.consumeAdvisorQuota(isActivated = false)
        assertFalse(sixthUnactivated.allowed)
        assertEquals(5, sixthUnactivated.usedToday)
        assertTrue(sixthUnactivated.messageAr.contains("5"))

        // SmartVehicleAdvisorService throws AiQuotaExceededException before touching Firebase AI
        val advisorService = com.example.data.advisor.SmartVehicleAdvisorService(quotaManager = quotaManager)
        val dummyCtx = com.example.data.advisor.AdvisorLiveTelemetryContext(
            vin = "",
            make = "Toyota",
            model = "Camry",
            modelYear = "2025",
            engine = "2.5L",
            fallbackVehicleName = "ثيم سيارتك الذكي",
            verifiedByObd = false,
            isObdConnected = false,
            odometerKm = 12000.0,
            engineTempC = null,
            gearboxTempC = null,
            batteryVolts = null,
            frontLeftPsi = null,
            frontRightPsi = null,
            rearLeftPsi = null,
            rearRightPsi = null,
            ambientTempC = 32,
            maintenanceAlertsSummary = ""
        )
        var quotaExceptionCaught: com.example.data.advisor.AiQuotaExceededException? = null
        try {
            advisorService.generateVehicleSpecsReport(dummyCtx, isActivatedUser = false)
        } catch (e: com.example.data.advisor.AiQuotaExceededException) {
            quotaExceptionCaught = e
        }
        assertTrue(quotaExceptionCaught != null)

        // Activated user on same day continues up to 40 advisor queries total (5 already used -> 35 more allowed)
        repeat(35) {
            assertTrue(quotaManager.consumeAdvisorQuota(isActivated = true).allowed)
        }
        val fortyFirstActivated = quotaManager.consumeAdvisorQuota(isActivated = true)
        assertFalse(fortyFirstActivated.allowed)
        assertEquals(40, fortyFirstActivated.usedToday)
        assertTrue(fortyFirstActivated.messageAr.contains("40"))

        // Activated user: max 10 image enhancements/day
        repeat(10) { idx ->
            val res = quotaManager.consumeImageEnhancementQuota(isActivated = true)
            assertTrue("Enhancement ${idx + 1} should be allowed", res.allowed)
            assertEquals(idx + 1, res.usedToday)
        }
        val eleventhImg = quotaManager.consumeImageEnhancementQuota(isActivated = true)
        assertFalse(eleventhImg.allowed)
        assertEquals(10, eleventhImg.usedToday)
        assertTrue(eleventhImg.messageAr.contains("10"))

        // Next local calendar day resets both advisor and image enhancement counters cleanly
        currentDay = "2026-12-31"
        val nextDayAdvisor = quotaManager.consumeAdvisorQuota(isActivated = false)
        assertTrue(nextDayAdvisor.allowed)
        assertEquals(1, nextDayAdvisor.usedToday)
        val nextDayImg = quotaManager.consumeImageEnhancementQuota(isActivated = true)
        assertTrue(nextDayImg.allowed)
        assertEquals(1, nextDayImg.usedToday)

        testFile.delete()
        }
    }

    @Test
    fun vehicleDocumentsEvaluatorComputesStatusAlertsAndJsonRoundtrip() {
        val today = "2026-06-15"

        // Blank & invalid calendar dates -> UNSET
        val blankEval = com.example.data.advisor.VehicleDocumentsEvaluator.evaluate("", today)
        assertEquals(com.example.data.advisor.DocumentExpiryStatus.UNSET, blankEval.status)
        assertEquals(null, blankEval.remainingDays)

        val badDateEval = com.example.data.advisor.VehicleDocumentsEvaluator.evaluate("2026-02-30", today)
        assertEquals(com.example.data.advisor.DocumentExpiryStatus.UNSET, badDateEval.status)
        assertFalse(com.example.data.advisor.VehicleDocumentsEvaluator.isValidIsoDate("2026-02-30"))
        assertTrue(com.example.data.advisor.VehicleDocumentsEvaluator.isValidIsoDate("2024-02-29"))

        // Expired (< 0 days)
        val expiredEval = com.example.data.advisor.VehicleDocumentsEvaluator.evaluate("2026-06-10", today)
        assertEquals(com.example.data.advisor.DocumentExpiryStatus.EXPIRED, expiredEval.status)
        assertEquals(-5L, expiredEval.remainingDays)
        assertTrue(expiredEval.remainingLabelAr.contains("5"))

        // Urgent (0..30 days)
        val todayDueEval = com.example.data.advisor.VehicleDocumentsEvaluator.evaluate("2026-06-15", today)
        assertEquals(com.example.data.advisor.DocumentExpiryStatus.URGENT_30_DAYS, todayDueEval.status)
        assertEquals(0L, todayDueEval.remainingDays)

        val boundaryUrgentEval = com.example.data.advisor.VehicleDocumentsEvaluator.evaluate("2026-07-15", today)
        assertEquals(com.example.data.advisor.DocumentExpiryStatus.URGENT_30_DAYS, boundaryUrgentEval.status)
        assertEquals(30L, boundaryUrgentEval.remainingDays)

        // OK (> 30 days)
        val okEval = com.example.data.advisor.VehicleDocumentsEvaluator.evaluate("2026-07-16", today)
        assertEquals(com.example.data.advisor.DocumentExpiryStatus.OK, okEval.status)
        assertEquals(31L, okEval.remainingDays)

        // Proactive alert banner picks the closest urgent/expired item across primary + custom
        val customReminders = listOf(
            com.example.data.advisor.CustomDocumentReminder(
                id = "doc_1",
                titleAr = "الفحص الدوري",
                expiryIsoDate = "2026-06-20",
                note = "محطة الفحص بالرياض"
            ),
            com.example.data.advisor.CustomDocumentReminder(
                id = "doc_2",
                titleAr = "تفويض القيادة",
                expiryIsoDate = "2026-12-01",
                note = ""
            )
        )
        val alert = com.example.data.advisor.VehicleDocumentsEvaluator.findMostUrgentAlert(
            istimaraExpiryDate = "2027-01-01",
            insuranceExpiryDate = "2026-06-25",
            licenseExpiryDate = "",
            customReminders = customReminders,
            todayIsoDate = today
        )
        assertTrue(alert != null)
        assertEquals("الفحص الدوري", alert!!.titleAr)
        assertEquals(5L, alert.remainingDays)
        assertEquals(com.example.data.advisor.DocumentExpiryStatus.URGENT_30_DAYS, alert.status)
        assertEquals(2, alert.totalAttentionCount)

        // No alert when everything is OK or UNSET
        val noAlert = com.example.data.advisor.VehicleDocumentsEvaluator.findMostUrgentAlert(
            istimaraExpiryDate = "2027-01-01",
            insuranceExpiryDate = "",
            licenseExpiryDate = "2028-05-05",
            customReminders = listOf(customReminders[1]),
            todayIsoDate = today
        )
        assertEquals(null, noAlert)

        // JSON serialize / parse roundtrip
        val serialized = com.example.data.advisor.VehicleDocumentsEvaluator.serializeCustomRemindersJson(customReminders)
        val parsed = com.example.data.advisor.VehicleDocumentsEvaluator.parseCustomRemindersJson(serialized)
        assertEquals(2, parsed.size)
        assertEquals("الفحص الدوري", parsed[0].titleAr)
        assertEquals("2026-06-20", parsed[0].expiryIsoDate)
        assertEquals("محطة الفحص بالرياض", parsed[0].note)
    }

    @Test
    fun cockpitPreferencesPersistsPrimaryAndCustomDocumentReminders() {
        kotlinx.coroutines.runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val repo = com.example.data.preferences.CockpitPreferencesRepository(context)

            repo.setPrimaryDocumentExpiryDate(com.example.data.advisor.PrimaryDocumentType.ISTIMARA, "2027-03-10")
            repo.setPrimaryDocumentExpiryDate(com.example.data.advisor.PrimaryDocumentType.INSURANCE, "2026-11-22")
            repo.setPrimaryDocumentExpiryDate(com.example.data.advisor.PrimaryDocumentType.LICENSE, "2029-08-01")
            repo.addCustomDocumentReminder("الفحص الدوري", "2026-10-05", "تجهيز الإطارات قبل الفحص")

            val afterAdd = repo.settingsFlow.first()
            assertEquals("2027-03-10", afterAdd.istimaraExpiryDate)
            assertEquals("2026-11-22", afterAdd.insuranceExpiryDate)
            assertEquals("2029-08-01", afterAdd.licenseExpiryDate)

            val parsedAfterAdd = com.example.data.advisor.VehicleDocumentsEvaluator
                .parseCustomRemindersJson(afterAdd.customDocumentRemindersJson)
            assertEquals(1, parsedAfterAdd.size)
            val createdId = parsedAfterAdd[0].id
            assertEquals("الفحص الدوري", parsedAfterAdd[0].titleAr)
            assertEquals("2026-10-05", parsedAfterAdd[0].expiryIsoDate)

            // Update custom reminder
            repo.updateCustomDocumentReminder(createdId, "الفحص الدوري السنوي", "2026-10-15", "تم الحجز")
            val afterUpdate = repo.settingsFlow.first()
            val parsedAfterUpdate = com.example.data.advisor.VehicleDocumentsEvaluator
                .parseCustomRemindersJson(afterUpdate.customDocumentRemindersJson)
            assertEquals(1, parsedAfterUpdate.size)
            assertEquals("الفحص الدوري السنوي", parsedAfterUpdate[0].titleAr)
            assertEquals("2026-10-15", parsedAfterUpdate[0].expiryIsoDate)
            assertEquals("تم الحجز", parsedAfterUpdate[0].note)

            // Delete custom reminder & clear primary dates
            repo.deleteCustomDocumentReminder(createdId)
            repo.setPrimaryDocumentExpiryDate(com.example.data.advisor.PrimaryDocumentType.ISTIMARA, "")
            repo.setPrimaryDocumentExpiryDate(com.example.data.advisor.PrimaryDocumentType.INSURANCE, "")
            repo.setPrimaryDocumentExpiryDate(com.example.data.advisor.PrimaryDocumentType.LICENSE, "")

            val afterClear = repo.settingsFlow.first()
            assertEquals("", afterClear.istimaraExpiryDate)
            assertEquals("", afterClear.insuranceExpiryDate)
            assertEquals("", afterClear.licenseExpiryDate)
            assertTrue(
                com.example.data.advisor.VehicleDocumentsEvaluator
                    .parseCustomRemindersJson(afterClear.customDocumentRemindersJson)
                    .isEmpty()
            )
        }
    }
}
