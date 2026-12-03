package org.infiniforge.bug

import android.content.Context
import java.io.File

/** Read fresh across host processes; SharedPreferences caches would retain an old selection. */
internal object Destinations {
    private fun directory(context:Context)=File(context.filesDir,"infinibug-private").apply {mkdirs()}
    fun get(context:Context):String? {
        val file=File(directory(context),"destination.txt")
        if(file.isFile)return file.readText().trim().takeIf {it.isNotEmpty()}
        val selected=context.getSharedPreferences("infinibug",Context.MODE_PRIVATE).getString("destination",null)
        if(selected!=null)return selected
        // Reuse document-backed destinations configured by the former Folder actions.
        // Other backend IDs stay with their logger; Select obtains a document grant.
        return context.getSharedPreferences("diagnostics",Context.MODE_PRIVATE).getString("dump_directory",null)
            ?.takeIf {it.startsWith("content://")}
    }
    fun set(context:Context,uri:String?) {
        val dir=directory(context)
        val temp=File.createTempFile("destination-",".tmp",dir)
        try {
            temp.writeText(uri.orEmpty())
            check(temp.renameTo(File(dir,"destination.txt"))){"Unable to save debug destination"}
        } finally {temp.delete()}
    }
}
