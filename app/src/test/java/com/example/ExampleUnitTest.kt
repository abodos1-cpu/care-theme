package com.example

import com.example.data.audio.defaultQuranStations
import com.example.data.local.MaintenanceItemEntity
import com.example.data.phone.HeadUnitPhoneAppCategory
import com.example.data.phone.classifyHeadUnitPhonePackage
import com.example.data.phone.cleanDialablePhoneNumber
import com.example.data.phone.formatWhatsAppPhoneDigits
import com.example.data.phone.isObdOrAccessoryBluetoothName
import com.example.data.prayer.PrayerId
import com.example.data.prayer.PrayerTimesCalculator
import com.example.data.preferences.CockpitFontFamilyPreset
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.CockpitTextColorPreset
import com.example.data.preferences.DEFAULT_DOCK_TABS_ORDER
import com.example.data.preferences.DEFAULT_HOME_MIDDLE_WIDGETS_ORDER
import com.example.data.preferences.SpeedometerBarColorPreset
import com.example.data.preferences.SpeedometerSize
import com.example.data.preferences.SpeedometerStyle
import com.example.data.preferences.TopIconsAlignment
import com.example.data.preferences.VEHICLE_CATALOG_MODELS
import com.example.data.preferences.VehicleBrand
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.WeatherEffectPreviewMode
import com.example.data.preferences.WeatherIconStyle
import com.example.data.preferences.WeatherScreenEffectStyle
import com.example.data.preferences.bringKeyToEnd
import com.example.data.preferences.buildVehicleDisplayName
import com.example.data.preferences.clampBarIconScale
import com.example.data.preferences.clampFreeWidgetOffsetFrac
import com.example.data.preferences.clampMiddleWidgetScale
import com.example.data.preferences.clampMiniMapHeightFraction
import com.example.data.preferences.clampMiniMapWidthFraction
import com.example.data.preferences.moveOrderedKey
import com.example.data.preferences.normalizeOrderedKeys
import com.example.data.preferences.resolveDefaultMiddleWidgetPosition
import com.example.data.preferences.resolveModelsForBrand
import com.example.data.preferences.resolveVehicleModel
import com.example.data.preferences.resolveVehicleTurntableDrawables
import com.example.data.preferences.HudBackgroundStyle
import com.example.data.preferences.resolveHudGlassColor
import com.example.data.apps.InstalledAppInfo
import com.example.data.apps.DeviceAppCategory
import com.example.data.apps.isLikelyNavigationPackageOrLabel
import com.example.data.apps.navigationAppPriorityScore
import com.example.data.apps.resolvePreferredNavigationDisplayName
import com.example.data.preferences.NAV_APP_BUILTIN_MAP
import com.example.data.preferences.dockAppKey
import com.example.data.preferences.isDockAppShortcutKey
import com.example.data.preferences.isValidDockAppPackage
import com.example.data.preferences.isValidDockEntryKey
import com.example.data.preferences.moveDockKeyToIndex
import com.example.data.preferences.normalizeDockKeys
import com.example.data.preferences.parseDockAppPackage
import com.example.data.preferences.swapDockKeys
import com.example.data.preferences.swapOrderedKeys
import com.example.data.telemetry.ObdAdapterType
import com.example.data.telemetry.TireInfo
import com.example.data.telemetry.compassDirectionAr
import com.example.data.telemetry.detectObdAdapterProfile
import com.example.data.telemetry.formatCoordinatesCompact
import com.example.data.telemetry.inferSpeedLimitFromHighwayOrName
import com.example.data.telemetry.isLikelyObdDeviceName
import com.example.data.telemetry.isValidObdWifiHost
import com.example.data.telemetry.parseAtRvVoltage
import com.example.data.telemetry.parseControlModuleVoltage
import com.example.data.telemetry.parseElmHexBytes
import com.example.data.telemetry.parseEngineCoolantTempC
import com.example.data.telemetry.parseEngineRpm
import com.example.data.telemetry.parseFuelLevelPercent
import com.example.data.telemetry.parseGearboxTempC
import com.example.data.telemetry.parseOsmMaxSpeedKmh
import com.example.data.telemetry.parseTpmsQuadFrame
import com.example.data.advisor.SmartVehicleSpecsReport
import com.example.data.advisor.VehicleVinDecoder
import com.example.data.telemetry.parseObdMode09Vin
import com.example.data.telemetry.parseVehicleSpeedKmh
import com.example.data.telemetry.resolveEffectiveOsmSpeedLimit
import android.content.pm.PackageInstaller
import com.example.data.apps.buildValidatedNavigationGeoUriString
import com.example.data.security.CloudDeviceLicense
import com.example.data.security.CloudLicenseRules
import com.example.data.security.DeviceIdentitySnapshot
import com.example.data.security.DeviceLicenseManager
import com.example.data.security.LicenseLockReason
import com.example.data.security.LicenseProtectionMode
import com.example.data.security.OFFLINE_GRACE_MILLIS
import com.example.data.security.OWNER_ADMIN_EMAIL
import com.example.data.security.TRANSFER_COOLDOWN_DAYS
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateInstaller
import com.google.firebase.Timestamp
import com.example.ui.MaintenanceCardModel
import com.example.ui.MaintenanceStatusLevel
import com.example.ui.components.LiveMapStyleMode
import com.example.data.weather.WeatherUiState
import com.example.ui.components.EffectiveWeatherCondition
import com.example.ui.components.buildLiveGoogleTileMapHtml
import com.example.ui.components.clampCarPitchDeg
import com.example.ui.components.formatTripElapsedDuration
import com.example.ui.components.normalizeCarYawDeg
import com.example.ui.components.resolveCarDirectionLabelAr
import com.example.ui.components.resolveCarTurntableFrames
import com.example.ui.components.resolveEffectiveWeatherVisual
import com.example.ui.components.resolveNearestCarKeyframe
import com.example.ui.formatArabicWeekday
import com.example.ui.formatArabicWeekdayAndDate
import com.example.ui.formatNumericDate
import com.example.ui.theme.CockpitAccentTheme
import com.example.ui.theme.CockpitBackgroundScene
import com.example.ui.theme.ReadyThemePresets
import com.example.ui.theme.resolveCockpitAccentPalette
import com.example.ui.theme.resolveCockpitTextColors
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun maintenanceConsumptionAndResetCalculationIsAccurate() {
        val currentOdometer = 42_500.0
        val oilItem = MaintenanceItemEntity(
            id = "engine_oil",
            titleAr = "زيت المحرك والفلتر",
            subtitleAr = "5W-30 تخليقي بالكامل",
            intervalKm = 10_000,
            lastServiceKm = 36_000.0,
            lastServiceDateMillis = 0L,
            sortOrder = 1
        )

        val driven = (currentOdometer - oilItem.lastServiceKm).coerceAtLeast(0.0)
        val remaining = (oilItem.intervalKm - driven).coerceAtLeast(0.0)
        val consumedPct = ((driven / oilItem.intervalKm.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        val remainingPct = (100 - consumedPct).coerceIn(0, 100)

        val card = MaintenanceCardModel(
            entity = oilItem,
            distanceDrivenKm = driven,
            remainingKm = remaining,
            consumedPercent = consumedPct,
            remainingPercent = remainingPct
        )

        assertEquals(6_500.0, card.distanceDrivenKm, 0.01)
        assertEquals(3_500.0, card.remainingKm, 0.01)
        assertEquals(65, card.consumedPercent)
        assertEquals(35, card.remainingPercent)
        assertEquals(MaintenanceStatusLevel.OPTIMAL, card.statusLevel)

        // Simulate Reset at currentOdometer
        val resetItem = oilItem.copy(lastServiceKm = currentOdometer)
        val resetDriven = (currentOdometer - resetItem.lastServiceKm).coerceAtLeast(0.0)
        val resetConsumed = ((resetDriven / resetItem.intervalKm.toDouble()) * 100.0).toInt()
        assertEquals(0, resetConsumed)
    }

    @Test
    fun compassDirectionAndSpeedometerSizeResolveCorrectly() {
        assertEquals("شمال", compassDirectionAr(0f))
        assertEquals("شمال", compassDirectionAr(355f))
        assertEquals("شمال شرق", compassDirectionAr(45f))
        assertEquals("شرق", compassDirectionAr(90f))
        assertEquals("جنوب", compassDirectionAr(180f))
        assertEquals("غرب", compassDirectionAr(270f))

        assertEquals(SpeedometerSize.SMALL, SpeedometerSize.fromId("small"))
        assertEquals(SpeedometerSize.MEDIUM, SpeedometerSize.fromId("medium"))
        assertEquals(SpeedometerSize.LARGE, SpeedometerSize.fromId("large"))
        assertEquals(SpeedometerSize.MEDIUM, SpeedometerSize.fromId("unknown"))

        assertEquals("بانتظار GPS", formatCoordinatesCompact(null, null))
        assertEquals("24.7136°N, 46.6753°E", formatCoordinatesCompact(24.7136, 46.6753))
        assertEquals("33.8688°S, 151.2093°W", formatCoordinatesCompact(-33.8688, -151.2093))

        assertEquals("01:01:05", formatTripElapsedDuration(3665L))
        assertEquals("00:00:00", formatTripElapsedDuration(-5L))
        assertEquals(SpeedometerBarColorPreset.NEON_CYAN, SpeedometerBarColorPreset.fromId("neon_cyan"))
        assertEquals(SpeedometerBarColorPreset.THEME_AUTO, SpeedometerBarColorPreset.fromId("invalid"))
        val themePrimary = CockpitAccentTheme.LUXURY_GOLD.primary
        assertEquals(themePrimary, SpeedometerBarColorPreset.THEME_AUTO.resolveColor(themePrimary))
    }

    @Test
    fun gpsRoadSpeedLimitParsingWorksForOsmAndArabicStreets() {
        assertEquals(120, parseOsmMaxSpeedKmh("120", "motorway"))
        assertEquals(80, parseOsmMaxSpeedKmh("80 km/h", "primary"))
        assertEquals(100, parseOsmMaxSpeedKmh("100;80", "trunk"))
        assertEquals(100, parseOsmMaxSpeedKmh("none", "trunk"))
        assertEquals(80, parseOsmMaxSpeedKmh("SA:primary", "primary"))
        assertEquals(100, parseOsmMaxSpeedKmh(null, "trunk"))
        assertEquals(40, parseOsmMaxSpeedKmh(null, "residential"))
        assertEquals(120, inferSpeedLimitFromHighwayOrName("طريق الملك فهد الدائري"))
        assertEquals(100, inferSpeedLimitFromHighwayOrName("طريق الخرج"))
        assertEquals(100, inferSpeedLimitFromHighwayOrName("طريق الأحمر"))
        assertEquals(100, inferSpeedLimitFromHighwayOrName("طريق الاحمر"))
        assertEquals(80, inferSpeedLimitFromHighwayOrName("طريق العروبة"))
        assertEquals(60, inferSpeedLimitFromHighwayOrName("شارع العليا"))
        assertEquals(40, inferSpeedLimitFromHighwayOrName("ممر داخلي بالحي"))

        // Verify stale OSM maxspeed=60 tags cannot downgrade known 100/120 highways or divided 80 km/h arterials
        assertEquals(
            100,
            resolveEffectiveOsmSpeedLimit(
                explicitSpeed = 60,
                isExplicitTag = true,
                highwayType = "primary",
                roadNameLimit = inferSpeedLimitFromHighwayOrName("طريق الخرج"),
                lanes = 3,
                isDivided = true,
                hasMajorRef = true,
                speedKmh = 95
            )
        )
        assertEquals(
            100,
            resolveEffectiveOsmSpeedLimit(
                explicitSpeed = 60,
                isExplicitTag = true,
                highwayType = "trunk",
                roadNameLimit = inferSpeedLimitFromHighwayOrName("طريق الأحمر"),
                lanes = 2,
                isDivided = true,
                hasMajorRef = false,
                speedKmh = 92
            )
        )
        assertEquals(
            80,
            resolveEffectiveOsmSpeedLimit(
                explicitSpeed = 60,
                isExplicitTag = true,
                highwayType = "primary",
                roadNameLimit = inferSpeedLimitFromHighwayOrName("طريق العروبة"),
                lanes = 3,
                isDivided = true,
                hasMajorRef = false,
                speedKmh = 75
            )
        )
        assertEquals(
            120,
            resolveEffectiveOsmSpeedLimit(
                explicitSpeed = null,
                isExplicitTag = false,
                highwayType = "motorway",
                roadNameLimit = null,
                lanes = 4,
                isDivided = true,
                hasMajorRef = true,
                speedKmh = 115
            )
        )
    }

    @Test
    fun quranRadioStationsAndCustomizationPresetsAreValid() {
        val stations = defaultQuranStations
        assertTrue(stations.size >= 24)
        assertTrue(
            stations.all { station ->
                val primaryOk = station.streamUrl?.startsWith("https://") == true &&
                    !station.streamUrl.any(Char::isWhitespace)
                val fallbacksOk = station.fallbackStreamUrls.all {
                    it.startsWith("https://") && !it.any(Char::isWhitespace)
                }
                val episodesOk = station.episodes.all {
                    it.titleAr.isNotBlank() && it.streamUrl.startsWith("https://") && !it.streamUrl.any(Char::isWhitespace)
                }
                primaryOk && fallbacksOk && episodesOk
            }
        )
        val seerahStations = stations.filter { it.category == com.example.data.audio.QuranStationCategory.SEERAH }
        assertTrue(seerahStations.size >= 10)

        // Verify requested reciters & fixed streams
        val luhaidan = stations.firstOrNull { it.id == "muhammad_luhaidan" }
        assertNotNull(luhaidan)
        assertTrue(luhaidan!!.isLiveStream)
        assertTrue(luhaidan.fallbackStreamUrls.isNotEmpty())

        val islamSobhi = stations.firstOrNull { it.id == "islam_sobhi" }
        assertNotNull(islamSobhi)
        assertTrue(islamSobhi!!.episodes.size >= 20)
        assertTrue(islamSobhi.streamUrl!!.contains("cdn.mp3quran.net/audio/islam-sobhi/"))

        // Verify requested Seerah & Sahaba Sheikhs
        assertNotNull(stations.firstOrNull { it.id == "nabil_awadi_seerah" && it.episodes.size == 30 })
        assertNotNull(stations.firstOrNull { it.id == "nabil_awadi_sahaba" && it.episodes.size >= 4 })
        assertNotNull(stations.firstOrNull { it.id == "badr_mashari_seerah" && it.episodes.size == 12 })
        assertNotNull(stations.firstOrNull { it.id == "badr_mashari_sahaba" && it.episodes.size >= 10 })
        assertNotNull(stations.firstOrNull { it.id == "sulaiman_jubailan_stories" && it.episodes.size >= 6 })

        // Verify Makkah/Saudi live radio no longer points to dead backup.qurango.net/radio/makkah
        val makkah = stations.first { it.id == "makkah_live" }
        assertTrue(makkah.streamUrl != "https://backup.qurango.net/radio/makkah")

        assertEquals(TopIconsAlignment.LEFT, TopIconsAlignment.fromId("left"))
        assertEquals(TopIconsAlignment.CENTER, TopIconsAlignment.fromId("center"))
        assertEquals(CockpitFontFamilyPreset.TAJAWAL, CockpitFontFamilyPreset.fromId("tajawal"))

        val harmonizedColors = resolveCockpitTextColors(
            preset = CockpitTextColorPreset.THEME_HARMONY,
            accentTheme = CockpitAccentTheme.LUXURY_GOLD
        )
        assertNotNull(harmonizedColors.heading)
        assertNotNull(harmonizedColors.primary)
    }

    @Test
    fun obd2ProtocolAndAdapterDetectionWorkProperly() {
        assertTrue(isLikelyObdDeviceName("OBDII"))
        assertTrue(isLikelyObdDeviceName("vLinker MC+"))
        assertTrue(isLikelyObdDeviceName("Vgate iCar Pro BLE"))
        assertEquals(ObdAdapterType.VLINKER_OBDLINK, detectObdAdapterProfile("vLinker FD+"))
        assertEquals(ObdAdapterType.BLE_GATT, detectObdAdapterProfile("Veepeak BLE"))
        assertEquals(ObdAdapterType.WIFI_TCP, detectObdAdapterProfile("OBD-II WiFi", "192.168.0.10"))
        assertEquals(ObdAdapterType.ELM327_V15, detectObdAdapterProfile("ELM327 v1.5"))

        val coolantBytes = parseElmHexBytes("SEARCHING...\r\n41 05 83\r\n>")
        assertEquals(91, parseEngineCoolantTempC(coolantBytes))

        val rpmBytes = parseElmHexBytes("41 0C 0F A0 >") // (15*256 + 160) / 4 = 1000 RPM
        assertEquals(1000, parseEngineRpm(rpmBytes))

        val speedBytes = parseElmHexBytes("7E8 03 41 0D 5A >") // 90 km/h with CAN header
        assertEquals(90, parseVehicleSpeedKmh(speedBytes))

        val fuelBytes = parseElmHexBytes("41 2F 80 >") // 128*100/255 = 50%
        assertEquals(50, parseFuelLevelPercent(fuelBytes))

        val moduleVoltageBytes = parseElmHexBytes("41 42 36 B0 >") // 14000 / 1000 = 14.0V
        assertEquals(14.0f, parseControlModuleVoltage(moduleVoltageBytes) ?: 0f, 0.01f)
        assertEquals(14.1f, parseAtRvVoltage("14.1V\r\n>") ?: 0f, 0.01f)

        val gearboxBytes = parseElmHexBytes("7E9 04 62 19 40 7A >") // 122 - 40 = 82C
        assertEquals(82, parseGearboxTempC(gearboxBytes))

        val tpmsBytes = parseElmHexBytes("750 09 62 C0 01 23 24 22 23 48 49 47 48 >")
        val tpms = parseTpmsQuadFrame(tpmsBytes)
        assertNotNull(tpms)
        assertEquals(35, tpms?.flPsi)
        assertEquals(36, tpms?.frPsi)
        assertEquals(34, tpms?.rlPsi)
        assertEquals(35, tpms?.rrPsi)
        assertEquals(32, tpms?.flTempC)
    }

    @Test
    fun appUpdateVersionParsingAndUrlValidationWorks() {
        assertEquals(8, AppUpdateChecker.extractBuildCodeFromTag("v2.6-b8"))
        assertEquals(7, AppUpdateChecker.extractBuildCodeFromTag("v2.5-b7"))
        assertEquals(6, AppUpdateChecker.extractBuildCodeFromTag("v2.4-b6"))
        assertEquals(5, AppUpdateChecker.extractBuildCodeFromTag("v2.3-b5"))
        assertEquals(4, AppUpdateChecker.extractBuildCodeFromTag("v2.2-b4"))
        assertEquals(3, AppUpdateChecker.extractBuildCodeFromTag("v2.1-c3"))
        assertNull(AppUpdateChecker.extractBuildCodeFromTag("v2.1"))

        assertEquals("2.6", AppUpdateChecker.extractVersionNameFromTag("v2.6-b8"))
        assertEquals("2.5", AppUpdateChecker.extractVersionNameFromTag("v2.5-b7"))
        assertEquals("2.4", AppUpdateChecker.extractVersionNameFromTag("v2.4-b6"))
        assertEquals("2.3", AppUpdateChecker.extractVersionNameFromTag("v2.3-b5"))
        assertTrue(AppUpdateChecker.compareVersionNames("2.6", "2.5") > 0)
        assertTrue(AppUpdateChecker.compareVersionNames("2.5", "2.4") > 0)
        assertTrue(AppUpdateChecker.compareVersionNames("2.4", "2.3") > 0)
        assertTrue(AppUpdateChecker.compareVersionNames("2.3", "2.2") > 0)
        assertEquals(0, AppUpdateChecker.compareVersionNames("2.1", "2.1.0"))

        assertNotNull(
            AppUpdateChecker.sanitizeRepoUrl(
                "https://github.com/abodos1-cpu/care-theme/releases/latest/download/car-launcher.apk"
            )
        )
        assertNull(AppUpdateChecker.sanitizeRepoUrl("https://evil.example.com/fake.apk"))
        assertNotNull(
            AppUpdateChecker.sanitizeApiAssetUrl(
                "https://api.github.com/repos/abodos1-cpu/care-theme/releases/assets/123456"
            )
        )
        assertNull(
            AppUpdateChecker.sanitizeApiAssetUrl(
                "https://api.github.com/repos/other/care-theme/releases/assets/123456"
            )
        )
        assertTrue(AppUpdateChecker.isMatchingExpectedSignature("89:AC:1F:A7"))
        assertTrue(!AppUpdateChecker.isMatchingExpectedSignature("11:22:33:44"))

        // Verify APK ZIP magic header check catches non-APK HTML/corrupt payloads
        assertTrue(AppUpdateChecker.isValidApkMagicHeader(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
        assertTrue(!AppUpdateChecker.isValidApkMagicHeader("<htm".toByteArray()))
        assertTrue(!AppUpdateChecker.isValidApkMagicHeader(byteArrayOf(0x50, 0x4B)))

        // Verify SHA-256 prefix formatting (4 uppercase hex pairs)
        val shaPrefix = AppUpdateChecker.computeSha256Prefix("haval-h9-test-cert".toByteArray())
        assertTrue(Regex("^[0-9A-F]{2}:[0-9A-F]{2}:[0-9A-F]{2}:[0-9A-F]{2}$").matches(shaPrefix))

        // Verify PackageInstaller error messages map cleanly to actionable Arabic copy
        assertTrue(
            AppUpdateInstaller.mapPackageInstallerStatusToMessageAr(
                PackageInstaller.STATUS_FAILURE_CONFLICT,
                "INSTALL_FAILED_UPDATE_INCOMPATIBLE"
            ).contains("التوقيع")
        )
        assertTrue(
            AppUpdateInstaller.mapPackageInstallerStatusToMessageAr(
                PackageInstaller.STATUS_FAILURE_STORAGE,
                null
            ).contains("مساحة")
        )
        assertTrue(
            AppUpdateInstaller.isSignatureConflictStatus(
                PackageInstaller.STATUS_FAILURE_CONFLICT,
                null
            )
        )
        assertTrue(
            AppUpdateInstaller.isSignatureConflictStatus(
                PackageInstaller.STATUS_FAILURE,
                "INSTALL_FAILED_UPDATE_INCOMPATIBLE: signatures do not match"
            )
        )
        assertTrue(
            !AppUpdateInstaller.isSignatureConflictStatus(
                PackageInstaller.STATUS_FAILURE_STORAGE,
                null
            )
        )
        assertEquals(
            "v3.3-b67",
            AppUpdateChecker.parseLatestTagFromRedirectUrl("https://github.com/abodos1-cpu/care-theme/releases/tag/v3.3-b67")
        )
        assertNull(
            AppUpdateChecker.parseLatestTagFromRedirectUrl("https://github.com/abodos1-cpu/care-theme/releases/latest")
        )
    }

    @Test
    fun arabicWeekdayDateFormattingAndMiniMapClampingWork() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 3) // Thursday
        }
        assertEquals("الخميس", formatArabicWeekday(cal.time))
        assertEquals("2026/12/3", formatNumericDate(cal.time))
        assertEquals("الخميس • 2026/12/3", formatArabicWeekdayAndDate(cal.time))

        cal.set(Calendar.DAY_OF_MONTH, 6) // Sunday
        assertEquals("الأحد", formatArabicWeekday(cal.time))
        assertEquals("2026/12/6", formatNumericDate(cal.time))
        assertEquals("الأحد • 2026/12/6", formatArabicWeekdayAndDate(cal.time))

        assertEquals(0.50f, clampMiniMapWidthFraction(0.50f), 0.001f)
        assertEquals(0.32f, clampMiniMapWidthFraction(0.10f), 0.001f)
        assertEquals(0.96f, clampMiniMapWidthFraction(1.40f), 0.001f)
        assertEquals(0.40f, clampMiniMapHeightFraction(0.20f), 0.001f)
        assertEquals(0.92f, clampMiniMapHeightFraction(1.20f), 0.001f)
    }

    @Test
    fun liveGoogleWebMapHtmlAndStylesAreValid() {
        assertEquals(LiveMapStyleMode.NIGHT_TRAFFIC, LiveMapStyleMode.fromId("night"))
        assertEquals(LiveMapStyleMode.DAY_TRAFFIC, LiveMapStyleMode.fromId("day"))
        assertEquals(LiveMapStyleMode.SATELLITE, LiveMapStyleMode.fromId("hybrid"))
        assertEquals(LiveMapStyleMode.NIGHT_TRAFFIC, LiveMapStyleMode.fromId("unknown"))

        val html = buildLiveGoogleTileMapHtml(
            initialLat = 24.7136,
            initialLon = 46.6753,
            initialBearing = 90f,
            initialZoom = 16,
            initialStyle = LiveMapStyleMode.NIGHT_TRAFFIC
        )
        assertTrue(html.contains("no-referrer"))
        assertTrue(html.contains(".google.com/vt/lyrs="))
        assertTrue(html.contains("cartocdn.com"))
        assertTrue(html.contains("hl=ar"))
        assertTrue(html.contains("window.updateVehicle"))
        assertTrue(html.contains("window.setMapZoom"))
        assertTrue(html.contains("window.setMapStyleMode"))
        assertTrue(html.contains("window.recenterVehicle"))
        assertTrue(html.contains("window.retryMapTiles"))

        // Verify NativeLiveTileMap Web-Mercator round-trip accuracy (Riyadh)
        val tileSize = 256.0
        val z = 16
        val wx = com.example.ui.components.lonToWorldPx(46.6753, z, tileSize)
        val wy = com.example.ui.components.latToWorldPx(24.7136, z, tileSize)
        assertEquals(46.6753, com.example.ui.components.worldPxToLon(wx, z, tileSize), 0.0001)
        assertEquals(24.7136, com.example.ui.components.worldPxToLat(wy, z, tileSize), 0.0001)
        assertEquals(24.7136, com.example.ui.components.clampMapLatitude(Double.NaN), 0.0001)

        // Verify multi-provider tile candidates across all 3 map styles
        LiveMapStyleMode.entries.forEach { mode ->
            val candidates = com.example.ui.components.buildLiveTileUrlsForStyle(41264, 28122, 16, mode)
            assertTrue(candidates.size >= 3)
            assertTrue(candidates.all { it.url.startsWith("https://") && !it.url.any(Char::isWhitespace) })
        }
        val nightCandidates = com.example.ui.components.buildLiveTileUrlsForStyle(41264, 28122, 16, LiveMapStyleMode.NIGHT_TRAFFIC)
        assertTrue(nightCandidates.first().needsNightInvert)
        assertFalse(nightCandidates.first { it.url.contains("dark_all") }.needsNightInvert)
    }

    @Test
    fun themesSpeedometerStylesAndSafetyThresholdsAreConfigured() {
        assertTrue(SpeedometerStyle.entries.size >= 18)
        assertEquals(SpeedometerStyle.APEX_CARBON_GT, SpeedometerStyle.fromId("apex_carbon_gt"))
        assertEquals(SpeedometerStyle.F1_TELEMETRY_ARC, SpeedometerStyle.fromId("f1_telemetry_arc"))
        assertEquals(SpeedometerStyle.TWIN_TURBINE_SPORT, SpeedometerStyle.fromId("twin_turbine_sport"))
        assertEquals(SpeedometerStyle.TRACK_TACH_RS, SpeedometerStyle.fromId("track_tach_rs"))
        assertEquals(SpeedometerStyle.HYPER_JET_HUD, SpeedometerStyle.fromId("hyper_jet_hud"))
        assertEquals(15, ReadyThemePresets.presets.size)
        assertEquals(20, CockpitBackgroundScene.entries.size)
        assertEquals(CockpitBackgroundScene.RIYADH_TOWERS, CockpitBackgroundScene.fromId("riyadh_towers"))
        assertEquals(CockpitBackgroundScene.ALULA_ELEPHANT, CockpitBackgroundScene.fromId("alula_elephant"))
        assertEquals(CockpitBackgroundScene.DUBAI_KHALIFA, CockpitBackgroundScene.fromId("dubai_khalifa"))
        assertEquals(CockpitBackgroundScene.ISTANBUL_BOSPHORUS, CockpitBackgroundScene.fromId("istanbul_bosphorus"))
        assertEquals(CockpitBackgroundScene.PARIS_EIFFEL, CockpitBackgroundScene.fromId("paris_eiffel"))
        assertEquals(15, ReadyThemePresets.presets.map { it.uiStylePreset }.distinct().size)
        assertEquals(15, ReadyThemePresets.presets.map { it.uiStylePreset.shapeMode }.distinct().size)
        val androidBarPresets = ReadyThemePresets.presets.filter { it.uiStylePreset.isConnectedAndroidBar }
        assertEquals(5, androidBarPresets.size)
        androidBarPresets
            .filter { it.uiStylePreset.dockBarMode == com.example.ui.theme.DockBarMode.CONNECTED_ANDROID_COLOR }
            .forEach { preset ->
                DEFAULT_DOCK_TABS_ORDER.forEach { route ->
                    assertNotNull(preset.uiStylePreset.androidDockTileDrawableOrNull(route))
                }
            }
        assertTrue(ReadyThemePresets.presets.map { it.speedometerStyle }.distinct().size >= 10)
        assertTrue(ReadyThemePresets.presets.map { it.hudBackgroundStyle }.distinct().size >= 5)
        assertTrue(CockpitAccentTheme.entries.size >= 18)
        assertTrue(DEFAULT_DOCK_TABS_ORDER.contains("phone"))

        val defaults = CockpitSettings()
        assertEquals(80, defaults.speedLimitKmh)
        assertEquals(105, defaults.engineTempWarningC)
        assertEquals(105, defaults.gearboxTempWarningC)
        assertEquals(25, defaults.tirePressureAlertPsi)
        assertEquals(1.08f, defaults.topBarIconsScale, 0.001f)
        assertEquals(1.10f, defaults.middleBarIconsScale, 0.001f)
        assertEquals(1.12f, defaults.bottomBarIconsScale, 0.001f)
        assertEquals(0.75f, clampBarIconScale(0.40f), 0.001f)
        assertEquals(1.45f, clampBarIconScale(1.80f), 0.001f)
        assertEquals(1.20f, clampBarIconScale(1.20f), 0.001f)

        val criticalTire = TireInfo(id = "RR", labelAr = "خلفي يمين", pressurePsi = 25, tempC = 32)
        val safeTire = TireInfo(id = "FL", labelAr = "أمامي يسار", pressurePsi = 30, tempC = 32)
        assertTrue(criticalTire.isLow)
        assertTrue(criticalTire.isCriticalLow)
        assertTrue(!safeTire.isLow)
        assertTrue(!safeTire.isCriticalLow)
    }

    @Test
    fun interactive3DCarTurntableUnifiedColorsAndDialCleanupWork() {
        // 3D Turntable normalization & keyframe resolution
        assertEquals(0f, normalizeCarYawDeg(360f), 0.01f)
        assertEquals(315f, normalizeCarYawDeg(-45f), 0.01f)
        assertEquals(-12f, clampCarPitchDeg(-30f), 0.01f)
        assertEquals(14f, clampCarPitchDeg(40f), 0.01f)

        val (frontLower, frontUpper) = resolveCarTurntableFrames(0f)
        assertEquals(R.drawable.img_h9_angle_front, frontLower.drawableRes)
        assertEquals(R.drawable.img_h9_angle_front_side, frontUpper.drawableRes)
        assertEquals(0f, frontUpper.blendAlpha, 0.01f)
        assertEquals("أمامي مباشر", resolveCarDirectionLabelAr(0f))

        val (sideLower, _) = resolveCarTurntableFrames(90f)
        assertEquals(R.drawable.img_h9_angle_side, sideLower.drawableRes)
        assertTrue(!sideLower.flipX)
        assertEquals("الجانب الأيمن", resolveCarDirectionLabelAr(90f))

        val (rearLower, _) = resolveCarTurntableFrames(180f)
        assertEquals(R.drawable.img_h9_angle_rear, rearLower.drawableRes)
        assertEquals("خلفي مباشر", resolveCarDirectionLabelAr(180f))

        val (leftSideLower, _) = resolveCarTurntableFrames(270f)
        assertEquals(R.drawable.img_h9_angle_side, leftSideLower.drawableRes)
        assertTrue(leftSideLower.flipX)
        assertEquals("الجانب الأيسر", resolveCarDirectionLabelAr(270f))

        val (wrapLower, wrapUpper) = resolveCarTurntableFrames(350f)
        assertEquals(R.drawable.img_h9_angle_front_side, wrapLower.drawableRes)
        assertEquals(R.drawable.img_h9_angle_front, wrapUpper.drawableRes)
        assertTrue(wrapUpper.blendAlpha > 0.75f)

        // Single-frame opaque resolution (zero double-image ghosting at intermediate angles)
        val midFront = resolveNearestCarKeyframe(20f)
        assertEquals(R.drawable.img_h9_angle_front, midFront.drawableRes)
        assertEquals(1f, midFront.blendAlpha, 0.001f)
        val midFrontSide = resolveNearestCarKeyframe(25f)
        assertEquals(R.drawable.img_h9_angle_front_side, midFrontSide.drawableRes)
        assertTrue(midFrontSide.flipX)
        assertEquals(1f, midFrontSide.blendAlpha, 0.001f)
        val midWrap = resolveNearestCarKeyframe(350f)
        assertEquals(R.drawable.img_h9_angle_front, midWrap.drawableRes)
        assertEquals(1f, midWrap.blendAlpha, 0.001f)
        val midLeftRear = resolveNearestCarKeyframe(225f)
        assertEquals(R.drawable.img_user_haval_h9, midLeftRear.drawableRes)
        assertTrue(midLeftRear.flipX)
        assertEquals(1f, midLeftRear.blendAlpha, 0.001f)

        // Unified color overrides across any of the 15 themes
        val defaultPalette = resolveCockpitAccentPalette(CockpitAccentTheme.LUXURY_GOLD)
        assertEquals(CockpitAccentTheme.LUXURY_GOLD.primary, defaultPalette.primary)
        assertEquals(CockpitAccentTheme.LUXURY_GOLD.primary, defaultPalette.topIconColor)
        assertEquals(CockpitAccentTheme.LUXURY_GOLD.primary, defaultPalette.middleIconColor)
        assertTrue(!defaultPalette.hasCustomPrimary)

        val customHex = 0xFF38BDF8.toInt().toLong()
        val topHex = 0xFF10B981.toInt().toLong()
        val middleHex = 0xFFEF4444.toInt().toLong()
        val customPalette = resolveCockpitAccentPalette(
            accentTheme = CockpitAccentTheme.LUXURY_GOLD,
            customPrimaryArgb = customHex,
            customTopIconsArgb = topHex,
            customMiddleIconsArgb = middleHex
        )
        assertTrue(customPalette.hasCustomPrimary)
        assertTrue(customPalette.hasCustomTopIcons)
        assertTrue(customPalette.hasCustomMiddleIcons)
        assertEquals(androidx.compose.ui.graphics.Color(customHex.toInt()), customPalette.primary)
        assertEquals(androidx.compose.ui.graphics.Color(topHex.toInt()), customPalette.topIconColor)
        assertEquals(androidx.compose.ui.graphics.Color(middleHex.toInt()), customPalette.middleIconColor)

        // Phone dial sanitization & Head-Unit Call Bridge classification
        assertEquals("+966501234567", cleanDialablePhoneNumber(" +966 50-123-4567 "))
        assertEquals("*900#", cleanDialablePhoneNumber(" *900# "))
        assertEquals("0551234567", cleanDialablePhoneNumber("055+123 4567"))

        assertEquals("966501234567", formatWhatsAppPhoneDigits("0501234567"))
        assertEquals("966501234567", formatWhatsAppPhoneDigits("+966 50 123 4567"))
        assertEquals("966501234567", formatWhatsAppPhoneDigits("00966501234567"))
        assertEquals("966501234567", formatWhatsAppPhoneDigits("501234567"))

        assertTrue(isObdOrAccessoryBluetoothName("OBDII"))
        assertTrue(isObdOrAccessoryBluetoothName("vLinker MC"))
        assertTrue(!isObdOrAccessoryBluetoothName("iPhone 15 Pro"))
        assertTrue(!isObdOrAccessoryBluetoothName("Galaxy S24 Ultra"))

        assertEquals(
            HeadUnitPhoneAppCategory.OEM_BT_PHONE,
            classifyHeadUnitPhonePackage("com.syu.bt", "بلوتوث", "com.example", hasSimAccount = false)
        )
        assertEquals(
            HeadUnitPhoneAppCategory.CARPLAY_BRIDGE,
            classifyHeadUnitPhonePackage("com.zjinnova.zlink", "ZLINK", "com.example", hasSimAccount = false)
        )
        assertEquals(
            HeadUnitPhoneAppCategory.VOIP_CALL,
            classifyHeadUnitPhonePackage("com.whatsapp", "WhatsApp", "com.example", hasSimAccount = false)
        )
        assertNull(
            classifyHeadUnitPhonePackage("com.syu.btmusic", "موسيقى البلوتوث", "com.example", hasSimAccount = false)
        )
        assertNull(
            classifyHeadUnitPhonePackage("com.google.android.dialer", "الهاتف", "com.example", hasSimAccount = false)
        )
        assertEquals(
            HeadUnitPhoneAppCategory.SYSTEM_TELECOM,
            classifyHeadUnitPhonePackage("com.google.android.dialer", "الهاتف", "com.example", hasSimAccount = true)
        )
    }

    @Test
    fun ummAlQuraPrayerTimesQiblaAccuracyAndMiddleWidgetOrderWork() {
        // 1. Qibla Direction Accuracy (degrees from True North clockwise)
        val riyadhQibla = PrayerTimesCalculator.calculateQiblaBearingDeg(24.7136, 46.6753)
        assertTrue("Riyadh Qibla was $riyadhQibla", riyadhQibla in 241f..246f)
        assertEquals("جنوب غرب", compassDirectionAr(riyadhQibla))
        val riyadhDist = PrayerTimesCalculator.calculateQiblaDistanceKm(24.7136, 46.6753)
        assertTrue("Riyadh geodesic distance was $riyadhDist km", riyadhDist in 775..810)

        val jeddahQibla = PrayerTimesCalculator.calculateQiblaBearingDeg(21.4858, 39.1925)
        assertTrue("Jeddah Qibla was $jeddahQibla", jeddahQibla in 94f..99f)
        assertEquals("شرق", compassDirectionAr(jeddahQibla))

        val dammamQibla = PrayerTimesCalculator.calculateQiblaBearingDeg(26.4207, 50.0888)
        assertTrue("Dammam Qibla was $dammamQibla", dammamQibla in 242f..246f)

        val cairoQibla = PrayerTimesCalculator.calculateQiblaBearingDeg(30.0444, 31.2357)
        assertTrue("Cairo Qibla was $cairoQibla", cairoQibla in 134f..139f)
        assertEquals("جنوب شرق", compassDirectionAr(cairoQibla))

        // 2. Official Umm al-Qura Prayer Times for Riyadh (UTC+3)
        val decRiyadh = PrayerTimesCalculator.calculateUmmAlQuraPrayerMinutes(
            year = 2026,
            month = 12,
            day = 7,
            latDeg = 24.7136,
            lonDeg = 46.6753,
            tzOffsetHours = 3.0,
            isRamadan = false
        )
        val decFajr = decRiyadh.getValue(PrayerId.FAJR)
        val decSunrise = decRiyadh.getValue(PrayerId.SUNRISE)
        val decDhuhr = decRiyadh.getValue(PrayerId.DHUHR)
        val decAsr = decRiyadh.getValue(PrayerId.ASR)
        val decMaghrib = decRiyadh.getValue(PrayerId.MAGHRIB)
        val decIsha = decRiyadh.getValue(PrayerId.ISHA)

        assertTrue(decFajr < decSunrise && decSunrise < decDhuhr && decDhuhr < decAsr && decAsr < decMaghrib && decMaghrib < decIsha)
        assertTrue("Dec Fajr=$decFajr", decFajr in 295..310)       // ~05:00
        assertTrue("Dec Sunrise=$decSunrise", decSunrise in 378..392) // ~06:24
        assertTrue("Dec Dhuhr=$decDhuhr", decDhuhr in 701..710)   // ~11:45
        assertTrue("Dec Asr=$decAsr", decAsr in 876..892)         // ~14:43
        assertTrue("Dec Maghrib=$decMaghrib", decMaghrib in 1018..1034) // ~17:04
        assertEquals(90, decIsha - decMaghrib) // Umm al-Qura +90 min Isha

        val ramadanRiyadh = PrayerTimesCalculator.calculateUmmAlQuraPrayerMinutes(
            year = 2026,
            month = 12,
            day = 7,
            latDeg = 24.7136,
            lonDeg = 46.6753,
            tzOffsetHours = 3.0,
            isRamadan = true
        )
        assertEquals(120, ramadanRiyadh.getValue(PrayerId.ISHA) - ramadanRiyadh.getValue(PrayerId.MAGHRIB))

        val junRiyadh = PrayerTimesCalculator.calculateUmmAlQuraPrayerMinutes(
            year = 2026,
            month = 6,
            day = 21,
            latDeg = 24.7136,
            lonDeg = 46.6753,
            tzOffsetHours = 3.0,
            isRamadan = false
        )
        assertTrue("Jun Fajr=${junRiyadh[PrayerId.FAJR]}", junRiyadh.getValue(PrayerId.FAJR) in 204..220)
        assertTrue("Jun Dhuhr=${junRiyadh[PrayerId.DHUHR]}", junRiyadh.getValue(PrayerId.DHUHR) in 711..722)
        assertTrue("Jun Maghrib=${junRiyadh[PrayerId.MAGHRIB]}", junRiyadh.getValue(PrayerId.MAGHRIB) in 1118..1134)
        assertEquals(90, junRiyadh.getValue(PrayerId.ISHA) - junRiyadh.getValue(PrayerId.MAGHRIB))

        // Next prayer selection and after-Isha tomorrow Fajr wrap
        val riyadhTz = PrayerTimesCalculator.timeZoneForPresetCity("riyadh")
        val middayCal = Calendar.getInstance(riyadhTz).apply {
            set(2026, Calendar.DECEMBER, 7, 13, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val middayUi = PrayerTimesCalculator.computePrayerTimesUiState(
            nowMillis = middayCal.timeInMillis,
            latDeg = 24.7136,
            lonDeg = 46.6753,
            timeZone = riyadhTz,
            locationNameAr = "الرياض",
            isFromGps = false,
            isRamadanOverride = false
        )
        assertEquals(PrayerId.ASR, middayUi.nextPrayer?.id)
        assertTrue(middayUi.remainingMinutes in 90..120)

        val nightCal = Calendar.getInstance(riyadhTz).apply {
            set(2026, Calendar.DECEMBER, 7, 22, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nightUi = PrayerTimesCalculator.computePrayerTimesUiState(
            nowMillis = nightCal.timeInMillis,
            latDeg = 24.7136,
            lonDeg = 46.6753,
            timeZone = riyadhTz,
            locationNameAr = "الرياض",
            isFromGps = false,
            isRamadanOverride = false
        )
        assertEquals(PrayerId.FAJR, nightUi.nextPrayer?.id)
        assertTrue(nightUi.remainingMinutes in 360..420)

        // 3. Middle-widget ordering, Z-order, free 2D coordinates & widened scale clamping
        assertEquals(
            listOf("vehicle_hero", "weather_widget", "prayer_qibla", "speedometer", "vehicle_badge", "themes_4k", "smart_advisor", "road_hazard_quick"),
            DEFAULT_HOME_MIDDLE_WIDGETS_ORDER
        )
        val normalized = normalizeOrderedKeys(listOf("prayer_qibla", "invalid"), DEFAULT_HOME_MIDDLE_WIDGETS_ORDER)
        assertEquals(
            listOf("prayer_qibla", "vehicle_hero", "weather_widget", "speedometer", "vehicle_badge", "themes_4k", "smart_advisor", "road_hazard_quick"),
            normalized
        )

        val moved = moveOrderedKey(DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, "prayer_qibla", -1)
        assertEquals(
            listOf("vehicle_hero", "prayer_qibla", "weather_widget", "speedometer", "vehicle_badge", "themes_4k", "smart_advisor", "road_hazard_quick"),
            moved
        )

        val swapped = swapOrderedKeys(DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, "speedometer", "vehicle_hero")
        assertEquals(
            listOf("speedometer", "weather_widget", "prayer_qibla", "vehicle_hero", "vehicle_badge", "themes_4k", "smart_advisor", "road_hazard_quick"),
            swapped
        )

        val broughtFront = bringKeyToEnd(DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, "weather_widget")
        assertEquals(
            listOf("vehicle_hero", "prayer_qibla", "speedometer", "vehicle_badge", "themes_4k", "smart_advisor", "road_hazard_quick", "weather_widget"),
            broughtFront
        )

        assertEquals(0.40f, clampMiddleWidgetScale(0.20f, "speedometer"), 0.001f)
        assertEquals(5.00f, clampMiddleWidgetScale(6.50f, "speedometer"), 0.001f)
        assertEquals(5.00f, clampMiddleWidgetScale(6.50f, "vehicle_hero"), 0.001f)
        assertEquals(2.80f, clampMiddleWidgetScale(6.50f, "prayer_qibla"), 0.001f)
        assertEquals(-0.65f, clampFreeWidgetOffsetFrac(-1.2f), 0.001f)
        assertEquals(1.65f, clampFreeWidgetOffsetFrac(2.4f), 0.001f)

        val wideWeatherDefault = resolveDefaultMiddleWidgetPosition("weather_widget", isWide = true)
        val wideCarDefault = resolveDefaultMiddleWidgetPosition("vehicle_hero", isWide = true)
        assertTrue(wideWeatherDefault.second < wideCarDefault.second)

        val wideBadgeDefault = resolveDefaultMiddleWidgetPosition("vehicle_badge", isWide = true)
        val wideThemesDefault = resolveDefaultMiddleWidgetPosition("themes_4k", isWide = true)
        assertTrue(wideBadgeDefault.first < 0.25f)
        assertTrue(wideThemesDefault.first < 0.25f)
        assertTrue(wideThemesDefault.second > wideBadgeDefault.second)

        val compactBadgeDefault = resolveDefaultMiddleWidgetPosition("vehicle_badge", isWide = false)
        val compactThemesDefault = resolveDefaultMiddleWidgetPosition("themes_4k", isWide = false)
        assertTrue(compactBadgeDefault.first < 0.30f)
        assertTrue(compactThemesDefault.second > compactBadgeDefault.second)
    }

    @Test
    fun vehicleCatalogSelectionAndColorMatrixWork() {
        assertEquals(19, VehicleBrand.entries.size)
        assertEquals(113, VEHICLE_CATALOG_MODELS.size)
        assertEquals(VehicleBrand.HAVAL, VehicleBrand.fromId("haval"))
        assertEquals(VehicleBrand.TOYOTA, VehicleBrand.fromId("toyota"))
        assertEquals(VehicleBrand.NISSAN, VehicleBrand.fromId("nissan"))
        assertEquals(VehicleBrand.HYUNDAI, VehicleBrand.fromId("hyundai"))
        assertEquals(VehicleBrand.TANK, VehicleBrand.fromId("tank"))
        assertEquals(VehicleBrand.FORD, VehicleBrand.fromId("ford"))
        assertEquals(VehicleBrand.HONDA, VehicleBrand.fromId("honda"))
        assertEquals(VehicleBrand.LEXUS, VehicleBrand.fromId("lexus"))
        assertEquals(VehicleBrand.KIA, VehicleBrand.fromId("kia"))
        assertEquals(VehicleBrand.MERCEDES, VehicleBrand.fromId("mercedes"))
        assertEquals(VehicleBrand.BYD, VehicleBrand.fromId("byd"))
        assertEquals(VehicleBrand.JETOUR, VehicleBrand.fromId("jetour"))
        assertEquals(VehicleBrand.HAVAL, VehicleBrand.fromId("unknown_brand"))

        val havalModels = resolveModelsForBrand(VehicleBrand.HAVAL)
        assertTrue(havalModels.any { it.id == "haval_h9_2026" && it.supports360Turntable && it.isBundledOffline })
        assertTrue(havalModels.any { it.id == "haval_h9_2022" && it.supports360Turntable && it.isBundledOffline })

        val toyotaModels = resolveModelsForBrand(VehicleBrand.TOYOTA)
        assertTrue(toyotaModels.size >= 6)
        assertTrue(toyotaModels.any { it.id == "toyota_prado_2014" && it.supports360Turntable && it.isBundledOffline })
        assertTrue(toyotaModels.any { it.id == "toyota_prado_2012" && it.supports360Turntable && it.isBundledOffline })
        assertTrue(toyotaModels.any { it.id == "toyota_landcruiser_300" && !it.isBundledOffline })

        // Every one of the 7 brands has at least 2 curated models
        for (brand in VehicleBrand.entries) {
            assertTrue("Brand ${brand.id} should have models", resolveModelsForBrand(brand).size >= 2)
        }

        assertEquals(7, VehicleColorOption.entries.size)
        assertEquals(VehicleColorOption.WHITE, VehicleColorOption.fromId("white"))
        assertEquals(VehicleColorOption.GREY, VehicleColorOption.fromId("grey"))
        assertEquals(VehicleColorOption.SAND, VehicleColorOption.fromId("sand"))
        assertEquals(VehicleColorOption.BLACK, VehicleColorOption.fromId("unknown"))

        val prado2014 = resolveVehicleModel("toyota_prado_2014")
        assertEquals("تويوتا برادو 2014–2018 TXL", buildVehicleDisplayName(prado2014, "TXL", VehicleColorOption.GREY))
        val prado = resolveVehicleModel("toyota_prado_2012")
        assertEquals("تويوتا برادو 2012 TXL", buildVehicleDisplayName(prado, "TXL", VehicleColorOption.WHITE))
        val h92026 = resolveVehicleModel("haval_h9_2026")
        assertEquals("هافال H9 2026 بلاك إيديشن", buildVehicleDisplayName(h92026, "بلاك إيديشن", VehicleColorOption.GREY))

        for (model in VEHICLE_CATALOG_MODELS) {
            val coreColors = listOf(VehicleColorOption.BLACK, VehicleColorOption.WHITE, VehicleColorOption.GREY)
            val byColor = coreColors.map { color ->
                val set = resolveVehicleTurntableDrawables(model.id, color)
                assertEquals(5, set.uniqueDrawables.size)
                set
            }
            assertEquals(3, byColor.map { it.front }.distinct().size)
            assertEquals(3, byColor.map { it.frontSide }.distinct().size)
            assertEquals(3, byColor.map { it.side }.distinct().size)
            assertEquals(3, byColor.map { it.rearSide }.distinct().size)
            assertEquals(3, byColor.map { it.rear }.distinct().size)

            val frontKey = resolveNearestCarKeyframe(0f, model.id, "white")
            val sideRightKey = resolveNearestCarKeyframe(90f, model.id, "black")
            val rearKey = resolveNearestCarKeyframe(180f, model.id, "grey")
            val sideLeftKey = resolveNearestCarKeyframe(270f, model.id, "black")
            assertTrue(!sideRightKey.flipX)
            assertTrue(sideLeftKey.flipX)
            assertTrue(frontKey.drawableRes != rearKey.drawableRes)
        }
        assertTrue(VEHICLE_CATALOG_MODELS.all { it.variantsAr.size >= 3 })
    }

    @Test
    fun weatherStylesEffectsAndPreviewResolutionWork() {
        assertEquals(4, WeatherIconStyle.entries.size)
        assertEquals(WeatherIconStyle.VOLUMETRIC_3D, WeatherIconStyle.fromId("volumetric_3d"))
        assertEquals(WeatherIconStyle.MINIMAL_BORDERLESS, WeatherIconStyle.fromId("minimal_borderless"))
        assertEquals(WeatherIconStyle.MOTORSPORT_RADAR, WeatherIconStyle.fromId("motorsport_radar"))
        assertEquals(WeatherIconStyle.FROSTED_NEON_CAPSULE, WeatherIconStyle.fromId("frosted_neon_capsule"))
        assertEquals(WeatherIconStyle.VOLUMETRIC_3D, WeatherIconStyle.fromId("unknown"))

        assertEquals(6, WeatherScreenEffectStyle.entries.size)
        assertEquals(WeatherScreenEffectStyle.DYNAMIC_AUTO, WeatherScreenEffectStyle.fromId("dynamic_auto"))
        assertEquals(WeatherScreenEffectStyle.NEON_RAIN_GLASS, WeatherScreenEffectStyle.fromId("neon_rain_glass"))
        assertEquals(WeatherScreenEffectStyle.VOLUMETRIC_CLOUDS, WeatherScreenEffectStyle.fromId("volumetric_clouds"))
        assertEquals(WeatherScreenEffectStyle.DESERT_DUST_STORM, WeatherScreenEffectStyle.fromId("desert_dust_storm"))
        assertEquals(WeatherScreenEffectStyle.MINIMAL_EDGE_AURA, WeatherScreenEffectStyle.fromId("minimal_edge_aura"))
        assertEquals(WeatherScreenEffectStyle.OFF, WeatherScreenEffectStyle.fromId("off"))

        val liveRain = WeatherUiState.Ready("الرياض", 18, 22, "أمطار", 61, isDay = true, isFromGps = false)
        assertEquals(
            EffectiveWeatherCondition.RAIN,
            resolveEffectiveWeatherVisual(liveRain, WeatherEffectPreviewMode.LIVE_AUTO).category
        )

        val liveWindDust = WeatherUiState.Ready("الرياض", 36, 35, "عاصف", 1, isDay = true, isFromGps = false)
        assertEquals(
            EffectiveWeatherCondition.DUST,
            resolveEffectiveWeatherVisual(liveWindDust, WeatherEffectPreviewMode.LIVE_AUTO).category
        )

        val liveClear = WeatherUiState.Ready("الرياض", 26, 8, "سماء صافية", 0, isDay = true, isFromGps = false)
        assertEquals(
            EffectiveWeatherCondition.DUST,
            resolveEffectiveWeatherVisual(liveClear, WeatherEffectPreviewMode.DUST_SAND).category
        )
        assertEquals(
            EffectiveWeatherCondition.CLOUDY,
            resolveEffectiveWeatherVisual(liveClear, WeatherEffectPreviewMode.CLOUDY).category
        )
        assertEquals(
            EffectiveWeatherCondition.STORM,
            resolveEffectiveWeatherVisual(liveClear, WeatherEffectPreviewMode.THUNDERSTORM).category
        )
    }

    @Test
    fun securityHardeningGuardsRejectSpoofedUrlsSignaturesHostsAndNonFiniteValues() {
        // 1. Fail-closed full SHA-256 certificate compatibility check
        val certA = AppUpdateChecker.computeSha256Hex("release-cert-a".toByteArray())
        val certB = AppUpdateChecker.computeSha256Hex("release-cert-b".toByteArray())
        assertTrue(AppUpdateChecker.isArchiveSignatureCompatible(listOf(certA), listOf(certA)))
        assertFalse(AppUpdateChecker.isArchiveSignatureCompatible(listOf(certA), emptyList()))
        assertFalse(AppUpdateChecker.isArchiveSignatureCompatible(emptyList(), listOf(certA)))
        assertFalse(AppUpdateChecker.isArchiveSignatureCompatible(listOf(certA), listOf(certB)))

        // 2. GitHub release redirect tag & URL validation (rejects traversal, userinfo, query injection, non-repo hosts)
        assertNull(AppUpdateChecker.parseLatestTagFromRedirectUrl("https://github.com/abodos1-cpu/care-theme/releases/tag/../../evil"))
        assertNull(AppUpdateChecker.parseLatestTagFromRedirectUrl("https://github.com/abodos1-cpu/care-theme/releases/tag/v1%20bad"))
        assertNull(AppUpdateChecker.parseLatestTagFromRedirectUrl("https://github.com/abodos1-cpu/care-theme/releases/tag/.."))
        assertEquals(
            "v3.4-b70",
            AppUpdateChecker.parseLatestTagFromRedirectUrl("https://github.com/abodos1-cpu/care-theme/releases/tag/v3.4-b70?utm=1")
        )
        assertNull(AppUpdateChecker.sanitizeRepoUrl("https://github.com/other/care-theme/releases/download/v3.3/car-launcher.apk"))
        assertNull(AppUpdateChecker.sanitizeRepoUrl("https://user:pass@github.com/abodos1-cpu/care-theme/releases/latest"))
        assertNull(AppUpdateChecker.sanitizeRepoUrl("https://github.com/abodos1-cpu/care-theme/releases/../../other"))
        assertNull(AppUpdateChecker.sanitizeRepoUrl("http://github.com/abodos1-cpu/care-theme/releases/latest"))

        // 3. OBD-II Wi-Fi host validation
        assertTrue(isValidObdWifiHost("192.168.0.10"))
        assertTrue(isValidObdWifiHost("obd-adapter.local"))
        assertFalse(isValidObdWifiHost(""))
        assertFalse(isValidObdWifiHost("192.168.0.10; rm -rf /"))
        assertFalse(isValidObdWifiHost(".."))
        assertFalse(isValidObdWifiHost(".192.168.0.1"))
        assertFalse(isValidObdWifiHost("192.168.0.1."))
        assertFalse(isValidObdWifiHost("user@192.168.0.1"))

        // 4. IEEE-754 NaN/Infinity sanitization on preference clamping & glass alpha
        assertEquals(1.0f, clampMiddleWidgetScale(Float.NaN, "speedometer"), 0.001f)
        assertEquals(1.0f, clampMiddleWidgetScale(Float.POSITIVE_INFINITY, "weather_widget"), 0.001f)
        assertEquals(0.50f, clampFreeWidgetOffsetFrac(Float.NaN), 0.001f)
        assertEquals(1.08f, clampBarIconScale(Float.NEGATIVE_INFINITY), 0.001f)
        assertEquals(0.50f, clampMiniMapWidthFraction(Float.NaN), 0.001f)
        assertEquals(0.78f, clampMiniMapHeightFraction(Float.NaN), 0.001f)
        val glass = resolveHudGlassColor(HudBackgroundStyle.OBSIDIAN_GLASS, CockpitAccentTheme.LUXURY_GOLD, Float.NaN)
        assertTrue(glass.alpha.isFinite())
        assertEquals(0.28f, glass.alpha, 0.01f)
    }

    @Test
    fun dockAppShortcutsCrossPageSwapAndNavigationAppClassificationWork() {
        // 1. Dock shortcut package key encoding, validation, and sanitization
        assertEquals("app:com.google.android.youtube", dockAppKey("com.google.android.youtube"))
        assertEquals("app:net.osmand.plus", dockAppKey(" net.osmand.plus "))
        assertNull(dockAppKey(""))
        assertNull(dockAppKey("bad,pkg"))
        assertNull(dockAppKey("app:bad"))
        assertNull(dockAppKey("no_dots"))
        assertTrue(isValidDockAppPackage("com.waze"))
        assertFalse(isValidDockAppPackage("com.bad package"))
        assertTrue(isDockAppShortcutKey("app:com.google.android.youtube"))
        assertEquals("com.google.android.youtube", parseDockAppPackage("app:com.google.android.youtube"))
        assertNull(parseDockAppPackage("navigation"))
        assertNull(parseDockAppPackage("app:invalid,pkg"))
        assertTrue(isValidDockEntryKey("navigation"))
        assertTrue(isValidDockEntryKey("app:com.google.android.youtube"))
        assertFalse(isValidDockEntryKey("unknown_route"))

        // 2. Preserving app shortcuts alongside built-in dock routes across normalize / swap / move
        val rawDock = listOf(
            "apps",
            "navigation",
            "app:com.google.android.youtube",
            "unknown_junk",
            "media",
            "app:com.google.android.youtube", // duplicate
            "app:net.osmand",
            "phone"
        )
        val normalizedDock = normalizeDockKeys(rawDock)
        assertEquals(
            listOf(
                "apps",
                "navigation",
                "app:com.google.android.youtube",
                "media",
                "app:net.osmand",
                "phone"
            ),
            normalizedDock
        )

        val swappedDock = swapDockKeys(normalizedDock, "app:com.google.android.youtube", "apps")
        assertEquals("app:com.google.android.youtube", swappedDock[0])
        assertEquals("apps", swappedDock[2])

        val movedDock = moveDockKeyToIndex(normalizedDock, "phone", 1)
        assertEquals("phone", movedDock[1])
        assertEquals(6, movedDock.size)

        // 3. Navigation app detection & display name resolution (Google Maps, OsmAnd, Waze, Built-in)
        assertTrue(isLikelyNavigationPackageOrLabel("com.google.android.apps.maps", "Maps"))
        assertTrue(isLikelyNavigationPackageOrLabel("net.osmand", "OsmAnd"))
        assertTrue(isLikelyNavigationPackageOrLabel("net.osmand.plus", "OsmAnd+"))
        assertTrue(isLikelyNavigationPackageOrLabel("com.waze", "Waze"))
        assertTrue(isLikelyNavigationPackageOrLabel("com.custom.navigator", "خرائط البر"))
        assertFalse(isLikelyNavigationPackageOrLabel("com.google.android.youtube", "YouTube"))
        assertFalse(isLikelyNavigationPackageOrLabel("com.google.android.googlequicksearchbox", "Google"))

        assertTrue(
            navigationAppPriorityScore("com.google.android.apps.maps", "Maps") >
                navigationAppPriorityScore("net.osmand", "OsmAnd")
        )
        assertTrue(
            navigationAppPriorityScore("net.osmand", "OsmAnd") >
                navigationAppPriorityScore("com.unknown.other", "خرائط")
        )

        val fakeInstalled = listOf(
            InstalledAppInfo("net.osmand.plus", "أوسمند بلس", null, DeviceAppCategory.GOOGLE_NAV, 100),
            InstalledAppInfo("com.waze", "ويز", null, DeviceAppCategory.GOOGLE_NAV, 90)
        )
        assertEquals("خريطة الشاشة", resolvePreferredNavigationDisplayName(NAV_APP_BUILTIN_MAP, fakeInstalled))
        assertEquals("قوقل ماب", resolvePreferredNavigationDisplayName("", fakeInstalled))
        assertEquals("أوسمند بلس", resolvePreferredNavigationDisplayName("net.osmand.plus", fakeInstalled))
        assertEquals("OsmAnd", resolvePreferredNavigationDisplayName("net.osmand", emptyList()))
        assertEquals("Waze", resolvePreferredNavigationDisplayName("com.waze", emptyList()))
    }

    @Test
    fun singleDeviceBindingActivationAndGeoUriValidationWork() {
        // 1. Placeholder detection never activates restrictions accidentally
        assertFalse(DeviceLicenseManager.isConfiguredSecretValue(""))
        assertFalse(DeviceLicenseManager.isConfiguredSecretValue("optional_authorized_device_id_here"))
        assertFalse(DeviceLicenseManager.isConfiguredSecretValue("optional_activation_secret_here"))
        assertTrue(DeviceLicenseManager.isConfiguredSecretValue("my-real-secret-key-99"))

        // 2. Deterministic hardware device ID formatting and normalization
        val devA = DeviceLicenseManager.computeDeviceId(
            androidId = "a1b2c3d4e5f60708",
            packageName = "com.aistudio.havalh9.dashkx",
            certDigestHex = "89:AC:1F:A7"
        )
        val devB = DeviceLicenseManager.computeDeviceId(
            androidId = "ffeeddccbbaa9988",
            packageName = "com.aistudio.havalh9.dashkx",
            certDigestHex = "89:AC:1F:A7"
        )
        assertTrue(Regex("^HV9-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}$").matches(devA))
        assertFalse(devA == devB)
        assertEquals(devA, DeviceLicenseManager.normalizeDeviceIdOrNull(devA.lowercase().replace("-", "")))
        assertNull(DeviceLicenseManager.normalizeDeviceIdOrNull("invalid-id"))

        val parsedAllow = DeviceLicenseManager.parseAuthorizedDeviceIds("$devA, bad_id , ${devB.lowercase()}")
        assertEquals(listOf(devA, devB), parsedAllow)

        // 3. Pinned-device mode blocks foreign screens and unlocks pinned screen
        val idA = DeviceIdentitySnapshot(devA, "CERT_HASH_A", "89:AC:1F:A7", hasValidSignature = true)
        val idB = DeviceIdentitySnapshot(devB, "CERT_HASH_A", "89:AC:1F:A7", hasValidSignature = true)
        val pinnedUnlocked = DeviceLicenseManager.evaluateAccessState(
            identity = idA,
            settings = CockpitSettings(),
            authorizedIds = listOf(devA),
            activationSecret = ""
        )
        assertFalse(pinnedUnlocked.isLocked)
        assertEquals(LicenseProtectionMode.DEVICE_PINNED, pinnedUnlocked.mode)

        val pinnedForeignBlocked = DeviceLicenseManager.evaluateAccessState(
            identity = idB,
            settings = CockpitSettings(),
            authorizedIds = listOf(devA),
            activationSecret = ""
        )
        assertTrue(pinnedForeignBlocked.isLocked)
        assertEquals(LicenseLockReason.DEVICE_NOT_AUTHORIZED, pinnedForeignBlocked.lockReason)

        // 4. HMAC-SHA256 activation code + anti-cloning DataStore binding proof
        val secret = "haval-h9-owner-secret-2026"
        val codeA = DeviceLicenseManager.generateActivationCode(secret, devA)!!
        assertTrue(Regex("^[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}$").matches(codeA))
        assertTrue(DeviceLicenseManager.verifyActivationCode(secret, devA, codeA))
        assertTrue(DeviceLicenseManager.verifyActivationCode(secret, devA, codeA.lowercase().replace("-", " ")))
        assertFalse(DeviceLicenseManager.verifyActivationCode(secret, devB, codeA))

        val proofA = DeviceLicenseManager.computeBindingProof(devA, "CERT_HASH_A", secret)
        val savedSettings = CockpitSettings(
            activatedDeviceId = devA,
            activationProofDigest = proofA,
            activationCertDigest = "CERT_HASH_A"
        )
        assertFalse(
            DeviceLicenseManager.evaluateAccessState(
                identity = idA,
                settings = savedSettings,
                authorizedIds = emptyList(),
                activationSecret = secret
            ).isLocked
        )
        // Copying DataStore backup onto Device B or tampered signing certificate fails!
        assertTrue(
            DeviceLicenseManager.evaluateAccessState(
                identity = idB,
                settings = savedSettings,
                authorizedIds = emptyList(),
                activationSecret = secret
            ).isLocked
        )
        val tamperedIdA = idA.copy(hasValidSignature = false)
        assertEquals(
            LicenseLockReason.TAMPERED_SIGNATURE,
            DeviceLicenseManager.evaluateAccessState(
                identity = tamperedIdA,
                settings = savedSettings,
                authorizedIds = listOf(devA),
                activationSecret = secret
            ).lockReason
        )

        // 5. Brute-force lockout backoff escalation
        assertEquals(0L, DeviceLicenseManager.computeLockoutDurationMillis(4))
        assertEquals(30_000L, DeviceLicenseManager.computeLockoutDurationMillis(5))
        assertEquals(60_000L, DeviceLicenseManager.computeLockoutDurationMillis(8))
        assertEquals(300_000L, DeviceLicenseManager.computeLockoutDurationMillis(10))

        // 6. Locale-safe geo URI bounds validation
        assertEquals(
            "geo:24.713600,46.675300?q=24.713600,46.675300",
            buildValidatedNavigationGeoUriString(24.7136, 46.6753, null)
        )
        assertEquals(
            "geo:0,0?q=",
            buildValidatedNavigationGeoUriString(Double.NaN, 46.6753, null)
        )
        assertEquals(
            "geo:0,0?q=",
            buildValidatedNavigationGeoUriString(95.0, 46.6753, null)
        )
    }

    @Test
    fun cloudLicenseRulesCooldownOfflineGraceAndAdminChecksWork() {
        // 1. Activation code normalization and CSPRNG generation
        assertEquals("HV9-ABCD-2345-EFGH", CloudLicenseRules.normalizeActivationCodeIdOrNull("hv9 abcd 2345 efgh"))
        assertEquals("HV9-ABCD-2345-EFGH", CloudLicenseRules.normalizeActivationCodeIdOrNull("ABCD2345EFGH"))
        assertNull(CloudLicenseRules.normalizeActivationCodeIdOrNull(""))
        assertNull(CloudLicenseRules.normalizeActivationCodeIdOrNull("abc"))

        val generated = CloudLicenseRules.generateOneTimeCodeId()
        assertTrue(Regex("^HV9-[2-9A-HJ-NP-Z]{4}-[2-9A-HJ-NP-Z]{4}-[2-9A-HJ-NP-Z]{4}$").matches(generated))
        assertEquals(generated, CloudLicenseRules.normalizeActivationCodeIdOrNull(generated))

        // 2. 60-day transfer cooldown & admin override math
        val nowMs = 1_780_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        fun licenseAt(daysAgo: Long, immediate: Boolean = false) = CloudDeviceLicense(
            userId = "uid1",
            ownerEmail = "user@gmail.com",
            boundDeviceId = "HV9-1111-2222-3333",
            boundCertPrefix = "89:AC:1F:A7",
            activationCodeId = "HV9-AAAA-BBBB-CCCC",
            status = "active",
            allowImmediateTransfer = immediate,
            lastTransferAt = Timestamp(java.util.Date(nowMs - daysAgo * dayMs))
        )

        assertEquals(TRANSFER_COOLDOWN_DAYS, CloudLicenseRules.remainingTransferCooldownDays(licenseAt(0L), nowMs))
        assertEquals(30L, CloudLicenseRules.remainingTransferCooldownDays(licenseAt(30L), nowMs))
        assertEquals(1L, CloudLicenseRules.remainingTransferCooldownDays(licenseAt(59L), nowMs))
        assertEquals(0L, CloudLicenseRules.remainingTransferCooldownDays(licenseAt(60L), nowMs))
        assertEquals(0L, CloudLicenseRules.remainingTransferCooldownDays(licenseAt(1L, immediate = true), nowMs))

        // 3. 30-day offline grace validation (matching uid, active status, valid device binding, <= 30 days)
        assertTrue(
            CloudLicenseRules.isOfflineGraceValid(
                cachedUid = "uid1",
                currentUid = "uid1",
                lastVerifiedMillis = nowMs - (10L * dayMs),
                savedDeviceBindingValid = true,
                cachedStatus = "active",
                nowMillis = nowMs
            )
        )
        assertFalse(
            CloudLicenseRules.isOfflineGraceValid(
                cachedUid = "uid1",
                currentUid = "uid1",
                lastVerifiedMillis = nowMs - (OFFLINE_GRACE_MILLIS + 1000L),
                savedDeviceBindingValid = true,
                cachedStatus = "active",
                nowMillis = nowMs
            )
        )
        assertFalse(
            CloudLicenseRules.isOfflineGraceValid(
                cachedUid = "uid1",
                currentUid = "uid2",
                lastVerifiedMillis = nowMs - (2L * dayMs),
                savedDeviceBindingValid = true,
                cachedStatus = "active",
                nowMillis = nowMs
            )
        )
        assertFalse(
            CloudLicenseRules.isOfflineGraceValid(
                cachedUid = "uid1",
                currentUid = "uid1",
                lastVerifiedMillis = nowMs - (2L * dayMs),
                savedDeviceBindingValid = false,
                cachedStatus = "active",
                nowMillis = nowMs
            )
        )
        assertFalse(
            CloudLicenseRules.isOfflineGraceValid(
                cachedUid = "uid1",
                currentUid = "uid1",
                lastVerifiedMillis = nowMs - (2L * dayMs),
                savedDeviceBindingValid = true,
                cachedStatus = "revoked",
                nowMillis = nowMs
            )
        )

        // 4. Verified owner-admin email check
        assertTrue(CloudLicenseRules.isVerifiedAdmin(OWNER_ADMIN_EMAIL.uppercase(), isEmailVerified = true))
        assertFalse(CloudLicenseRules.isVerifiedAdmin(OWNER_ADMIN_EMAIL, isEmailVerified = false))
        assertFalse(CloudLicenseRules.isVerifiedAdmin("other@gmail.com", isEmailVerified = true))

        // 5. Permanent hardware-bound activation across car ACC-off/screen restarts (no 30-day expiry)
        assertTrue(
            CloudLicenseRules.isPermanentDeviceActivationValid(
                cachedUid = "uid1",
                currentUid = "uid1",
                savedDeviceBindingValid = true,
                cachedStatus = "active"
            )
        )
        assertFalse(
            CloudLicenseRules.isPermanentDeviceActivationValid(
                cachedUid = "",
                currentUid = "",
                savedDeviceBindingValid = true,
                cachedStatus = "active"
            )
        )
        assertFalse(
            CloudLicenseRules.isPermanentDeviceActivationValid(
                cachedUid = "uid1",
                currentUid = "uid2",
                savedDeviceBindingValid = true,
                cachedStatus = "active"
            )
        )
        assertFalse(
            CloudLicenseRules.isPermanentDeviceActivationValid(
                cachedUid = "uid1",
                currentUid = "uid1",
                savedDeviceBindingValid = false, // screen formatted / Device ID changed
                cachedStatus = "active"
            )
        )
        assertFalse(
            CloudLicenseRules.isPermanentDeviceActivationValid(
                cachedUid = "uid1",
                currentUid = "uid1",
                savedDeviceBindingValid = true,
                cachedStatus = "revoked"
            )
        )
        assertEquals("", CockpitSettings().cloudLicenseEmail)
    }

    @Test
    fun vehicleVinDecoder_validatesDecodesAndEnforcesOnceDailyReminder() {
        assertEquals("LGWFF6A59NH123456", VehicleVinDecoder.normalizeVin(" lgwff6a59-nh123456 "))
        assertTrue(VehicleVinDecoder.isValidVinFormat("LGWFF6A59NH123456"))
        assertFalse(VehicleVinDecoder.isValidVinFormat("LGWFF6A59IH123456")) // I forbidden
        assertFalse(VehicleVinDecoder.isValidVinFormat("LGWFF6A59OH123456")) // O forbidden
        assertFalse(VehicleVinDecoder.isValidVinFormat("LGWFF6A59QH123456")) // Q forbidden
        assertFalse(VehicleVinDecoder.isValidVinFormat("SHORT123"))

        val haval = VehicleVinDecoder.decodeOffline("LGWFF6A59NH123456")
        assertTrue(haval.make.contains("HAVAL", ignoreCase = true))
        assertEquals("2022", haval.modelYear)
        assertEquals("الصين", haval.countryAr)

        val toyota = VehicleVinDecoder.decodeOffline("JTMHU09J8R4123456")
        assertTrue(toyota.make.contains("Toyota", ignoreCase = true))
        assertEquals("2024", toyota.modelYear)
        assertEquals("اليابان", toyota.countryAr)

        // Daily reminder rules: only once per day after initial prompt, never when VIN saved
        assertFalse(
            VehicleVinDecoder.shouldShowDailyVinReminder(
                savedVin = "LGWFF6A59NH123456",
                initialPromptShown = true,
                lastReminderDayKey = "2026-12-15",
                todayKey = "2026-12-16"
            )
        )
        assertFalse(
            VehicleVinDecoder.shouldShowDailyVinReminder(
                savedVin = "",
                initialPromptShown = false,
                lastReminderDayKey = "",
                todayKey = "2026-12-16"
            )
        )
        assertFalse(
            VehicleVinDecoder.shouldShowDailyVinReminder(
                savedVin = "",
                initialPromptShown = true,
                lastReminderDayKey = "2026-12-16",
                todayKey = "2026-12-16"
            )
        )
        assertTrue(
            VehicleVinDecoder.shouldShowDailyVinReminder(
                savedVin = "",
                initialPromptShown = true,
                lastReminderDayKey = "2026-12-15",
                todayKey = "2026-12-16"
            )
        )
    }

    @Test
    fun parseObdMode09Vin_extractsAsciiVinFromMultiFrameEcuResponse() {
        // ASCII hex for "LGWFF6A59NH123456" prefixed with ISO-TP Mode 09 PID 02 (49 02 01)
        val raw = """
            014
            0: 49 02 01 4C 47 57
            1: 46 46 36 41 35 39 4E
            2: 48 31 32 33 34 35 36
        """.trimIndent()
        assertEquals("LGWFF6A59NH123456", parseObdMode09Vin(raw))
        assertNull(parseObdMode09Vin("NO DATA"))
    }

    @Test
    fun settingsCatalog_hasStructuredSubTabsForEveryMainTabAndAccurateSearch() {
        // 7 top-level tabs: LAUNCHER_UPDATES opens directly in 1 tap; the other 6 group >= 3 sub-tabs each
        val mainTabs = com.example.ui.screens.SettingsMainTab.entries
        assertEquals(7, mainTabs.size)
        assertTrue(mainTabs.contains(com.example.ui.screens.SettingsMainTab.LAUNCHER_UPDATES))
        assertEquals(1, com.example.ui.screens.SettingsMainTab.LAUNCHER_UPDATES.subTabs().size)
        mainTabs.filter { it != com.example.ui.screens.SettingsMainTab.LAUNCHER_UPDATES }.forEach { tab ->
            assertTrue("Expected >= 3 sub-tabs for ${tab.id}", tab.subTabs().size >= 3)
        }

        // Every sub-tab should be discoverable through the search catalog
        val catalogSubTabs = com.example.ui.screens.SettingsSearchCatalog.entries.map { it.subTab }.toSet()
        assertEquals(com.example.ui.screens.SettingsSubTab.entries.toSet(), catalogSubTabs)

        // Direct search for launcher & updates maps to top-level LAUNCHER_UPDATES tab
        val launcherResults = com.example.ui.screens.SettingsSearchCatalog.search("تحديث")
        assertTrue(launcherResults.any { it.mainTab == com.example.ui.screens.SettingsMainTab.LAUNCHER_UPDATES })
        val homeResults = com.example.ui.screens.SettingsSearchCatalog.search("لانشر")
        assertTrue(homeResults.any { it.mainTab == com.example.ui.screens.SettingsMainTab.LAUNCHER_UPDATES })

        // Arabic normalization & English keyword search tests
        val vinResults = com.example.ui.screens.SettingsSearchCatalog.search("شاصي")
        assertTrue(vinResults.isNotEmpty())
        assertEquals(com.example.ui.screens.SettingsSubTab.SMART_ADVISOR_VIN, vinResults.first().subTab)

        val wallpaperResults = com.example.ui.screens.SettingsSearchCatalog.search("خلفيه")
        assertTrue(wallpaperResults.any { it.subTab == com.example.ui.screens.SettingsSubTab.WALLPAPERS })

        val obdResults = com.example.ui.screens.SettingsSearchCatalog.search("OBD2")
        assertTrue(obdResults.any { it.subTab == com.example.ui.screens.SettingsSubTab.OBD2_CONNECTION })

        val tempResults = com.example.ui.screens.SettingsSearchCatalog.search("حرارة القير")
        assertTrue(tempResults.any { it.subTab == com.example.ui.screens.SettingsSubTab.SAFETY_LIMITS })

        val emptyResults = com.example.ui.screens.SettingsSearchCatalog.search("   ")
        assertTrue(emptyResults.isEmpty())
    }

    @Test
    fun smartAdvisorWidget_defaultsDirectlyUnderThemes4kAndSupportsScaling() {
        val wideThemesPos = com.example.data.preferences.resolveDefaultMiddleWidgetPosition("themes_4k", isWide = true)
        val wideAdvisorPos = com.example.data.preferences.resolveDefaultMiddleWidgetPosition("smart_advisor", isWide = true)
        assertEquals(wideThemesPos.first, wideAdvisorPos.first, 0.001f)
        assertTrue("Smart Advisor should sit below Themes 4K on wide layout", wideAdvisorPos.second > wideThemesPos.second)

        val compactThemesPos = com.example.data.preferences.resolveDefaultMiddleWidgetPosition("themes_4k", isWide = false)
        val compactAdvisorPos = com.example.data.preferences.resolveDefaultMiddleWidgetPosition("smart_advisor", isWide = false)
        assertEquals(compactThemesPos.first, compactAdvisorPos.first, 0.001f)
        assertTrue("Smart Advisor should sit below Themes 4K on compact layout", compactAdvisorPos.second > compactThemesPos.second)

        val defaults = com.example.data.preferences.CockpitSettings()
        assertTrue(defaults.showHomeSmartAdvisor)
        assertTrue(defaults.homeSmartAdvisorScale < 1.0f)
        assertEquals(0.40f, clampMiddleWidgetScale(0.10f, "smart_advisor"), 0.001f)
        assertEquals(2.80f, clampMiddleWidgetScale(4.50f, "smart_advisor"), 0.001f)
    }

    @Test
    fun securityHardeningGuards_blockUntrustedHostsRedirectsAndMaskPiiLogs() {
        // OBD Wi-Fi host allowlist: permit only RFC1918 LAN IPs and .local mDNS
        assertTrue(isValidObdWifiHost("192.168.0.10"))
        assertTrue(isValidObdWifiHost("10.0.0.10"))
        assertTrue(isValidObdWifiHost("172.16.1.5"))
        assertTrue(isValidObdWifiHost("172.31.255.254"))
        assertTrue(isValidObdWifiHost("obd-adapter.local"))
        assertFalse(isValidObdWifiHost("127.0.0.1"))
        assertFalse(isValidObdWifiHost("169.254.169.254"))
        assertFalse(isValidObdWifiHost("8.8.8.8"))
        assertFalse(isValidObdWifiHost("172.32.0.1"))
        assertFalse(isValidObdWifiHost("evil.example.com"))

        // OTA update download redirect host allowlist
        assertTrue(AppUpdateChecker.isAllowedDownloadRedirectHost("github.com"))
        assertTrue(AppUpdateChecker.isAllowedDownloadRedirectHost("api.github.com"))
        assertTrue(AppUpdateChecker.isAllowedDownloadRedirectHost("objects.githubusercontent.com"))
        assertTrue(AppUpdateChecker.isAllowedDownloadRedirectHost("release-assets.githubusercontent.com"))
        assertFalse(AppUpdateChecker.isAllowedDownloadRedirectHost("evil.example.com"))
        assertFalse(AppUpdateChecker.isAllowedDownloadRedirectHost("github.com.evil.com"))
        assertFalse(AppUpdateChecker.isAllowedDownloadRedirectHost("169.254.169.254"))

        // WebMap tile host allowlist
        assertTrue(com.example.ui.components.isAllowedWebMapTileHost("mt0.google.com"))
        assertTrue(com.example.ui.components.isAllowedWebMapTileHost("a.basemaps.cartocdn.com"))
        assertTrue(com.example.ui.components.isAllowedWebMapTileHost("server.arcgisonline.com"))
        assertTrue(com.example.ui.components.isAllowedWebMapTileHost("tile.openstreetmap.org"))
        assertTrue(com.example.ui.components.isAllowedWebMapTileHost("localhost"))
        assertFalse(com.example.ui.components.isAllowedWebMapTileHost("evil.example.com"))
        assertFalse(com.example.ui.components.isAllowedWebMapTileHost("google.com.evil.com"))

        // Firestore error log email masking
        assertEquals("ab***@gmail.com", com.example.data.security.maskEmailForLogs("abodos1@gmail.com"))
        assertEquals("a***@test.org", com.example.data.security.maskEmailForLogs("a@test.org"))
        assertEquals("***", com.example.data.security.maskEmailForLogs("not-an-email"))
        assertNull(com.example.data.security.maskEmailForLogs("   "))
    }

    @Test
    fun advisorHealthEngine_evaluatesLiveObdSeverityPromptsAndClipboardReport() {
        val disconnected = com.example.data.telemetry.ObdLiveSnapshot()
        val needsVin = com.example.data.advisor.AdvisorHealthEngine.evaluate(
            obd = disconnected,
            hasVehicleVin = false,
            overdueMaintenanceCount = 0
        )
        assertEquals(com.example.data.advisor.AdvisorHealthLevel.NEEDS_VIN, needsVin.level)
        assertEquals(5, needsVin.suggestedPromptsAr.size)

        val healthyConnected = com.example.data.telemetry.ObdLiveSnapshot(
            status = com.example.data.telemetry.ObdConnectionStatus.CONNECTED,
            engineTempC = 91,
            gearboxTempC = 84,
            batteryVolts = 13.8f,
            tpmsReading = com.example.data.telemetry.TpmsQuadReading(35, 35, 34, 34)
        )
        val optimal = com.example.data.advisor.AdvisorHealthEngine.evaluate(
            obd = healthyConnected,
            hasVehicleVin = true,
            overdueMaintenanceCount = 0
        )
        assertEquals(com.example.data.advisor.AdvisorHealthLevel.OPTIMAL, optimal.level)
        assertTrue(optimal.alertsAr.isEmpty())

        val criticalOverheat = healthyConnected.copy(
            engineTempC = 108,
            tpmsReading = com.example.data.telemetry.TpmsQuadReading(24, 35, 34, 34)
        )
        val critical = com.example.data.advisor.AdvisorHealthEngine.evaluate(
            obd = criticalOverheat,
            hasVehicleVin = true,
            overdueMaintenanceCount = 1
        )
        assertEquals(com.example.data.advisor.AdvisorHealthLevel.CRITICAL, critical.level)
        assertTrue(critical.alertsAr.size >= 3)
        assertTrue(critical.suggestedPromptsAr.first().contains("108"))

        val formatted = com.example.data.advisor.AdvisorHealthEngine.formatReportForClipboard(
            com.example.data.advisor.SmartVehicleSpecsReport(
                vin = "LGWFF6A59NH123456",
                vehicleTitleAr = "هافال H9 2024",
                engineTempNormalAr = "85°C – 98°C",
                tirePressureRecommendedAr = "35 PSI",
                smartAdvice = listOf("افحص مستوى سائل التبريد قبل السفر")
            )
        )
        assertTrue(formatted.contains("LGWFF6A59NH123456"))
        assertTrue(formatted.contains("85°C – 98°C"))
        assertTrue(formatted.contains("35 PSI"))
        assertTrue(formatted.contains("OBD2"))
    }

    @Test
    fun roadHazardEngine_smartBackOffsetAntiFalseAlertRulesAndRadarSeverityWork() {
        val baseLat = 24.7136
        val baseLon = 46.6753

        // 1. Smart Back-Offset: walks 25m (city) or 40m (highway) backward along last 10s GPS trail
        val trailEngine = com.example.data.hazard.RoadHazardEngine()
        val t0 = 1_000_000L
        for (i in 0..8) {
            val (lat, lon) = com.example.data.hazard.RoadHazardEngine.projectPoint(baseLat, baseLon, 0f, i * 10.0)
            trailEngine.recordBreadCrumb(lat, lon, headingDeg = 0f, speedKmh = 45, timestampMillis = t0 + i * 1_000L)
        }
        val (curLat, curLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(baseLat, baseLon, 0f, 80.0)
        val backOffsetCity = trailEngine.resolveBackOffsetPoint(
            currentLat = curLat,
            currentLon = curLon,
            currentHeadingDeg = 0f,
            currentSpeedKmh = 45,
            backOffsetEnabled = true,
            nowMillis = t0 + 8_500L
        )
        assertEquals(25, backOffsetCity.appliedOffsetMeters)
        val shiftedDist = com.example.data.hazard.RoadHazardEngine.distanceMeters(
            curLat, curLon, backOffsetCity.latitude, backOffsetCity.longitude
        )
        assertTrue("Expected ~25m back-offset, got $shiftedDist", shiftedDist in 23.0..27.0)
        assertTrue("Pin should be south of current position when driving north", backOffsetCity.latitude < curLat)

        val disabledOffset = trailEngine.resolveBackOffsetPoint(
            currentLat = curLat,
            currentLon = curLon,
            currentHeadingDeg = 0f,
            currentSpeedKmh = 45,
            backOffsetEnabled = false,
            nowMillis = t0 + 8_500L
        )
        assertEquals(0, disabledOffset.appliedOffsetMeters)

        // 2. Speed-adaptive alert radius (Rule 3)
        assertEquals(135, com.example.data.hazard.RoadHazardEngine.adaptiveAlertRadiusMeters(40))
        assertEquals(450, com.example.data.hazard.RoadHazardEngine.adaptiveAlertRadiusMeters(110))
        assertEquals(500, com.example.data.hazard.RoadHazardEngine.adaptiveAlertRadiusMeters(125))

        // 3. Rule 1 (Heading filter): Northbound highway bump must NOT alert southbound car, unless bothDirections=true
        val (northBumpLat, northBumpLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(baseLat, baseLon, 0f, 100.0)
        val directionalBump = com.example.data.hazard.RoadHazardEntity(
            id = "h_north_bump",
            typeId = com.example.data.hazard.RoadHazardType.SPEED_BUMP.id,
            titleAr = com.example.data.hazard.RoadHazardType.SPEED_BUMP.labelAr,
            latitude = northBumpLat,
            longitude = northBumpLon,
            headingDeg = 0f,
            bothDirections = false
        )
        val alertEngine = com.example.data.hazard.RoadHazardEngine()
        val approachingNorth = alertEngine.evaluateApproaching(
            hazards = listOf(directionalBump),
            currentLat = baseLat,
            currentLon = baseLon,
            currentHeadingDeg = 0f,
            currentSpeedKmh = 45,
            nowMillis = 2_000_000L
        )
        assertNotNull(approachingNorth)
        assertTrue(approachingNorth!!.shouldPlayAudioNow)
        assertTrue(approachingNorth.distanceMeters in 95..105)

        // Opposite direction from north of the bump driving south (180°) -> ignored
        val (northOfBumpLat, northOfBumpLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(northBumpLat, northBumpLon, 0f, 100.0)
        val oppositeEngine = com.example.data.hazard.RoadHazardEngine()
        assertNull(
            oppositeEngine.evaluateApproaching(
                hazards = listOf(directionalBump),
                currentLat = northOfBumpLat,
                currentLon = northOfBumpLon,
                currentHeadingDeg = 180f,
                currentSpeedKmh = 45,
                nowMillis = 2_000_000L
            )
        )
        // Same southbound approach with bothDirections=true -> alerts
        val biDirBump = directionalBump.copy(id = "h_bidir", bothDirections = true)
        assertNotNull(
            oppositeEngine.evaluateApproaching(
                hazards = listOf(biDirBump),
                currentLat = northOfBumpLat,
                currentLon = northOfBumpLon,
                currentHeadingDeg = 180f,
                currentSpeedKmh = 45,
                nowMillis = 2_000_500L
            )
        )

        // 4. Rule 2 (Parallel street & receding check): point 55m east of road must NOT alert
        val (aheadLat, aheadLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(baseLat, baseLon, 0f, 100.0)
        val (parallelLat, parallelLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(aheadLat, aheadLon, 90f, 55.0)
        val parallelHazard = com.example.data.hazard.RoadHazardEntity(
            id = "h_parallel",
            typeId = com.example.data.hazard.RoadHazardType.POTHOLE.id,
            titleAr = com.example.data.hazard.RoadHazardType.POTHOLE.labelAr,
            latitude = parallelLat,
            longitude = parallelLon,
            headingDeg = 0f,
            bothDirections = true
        )
        val parallelEngine = com.example.data.hazard.RoadHazardEngine()
        assertNull(
            parallelEngine.evaluateApproaching(
                hazards = listOf(parallelHazard),
                currentLat = baseLat,
                currentLon = baseLon,
                currentHeadingDeg = 0f,
                currentSpeedKmh = 45,
                nowMillis = 2_100_000L
            )
        )

        // 5. Rule 4 (Cooldown): after passing (<15m) or dismissing, stopped car at traffic light does NOT re-alert
        val cooldownEngine = com.example.data.hazard.RoadHazardEngine()
        val firstHit = cooldownEngine.evaluateApproaching(
            hazards = listOf(directionalBump),
            currentLat = baseLat,
            currentLon = baseLon,
            currentHeadingDeg = 0f,
            currentSpeedKmh = 45,
            nowMillis = 3_000_000L
        )
        assertNotNull(firstHit)
        assertTrue(firstHit!!.shouldPlayAudioNow)
        // Second evaluation while still approaching: banner stays visible, audio NOT repeated
        val (closerLat, closerLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(baseLat, baseLon, 0f, 35.0)
        val secondHit = cooldownEngine.evaluateApproaching(
            hazards = listOf(directionalBump),
            currentLat = closerLat,
            currentLon = closerLon,
            currentHeadingDeg = 0f,
            currentSpeedKmh = 40,
            nowMillis = 3_003_000L
        )
        assertNotNull(secondHit)
        assertFalse(secondHit!!.shouldPlayAudioNow)
        // Pass over bump (<15m) -> enters passed cooldown
        val (overLat, overLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(northBumpLat, northBumpLon, 180f, 8.0)
        assertNull(
            cooldownEngine.evaluateApproaching(
                hazards = listOf(directionalBump),
                currentLat = overLat,
                currentLon = overLon,
                currentHeadingDeg = 0f,
                currentSpeedKmh = 20,
                nowMillis = 3_006_000L
            )
        )
        // Even if GPS drifts back 25m south while stuck at nearby signal -> stays suppressed
        val (driftBackLat, driftBackLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(northBumpLat, northBumpLon, 180f, 25.0)
        assertNull(
            cooldownEngine.evaluateApproaching(
                hazards = listOf(directionalBump),
                currentLat = driftBackLat,
                currentLon = driftBackLon,
                currentHeadingDeg = 0f,
                currentSpeedKmh = 10,
                nowMillis = 3_015_000L
            )
        )

        // 6. Rule 5 (Speed-conditional Radar): <= limit -> CALM_VISUAL (silent); > limit -> OVERSPEED_CRITICAL (voice)
        val (radarLat, radarLon) = com.example.data.hazard.RoadHazardEngine.projectPoint(baseLat, baseLon, 0f, 300.0)
        val radar100 = com.example.data.hazard.RoadHazardEntity(
            id = "h_radar_100",
            typeId = com.example.data.hazard.RoadHazardType.RADAR.id,
            titleAr = com.example.data.hazard.RoadHazardType.RADAR.labelAr,
            latitude = radarLat,
            longitude = radarLon,
            headingDeg = 0f,
            bothDirections = false,
            radarSpeedLimitKmh = 100
        )
        val radarEngineCalm = com.example.data.hazard.RoadHazardEngine()
        val calmAlert = radarEngineCalm.evaluateApproaching(
            hazards = listOf(radar100),
            currentLat = baseLat,
            currentLon = baseLon,
            currentHeadingDeg = 0f,
            currentSpeedKmh = 95,
            nowMillis = 4_000_000L
        )
        assertNotNull(calmAlert)
        assertEquals(com.example.data.hazard.RadarAlertSeverity.CALM_VISUAL, calmAlert!!.radarSeverity)
        assertFalse(calmAlert.shouldPlayAudioNow)

        val radarEngineFast = com.example.data.hazard.RoadHazardEngine()
        val fastAlert = radarEngineFast.evaluateApproaching(
            hazards = listOf(radar100),
            currentLat = baseLat,
            currentLon = baseLon,
            currentHeadingDeg = 0f,
            currentSpeedKmh = 118,
            nowMillis = 4_000_000L
        )
        assertNotNull(fastAlert)
        assertEquals(com.example.data.hazard.RadarAlertSeverity.OVERSPEED_CRITICAL, fastAlert!!.radarSeverity)
        assertTrue(fastAlert.shouldPlayAudioNow)

        // 7. Arabic voice announcer formatting, map HTML pins hook, & Settings search discovery
        val radarVoice = com.example.data.hazard.RoadHazardVoiceAnnouncer.buildArabicAnnouncement(fastAlert)
        assertTrue(radarVoice.contains("ساهر"))
        assertTrue(radarVoice.contains("100"))
        assertTrue(radarVoice.contains("300"))

        val mapHtml = buildLiveGoogleTileMapHtml(24.7136, 46.6753, 0f, 16, LiveMapStyleMode.NIGHT_TRAFFIC)
        assertTrue(mapHtml.contains("window.setRoadHazards"))
        assertTrue(mapHtml.contains("hazardLayer"))

        val searchSaher = com.example.ui.screens.SettingsSearchCatalog.search("ساهر")
        assertTrue(searchSaher.any { it.subTab == com.example.ui.screens.SettingsSubTab.ROAD_HAZARDS })
        val searchBump = com.example.ui.screens.SettingsSearchCatalog.search("مطب")
        assertTrue(searchBump.any { it.subTab == com.example.ui.screens.SettingsSubTab.ROAD_HAZARDS })

        val defaults = CockpitSettings()
        assertTrue(defaults.showHomeRoadHazardButton)
        assertTrue(defaults.roadHazardAlertsEnabled)
        assertTrue(defaults.roadHazardVoiceEnabled)
        assertTrue(defaults.roadHazardBackOffsetEnabled)
        assertFalse(defaults.roadHazardShockDetectionEnabled)
        assertEquals(0.40f, clampMiddleWidgetScale(0.10f, "road_hazard_quick"), 0.001f)
        assertEquals(2.80f, clampMiddleWidgetScale(4.50f, "road_hazard_quick"), 0.001f)
    }

    @Test
    fun interactiveAppGuide_coversAllTabsAndRespectsDrivingSafety() {
        val tourSteps = com.example.ui.components.InteractiveAppGuideCatalog.tourSteps
        assertEquals(10, tourSteps.size)

        com.example.ui.CockpitDestination.entries.forEach { dest ->
            assertTrue(
                "Tour should cover destination $dest",
                tourSteps.any { it.destination == dest }
            )
            val help = com.example.ui.components.InteractiveAppGuideCatalog.helpForMainTab(dest)
            assertTrue(help.titleAr.isNotBlank())
            assertTrue(help.summaryAr.isNotBlank())
            assertTrue(help.highlightsAr.isNotEmpty())
        }

        com.example.ui.screens.SettingsMainTab.entries.forEach { tab ->
            val help = com.example.ui.components.InteractiveAppGuideCatalog.helpForSettingsTab(tab)
            assertTrue(help.titleAr.isNotBlank())
            assertTrue(help.summaryAr.isNotBlank())
            assertTrue(help.highlightsAr.isNotEmpty())
        }

        assertTrue(
            com.example.ui.components.InteractiveAppGuideCatalog.shouldAutoPromptOnboarding(
                onboardingTourCompleted = false,
                speedKmh = 0,
                alreadyEvaluatedThisLaunch = false
            )
        )
        assertFalse(
            com.example.ui.components.InteractiveAppGuideCatalog.shouldAutoPromptOnboarding(
                onboardingTourCompleted = false,
                speedKmh = 25,
                alreadyEvaluatedThisLaunch = false
            )
        )
        assertFalse(
            com.example.ui.components.InteractiveAppGuideCatalog.shouldAutoPromptOnboarding(
                onboardingTourCompleted = true,
                speedKmh = 0,
                alreadyEvaluatedThisLaunch = false
            )
        )
        assertFalse(
            com.example.ui.components.InteractiveAppGuideCatalog.shouldAutoPromptOnboarding(
                onboardingTourCompleted = false,
                speedKmh = 0,
                alreadyEvaluatedThisLaunch = true
            )
        )

        val defaults = CockpitSettings()
        assertFalse(defaults.onboardingTourCompleted)
        assertFalse(defaults.interactiveHelpModeEnabled)
    }

    @Test
    fun multiBrandVinMatchingSearchAndPackSecurityWork() {
        // Multi-brand Arabic & English search
        assertTrue(
            com.example.data.preferences.searchVehicleCatalog("باترول").any { it.id == "nissan_patrol_y63" }
        )
        assertTrue(
            com.example.data.preferences.searchVehicleCatalog("sonata").any { it.id == "hyundai_sonata_2025" }
        )
        assertTrue(
            com.example.data.preferences.searchVehicleCatalog("تانك 300").any { it.id == "tank_300_2025" }
        )
        assertTrue(
            com.example.data.preferences.searchVehicleCatalog("أكورد").any { it.id == "honda_accord_2025" }
        )
        assertTrue(
            com.example.data.preferences.searchVehicleCatalog("فورد تورس").any { it.id == "ford_taurus_2025" }
        )

        // VIN matching across brands & model years
        val lcMatch = com.example.data.preferences.matchVehicleModelFromVin(
            make = "TOYOTA",
            model = "Land Cruiser",
            year = "2024",
            vin = "JTMCY7AJ9R4000001"
        )
        assertEquals("toyota_landcruiser_300", lcMatch?.model?.id)
        assertTrue(lcMatch?.isExactModelMatch == true)

        val patrolNew = com.example.data.preferences.matchVehicleModelFromVin(
            make = "Nissan",
            model = "Patrol",
            year = "2025",
            vin = "JN8AY2NYXS9000001"
        )
        assertEquals("nissan_patrol_y63", patrolNew?.model?.id)

        val patrolOld = com.example.data.preferences.matchVehicleModelFromVin(
            make = "Nissan",
            model = "Patrol",
            year = "2022",
            vin = "JN8AY2NYXN9000001"
        )
        assertEquals("nissan_patrol_y62", patrolOld?.model?.id)

        val tankMatch = com.example.data.preferences.matchVehicleModelFromVin(
            make = "GWM",
            model = "Tank 300",
            year = "2025"
        )
        assertEquals("tank_300_2025", tankMatch?.model?.id)

        val hondaMatch = com.example.data.preferences.matchVehicleModelFromVin(
            make = "Honda",
            model = "Accord",
            year = "2024",
            vin = "1HGCV1F30RA000001"
        )
        assertEquals("honda_accord_2025", hondaMatch?.model?.id)

        val fordMatch = com.example.data.preferences.matchVehicleModelFromVin(
            make = "Ford",
            model = "Expedition",
            year = "2024",
            vin = "1FMJU1JT0REA00001"
        )
        assertEquals("ford_expedition_2025", fordMatch?.model?.id)

        val h9New = com.example.data.preferences.matchVehicleModelFromVin(
            make = "هافال (HAVAL)",
            model = "H9",
            year = "2026",
            vin = "LGWFF6A58TH000001"
        )
        assertEquals("haval_h9_2026", h9New?.model?.id)

        // Path sanitization & URL allowlist security checks
        assertEquals("toyota_prado_2025", com.example.data.vehicle.Vehicle360PackManager.sanitizePathSegment("../Toyota Prado 2025/.."))
        assertTrue(
            com.example.data.vehicle.Vehicle360PackManager.isAllowedImageUrl(
                "https://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars/lc300/front.webp"
            )
        )
        assertFalse(
            com.example.data.vehicle.Vehicle360PackManager.isAllowedImageUrl(
                "http://raw.githubusercontent.com/abodos1-cpu/care-theme/main/cars/lc300/front.webp"
            )
        )
        assertFalse(
            com.example.data.vehicle.Vehicle360PackManager.isAllowedImageUrl(
                "https://untrusted-host.example.com/front.webp"
            )
        )

        // Standard 5 turntable angles & progress calculation
        assertEquals(5, com.example.data.vehicle.VehicleAngleKey.entries.size)
        val working = com.example.data.vehicle.VehiclePackUiState.Working(
            modelId = "toyota_landcruiser_300",
            colorId = "white",
            stepIndex = 2,
            totalSteps = 5,
            statusAr = "جاري التجهيز",
            isAiTask = true
        )
        assertEquals(0.4f, working.progress, 0.001f)
    }

    @Test
    fun otaDownloadSpeedAndEtaFormattingTest() {
        // Warm-up guard before 400ms elapsed
        val warmup = com.example.data.update.computeDownloadSpeedAndEta(
            downloadedBytes = 100_000L,
            totalBytes = 10_000_000L,
            elapsedMillis = 200L
        )
        assertEquals(0L, warmup.first)
        assertNull(warmup.second)

        // 5 MB of 10 MB in 5 seconds -> 1 MB/s, ~5 seconds remaining
        val halfway = com.example.data.update.computeDownloadSpeedAndEta(
            downloadedBytes = 5_000_000L,
            totalBytes = 10_000_000L,
            elapsedMillis = 5_000L
        )
        assertEquals(1_000_000L, halfway.first)
        assertEquals(5L, halfway.second)

        // Progress fraction clamping
        val downloading = com.example.data.update.ApkInstallUiState.Downloading(
            downloadedBytes = 25_000_000L,
            totalBytes = 50_000_000L,
            speedBytesPerSec = 1_000_000L,
            estimatedSecondsRemaining = 25L
        )
        assertEquals(0.5f, downloading.progressFraction ?: -1f, 0.001f)

        val unknownSize = com.example.data.update.ApkInstallUiState.Downloading(
            downloadedBytes = 1_000_000L,
            totalBytes = -1L
        )
        assertNull(unknownSize.progressFraction)

        // Arabic ETA labels
        assertEquals("جاري حساب المدة...", com.example.data.update.formatDownloadEtaAr(null))
        assertEquals("ثوانٍ قليلة متبقية", com.example.data.update.formatDownloadEtaAr(2L))
        assertEquals("المتبقي ~45 ثانية", com.example.data.update.formatDownloadEtaAr(45L))
        assertEquals("المتبقي ~2 دقيقة", com.example.data.update.formatDownloadEtaAr(120L))
        assertEquals("المتبقي ~2 د 5 ث", com.example.data.update.formatDownloadEtaAr(125L))
    }

    @Test
    fun dynamicVinYarisAndAnyCarMatchingTest() {
        // User's exact case: Toyota Yaris 2008 must NEVER match Toyota Prado!
        val yaris2008 = com.example.data.preferences.matchVehicleModelFromVin(
            make = "تويوتا (Toyota)",
            model = "Yaris",
            year = "2008",
            vin = "MR2B29F3480000001"
        )
        assertNotNull(yaris2008)
        assertEquals("toyota_yaris_2008", yaris2008!!.model.id)
        assertEquals(2008, yaris2008.model.studioYear)
        assertFalse(yaris2008.model.isBundledOffline)
        assertTrue(yaris2008.model.bodyStyleEn.contains("sedan", ignoreCase = true))
        assertEquals(yaris2008.model.id, com.example.data.preferences.resolveVehicleModel(yaris2008.model.id).id)

        // Newer Toyota Yaris 2025 matches the Yaris catalog entry (not bundled, ready for 360 repo)
        val yaris2025 = com.example.data.preferences.matchVehicleModelFromVin(
            make = "Toyota",
            model = "Yaris",
            year = "2025",
            vin = "MR2B29F34S0000001"
        )
        assertEquals("toyota_yaris_2025", yaris2025?.model?.id)
        assertFalse(yaris2025?.model?.isBundledOffline == true)

        // Blank model must return null (NEVER fabricate Prado or Haval!)
        val blankModel = com.example.data.preferences.matchVehicleModelFromVin(
            make = "تويوتا (Toyota)",
            model = "",
            year = "2008",
            vin = "MR2B29F3480000001"
        )
        assertNull(blankModel)

        // Non-catalog global brand (e.g. Subaru Outback 2024) gets its own dynamic 360 spec
        val subaruOutback = com.example.data.preferences.matchVehicleModelFromVin(
            make = "Subaru",
            model = "Outback",
            year = "2024",
            vin = "4S4BTANC0R3000001"
        )
        assertNotNull(subaruOutback)
        assertEquals("vin_subaru_outback_2024", subaruOutback!!.model.id)
        assertTrue(subaruOutback.model.isDynamicVinModel)

        // Offline GCC Toyota Yaris WMI (MR2) + 2008 year code ('8')
        val offlineYaris = com.example.data.advisor.VehicleVinDecoder.decodeOffline("MR2B29F3480000001")
        assertTrue(offlineYaris.make.contains("Toyota", ignoreCase = true))
        assertEquals("2008", offlineYaris.modelYear)
    }
}



