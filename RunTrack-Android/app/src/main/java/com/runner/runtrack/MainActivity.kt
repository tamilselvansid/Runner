package com.runner.runtrack

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var stats: TextView

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != TrackingService.ACTION_UPDATE) return
            val distance = intent.getDoubleExtra(TrackingService.EXTRA_DISTANCE, 0.0)
            val seconds = intent.getLongExtra(TrackingService.EXTRA_SECONDS, 0L)
            val lat = intent.getDoubleExtra(TrackingService.EXTRA_LAT, 0.0)
            val lon = intent.getDoubleExtra(TrackingService.EXTRA_LON, 0.0)
            val pace = if (distance > 0.01) (seconds / 60.0) / distance else 0.0
            stats.text = "Distance\n%.2f km\n\nDuration\n%s\n\nAverage pace\n%s min/km\n\nGPS\n%.5f, %.5f".format(
                distance, formatTime(seconds), if (pace > 0) "%.1f".format(pace) else "--", lat, lon
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }
        layout.addView(TextView(this).apply {
            text = "RunTrack"
            textSize = 30f
        })
        stats = TextView(this).apply {
            text = "Distance\n0.00 km\n\nDuration\n00:00:00\n\nAverage pace\n-- min/km\n\nGPS\nWaiting for GPS"
            textSize = 20f
            setPadding(0, 40, 0, 40)
        }
        layout.addView(stats)
        layout.addView(Button(this).apply {
            text = "Start run"
            setOnClickListener { requestAndStart() }
        })
        layout.addView(Button(this).apply {
            text = "Stop run"
            setOnClickListener {
                stopService(Intent(this@MainActivity, TrackingService::class.java))
            }
        })
        setContentView(layout)

        val filter = IntentFilter(TrackingService.ACTION_UPDATE)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(receiver, filter)
        }
    }

    private fun requestAndStart() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)

        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), 10)
        } else {
            startTrackingService()
        }
    }

    private fun startTrackingService() {
        val intent = Intent(this, TrackingService::class.java).setAction(TrackingService.ACTION_START)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 &&
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            requestCode == 10 &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            startTrackingService()
        }
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        super.onDestroy()
    }

    private fun formatTime(total: Long): String {
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return "%02d:%02d:%02d".format(h, m, s)
    }
}
