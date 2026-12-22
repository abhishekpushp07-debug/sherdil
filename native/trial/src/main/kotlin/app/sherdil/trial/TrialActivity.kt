package app.sherdil.trial

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.TextView
import com.google.android.filament.gltfio.Gltfio

class TrialActivity : Activity() {
    companion object {
        init {
            // Gltfio initializes Filament before loading its own JNI library.
            Gltfio.init()
            Log.i("SherdilTrial", "Filament and gltfio JNI initialized")
        }
    }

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
