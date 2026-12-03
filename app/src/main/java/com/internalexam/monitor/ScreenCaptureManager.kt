package com.internalexam.monitor

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import com.internalexam.data.AppConstants

object ScreenCaptureManager {

    private var registeredCallback: Any? = null
    private var registeredActivity: Activity? = null

    fun enforceFlagSecure(activity: Activity?) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    fun registerScreenCaptureDetection(
        activity: Activity?,
        onDetected: () -> Unit = {}
    ) {
        if (activity == null) return
        enforceFlagSecure(activity)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            unregisterScreenCaptureDetection(activity)
            val callback = Activity.ScreenCaptureCallback {
                ProctoringEventBuffer.push(
                    SecurityEventType.SCREENSHOT_ATTEMPT,
                    "ScreenCaptureCallback triggered (${deviceCapabilityTag()})"
                )
                onDetected()
            }
            runCatching {
                activity.registerScreenCaptureCallback(activity.mainExecutor, callback)
                registeredCallback = callback
                registeredActivity = activity
            }.onFailure { error ->
                ProctoringEventBuffer.push(
                    SecurityEventType.SCREENSHOT_ATTEMPT,
                    "Fallback capture listener registration failed: ${error.javaClass.simpleName}"
                )
            }
        }
    }

    fun unregisterScreenCaptureDetection(activity: Activity?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val targetActivity = activity ?: registeredActivity ?: return
            val callback = registeredCallback as? Activity.ScreenCaptureCallback ?: return
            runCatching {
                targetActivity.unregisterScreenCaptureCallback(callback)
            }
        }
        registeredCallback = null
        registeredActivity = null
    }

    fun clearClipboard(context: Context) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard.clearPrimaryClip()
            } else {
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    fun isInSplitScreenOrMultiWindow(activity: Activity?): Boolean {
        if (activity == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity.isInMultiWindowMode) {
            return true
        }
        val dm = activity.resources.displayMetrics
        val config = activity.resources.configuration
        val screenWidthPx = config.screenWidthDp * dm.density
        val screenHeightPx = config.screenHeightDp * dm.density
        if (dm.widthPixels > 0 && dm.heightPixels > 0) {
            val widthRatio = screenWidthPx / dm.widthPixels.toFloat()
            val heightRatio = screenHeightPx / dm.heightPixels.toFloat()
            if (widthRatio < AppConstants.MIN_SPLIT_SCREEN_WIDTH_RATIO &&
                heightRatio < AppConstants.MIN_SPLIT_SCREEN_HEIGHT_RATIO
            ) {
                return true
            }
        }
        return false
    }

    fun deviceCapabilityTag(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            "API${Build.VERSION.SDK_INT}_SCREEN_CAPTURE_CALLBACK"
        } else {
            "API${Build.VERSION.SDK_INT}_FLAG_SECURE_ONLY"
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
