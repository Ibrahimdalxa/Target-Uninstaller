package com.ibrahimdalxa.targetuninstaller

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Setup screen, shown only while a permission is missing.
 * Once overlay + accessibility are both granted, launching the app
 * starts the floating target pill and finishes with no UI —
 * tapping the icon again while the pill is up dismisses it.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var overlayStatus: TextView
    private lateinit var accessibilityStatus: TextView
    private lateinit var startButton: Button

    /** True only for a fresh launch, not when returning from Settings. */
    private var freshLaunch = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (OverlayService.isRunning) {
            stopService(Intent(this, OverlayService::class.java))
            Toast.makeText(this, "Target pill dismissed", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        if (hasOverlay() && hasAccessibility()) {
            startPill()
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        CreditFooter.bind(this)
        overlayStatus = findViewById(R.id.overlayStatus)
        accessibilityStatus = findViewById(R.id.accessibilityStatus)
        startButton = findViewById(R.id.startButton)

        findViewById<Button>(R.id.grantOverlayButton).setOnClickListener {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
        findViewById<Button>(R.id.grantAccessibilityButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            Toast.makeText(
                this,
                "Find \"Target Uninstaller\" and turn it on",
                Toast.LENGTH_LONG
            ).show()
        }
        startButton.setOnClickListener {
            when {
                !hasOverlay() -> Toast.makeText(
                    this, "Allow display over other apps first", Toast.LENGTH_SHORT
                ).show()
                !hasAccessibility() -> Toast.makeText(
                    this, "Enable the accessibility service first", Toast.LENGTH_SHORT
                ).show()
                else -> {
                    startPill()
                    finish()
                }
            }
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (!::overlayStatus.isInitialized) return
        overlayStatus.setText(
            if (hasOverlay()) R.string.status_overlay_on else R.string.status_overlay_off
        )
        accessibilityStatus.setText(
            if (hasAccessibility()) R.string.status_accessibility_on
            else R.string.status_accessibility_off
        )
        startButton.isEnabled = hasOverlay() && hasAccessibility()
        // Returning from Settings with everything granted: go straight
        // to the pill, that is what the user came here for.
        if (!freshLaunch && hasOverlay() && hasAccessibility() && !OverlayService.isRunning) {
            startPill()
            finish()
        }
        freshLaunch = false
    }

    private fun hasOverlay(): Boolean = Settings.canDrawOverlays(this)

    private fun hasAccessibility(): Boolean {
        if (TargetAccessibilityService.instance != null) return true
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val component = ComponentName(this, TargetAccessibilityService::class.java)
        return enabled.split(':').any {
            ComponentName.unflattenFromString(it) == component
        }
    }

    private fun startPill() {
        ContextCompat.startForegroundService(
            this, Intent(this, OverlayService::class.java)
        )
        Toast.makeText(
            this,
            "Drag the target onto an app icon",
            Toast.LENGTH_SHORT
        ).show()
    }
}
