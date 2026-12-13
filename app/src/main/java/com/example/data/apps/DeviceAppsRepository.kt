package com.example.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.preferences.NAV_APP_BUILTIN_MAP
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

internal fun buildValidatedNavigationGeoUriString(
    latitude: Double?,
    longitude: Double?,
    queryOverride: String?
): String {
    val validCoords = latitude != null &&
        longitude != null &&
        latitude.isFinite() &&
        longitude.isFinite() &&
        latitude in -90.0..90.0 &&
        longitude in -180.0..180.0
    val cleanQuery = queryOverride
        ?.replace(Regex("[\\u0000-\\u001F]"), " ")
        ?.trim()
        ?.take(160)
        ?.takeIf { it.isNotBlank() }
    val encodedQuery = cleanQuery?.let { Uri.encode(it) }
    val latStr = if (validCoords) String.format(Locale.US, "%.6f", latitude) else ""
    val lonStr = if (validCoords) String.format(Locale.US, "%.6f", longitude) else ""

    return when {
        encodedQuery != null && validCoords -> "geo:$latStr,$lonStr?q=$encodedQuery"
        encodedQuery != null -> "geo:0,0?q=$encodedQuery"
        validCoords -> "geo:$latStr,$lonStr?q=$latStr,$lonStr"
        else -> "geo:0,0?q="
    }
}

private fun buildValidatedNavigationGeoUri(
    latitude: Double?,
    longitude: Double?,
    queryOverride: String?
): Uri = Uri.parse(buildValidatedNavigationGeoUriString(latitude, longitude, queryOverride))

enum class DeviceAppCategory(val id: String, val labelAr: String) {
    ALL("all", "جميع التطبيقات"),
    MEDIA_VIDEO("media_video", "يوتيوب وصوتيات"),
    GOOGLE_NAV("google_nav", "قوقل والخرائط"),
    OTHER("other", "تطبيقات الجهاز")
}

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val category: DeviceAppCategory,
    val priorityScore: Int
)

fun isLikelyNavigationPackageOrLabel(packageName: String, label: String): Boolean {
    val lowerPkg = packageName.lowercase()
    val lowerLbl = label.lowercase()
    if (lowerPkg == "com.google.android.googlequicksearchbox" || lowerPkg == "com.android.vending") {
        return false
    }
    return lowerPkg.contains("maps") ||
        lowerPkg.contains("osmand") ||
        lowerPkg.contains("waze") ||
        lowerPkg.contains("sygic") ||
        lowerPkg.contains("navitel") ||
        lowerPkg.contains("here.app") ||
        lowerPkg.contains("organicmaps") ||
        lowerPkg.contains("mapswithme") ||
        lowerPkg.contains("petalmaps") ||
        lowerPkg.contains("yandex.navi") ||
        lowerPkg.contains("yandex.maps") ||
        lowerPkg.contains("tomtom") ||
        lowerPkg.contains("igo") ||
        lowerPkg.contains("autonavi") ||
        lowerPkg.contains("baidumap") ||
        lowerPkg.contains("mapfactor") ||
        lowerPkg.contains("magicearth") ||
        lowerPkg.contains("com.google.android.apps.nav") ||
        lowerLbl.contains("maps") ||
        lowerLbl.contains("osmand") ||
        lowerLbl.contains("waze") ||
        lowerLbl.contains("sygic") ||
        lowerLbl.contains("navitel") ||
        lowerLbl.contains("خرائط") ||
        lowerLbl.contains("خريطة") ||
        lowerLbl.contains("ملاحة") ||
        lowerLbl.contains("اوسمند") ||
        lowerLbl.contains("أوسمند") ||
        lowerLbl.contains("ويز") ||
        lowerLbl.contains("سايجيك")
}

fun navigationAppPriorityScore(packageName: String, label: String): Int {
    val lowerPkg = packageName.lowercase()
    val lowerLbl = label.lowercase()
    return when {
        lowerPkg == "com.google.android.apps.maps" -> 120
        lowerPkg.startsWith("net.osmand") -> 115
        lowerPkg == "com.waze" || lowerPkg.contains("waze") -> 110
        lowerPkg.contains("sygic") -> 105
        lowerPkg.contains("organicmaps") || lowerPkg.contains("mapswithme") -> 100
        lowerPkg.contains("here.app") || lowerPkg.contains("petalmaps") -> 95
        lowerPkg.contains("navitel") || lowerPkg.contains("igo") || lowerPkg.contains("yandex") -> 90
        lowerPkg.contains("maps") -> 80
        lowerLbl.contains("خرائط") || lowerLbl.contains("maps") -> 70
        else -> 40
    }
}

fun resolvePreferredNavigationDisplayName(
    preferredPackage: String,
    installedApps: List<InstalledAppInfo>
): String {
    val clean = preferredPackage.trim()
    if (clean == NAV_APP_BUILTIN_MAP) return "خريطة الشاشة"
    if (clean.isBlank()) return "قوقل ماب"
    installedApps.firstOrNull { it.packageName == clean }?.let { return it.label }
    val lower = clean.lowercase()
    return when {
        lower == "com.google.android.apps.maps" -> "قوقل ماب"
        lower.startsWith("net.osmand") -> "OsmAnd"
        lower == "com.waze" -> "Waze"
        lower.contains("sygic") -> "Sygic"
        lower.contains("here.app") -> "HERE WeGo"
        lower.contains("organicmaps") -> "Organic Maps"
        lower.contains("navitel") -> "Navitel"
        else -> clean.substringAfterLast('.').ifBlank { clean }
    }
}

object DeviceAppsLoader {
    suspend fun loadInstalledApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val seenPackages = HashSet<String>()
        val results = mutableListOf<InstalledAppInfo>()

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPackage || !seenPackages.add(pkg)) continue

            val label = runCatching { info.loadLabel(pm).toString().trim() }
                .getOrDefault(pkg)
                .ifEmpty { pkg }

            val iconBitmap = runCatching {
                drawableToImageBitmap(info.loadIcon(pm))
            }.getOrNull()

            val category = classifyPackage(pkg, label)
            val priority = priorityForPackage(pkg, label)

            results.add(
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    icon = iconBitmap,
                    category = category,
                    priorityScore = priority
                )
            )
        }

        results.sortedWith(
            compareByDescending<InstalledAppInfo> { it.priorityScore }
                .thenBy { it.label.lowercase() }
        )
    }

    suspend fun loadNavigationAppCandidates(
        context: Context,
        cachedApps: List<InstalledAppInfo> = emptyList()
    ): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:24.7136,46.6753?q=Riyadh"))
        val geoResolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    geoIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(geoIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrDefault(emptyList())

        val cachedByPackage = cachedApps.associateBy { it.packageName }
        val byPackage = LinkedHashMap<String, InstalledAppInfo>()

        for (info in geoResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPackage || byPackage.containsKey(pkg)) continue
            val cached = cachedByPackage[pkg]
            val label = cached?.label
                ?: runCatching { info.loadLabel(pm).toString().trim() }.getOrDefault(pkg).ifEmpty { pkg }
            val icon = cached?.icon ?: runCatching { drawableToImageBitmap(info.loadIcon(pm)) }.getOrNull()
            byPackage[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label,
                icon = icon,
                category = DeviceAppCategory.GOOGLE_NAV,
                priorityScore = navigationAppPriorityScore(pkg, label) + 25
            )
        }

        val allSourceApps = if (cachedApps.isNotEmpty()) cachedApps else loadInstalledApps(context)
        for (app in allSourceApps) {
            if (app.packageName == selfPackage || byPackage.containsKey(app.packageName)) continue
            if (isLikelyNavigationPackageOrLabel(app.packageName, app.label)) {
                byPackage[app.packageName] = app.copy(
                    category = DeviceAppCategory.GOOGLE_NAV,
                    priorityScore = navigationAppPriorityScore(app.packageName, app.label)
                )
            }
        }

        byPackage.values.sortedWith(
            compareByDescending<InstalledAppInfo> { it.priorityScore }
                .thenBy { it.label.lowercase() }
        )
    }

    fun launchApp(context: Context, packageName: String, adjacentSplit: Boolean = false): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )
            if (adjacentSplit) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            }
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launchPreferredNavigationApp(
        context: Context,
        preferredPackage: String,
        latitude: Double? = null,
        longitude: Double? = null,
        queryOverride: String? = null,
        adjacentSplit: Boolean = false,
        onOpenBuiltinMap: () -> Unit = {}
    ) {
        val cleanPref = preferredPackage.trim()
        if (cleanPref == NAV_APP_BUILTIN_MAP) {
            onOpenBuiltinMap()
            return
        }

        val targetPackage = cleanPref
            .takeIf { com.example.data.preferences.isValidDockAppPackage(it) }
            ?: "com.google.android.apps.maps"
        val cleanQuery = queryOverride?.trim()?.take(160)?.takeIf { it.isNotBlank() }
        val geoUri = buildValidatedNavigationGeoUri(
            latitude = latitude,
            longitude = longitude,
            queryOverride = cleanQuery
        )

        // When no specific destination query is requested, open the chosen navigation app directly in full screen
        // instead of forcing split-screen or dropping a redundant search pin on the car's current coordinates.
        if (cleanQuery == null && launchApp(context, targetPackage, adjacentSplit = adjacentSplit)) {
            return
        }

        val viewIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage(targetPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (adjacentSplit) {
                addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            }
        }
        val launchedViaGeo = try {
            context.startActivity(viewIntent)
            true
        } catch (_: Exception) {
            false
        }
        if (launchedViaGeo) return

        if (launchApp(context, targetPackage, adjacentSplit = adjacentSplit)) {
            return
        }

        val fallbackLabel = if (cleanPref.isBlank()) "خرائط قوقل" else cleanPref.substringAfterLast('.')
        Toast.makeText(
            context,
            "برنامج $fallbackLabel غير مثبت — تم فتح الخريطة الداخلية",
            Toast.LENGTH_SHORT
        ).show()
        onOpenBuiltinMap()
    }

    private fun classifyPackage(packageName: String, label: String): DeviceAppCategory {
        val lowerPkg = packageName.lowercase()
        val lowerLbl = label.lowercase()
        return when {
            lowerPkg.contains("youtube") ||
                lowerPkg.contains("spotify") ||
                lowerPkg.contains("music") ||
                lowerPkg.contains("vlc") ||
                lowerPkg.contains("soundcloud") ||
                lowerPkg.contains("anghami") ||
                lowerPkg.contains("radio") ||
                lowerPkg.contains("netflix") ||
                lowerPkg.contains("shahid") ||
                lowerLbl.contains("youtube") ||
                lowerLbl.contains("يوتيوب") -> DeviceAppCategory.MEDIA_VIDEO

            lowerPkg.contains("google") ||
                lowerPkg.contains("chrome") ||
                isLikelyNavigationPackageOrLabel(packageName, label) ||
                lowerLbl.contains("google") ||
                lowerLbl.contains("قوقل") ||
                lowerLbl.contains("جوجل") -> DeviceAppCategory.GOOGLE_NAV

            else -> DeviceAppCategory.OTHER
        }
    }

    private fun priorityForPackage(packageName: String, label: String): Int {
        val lowerPkg = packageName.lowercase()
        return when {
            lowerPkg.contains("youtube") -> 100
            lowerPkg.contains("maps") -> 95
            lowerPkg.startsWith("net.osmand") -> 93
            lowerPkg.contains("googlequicksearchbox") || lowerPkg == "com.google.android.gm" -> 90
            lowerPkg.contains("chrome") -> 85
            lowerPkg.contains("waze") -> 80
            lowerPkg.contains("spotify") -> 75
            lowerPkg.contains("google") -> 70
            label.contains("YouTube", ignoreCase = true) || label.contains("Google", ignoreCase = true) -> 65
            else -> 0
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        val maxIconPx = 96
        if (drawable is BitmapDrawable) {
            val bmp = drawable.bitmap
            if (bmp != null && !bmp.isRecycled) {
                val largestSide = maxOf(bmp.width, bmp.height).coerceAtLeast(1)
                if (largestSide <= maxIconPx) {
                    return bmp.asImageBitmap()
                }
                val scale = maxIconPx.toFloat() / largestSide.toFloat()
                val targetW = (bmp.width * scale).toInt().coerceAtLeast(1)
                val targetH = (bmp.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
                return scaled.asImageBitmap()
            }
        }
        val bitmap = Bitmap.createBitmap(maxIconPx, maxIconPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
