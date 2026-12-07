package com.internalexam.monitor

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * Manages Android Lock Task Mode (Kiosk Mode / Screen Pinning) during active exam sessions.
 * On school-managed Device Owner tablets this enters full Kiosk Mode automatically;
 * on personal student devices it invokes standard Screen Pinning safely without crashing.
 */
object KioskModeManager {

    @Volatile
    private var kioskRequested: Boolean = false

    @Volatile
    private var wasLockedDuringSession: Boolean = false

    fun startKioskMode(activity: Activity?): Boolean {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            return false
        }
        kioskRequested = true
        return runCatching {
            if (!isInLockTaskMode(activity)) {
                activity.startLockTask()
            }
            val active = isInLockTaskMode(activity)
            if (active) {
                wasLockedDuringSession = true
            }
            active
        }.getOrDefault(false)
    }

    fun stopKioskMode(activity: Activity?) {
        kioskRequested = false
        wasLockedDuringSession = false
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            return
        }
        runCatching {
            if (isInLockTaskMode(activity)) {
                activity.stopLockTask()
            }
        }
    }

    fun isInLockTaskMode(context: Context?): Boolean {
        if (context == null) return false
        return runCatching {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
            } else {
                @Suppress("DEPRECATION")
                activityManager.isInLockTaskMode
            }
        }.getOrDefault(false)
    }

    /**
     * Checks on resume whether the student exited Lock Task Mode prematurely after it was active.
     */
    fun checkUnexpectedExit(activity: Activity?): Boolean {
        if (!kioskRequested) return false
        val currentlyLocked = isInLockTaskMode(activity)
        if (currentlyLocked) {
            wasLockedDuringSession = true
            return false
        }
        if (wasLockedDuringSession) {
            wasLockedDuringSession = false
            return true
        }
        return false
    }
}
