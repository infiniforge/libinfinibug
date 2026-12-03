package org.infiniforge.bug

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.*
import java.io.ByteArrayOutputStream

internal object Capture {
    fun window(window:Window,done:(ByteArray?,String)->Unit) {
        if(window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE!=0){done(null,"Protected window; no screenshot captured");return}
        val root=window.decorView
        root.post {
            val w=root.width;val h=root.height
            if(w<=0||h<=0){done(null,"Window has no rendered size");return@post}
            val scale=minOf(1.0,kotlin.math.sqrt(1000000.0/(w.toDouble()*h)))
            val bitmap=runCatching {Bitmap.createBitmap(maxOf(1,(w*scale).toInt()),maxOf(1,(h*scale).toInt()),Bitmap.Config.ARGB_8888)}.getOrNull()
            if(bitmap==null){done(null,"Screenshot allocation failed");return@post}
            fun finish(method:String) {
                val bytes=runCatching {ByteArrayOutputStream().use {out -> check(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));out.toByteArray()}}.getOrNull()
                bitmap.recycle();done(bytes?.takeIf {it.size<=5*1024*1024},method)
            }
            fun surfaces(method:String) {
                val views=mutableListOf<SurfaceView>()
                fun visit(view:View) {if(view is SurfaceView && view.isShown)views.add(view);if(view is ViewGroup)for(i in 0 until view.childCount)visit(view.getChildAt(i))}
                visit(root)
                if(Build.VERSION.SDK_INT<26){finish("$method; surface pixels unavailable on Android 7");return}
                val location=IntArray(2);root.getLocationInWindow(location)
                var index=0;var failed=0
                fun next() {
                    if(index>=minOf(views.size,4)){finish("$method; surfaces=${index-failed}/$index");return}
                    val view=views[index++]
                    if(view.width<=0||view.height<=0||!view.holder.surface.isValid){failed++;next();return}
                    val image=runCatching {Bitmap.createBitmap(maxOf(1,(view.width*scale).toInt()),maxOf(1,(view.height*scale).toInt()),Bitmap.Config.ARGB_8888)}.getOrNull()
                    if(image==null){failed++;next();return}
                    try {PixelCopy.request(view,image,{result ->
                        if(result==PixelCopy.SUCCESS){val at=IntArray(2);view.getLocationInWindow(at);val left=(at[0]-location[0])*scale;val top=(at[1]-location[1])*scale
                            Canvas(bitmap).drawBitmap(image,null,RectF(left.toFloat(),top.toFloat(),(left+image.width).toFloat(),(top+image.height).toFloat()),null)
                        } else failed++
                        image.recycle();next()
                    },Handler(Looper.getMainLooper()))}catch(error:Exception){image.recycle();failed++;next()}
                }
                next()
            }
            fun fallback(){runCatching {val canvas=Canvas(bitmap);canvas.scale(scale.toFloat(),scale.toFloat());root.draw(canvas)};surfaces("View canvas fallback")}
            if(Build.VERSION.SDK_INT>=26)try {PixelCopy.request(window,bitmap,{result ->if(result==PixelCopy.SUCCESS)surfaces("PixelCopy") else fallback()},Handler(Looper.getMainLooper()))}catch(error:Exception){fallback()}
            else fallback()
        }
    }
}
