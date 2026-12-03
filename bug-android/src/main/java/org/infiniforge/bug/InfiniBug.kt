package org.infiniforge.bug

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.view.Window
import android.widget.ImageButton

interface DebugExportObserver { fun onDebugExportFinished() }

fun interface DiagnosticSource { fun collect(context: Context): String }

/** One entry point for every host. Release variants implement this contract as a no-op. */
object InfiniBug {
    @JvmStatic fun enabled(context: Context) = Backend.enabled && context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    @JvmStatic @JvmOverloads fun report(activity: Activity, window: Window = activity.window, extraText: String = "") {
        if(enabled(activity)) Backend.report(activity,window,extraText)
    }
    /** Caller supplies a writable document directory it already owns or has been granted. */
    @JvmStatic fun setDirectory(context:Context,directory:android.net.Uri) {
        if(enabled(context))Backend.setDirectory(context,directory)
    }
    @JvmStatic fun chooseDirectory(activity: Activity) { if(enabled(activity)) Backend.chooseDirectory(activity) }
    @JvmStatic fun button(activity: Activity): ImageButton = Backend.button(activity)
    @JvmStatic fun register(name: String, source: DiagnosticSource) = Backend.register(name,source)
}
