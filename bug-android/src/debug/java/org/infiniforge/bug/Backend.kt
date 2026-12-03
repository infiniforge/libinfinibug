package org.infiniforge.bug

import android.app.*
import android.content.*
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

internal object Backend {
    const val enabled=true
    const val BUTTON="infinibug.report.button"
    private val origins=ConcurrentHashMap<String,java.lang.ref.WeakReference<Activity>>()
    fun exported(id:String) {
        origins.remove(id)?.get()?.let { activity -> activity.runOnUiThread {
            if(!activity.isDestroyed && !activity.isFinishing)(activity as? DebugExportObserver)?.onDebugExportFinished()
        } }
    }
    val sources=ConcurrentHashMap<String,DiagnosticSource>()
    val executor=Executors.newCachedThreadPool {r->Thread(r,"InfiniBug").apply {isDaemon=true}}
    private val busy=AtomicBoolean()
    private val installed=AtomicBoolean()
    fun register(name:String,source:DiagnosticSource){require(name.length in 1..80);sources[name]=source}
    fun button(activity:Activity)=ImageButton(activity).apply {
        tag=BUTTON;setImageResource(R.drawable.infinibug_report);contentDescription="Offload debug information"
        val dp=activity.resources.displayMetrics.density
        setPadding((8*dp).toInt(),(8*dp).toInt(),(8*dp).toInt(),(8*dp).toInt())
        val value=android.util.TypedValue();activity.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,value,true)
        if(value.resourceId!=0)setBackgroundResource(value.resourceId)
        setOnClickListener {report(activity,activity.window,"")}
        setOnLongClickListener {chooseDirectory(activity);true}
    }
    fun setDirectory(context:Context,directory:Uri) {
        require(directory.scheme=="content" && !directory.authority.isNullOrEmpty()) {"Use a granted document directory"}
        Destinations.set(context,directory.toString())
    }
    fun chooseDirectory(activity:Activity) {
        if(InfiniBug.enabled(activity))activity.startActivity(Intent(activity,DirectoryActivity::class.java))
    }
    fun report(activity:Activity,window:Window,extraText:String) {
        if(!InfiniBug.enabled(activity)||activity.isFinishing||activity.isDestroyed)return
        if(Destinations.get(activity)==null) {
            val owner=java.lang.ref.WeakReference(activity)
            val target=java.lang.ref.WeakReference(window)
            val reply=object:android.os.ResultReceiver(android.os.Handler(android.os.Looper.getMainLooper())) {
                override fun onReceiveResult(code:Int,data:Bundle?) {
                    val caller=owner.get() ?: return
                    val screen=target.get() ?: return
                    if(code==Activity.RESULT_OK && !caller.isFinishing && !caller.isDestroyed)
                        screen.decorView.post {report(caller,screen,extraText)}
                }
            }
            activity.startActivity(Intent(activity,DirectoryActivity::class.java).putExtra("reportAfterSelection",reply))
            return
        }
        if(!busy.compareAndSet(false,true))return
        val button=window.decorView.findViewWithTag<View>(BUTTON) ?: activity.window.decorView.findViewWithTag<View>(BUTTON)
        val originalVisibility=button?.visibility
        button?.visibility=View.INVISIBLE
        Capture.window(window) {image,method ->
            button?.visibility=originalVisibility ?: View.VISIBLE
            executor.execute {
                val draft=runCatching {Draft.collect(activity.applicationContext,extraText,image,method)}
                activity.runOnUiThread {
                    busy.set(false)
                    if(activity.isFinishing||activity.isDestroyed)return@runOnUiThread
                    draft.onSuccess {origins.entries.removeAll {entry->entry.value.get()==null};origins[it.id]=java.lang.ref.WeakReference(activity);activity.startActivity(Intent(activity,ReportActivity::class.java).putExtra("draft",it.id))}
                        .onFailure {Toast.makeText(activity,"Unable to prepare report: ${it.message}",Toast.LENGTH_LONG).show()}
                }
            }
        }
    }
    fun install(app:Application) {
        if(!InfiniBug.enabled(app)||!installed.compareAndSet(false,true))return
        val previous=Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler {thread,error ->
            runCatching {
                val dir=java.io.File(app.filesDir,"infinibug-private").apply {mkdirs()}
                java.io.File(dir,"last-crash.log").writeText(ReportText.tail("Thread: ${thread.name}\n"+android.util.Log.getStackTraceString(error),65536))
            }
            previous?.uncaughtException(thread,error) ?: error.printStackTrace()
        }
        app.registerActivityLifecycleCallbacks(object:Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity:Activity) {
                if(activity is ReportActivity || activity is DirectoryActivity || activity.javaClass.name.endsWith("DiagnosticsActivity"))return
                activity.window.decorView.post {
                    val content=activity.findViewById<ViewGroup>(android.R.id.content) ?: return@post
                    if(content.findViewWithTag<View>(BUTTON)==null) {
                        val dp=activity.resources.displayMetrics.density
                        val box=FrameLayout(activity)
                        box.addView(button(activity),FrameLayout.LayoutParams((40*dp).toInt(),(40*dp).toInt(),Gravity.END or Gravity.TOP).apply {topMargin=(8*dp).toInt();rightMargin=(8*dp).toInt()})
                        content.addView(box,ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT))
                    }
                }
            }
            override fun onActivityCreated(a:Activity,s:Bundle?){}
            override fun onActivityStarted(a:Activity){}
            override fun onActivityPaused(a:Activity){}
            override fun onActivityStopped(a:Activity){}
            override fun onActivityDestroyed(a:Activity){}
            override fun onActivitySaveInstanceState(a:Activity,s:Bundle){}
        })
    }
}

class BugInitializer:ContentProvider() {
    override fun onCreate():Boolean {val app=context?.applicationContext as? Application ?: return false;Backend.install(app);return true}
    override fun query(u:Uri,p:Array<out String>?,s:String?,a:Array<out String>?,o:String?):Cursor?=null
    override fun getType(u:Uri):String?=null
    override fun insert(u:Uri,v:ContentValues?):Uri?=throw UnsupportedOperationException()
    override fun delete(u:Uri,s:String?,a:Array<out String>?)=0
    override fun update(u:Uri,v:ContentValues?,s:String?,a:Array<out String>?)=0
}
