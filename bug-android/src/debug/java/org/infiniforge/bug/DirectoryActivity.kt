package org.infiniforge.bug

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import io.github.gretchycat.infiniselect.StorageAccess

/** Long-press destination chooser. Does not capture a screenshot or prepare a report. */
class DirectoryActivity:Activity() {
    override fun onCreate(saved:Bundle?) {
        super.onCreate(saved)
        if(!InfiniBug.enabled(this)){finish();return}
        if(saved==null)runCatching {
            val old=Destinations.get(this)?.let(Uri::parse)
            startActivityForResult(StorageAccess.directoryIntent(this,old,writable=true),903)
        }.onFailure {Toast.makeText(this,"Unable to choose debug folder: ${it.message}",Toast.LENGTH_LONG).show();finish()}
    }
    override fun onActivityResult(request:Int,result:Int,data:Intent?) {
        super.onActivityResult(request,result,data)
        if(request!=903)return
        if(result!=RESULT_OK || data?.data==null){complete(false);return}
        setContentView(android.widget.TextView(this).apply {text="Checking debug folder access…";setPadding(24,24,24,24)})
        Backend.executor.execute {
            val checked=runCatching {
                val directory=StorageAccess.readDirectoryResult(this,data,writable=true)
                require(directory.retained){"Directory access is temporary; choose a destination when exporting"}
                Destinations.set(this,directory.contentUri.toString())
            }
            checked.exceptionOrNull()?.let {android.util.Log.w("InfiniBug","Debug directory rejected: ${ReportText.redact(it.message)}")}
            runOnUiThread {
                if(isDestroyed || isFinishing)return@runOnUiThread
                Toast.makeText(this,if(checked.isSuccess)"Debug dump folder set" else checked.exceptionOrNull()?.message,Toast.LENGTH_LONG).show()
                complete(checked.isSuccess)
            }
        }
    }
    private fun complete(accepted:Boolean) {
        finish()
        intent.getParcelableExtra<android.os.ResultReceiver>("reportAfterSelection")
            ?.send(if(accepted)RESULT_OK else RESULT_CANCELED,null)
    }
}
