package org.infiniforge.bug

import android.app.Activity
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.widget.*
import android.view.*
import androidx.core.content.FileProvider
import io.github.gretchycat.infiniselect.DocumentAccess
import io.github.gretchycat.infiniselect.StorageAccess
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Folder's directory export actions, with optional notes and independently selectable artifacts. */
class ReportActivity:Activity() {
    private lateinit var draft:Draft
    private lateinit var title:EditText
    private lateinit var notes:EditText
    private lateinit var includeLog:CheckBox
    private lateinit var includeImage:CheckBox
    private lateinit var status:TextView
    private lateinit var save:Button
    private lateinit var choose:Button
    private lateinit var share:Button
    private var working=false
    private var destination:Uri?=null
    override fun onCreate(saved:Bundle?) {
        super.onCreate(saved)
        if(!InfiniBug.enabled(this)){finish();return}
        try{draft=Draft.open(this,intent.getStringExtra("draft") ?: error("No report draft"))}catch(error:Exception){finish();return}
        destination=(saved?.getString("destination") ?: Destinations.get(this))?.let(Uri::parse)
        val info=draft.info
        val dp=resources.displayMetrics.density
        val scroll=ScrollView(this)
        val form=LinearLayout(this).apply {orientation=LinearLayout.VERTICAL;setPadding((16*dp).toInt(),(16*dp).toInt(),(16*dp).toInt(),(16*dp).toInt())}
        scroll.addView(form);setContentView(scroll)
        fun label(text:String)=TextView(this).apply {this.text=text;form.addView(this)}
        label("Debug information").textSize=24f
        title=EditText(this).apply {hint="Title";setSingleLine();filters=arrayOf(android.text.InputFilter.LengthFilter(200));setText(info.getString("title"))};form.addView(title)
        notes=EditText(this).apply {hint="What happened? What did you expect?";minLines=4;gravity=Gravity.TOP;filters=arrayOf(android.text.InputFilter.LengthFilter(16000));setText(info.optString("notes"))};form.addView(notes)
        includeLog=CheckBox(this).apply {text="Include diagnostic log";isChecked=info.optBoolean("includeLog",true)};form.addView(includeLog)
        form.addView(Button(this).apply {text="Preview log";setOnClickListener {
            android.app.AlertDialog.Builder(this@ReportActivity).setTitle("Recent diagnostic log").setView(ScrollView(this@ReportActivity).apply {
                addView(TextView(this@ReportActivity).apply {setTextIsSelectable(true);text=draft.log.readText().takeLast(24000)})
            }).setPositiveButton("Close",null).show()
        }})
        includeImage=CheckBox(this).apply {text="Include screenshot";isEnabled=draft.screenshot.isFile;isChecked=isEnabled && info.optBoolean("includeImage",true)};form.addView(includeImage)
        if(draft.screenshot.isFile) {
            val preview=ImageView(this).apply {adjustViewBounds=true;setImageURI(Uri.fromFile(draft.screenshot));contentDescription="Screenshot preview"}
            form.addView(preview,LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,(220*dp).toInt()))
            includeImage.setOnCheckedChangeListener {_,checked->preview.visibility=if(checked)View.VISIBLE else View.GONE}
            preview.visibility=if(includeImage.isChecked)View.VISIBLE else View.GONE
        } else label("Screenshot unavailable; the diagnostic log can still be saved.")
        label("Save files to your chosen debug folder, or share a ZIP. Nothing is submitted automatically. Metadata includes the originating app, version and device.")
        status=label("");refreshDestination()
        choose=Button(this).apply {text="Choose or change debug dump folder";setOnClickListener {
            if(!persistForm())return@setOnClickListener
            runCatching {startActivityForResult(StorageAccess.directoryIntent(this@ReportActivity,destination,writable=true),903)}
                .onFailure {status.text="Unable to choose folder: ${it.message}"}
        }};form.addView(choose)
        save=Button(this).apply {text="Offload debug information";setOnClickListener {export()}};form.addView(save)
        share=Button(this).apply {text="Share debug information";setOnClickListener {shareReport()}};form.addView(share)
        form.addView(Button(this).apply {text="Cancel";setOnClickListener {if(!working)finish()}})
        if(destination==null && saved==null)choose.performClick()
    }
    private fun persistForm():Boolean=runCatching {
        draft.saveForm(title.text.toString(),notes.text.toString(),draft.info.getString("repository"),includeLog.isChecked,includeImage.isChecked)
    }.onFailure {
        if(::status.isInitialized)status.text="Unable to save report choices: ${ReportText.redact(it.message)}"
    }.isSuccess
    private fun refreshDestination(){status.text=if(destination==null)"Debug dump folder: not set" else "Debug dump folder: $destination"}
    override fun onActivityResult(request:Int,result:Int,data:Intent?) {
        super.onActivityResult(request,result,data)
        if(request!=903)return
        if(result!=RESULT_OK||data?.data==null){if(destination==null)finish();return}
        setWorking(true);status.text="Checking debug folder access…"
        Backend.executor.execute {
            val checked=runCatching {StorageAccess.readDirectoryResult(this,data,writable=true)}
            checked.exceptionOrNull()?.let {android.util.Log.w("InfiniBug","Debug directory rejected: ${ReportText.redact(it.message)}")}
            val remembered=checked.getOrNull()?.let {selection ->
                runCatching {Destinations.set(this,if(selection.retained)selection.contentUri.toString() else null)}
            }
            runOnUiThread {
                if(isDestroyed || isFinishing)return@runOnUiThread
                setWorking(false)
                val selection=checked.getOrElse {status.text="Unable to use debug folder: ${ReportText.redact(it.message)}";return@runOnUiThread}
                destination=selection.contentUri
                refreshDestination()
                if(remembered?.isFailure==true)status.append("\nCould not remember this directory; it is available for this report only.")
                if(!selection.retained)status.append("\nAccess lasts for this session; choose again next time.")
            }
        }
    }
    private fun setWorking(value:Boolean){working=value;save.isEnabled=!value;choose.isEnabled=!value;share.isEnabled=!value}
    private fun artifacts():List<Pair<String,ByteArray>> {
        val info=draft.info
        val metadata=JSONObject().put("project",info.getString("repository")).put("title",ReportText.redact(info.getString("title")))
            .put("notes",ReportText.redact(info.optString("notes"))).put("metadata",info.getString("metadata"))
            .put("reportId",draft.id).put("includeLog",info.optBoolean("includeLog")).put("includeScreenshot",info.optBoolean("includeImage"))
        return buildList {
            add("json" to metadata.toString(2).toByteArray())
            if(info.optBoolean("includeLog"))add("log" to draft.log.readBytes())
            if(info.optBoolean("includeImage") && draft.screenshot.isFile)add("png" to draft.screenshot.readBytes())
        }
    }
    private fun export() {
        val tree=destination ?: run {choose.performClick();return}
        if(!persistForm())return
        setWorking(true);status.text="Saving debug information…"
        val prefix="${draft.info.getString("label").replace(Regex("[^A-Za-z0-9_-]"),"_")}-debug-${System.currentTimeMillis()}-${draft.id.take(8)}"
        Backend.executor.execute {
            var completed=0
            val result=runCatching {
                val parent=DocumentAccess.directoryDocument(tree)
                for((extension,bytes) in artifacts()) {
                    val mime=when(extension){"png"->"image/png";"json"->"application/json";else->"text/plain"}
                    val uri=DocumentAccess.createDocument(this,parent,mime,"$prefix.$extension") ?: error("Unable to create $extension file")
                    StorageAccess.openWrite(this,uri).use {it.write(bytes);it.flush()}
                    completed++
                }
            }
            Backend.exported(draft.id)
            runOnUiThread {if(!isDestroyed){setWorking(false);status.text=if(result.isSuccess)"Saved $completed files to the debug dump folder" else
                "Saved $completed files; export failed: ${ReportText.redact(result.exceptionOrNull()?.message)}. Choose the folder again if access expired."}}
        }
    }
    private fun shareReport() {
        if(!persistForm())return
        setWorking(true)
        Backend.executor.execute {
            val result=runCatching {
                val file=File(draft.directory,"report.zip")
                ZipOutputStream(file.outputStream()).use {zip ->
                    for((extension,bytes) in artifacts()){zip.putNextEntry(ZipEntry("report.$extension"));zip.write(bytes);zip.closeEntry()}
                }
                FileProvider.getUriForFile(this,packageName+".infinibug.files",file)
            }
            runOnUiThread {if(!isDestroyed){setWorking(false);result.onSuccess {uri ->
                runCatching {startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM,uri)
                    .apply {clipData=ClipData.newRawUri("Debug information",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Share debug information"))}
                    .onFailure {status.text="No sharing application available"}
            }.onFailure {status.text="Unable to prepare sharing: ${it.message}"}}}
        }
    }
    override fun onSaveInstanceState(out:Bundle){persistForm();out.putString("destination",destination?.toString());super.onSaveInstanceState(out)}
    override fun onPause(){if(::draft.isInitialized)persistForm();super.onPause()}
}
