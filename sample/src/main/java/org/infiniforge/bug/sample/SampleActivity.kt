package org.infiniforge.bug.sample
import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import org.infiniforge.bug.InfiniBug
class SampleActivity:Activity() {
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        setContentView(LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            addView(TextView(this@SampleActivity).apply {text="Debug reporting test harness";textSize=24f})
            addView(InfiniBug.button(this@SampleActivity))
        })
    }
}
