package com.gdtracker.app.admin

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Device Administrator receiver used to prevent impulsive uninstallation of GD Tracker
 * when Strict Anti-Uninstall Lockdown is enabled.
 */
class GDDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Toast.makeText(
            context,
            "GD Tracker Strict Lockdown enabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling GD Tracker Device Admin allows the app to be uninstalled and stops focus enforcement."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Toast.makeText(
            context,
            "GD Tracker Strict Lockdown disabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    companion object {
        fun getComponentName(context: Context): ComponentName =
            ComponentName(context, GDDeviceAdminReceiver::class.java)
    }
}
