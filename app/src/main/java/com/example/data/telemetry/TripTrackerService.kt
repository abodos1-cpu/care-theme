package com.example.data.telemetry

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.CockpitPreferencesRepository
import com.example.ui.components.formatTripElapsedDuration
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * Persistent foreground location service so the HAVAL H9 trip meter (distance + elapsed time)
 * keeps running accurately when the app is minimized or swiped/closed from recents.
 */
class TripTrackerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var prefsRepo: CockpitPreferencesRepository

    private var locationManager: LocationManager? = null
    private var fusedLocationClient: FusedLocationProviderClient? = null
    private var tickerJob: Job? = null
    private var settingsObserverJob: Job? = null

    private val meterLock = Any()
    private var lastLocation: Location? = null
    private var lastHighAccuracyFixMillis: Long = 0L
    private var lastTickElapsedRealtimeMs: Long = 0L
    private var remainderMillis: Long = 0L
    private var pendingFlushSeconds: Long = 0L

    @Volatile
    private var latestTripKm: Double = 0.0

    @Volatile
    private var latestTripElapsedSec: Long = 0L

    private val fusedLocationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { handleLocationUpdate(it) }
        }
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocationUpdate(location)
        }

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        @Deprecated("Deprecated in Android Q")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    override fun onCreate() {
        super.onCreate()
        prefsRepo = CockpitPreferencesRepository(applicationContext)
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()

        if (intent?.action == ACTION_STOP_TRACKING) {
            _isRunning.value = false
            serviceScope.launch(Dispatchers.IO) {
                flushPendingSeconds()
                prefsRepo.setTripBackgroundTrackingEnabled(false)
                stopForegroundCompat()
                stopSelf()
            }
            return START_NOT_STICKY
        }

        if (!hasLocationPermission(applicationContext)) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(latestTripKm, latestTripElapsedSec)
        val promoted = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        } catch (_: Exception) {
            false
        }

        if (!promoted) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        if (!_isRunning.value) {
            _isRunning.value = true
            startSettingsObserver()
            startGpsTracking()
            startElapsedTicker()
        }

        return START_NOT_STICKY
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
    }

    private fun startSettingsObserver() {
        settingsObserverJob?.cancel()
        settingsObserverJob = serviceScope.launch(Dispatchers.IO) {
            var initialized = false
            prefsRepo.settingsFlow.collect { s ->
                val (snapKm, snapSec) = synchronized(meterLock) {
                    latestTripKm = s.tripKm
                    latestTripElapsedSec = s.tripElapsedSeconds
                    latestTripKm to latestTripElapsedSec
                }
                if (!initialized) {
                    initialized = true
                    updateNotification(snapKm, snapSec)
                }
                if (!s.tripBackgroundTrackingEnabled) {
                    flushPendingSeconds()
                    stopForegroundCompat()
                    stopSelf()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGpsTracking() {
        try {
            val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
            locationManager = lm
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    0f,
                    locationListener,
                    Looper.getMainLooper()
                )
            }
            val gmsAvailable = GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(applicationContext) == ConnectionResult.SUCCESS
            if (gmsAvailable) {
                val client = fusedLocationClient ?: LocationServices.getFusedLocationProviderClient(applicationContext).also {
                    fusedLocationClient = it
                }
                val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1200L)
                    .setMinUpdateIntervalMillis(800L)
                    .setMinUpdateDistanceMeters(0f)
                    .build()
                client.requestLocationUpdates(req, fusedLocationCallback, Looper.getMainLooper())
            }
        } catch (_: SecurityException) {
            stopSelf()
        } catch (_: Exception) {
        }
    }

    private fun handleLocationUpdate(location: Location) {
        val now = System.currentTimeMillis()
        val provider = location.provider.orEmpty()
        val accuracy = if (location.hasAccuracy()) location.accuracy else 35f
        val isPrecisionProvider = provider == LocationManager.GPS_PROVIDER || provider == "fused"

        if (!isPrecisionProvider && (now - lastHighAccuracyFixMillis) < 25_000L) {
            return
        }
        if (lastHighAccuracyFixMillis > 0L && accuracy > 45f) {
            return
        }
        val prev = lastLocation
        if (prev != null && location.time > 0L && prev.time > 0L && location.time < prev.time - 1500L) {
            return
        }
        if (isPrecisionProvider && accuracy <= 35f) {
            lastHighAccuracyFixMillis = now
        }

        val movedMeters = prev?.distanceTo(location) ?: 0f
        if (prev != null && accuracy <= 40f && movedMeters in 2.5f..1500.0f) {
            val deltaKm = movedMeters / 1000.0
            if (deltaKm.isFinite() && deltaKm > 0.0) {
                synchronized(meterLock) {
                    latestTripKm += deltaKm
                }
                serviceScope.launch(Dispatchers.IO) {
                    prefsRepo.addDistanceKm(deltaKm)
                }
            }
        }
        lastLocation = location
    }

    private fun startElapsedTicker() {
        tickerJob?.cancel()
        synchronized(meterLock) {
            lastTickElapsedRealtimeMs = SystemClock.elapsedRealtime()
            remainderMillis = 0L
            pendingFlushSeconds = 0L
        }

        tickerJob = serviceScope.launch {
            var notifyCounter = 0
            while (isActive) {
                delay(1000L)
                val nowElapsed = SystemClock.elapsedRealtime()
                var flushNow = 0L
                var snapKm = 0.0
                var snapSec = 0L
                var shouldNotify = false

                synchronized(meterLock) {
                    val deltaMs = (nowElapsed - lastTickElapsedRealtimeMs).coerceIn(0L, 60_000L)
                    lastTickElapsedRealtimeMs = nowElapsed
                    remainderMillis += deltaMs
                    val wholeSec = remainderMillis / 1000L
                    if (wholeSec > 0L) {
                        remainderMillis %= 1000L
                        pendingFlushSeconds += wholeSec
                    }

                    notifyCounter++
                    if (notifyCounter >= 3) {
                        notifyCounter = 0
                        shouldNotify = true
                        if (pendingFlushSeconds > 0L) {
                            flushNow = pendingFlushSeconds
                            pendingFlushSeconds = 0L
                            latestTripElapsedSec += flushNow
                        }
                        snapKm = latestTripKm
                        snapSec = latestTripElapsedSec
                    }
                }

                if (flushNow > 0L) {
                    prefsRepo.addTripElapsedSeconds(flushNow)
                }
                if (shouldNotify) {
                    updateNotification(snapKm, snapSec)
                }
            }
        }
    }

    private suspend fun flushPendingSeconds() {
        val flush = synchronized(meterLock) {
            val value = pendingFlushSeconds
            if (value > 0L) {
                pendingFlushSeconds = 0L
                latestTripElapsedSec += value
            }
            value
        }
        if (flush > 0L) {
            withTimeoutOrNull(800L) {
                prefsRepo.addTripElapsedSeconds(flush)
            }
        }
    }

    private fun flushPendingSecondsAsync() {
        val flush = synchronized(meterLock) {
            val value = pendingFlushSeconds
            if (value > 0L) {
                pendingFlushSeconds = 0L
                latestTripElapsedSec += value
            }
            value
        }
        if (flush > 0L) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO + NonCancellable).launch {
                withTimeoutOrNull(800L) {
                    prefsRepo.addTripElapsedSeconds(flush)
                }
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "عداد الرحلة في الخلفية",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "يحسب مسافة ووقت الرحلة تلقائياً في الخلفية حتى عند تصغير التطبيق"
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(tripKm: Double, elapsedSec: Long): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TripTrackerService::class.java).apply {
            action = ACTION_STOP_TRACKING
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val distText = String.format(Locale.US, "%.1f", tripKm)
        val timeText = formatTripElapsedDuration(elapsedSec)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_trip_tracker)
            .setContentTitle("عداد رحلة سيارتك نشط")
            .setContentText("المسافة: $distText كم • الوقت: $timeText")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setContentIntent(contentPending)
            .addAction(0, "إيقاف مؤقت", stopPending)
            .build()
    }

    private fun updateNotification(tripKm: Double, elapsedSec: Long) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(NOTIFICATION_ID, buildNotification(tripKm, elapsedSec))
        } catch (_: Exception) {
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Persist elapsed time asynchronously without blocking main thread
        flushPendingSecondsAsync()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        _isRunning.value = false
        tickerJob?.cancel()
        settingsObserverJob?.cancel()
        flushPendingSecondsAsync()
        try {
            locationManager?.removeUpdates(locationListener)
        } catch (_: Exception) {
        }
        try {
            fusedLocationClient?.removeLocationUpdates(fusedLocationCallback)
        } catch (_: Exception) {
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "haval_trip_tracker_channel"
        private const val NOTIFICATION_ID = 4209
        const val ACTION_STOP_TRACKING = "com.example.action.STOP_TRIP_TRACKER"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            return fine || coarse
        }

        private fun isProcessInForeground(): Boolean {
            val info = ActivityManager.RunningAppProcessInfo()
            return runCatching {
                ActivityManager.getMyMemoryState(info)
                info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            }.getOrDefault(false)
        }

        fun start(context: Context) {
            if (!hasLocationPermission(context)) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isProcessInForeground()) return
            val intent = Intent(context, TripTrackerService::class.java)
            try {
                // Start via regular startService while in foreground, then promote inside onStartCommand
                // so Android never raises ForegroundServiceDidNotStartInTimeException if delayed/denied.
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            _isRunning.value = false
            try {
                context.stopService(Intent(context, TripTrackerService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
