package org.infiniforge.bug
import android.content.Context
internal object Destinations {
    fun get(context:Context):String? {
        val selected=context.getSharedPreferences("infinibug",Context.MODE_PRIVATE).getString("destination",null)
        if(selected!=null)return selected
        // Reuse document-backed destinations configured by the former Folder actions.
        // Other backend-specific IDs stay with the old logger; ask Select for a document grant.
        return context.getSharedPreferences("diagnostics",Context.MODE_PRIVATE).getString("dump_directory",null)
            ?.takeIf {it.startsWith("content://")}
    }
}
