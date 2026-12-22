package app.sherdil.trial

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class TrialActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            setText(R.string.app_name)
            gravity = Gravity.CENTER
            textSize = 28f
            letterSpacing = 0.06f
            setTextColor(0xFFF8F5EE.toInt())
            setBackgroundColor(0xFF121519.toInt())
        })
    }
}
