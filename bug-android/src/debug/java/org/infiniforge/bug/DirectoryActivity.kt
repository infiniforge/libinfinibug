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
        var accepted=false
        if(result==RESULT_OK && data?.data!=null) {
            val result=runCatching {
                require(data.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION!=0){"Folder did not grant write access"}
                require(StorageAccess.persist(this,data)){"Folder did not grant persistent access; choose a destination when exporting"}
                Destinations.set(this,data.data.toString())
            }
            accepted=result.isSuccess
            Toast.makeText(this,if(result.isSuccess)"Debug dump folder set" else result.exceptionOrNull()?.message,Toast.LENGTH_LONG).show()
        }
        finish()
        intent.getParcelableExtra<android.os.ResultReceiver>("reportAfterSelection")
            ?.send(if(accepted)RESULT_OK else RESULT_CANCELED,null)
    }
}
