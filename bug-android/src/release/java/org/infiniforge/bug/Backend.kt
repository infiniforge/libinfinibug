package org.infiniforge.bug
import android.app.Activity
import android.view.View
import android.view.Window
import android.widget.ImageButton
internal object Backend {
    const val enabled=false
    fun report(activity:Activity,window:Window,extraText:String) {}
    fun setDirectory(context:android.content.Context,directory:android.net.Uri) {}
    fun chooseDirectory(activity:Activity) {}
    fun register(name:String,source:DiagnosticSource) {}
    fun button(activity:Activity)=ImageButton(activity).apply {visibility=View.GONE}
}
