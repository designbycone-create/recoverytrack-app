package org.recoverytrack.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object LauncherStyle {
    fun apply(context: Context, discreet: Boolean) {
        val pm = context.packageManager
        val defaultAlias = ComponentName(context, "org.recoverytrack.app.LauncherDefault")
        val sunriseAlias = ComponentName(context, "org.recoverytrack.app.LauncherSunrise")
        pm.setComponentEnabledSetting(
            defaultAlias,
            if (discreet) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        pm.setComponentEnabledSetting(
            sunriseAlias,
            if (discreet) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}
