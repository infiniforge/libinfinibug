package org.infiniforge.bug
import android.content.Context
import android.content.pm.PackageManager
internal object Projects {
    private val packages=mapOf("com.infinifolder" to "infinifolder","com.infinimedia" to "infinimedia","com.infiniscribe" to "infiniscribe",
        "com.infinikey_ime" to "infinikey-ime","com.infinicanvas" to "infinicanvas","com.infiniwave" to "infiniwave",
        "com.infinimesh" to "infinimesh","com.infinilaunch" to "infinilaunch","com.infiniplay" to "infiniplay",
        "com.infinitrack" to "infinitrack","com.infiniskin" to "infiniskin")
    val repositories=(packages.values+listOf("libinfinibug","libinfiniselect","libinfinistore","libinfinicore","libinfinivault","libinfinisound","libinfinicanvas","libinfinifx","libinfinivideo","libinfiniui","libinfinemesh","libinfinimeta","libinfiniscribe","libinfinisynth","libinfinistream","libinfinibrain","libinfinigab")).distinct().sorted().map {Repository("infiniforge",it)}
    fun forPackage(context:Context):Repository {
        val override=context.packageManager.getApplicationInfo(context.packageName,PackageManager.GET_META_DATA).metaData?.getString("org.infiniforge.bug.repository")
        if(!override.isNullOrBlank())return Repository.parse(override)
        val name=packages[context.packageName] ?: context.packageName.replace(Regex("[^A-Za-z0-9_.-]"),"_").take(100)
        return Repository("infiniforge",name)
    }
}
