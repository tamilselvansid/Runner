package com.example.runtrack

import android.app.*
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.util.Locale

class TrackingService : Service(), LocationListener {
    private lateinit var locationManager: LocationManager
    private var lastLocation: Location? = null
    private var distanceMeters = 0.0
    private var startedAt = 0L
    private var pausedAt = 0L
    private var elapsedBeforePause = 0L
    private var running = false

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_STOP -> finishTracking()
        }
        return START_NOT_STICKY
    }

    private fun startTracking() {
        if (running) return
        if (startedAt == 0L) startedAt = System.currentTimeMillis()
        running = true
        startForeground(NOTIFICATION_ID, notification("Run in progress"))
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, this)
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 5f, this)
            sendUpdate("GPS acquiring…")
        } catch (_: SecurityException) { sendUpdate("Location permission missing") }
    }

    override fun onLocationChanged(location: Location) {
        if (!running) return
        if (location.hasAccuracy() && location.accuracy > 35f) { sendUpdate("Weak GPS · ${location.accuracy.toInt()}m accuracy"); return }
        val previous = lastLocation
        if (previous != null) {
            val segment = previous.distanceTo(location).toDouble()
            // Ignore implausible GPS jumps; retain only plausible running movement.
            if (segment in 1.0..100.0) distanceMeters += segment
        }
        lastLocation = location
        sendUpdate("GPS locked · ${location.accuracy.toInt()}m accuracy", location.latitude, location.longitude)
        val km = distanceMeters / 1000.0
        val mins = elapsedMillis() / 60000.0
        val pace = if (km > 0.02) mins / km else 0.0
        val paceText = if (pace > 0) String.format(Locale.US, "%d:%02d", pace.toInt(), ((pace % 1) * 60).toInt()) else "--:--"
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, notification(String.format(Locale.US, "%.2f km · %s min/km", km, paceText)))
    }

    private fun elapsedMillis(): Long = if (startedAt == 0L) 0L else (System.currentTimeMillis() - startedAt - elapsedBeforePause).coerceAtLeast(0L)

    private fun sendUpdate(status: String, lat: Double? = null, lon: Double? = null) {
        val intent = Intent(ACTION_UPDATE).setPackage(packageName)
            .putExtra("meters", distanceMeters).putExtra("elapsed", elapsedMillis()).putExtra("status", status)
        if (lat != null && lon != null) { intent.putExtra("lat", lat); intent.putExtra("lon", lon) }
        sendBroadcast(intent)
    }

    private fun finishTracking() {
        running = false
        try { locationManager.removeUpdates(this) } catch (_: Exception) {}
        val km = distanceMeters / 1000.0
        val ms = elapsedMillis()
        if (km > 0.005) {
            val prefs = getSharedPreferences("runs", Context.MODE_PRIVATE)
            val old = prefs.getString("history", "") ?: ""
            val line = String.format(Locale.US, "%s|%.3f|%d", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(java.util.Date()), km, ms)
            prefs.edit().putString("history", (line + if (old.isBlank()) "" else "\n$old").take(12000)).apply()
        }
        sendUpdate("Run saved")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Run tracking", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
    private fun notification(text: String): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("RunTrack").setContentText(text).setSmallIcon(android.R.drawable.ic_media_play)
        .setOngoing(true).build()

    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) { sendUpdate("Enable device location") }
    @Deprecated("Deprecated in Android API") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.runtrack.START"
        const val ACTION_STOP = "com.example.runtrack.STOP"
        const val ACTION_UPDATE = "com.example.runtrack.UPDATE"
        private const val CHANNEL_ID = "run_tracking"
        private const val NOTIFICATION_ID = 41
    }
}
