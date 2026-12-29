package com.example.ui.components

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Build
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.hazard.RoadHazardEntity
import java.io.ByteArrayInputStream
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

private val ALLOWED_WEB_MAP_TILE_HOSTS = setOf(
    "localhost",
    "mt0.google.com",
    "mt1.google.com",
    "mt2.google.com",
    "mt3.google.com",
    "a.basemaps.cartocdn.com",
    "b.basemaps.cartocdn.com",
    "c.basemaps.cartocdn.com",
    "d.basemaps.cartocdn.com",
    "server.arcgisonline.com",
    "tile.openstreetmap.org"
)

internal fun isAllowedWebMapOrigin(origin: String?): Boolean {
    if (origin.isNullOrBlank()) return false
    val uri = runCatching { Uri.parse(origin.trim()) }.getOrNull() ?: return false
    return uri.scheme.equals("https", ignoreCase = true) &&
        uri.host.equals("localhost", ignoreCase = true) &&
        uri.port == -1 &&
        uri.userInfo.isNullOrEmpty()
}

internal fun isAllowedWebMapNavigation(uri: Uri?): Boolean {
    if (uri == null) return false
    return uri.scheme.equals("https", ignoreCase = true) &&
        uri.host.equals("localhost", ignoreCase = true) &&
        uri.port == -1 &&
        uri.userInfo.isNullOrEmpty()
}

internal fun isAllowedWebMapTileHost(host: String?): Boolean {
    val clean = host?.trim()?.lowercase(Locale.US) ?: return false
    return clean in ALLOWED_WEB_MAP_TILE_HOSTS
}

internal fun isAllowedWebMapTileUrl(uri: Uri?): Boolean {
    if (uri == null) return false
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    if (!uri.userInfo.isNullOrEmpty()) return false
    if (uri.port != -1 && uri.port != 443) return false
    return isAllowedWebMapTileHost(uri.host)
}

enum class LiveMapStyleMode(val id: String, val labelAr: String, val googleLayer: String) {
    NIGHT_TRAFFIC("night", "ليلي + زحام", "m,traffic"),
    DAY_TRAFFIC("day", "قوقل نهاري", "m,traffic"),
    SATELLITE("hybrid", "قمر صناعي", "y");

    companion object {
        fun fromId(id: String): LiveMapStyleMode =
            entries.firstOrNull { it.id == id } ?: NIGHT_TRAFFIC
    }
}

private class LiveMapJsBridge(
    private val onDispatch: (Runnable) -> Unit,
    private val onZoomChanged: (Int) -> Unit,
    private val onTilePipelineFailed: () -> Unit
) {
    @JavascriptInterface
    fun onZoomChangedFromJs(newZoom: Int) {
        onDispatch(Runnable { onZoomChanged(newZoom.coerceIn(4, 20)) })
    }

    @JavascriptInterface
    fun onAllTilesFailedFromJs() {
        onDispatch(Runnable { onTilePipelineFailed() })
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility", "AddJavascriptInterface")
@Composable
fun GoogleLiveWebMap(
    latitude: Double,
    longitude: Double,
    bearingDeg: Float,
    speedKmh: Int,
    zoomLevel: Int,
    styleMode: LiveMapStyleMode,
    recenterToken: Int,
    roadHazards: List<RoadHazardEntity> = emptyList(),
    onZoomChangedByUser: (Int) -> Unit = {},
    onMapTileLoadFallback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPageReady by remember { mutableStateOf(false) }
    val latestOnZoomChanged by rememberUpdatedState(onZoomChangedByUser)
    val latestOnTileFallback by rememberUpdatedState(onMapTileLoadFallback)

    val initialHtml = remember {
        buildLiveGoogleTileMapHtml(
            initialLat = latitude,
            initialLon = longitude,
            initialBearing = bearingDeg,
            initialZoom = zoomLevel.coerceIn(4, 20),
            initialStyle = styleMode
        )
    }

    val webView = remember(context) {
        runCatching {
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(android.graphics.Color.parseColor("#0E1522"))
                isHorizontalScrollBarEnabled = false
                isVerticalScrollBarEnabled = false
                overScrollMode = WebView.OVER_SCROLL_NEVER

                val targetWebView = this
                runCatching {
                    CookieManager.getInstance().apply {
                        setAcceptCookie(false)
                        setAcceptThirdPartyCookies(targetWebView, false)
                    }
                }

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = false
                    loadsImagesAutomatically = true
                    blockNetworkImage = false
                    allowFileAccess = false
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    setGeolocationEnabled(false)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        safeBrowsingEnabled = true
                    }
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_DEFAULT
                    builtInZoomControls = false
                    displayZoomControls = false
                    setSupportZoom(false)
                    // Remove WebView "; wv" marker so map tile endpoints treat it as standard Android Chrome
                    userAgentString = userAgentString
                        .replace("; wv", "")
                        .replace("Version/4.0 ", "")
                }

                addJavascriptInterface(
                    LiveMapJsBridge(
                        onDispatch = { action -> post(action) },
                        onZoomChanged = { newZoom -> latestOnZoomChanged(newZoom) },
                        onTilePipelineFailed = { latestOnTileFallback() }
                    ),
                    "AndroidMapBridge"
                )

                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onGeolocationPermissionsShowPrompt(
                        origin: String?,
                        callback: GeolocationPermissions.Callback?
                    ) {
                        // GPS coordinates are pushed natively via window.updateVehicle; deny WebView geolocation prompts
                        callback?.invoke(origin, false, false)
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        return !isAllowedWebMapNavigation(request?.url)
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val uri = request?.url
                        if (!isAllowedWebMapTileUrl(uri)) {
                            return WebResourceResponse(
                                "text/plain",
                                "UTF-8",
                                403,
                                "Forbidden",
                                emptyMap(),
                                ByteArrayInputStream(ByteArray(0))
                            )
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        isPageReady = true
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            latestOnTileFallback()
                        }
                    }
                }

                loadDataWithBaseURL(
                    "https://localhost/",
                    initialHtml,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        }.getOrNull()
    }

    if (webView == null) {
        LaunchedEffect(Unit) {
            latestOnTileFallback()
        }
        androidx.compose.foundation.layout.Box(
            modifier = modifier
        )
        return
    }

    val lastSentPose = remember { doubleArrayOf(Double.NaN, Double.NaN, Double.NaN, Double.NaN) }
    LaunchedEffect(isPageReady, latitude, longitude, bearingDeg, speedKmh) {
        if (!isPageReady || !latitude.isFinite() || !longitude.isFinite() || !bearingDeg.isFinite()) {
            return@LaunchedEffect
        }
        val prevLat = lastSentPose[0]
        val prevLon = lastSentPose[1]
        val prevBearing = lastSentPose[2]
        val prevSpeed = lastSentPose[3]
        val moved = prevLat.isNaN() ||
            kotlin.math.abs(latitude - prevLat) >= 0.000015 ||
            kotlin.math.abs(longitude - prevLon) >= 0.000015 ||
            kotlin.math.abs(bearingDeg.toDouble() - prevBearing) >= 2.0 ||
            kotlin.math.abs(speedKmh.toDouble() - prevSpeed) >= 1.0
        if (!moved) return@LaunchedEffect
        lastSentPose[0] = latitude
        lastSentPose[1] = longitude
        lastSentPose[2] = bearingDeg.toDouble()
        lastSentPose[3] = speedKmh.toDouble()

        val js = String.format(
            Locale.US,
            "if(window.updateVehicle){window.updateVehicle(%.6f,%.6f,%.1f,%d);}",
            latitude,
            longitude,
            bearingDeg,
            speedKmh
        )
        webView.evaluateJavascript(js, null)
    }

    LaunchedEffect(isPageReady, zoomLevel) {
        if (!isPageReady) return@LaunchedEffect
        val clampedZoom = zoomLevel.coerceIn(4, 20)
        webView.evaluateJavascript(
            "if(window.setMapZoom){window.setMapZoom($clampedZoom);}",
            null
        )
    }

    LaunchedEffect(isPageReady, styleMode) {
        if (!isPageReady) return@LaunchedEffect
        webView.evaluateJavascript(
            "if(window.setMapStyleMode){window.setMapStyleMode('${styleMode.id}');}",
            null
        )
    }

    LaunchedEffect(isPageReady, recenterToken) {
        if (!isPageReady || recenterToken <= 0) return@LaunchedEffect
        webView.evaluateJavascript(
            "if(window.recenterVehicle){window.recenterVehicle();}if(window.retryMapTiles){window.retryMapTiles();}",
            null
        )
    }

    LaunchedEffect(isPageReady, roadHazards) {
        if (!isPageReady) return@LaunchedEffect
        val arr = JSONArray()
        roadHazards.take(250).forEach { h ->
            if (!h.latitude.isFinite() || !h.longitude.isFinite()) return@forEach
            val type = h.type
            val shortLabel = buildString {
                append(h.displayTitleAr.take(18))
                if (h.radarSpeedLimitKmh != null) {
                    append(" ")
                    append(h.radarSpeedLimitKmh)
                }
            }
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("lat", h.latitude)
                    put("lon", h.longitude)
                    put("sym", type.mapSymbol)
                    put("color", type.mapColorHex)
                    put("label", shortLabel)
                }
            )
        }
        val quotedPayload = encodeSafeJsJsonArgument(arr.toString())
        webView.evaluateJavascript(
            "if(window.setRoadHazardsJson){window.setRoadHazardsJson($quotedPayload);}",
            null
        )
    }

    DisposableEffect(webView) {
        onDispose {
            try {
                webView.stopLoading()
                webView.removeJavascriptInterface("AndroidMapBridge")
                webView.removeAllViews()
                webView.destroy()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier
    )
}

internal fun encodeSafeJsJsonArgument(rawJson: String): String =
    JSONObject.quote(rawJson)
        .replace("\u2028", "\\u2028")
        .replace("\u2029", "\\u2029")
        .replace("</", "<\\/")

internal fun buildLiveGoogleTileMapHtml(
    initialLat: Double,
    initialLon: Double,
    initialBearing: Float,
    initialZoom: Int,
    initialStyle: LiveMapStyleMode
): String {
    val latStr = String.format(Locale.US, "%.6f", initialLat)
    val lonStr = String.format(Locale.US, "%.6f", initialLon)
    val bearingStr = String.format(Locale.US, "%.1f", initialBearing)
    return """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="referrer" content="no-referrer">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src https://mt0.google.com https://mt1.google.com https://mt2.google.com https://mt3.google.com https://a.basemaps.cartocdn.com https://b.basemaps.cartocdn.com https://c.basemaps.cartocdn.com https://d.basemaps.cartocdn.com https://server.arcgisonline.com https://tile.openstreetmap.org data:; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'none'; frame-src 'none'; object-src 'none'; base-uri 'none';">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; -webkit-tap-highlight-color: transparent; }
  html, body {
    width: 100%; height: 100%; overflow: hidden;
    background-color: #0E1522;
  }
  #map {
    position: fixed; inset: 0; width: 100vw; height: 100vh; overflow: hidden;
    background-color: #0E1522;
    background-image:
      linear-gradient(rgba(148,163,184,0.08) 1px, transparent 1px),
      linear-gradient(90deg, rgba(148,163,184,0.08) 1px, transparent 1px);
    background-size: 48px 48px;
    touch-action: none; user-select: none;
  }
  #tileLayer { position: absolute; inset: 0; transform-origin: 0 0; will-change: transform; }
  .night-filter { filter: invert(90%) hue-rotate(180deg) brightness(95%) contrast(94%) saturate(110%); }
  .day-filter { filter: none; }
  .tile { position: absolute; width: 256px; height: 256px; pointer-events: none; image-rendering: auto; opacity: 0; transition: opacity 120ms ease-out; }
  .tile.loaded { opacity: 1; }
  #carWrap { position: absolute; width: 48px; height: 48px; margin-left: -24px; margin-top: -24px; pointer-events: none; z-index: 20; transition: left 180ms linear, top 180ms linear; }
  #carPulse { position: absolute; inset: 6px; border-radius: 50%; background: rgba(229,184,75,0.28); border: 1.5px solid rgba(229,184,75,0.65); animation: pulse 2s infinite; }
  #carArrow { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; transition: transform 180ms linear; }
  #hazardLayer { position: absolute; inset: 0; pointer-events: none; z-index: 16; }
  .hz-pin { position: absolute; transform: translate(-50%, -100%); display: flex; flex-direction: column; align-items: center; pointer-events: none; }
  .hz-dot { width: 24px; height: 24px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 900; color: #FFFFFF; border: 2px solid #FFFFFF; box-shadow: 0 2px 8px rgba(0,0,0,0.65); }
  .hz-lbl { margin-top: 2px; font-family: sans-serif; font-size: 10px; font-weight: 700; color: #F8FAFC; background: rgba(8,12,20,0.84); border: 1px solid rgba(255,255,255,0.22); padding: 1px 5px; border-radius: 6px; white-space: nowrap; }
  @keyframes pulse { 0% { transform: scale(0.85); opacity: 0.9; } 70% { transform: scale(1.45); opacity: 0.15; } 100% { transform: scale(0.85); opacity: 0.9; } }
  #statusPill { position: absolute; left: 50%; top: 50%; transform: translate(-50%, -50%); z-index: 24; font-family: sans-serif; font-size: 12px; font-weight: bold; color: #F8FAFC; background: rgba(10,15,24,0.86); border: 1px solid rgba(229,184,75,0.55); padding: 7px 14px; border-radius: 12px; cursor: pointer; }
  #statusPill.hidden { display: none; }
  #attr { position: absolute; left: 8px; bottom: 6px; z-index: 25; font-family: sans-serif; font-size: 10px; color: rgba(255,255,255,0.72); background: rgba(8,12,20,0.64); padding: 2px 6px; border-radius: 6px; pointer-events: none; }
</style>
</head>
<body>
<div id="map">
  <div id="tileLayer" class="${if (initialStyle == LiveMapStyleMode.NIGHT_TRAFFIC) "night-filter" else "day-filter"}"></div>
  <div id="hazardLayer"></div>
  <div id="carWrap">
    <div id="carPulse"></div>
    <div id="carArrow">
      <svg width="32" height="32" viewBox="0 0 36 36">
        <circle cx="18" cy="18" r="15" fill="rgba(10,15,24,0.88)" stroke="#E5B84B" stroke-width="2.2"/>
        <path d="M18 6 L26 26 L18 21 L10 26 Z" fill="#E5B84B" stroke="#FFFFFF" stroke-width="1.2" stroke-linejoin="round"/>
      </svg>
    </div>
  </div>
  <div id="statusPill">جاري تحميل خرائط قوقل...</div>
  <div id="attr">Google Maps Live</div>
</div>
<script>
(function() {
  var TILE = 256;
  var state = {
    lat: $latStr,
    lon: $lonStr,
    bearing: $bearingStr,
    centerLat: $latStr,
    centerLon: $lonStr,
    zoom: $initialZoom,
    style: '${initialStyle.id}',
    autoFollow: true
  };
  var mapEl = document.getElementById('map');
  var tileLayer = document.getElementById('tileLayer');
  var hazardLayer = document.getElementById('hazardLayer');
  var carWrap = document.getElementById('carWrap');
  var carArrow = document.getElementById('carArrow');
  var statusPill = document.getElementById('statusPill');
  var attrEl = document.getElementById('attr');
  var activeTiles = new Map();
  var roadHazards = [];
  var hazardNodes = new Map();
  var loadedTileCount = 0;
  var activeProviderTier = 0;

  function notifyZoom() {
    if (window.AndroidMapBridge && window.AndroidMapBridge.onZoomChangedFromJs) {
      window.AndroidMapBridge.onZoomChangedFromJs(state.zoom);
    }
  }

  function clampLat(lat) { return Math.max(-85.0511, Math.min(85.0511, lat)); }
  function worldSize(z) { return TILE * Math.pow(2, z); }
  function lonToPx(lon, z) { return ((lon + 180) / 360) * worldSize(z); }
  function latToPx(lat, z) {
    var rad = clampLat(lat) * Math.PI / 180;
    var s = Math.sin(rad);
    return (0.5 - Math.log((1 + s) / (1 - s)) / (4 * Math.PI)) * worldSize(z);
  }
  function pxToLon(x, z) { return (x / worldSize(z)) * 360 - 180; }
  function pxToLat(y, z) {
    var n = Math.PI - (2 * Math.PI * y) / worldSize(z);
    return (180 / Math.PI) * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)));
  }

  function tileUrlForTier(x, y, z, tier) {
    var sub = Math.abs(x + y) % 4;
    if (tier === 0) {
      var lyrs0 = state.style === 'hybrid' ? 'y' : 'm,traffic';
      return 'https://mt' + sub + '.google.com/vt/lyrs=' + lyrs0 + '&hl=ar&x=' + x + '&y=' + y + '&z=' + z;
    }
    if (tier === 1) {
      var lyrs1 = state.style === 'hybrid' ? 's' : 'm';
      return 'https://mt' + sub + '.google.com/vt/lyrs=' + lyrs1 + '&hl=ar&x=' + x + '&y=' + y + '&z=' + z;
    }
    if (tier === 2) {
      if (state.style === 'hybrid') {
        return 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/' + z + '/' + y + '/' + x;
      }
      var cartoSub = ['a','b','c','d'][sub];
      var cartoStyle = state.style === 'night' ? 'dark_all' : 'rastertiles/voyager';
      return 'https://' + cartoSub + '.basemaps.cartocdn.com/' + cartoStyle + '/' + z + '/' + x + '/' + y + '.png';
    }
    return 'https://tile.openstreetmap.org/' + z + '/' + x + '/' + y + '.png';
  }

  function updateFilter() {
    var usesNightInvert = (state.style === 'night') && (activeProviderTier !== 2);
    tileLayer.className = usesNightInvert ? 'night-filter' : 'day-filter';
  }

  function render() {
    var w = mapEl.clientWidth || window.innerWidth || document.documentElement.clientWidth || 320;
    var h = mapEl.clientHeight || window.innerHeight || document.documentElement.clientHeight || 240;
    if (!w || !h) return;
    var z = state.zoom;
    var maxTiles = Math.pow(2, z);

    var cx = lonToPx(state.centerLon, z);
    var cy = latToPx(state.centerLat, z);
    var topLeftX = cx - w / 2;
    var topLeftY = cy - h / 2;

    var minTx = Math.floor(topLeftX / TILE) - 1;
    var maxTx = Math.floor((topLeftX + w) / TILE) + 1;
    var minTy = Math.max(0, Math.floor(topLeftY / TILE) - 1);
    var maxTy = Math.min(maxTiles - 1, Math.floor((topLeftY + h) / TILE) + 1);

    var needed = new Set();
    for (var tx = minTx; tx <= maxTx; tx++) {
      var wrappedX = ((tx % maxTiles) + maxTiles) % maxTiles;
      for (var ty = minTy; ty <= maxTy; ty++) {
        var key = z + '_' + tx + '_' + ty + '_' + state.style;
        needed.add(key);
        var img = activeTiles.get(key);
        if (!img) {
          img = document.createElement('img');
          img.className = 'tile';
          img.draggable = false;
          img.referrerPolicy = 'no-referrer';
          img.dataset.tier = String(activeProviderTier);
          (function(el, wx, wy, wz) {
            el.onload = function() {
              loadedTileCount++;
              var t = parseInt(el.dataset.tier || '0', 10);
              if (t !== activeProviderTier && loadedTileCount <= 3) {
                activeProviderTier = t;
                updateFilter();
              }
              attrEl.textContent = (t <= 1) ? 'Google Maps Live' : (t === 2 ? 'Live Map HD' : 'OpenStreetMap');
              statusPill.classList.add('hidden');
              el.classList.add('loaded');
            };
            el.onerror = function() {
              var nextTier = parseInt(el.dataset.tier || '0', 10) + 1;
              if (nextTier <= 3) {
                el.dataset.tier = String(nextTier);
                el.src = tileUrlForTier(wx, wy, wz, nextTier);
              } else if (loadedTileCount === 0) {
                statusPill.textContent = 'تعذر تحميل الخريطة — اضغط للتحديث';
                statusPill.classList.remove('hidden');
                if (window.AndroidMapBridge && window.AndroidMapBridge.onAllTilesFailedFromJs) {
                  window.AndroidMapBridge.onAllTilesFailedFromJs();
                }
              }
            };
          })(img, wrappedX, ty, z);
          img.src = tileUrlForTier(wrappedX, ty, z, activeProviderTier);
          tileLayer.appendChild(img);
          activeTiles.set(key, img);
        }
        img.style.left = (tx * TILE - topLeftX) + 'px';
        img.style.top = (ty * TILE - topLeftY) + 'px';
      }
    }

    activeTiles.forEach(function(img, key) {
      if (!needed.has(key)) {
        if (img.parentNode) img.parentNode.removeChild(img);
        activeTiles.delete(key);
      }
    });

    var carX = lonToPx(state.lon, z) - topLeftX;
    var carY = latToPx(state.lat, z) - topLeftY;
    carWrap.style.left = carX + 'px';
    carWrap.style.top = carY + 'px';
    carArrow.style.transform = 'rotate(' + state.bearing + 'deg)';

    if (hazardLayer) {
      var seenHz = new Set();
      for (var i = 0; i < roadHazards.length; i++) {
        var hz = roadHazards[i];
        var hx = lonToPx(hz.lon, z) - topLeftX;
        var hy = latToPx(hz.lat, z) - topLeftY;
        var visible = (hx >= -60 && hx <= w + 60 && hy >= -60 && hy <= h + 60);
        var existing = hazardNodes.get(hz.id);
        if (!visible) {
          if (existing && existing.parentNode) existing.parentNode.removeChild(existing);
          hazardNodes.delete(hz.id);
          continue;
        }
        seenHz.add(hz.id);
        if (!existing) {
          var pin = document.createElement('div');
          pin.className = 'hz-pin';
          var dot = document.createElement('div');
          dot.className = 'hz-dot';
          dot.style.backgroundColor = hz.color || '#F59E0B';
          dot.textContent = hz.sym || '!';
          var lbl = document.createElement('div');
          lbl.className = 'hz-lbl';
          lbl.textContent = hz.label || '';
          pin.appendChild(dot);
          if (hz.label) pin.appendChild(lbl);
          hazardLayer.appendChild(pin);
          hazardNodes.set(hz.id, pin);
          existing = pin;
        }
        existing.style.left = hx + 'px';
        existing.style.top = hy + 'px';
      }
      hazardNodes.forEach(function(node, id) {
        if (!seenHz.has(id)) {
          if (node.parentNode) node.parentNode.removeChild(node);
          hazardNodes.delete(id);
        }
      });
    }
  }

  function panBy(dx, dy) {
    state.autoFollow = false;
    var z = state.zoom;
    var cx = lonToPx(state.centerLon, z) - dx;
    var cy = latToPx(state.centerLat, z) - dy;
    state.centerLon = pxToLon(cx, z);
    state.centerLat = clampLat(pxToLat(cy, z));
    render();
  }

  // Unified pointer/touch pan + pinch-zoom + double-tap
  var dragging = false;
  var lastX = 0, lastY = 0;
  var lastPinchDist = 0;
  var lastTapTime = 0;

  mapEl.addEventListener('touchstart', function(e) {
    if (e.touches.length === 1) {
      dragging = true;
      lastX = e.touches[0].clientX;
      lastY = e.touches[0].clientY;
      var now = Date.now();
      if (now - lastTapTime < 280) {
        if (state.zoom < 19) { state.zoom++; notifyZoom(); render(); }
      }
      lastTapTime = now;
    } else if (e.touches.length === 2) {
      dragging = false;
      var dx = e.touches[0].clientX - e.touches[1].clientX;
      var dy = e.touches[0].clientY - e.touches[1].clientY;
      lastPinchDist = Math.hypot(dx, dy);
    }
  }, { passive: true });

  mapEl.addEventListener('touchmove', function(e) {
    if (e.touches.length === 1 && dragging) {
      var x = e.touches[0].clientX;
      var y = e.touches[0].clientY;
      panBy(x - lastX, y - lastY);
      lastX = x;
      lastY = y;
    } else if (e.touches.length === 2) {
      var dx = e.touches[0].clientX - e.touches[1].clientX;
      var dy = e.touches[0].clientY - e.touches[1].clientY;
      var dist = Math.hypot(dx, dy);
      if (lastPinchDist > 0) {
        if (dist - lastPinchDist > 42 && state.zoom < 19) {
          state.zoom++;
          lastPinchDist = dist;
          notifyZoom();
          render();
        } else if (lastPinchDist - dist > 42 && state.zoom > 5) {
          state.zoom--;
          lastPinchDist = dist;
          notifyZoom();
          render();
        }
      }
    }
  }, { passive: true });

  mapEl.addEventListener('touchend', function() { dragging = false; lastPinchDist = 0; });

  mapEl.addEventListener('mousedown', function(e) {
    dragging = true;
    lastX = e.clientX;
    lastY = e.clientY;
  });
  window.addEventListener('mousemove', function(e) {
    if (!dragging) return;
    panBy(e.clientX - lastX, e.clientY - lastY);
    lastX = e.clientX;
    lastY = e.clientY;
  });
  window.addEventListener('mouseup', function() { dragging = false; });
  window.addEventListener('resize', render);

  window.updateVehicle = function(lat, lon, bearing, speed) {
    state.lat = lat;
    state.lon = lon;
    state.bearing = bearing;
    if (state.autoFollow) {
      state.centerLat = lat;
      state.centerLon = lon;
    }
    render();
  };

  window.setMapZoom = function(z) {
    var nz = Math.max(4, Math.min(20, z));
    if (nz !== state.zoom) {
      state.zoom = nz;
      render();
    }
  };

  window.setMapStyleMode = function(mode) {
    if (mode !== state.style) {
      state.style = mode;
      activeProviderTier = 0;
      updateFilter();
      render();
    }
  };

  window.recenterVehicle = function() {
    state.autoFollow = true;
    state.centerLat = state.lat;
    state.centerLon = state.lon;
    render();
  };

  window.setRoadHazards = function(list) {
    roadHazards = Array.isArray(list) ? list : [];
    hazardNodes.forEach(function(node) {
      if (node.parentNode) node.parentNode.removeChild(node);
    });
    hazardNodes.clear();
    render();
  };

  window.setRoadHazardsJson = function(rawJson) {
    try {
      var parsed = JSON.parse(rawJson);
      window.setRoadHazards(parsed);
    } catch (e) {
      window.setRoadHazards([]);
    }
  };

  window.retryMapTiles = function() {
    activeTiles.forEach(function(img) {
      if (img.parentNode) img.parentNode.removeChild(img);
    });
    activeTiles.clear();
    loadedTileCount = 0;
    activeProviderTier = 0;
    statusPill.textContent = 'جاري تحميل خرائط قوقل...';
    statusPill.classList.remove('hidden');
    updateFilter();
    render();
  };

  statusPill.addEventListener('click', window.retryMapTiles);
  if (typeof ResizeObserver !== 'undefined') {
    new ResizeObserver(render).observe(mapEl);
  }
  var autoRetryCount = 0;
  var autoRetryTimer = setInterval(function() {
    if (loadedTileCount > 0 || autoRetryCount >= 2) {
      clearInterval(autoRetryTimer);
      return;
    }
    autoRetryCount++;
    activeProviderTier = Math.min(3, autoRetryCount + 1);
    activeTiles.forEach(function(img) {
      if (img.parentNode) img.parentNode.removeChild(img);
    });
    activeTiles.clear();
    updateFilter();
    render();
  }, 5000);

  updateFilter();
  render();
  setTimeout(render, 80);
  setTimeout(render, 350);
})();
</script>
</body>
</html>
""".trimIndent()
}
