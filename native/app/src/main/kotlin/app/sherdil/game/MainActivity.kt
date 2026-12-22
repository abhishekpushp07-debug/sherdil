package app.sherdil.game

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class MainActivity : Activity() {
    private val session: SessionSource = NoSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            if (session.showTitle()) setText(R.string.app_name)
            gravity = Gravity.CENTER
            textSize = 32f
            letterSpacing = 0.12f
            setBackgroundColor(0xFF122D34.toInt())
            setTextColor(0xFFFAF8F1.toInt())
        })
    }
}
