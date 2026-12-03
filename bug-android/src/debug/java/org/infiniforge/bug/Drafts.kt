package org.infiniforge.bug

import android.content.Context
import android.os.Build
import android.os.Process
import android.app.ActivityManager
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.TimeUnit

internal class Draft(val directory:File) {
    val id get()=directory.name
    val info get()=JSONObject(File(directory,"draft.json").readText())
    val log get()=File(directory,"report.log")
    val screenshot get()=File(directory,"screenshot.png")
    fun saveForm(title:String,notes:String,repository:String,log:Boolean,image:Boolean) {
        val json=info.put("title",title).put("notes",notes).put("repository",repository).put("includeLog",log).put("includeImage",image)
        val temporary=File.createTempFile("form-",".tmp",directory)
        try {
            temporary.writeText(json.toString())
            check(temporary.renameTo(File(directory,"draft.json"))){"Unable to save report draft"}
        } finally {temporary.delete()}
    }
    companion object {
        fun open(context:Context,id:String):Draft {
            require(UUID.fromString(id).toString()==id)
            return Draft(File(context.cacheDir,"infinibug/$id")).also {require(File(it.directory,"draft.json").isFile)}
        }
        fun collect(context:Context,extra:String,image:ByteArray?,capture:String):Draft {
            val root=File(context.cacheDir,"infinibug").apply {mkdirs()}
            root.listFiles().orEmpty().filter {it.isDirectory}.sortedByDescending {it.lastModified()}.drop(9).forEach {it.deleteRecursively()}
            val dir=File(root,UUID.randomUUID().toString()).apply {mkdirs()}
            val app=context.packageManager.getPackageInfo(context.packageName,0)
            val label=context.applicationInfo.loadLabel(context.packageManager).toString()
            val repo=Projects.forPackage(context)
            val version="${app.versionName} (${if(Build.VERSION.SDK_INT>=28)app.longVersionCode else app.versionCode.toLong()})"
            val metadata="App: $label\nPackage: ${context.packageName}\nVersion: $version\nAndroid: ${Build.VERSION.RELEASE} / SDK ${Build.VERSION.SDK_INT}\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\nABI: ${Build.SUPPORTED_ABIS.joinToString()}\nScreenshot: $capture"
            val json=JSONObject().put("label",label).put("repository",repo.fullName()).put("metadata",metadata)
                .put("title","Bug report: $label").put("notes","").put("includeLog",true).put("includeImage",image!=null)
            File(dir,"draft.json").writeText(json.toString())
            if(image!=null && image.size<=5*1024*1024)File(dir,"screenshot.png").writeBytes(image)
            val report=StringBuilder("InfiniForge debug report\n$metadata\nUTC: ${java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ",java.util.Locale.ROOT).format(java.util.Date())}\n\n")
            report.append("=== Extra state ===\n").append(ReportText.tail(extra,65536))
            for((name,source) in Backend.sources.entries.sortedBy {it.key}.take(12)) {
                report.append("\n\n=== $name ===\n")
                report.append(runCatching {ReportText.tail(source.collect(context),512*1024)}.getOrElse {"Unavailable: ${it.javaClass.simpleName}"})
            }
            // Persistent private crash/stall state, if a host already records it. No other app's files are read.
            val diagnosticDir=File(context.filesDir,"diagnostics")
            for(name in listOf("app.log","emulator.log","core.log","ui-stall-pending.log")) {
                val file=File(diagnosticDir,name)
                if(file.isFile)report.append("\n\n=== Latest $name ===\n").append(tail(file,64*1024))
            }
            val crash=File(context.filesDir,"infinibug-private/last-crash.log")
            if(crash.isFile)report.append("\n\n=== Last private crash ===\n").append(tail(crash,65536))
            report.append("\n\n=== Recent process exits ===\n")
            if(Build.VERSION.SDK_INT>=30)runCatching {
                val manager=context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                for(exit in manager.getHistoricalProcessExitReasons(context.packageName,0,5)) {
                    report.append("time=${exit.timestamp} process=${exit.processName} reason=${exit.reason} status=${exit.status} pss_kib=${exit.pss} rss_kib=${exit.rss} description=${exit.description}\n")
                    if(exit.reason==android.app.ApplicationExitInfo.REASON_ANR)exit.traceInputStream?.use {stream ->
                        val bytes=ByteArray(32768);val n=stream.read(bytes);if(n>0)report.append(String(bytes,0,n,Charsets.UTF_8))
                    }
                }
            }.onFailure {report.append("Exit reasons unavailable\n")}
            report.append("\n\n=== Declared components ===\n")
            runCatching {context.assets.open("infinibug-components.json").use {report.append(it.bufferedReader().readText().take(65536))}}
            report.append("\n\n=== Recent Android messages, own UID only ===\n")
            val temp=File(dir,"logcat.tmp")
            try {
                val process=ProcessBuilder("logcat","-d","-v","threadtime","-t","800","--uid=${Process.myUid()}").redirectErrorStream(true).redirectOutput(temp).start()
                if(!process.waitFor(3,TimeUnit.SECONDS)){process.destroyForcibly();report.append("Logcat timed out\n")}
                report.append(tail(temp,128*1024))
            }catch(error:Exception){report.append("Logcat unavailable\n")}finally {temp.delete()}
            File(dir,"report.log").writeText(ReportText.tail(report.toString(),2*1024*1024))
            return Draft(dir)
        }
        private fun tail(file:File,limit:Int):String=runCatching {
            RandomAccessFile(file,"r").use {input ->
                val count=minOf(input.length(),limit.toLong()).toInt();input.seek(input.length()-count)
                val bytes=ByteArray(count);input.readFully(bytes);ReportText.tail(String(bytes,Charsets.UTF_8),limit)
            }
        }.getOrDefault("Unavailable")
    }
}
