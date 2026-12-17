package com.example.runtrack

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.Button
import android.widget.TextView
import android.app.Activity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var map: MapView
    private lateinit var distance: TextView
    private lateinit var time: TextView
    private lateinit var pace: TextView
    private lateinit var status: TextView
    private lateinit var history: TextView
    private lateinit var start: Button
    private lateinit var stop: Button
    private val route = mutableListOf<GeoPoint>()
    private lateinit var line: Polyline
    private var active = false
    private var currentMeters = 0.0
    private var currentElapsed = 0L

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != TrackingService.ACTION_UPDATE) return
            currentMeters = intent.getDoubleExtra("meters", 0.0)
            currentElapsed = intent.getLongExtra("elapsed", 0L)
            distance.text = String.format(Locale.US, "%.2f km", currentMeters / 1000.0)
            val seconds = currentElapsed / 1000
            time.text = String.format(Locale.US, "%02d:%02d:%02d\nTIME", seconds / 3600, (seconds % 3600) / 60, seconds % 60)
            val km = currentMeters / 1000.0
            val mins = currentElapsed / 60000.0
            val p = if (km > 0.02) mins / km else 0.0
            pace.text = (if (p > 0) String.format(Locale.US, "%d:%02d", p.toInt(), ((p % 1) * 60).toInt()) else "--:--") + "\nMIN/KM"
            status.text = intent.getStringExtra("status") ?: "Tracking"
            if (intent.hasExtra("lat") && intent.hasExtra("lon")) {
                val point = GeoPoint(intent.getDoubleExtra("lat", 0.0), intent.getDoubleExtra("lon", 0.0))
                route.add(point); line.setPoints(route); map.controller.animateTo(point); map.invalidate()
            }
            if (status.text == "Run saved") { active = false; start.isEnabled = true; stop.isEnabled = false; showHistory() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_main)
        map = findViewById(R.id.map); distance = findViewById(R.id.distance); time = findViewById(R.id.time)
        pace = findViewById(R.id.pace); status = findViewById(R.id.status); history = findViewById(R.id.history)
        start = findViewById(R.id.start); stop = findViewById(R.id.stop)
        map.setTileSource(TileSourceFactory.MAPNIK); map.setMultiTouchControls(true)
        map.controller.setZoom(15.0); map.controller.setCenter(GeoPoint(11.0168, 76.9558))
        line = Polyline().apply { outlinePaint.color = android.graphics.Color.rgb(39, 174, 96); outlinePaint.strokeWidth = 9f }
        map.overlays.add(line)
        start.setOnClickListener { if (hasPermissions()) beginRun() else requestPermissions() }
        stop.setOnClickListener { startService(Intent(this, TrackingService::class.java).setAction(TrackingService.ACTION_STOP)) }
        showHistory()
    }

    private fun hasPermissions(): Boolean = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    private fun requestPermissions() {
        val permissions = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 7)
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7 && hasPermissions()) beginRun() else status.text = "Precise location permission is required"
    }
    private fun beginRun() {
        route.clear(); line.setPoints(route); currentMeters = 0.0; currentElapsed = 0L
        distance.text = "0.00 km"; time.text = "00:00:00\nTIME"; pace.text = "--:--\nMIN/KM"
        active = true; start.isEnabled = false; stop.isEnabled = true; status.text = "Starting GPS…"
        val i = Intent(this, TrackingService::class.java).setAction(TrackingService.ACTION_START)
        ContextCompat.startForegroundService(this, i)
    }
    private fun showHistory() {
        val rows = getSharedPreferences("runs", MODE_PRIVATE).getString("history", "") ?: ""
        history.text = if (rows.isBlank()) "No saved runs yet" else "RECENT RUNS\n" + rows.lines().take(4).joinToString("\n") { row ->
            val p = row.split("|"); if (p.size == 3) "${p[0]}  ·  ${p[1]} km" else row
        }
    }
    @Suppress("DEPRECATION")
    override fun onResume() { super.onResume(); map.onResume(); val f = IntentFilter(TrackingService.ACTION_UPDATE); if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, RECEIVER_NOT_EXPORTED) else registerReceiver(receiver, f) }
    override fun onPause() { unregisterReceiver(receiver); map.onPause(); super.onPause() }
}
