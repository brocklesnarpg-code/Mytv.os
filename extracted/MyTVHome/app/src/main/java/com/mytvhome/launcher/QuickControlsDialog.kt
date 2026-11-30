package com.mytvhome.launcher

import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast

/**
 * Spec section 9 (Quick Controls). Honest limitation, stated up front: a
 * third-party app has no public API to actually power off the TV panel,
 * force an HDMI input switch, or change picture mode — those are vendor/TV
 * firmware controls Android doesn't expose to apps, on any launcher. So:
 *  - Sleep Timer is implemented for real (countdown -> in-app dim overlay).
 *  - Picture Mode / TV Input / Bluetooth / Network / Screensaver each open
 *    the relevant system settings screen, which IS the normal, supported
 *    way for an app to hand off to those controls.
 */
class QuickControlsDialog(context: Context, private val onSleepTimerSet: (Long) -> Unit) : Dialog(context) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_quick_controls)

        findViewById<android.widget.Button>(R.id.btnSleepTimer).setOnClickListener {
            // Simple fixed 30-minute timer; wire up a duration picker if you want options.
            onSleepTimerSet(30 * 60 * 1000L)
            Toast.makeText(context, "Sleep timer set: 30 min", Toast.LENGTH_SHORT).show()
            dismiss()
        }

        findViewById<android.widget.Button>(R.id.btnPictureMode).setOnClickListener {
            openSettingsSafely(Settings.ACTION_DISPLAY_SETTINGS)
        }

        findViewById<android.widget.Button>(R.id.btnTvInput).setOnClickListener {
            openSettingsSafely("android.settings.HDMI_CEC_SETTINGS", fallback = Settings.ACTION_SETTINGS)
        }

        findViewById<android.widget.Button>(R.id.btnBluetooth).setOnClickListener {
            openSettingsSafely(Settings.ACTION_BLUETOOTH_SETTINGS)
        }

        findViewById<android.widget.Button>(R.id.btnNetwork).setOnClickListener {
            openSettingsSafely(Settings.ACTION_WIFI_SETTINGS)
        }

        findViewById<android.widget.Button>(R.id.btnScreensaver).setOnClickListener {
            openSettingsSafely(Settings.ACTION_DREAM_SETTINGS)
        }
    }

    private fun openSettingsSafely(action: String, fallback: String? = null) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            dismiss()
        } catch (e: ActivityNotFoundException) {
            if (fallback != null) {
                openSettingsSafely(fallback)
            } else {
                Toast.makeText(context, "Not supported on this device", Toast.LENGTH_SHORT).show()
                dismiss()
            }
        }
    }
}
