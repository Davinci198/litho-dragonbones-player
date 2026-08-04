package com.davinci.lithodragonbones

import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.facebook.litho.ComponentContext
import com.facebook.litho.LithoView
import com.facebook.soloader.SoLoader

class MainActivity : AppCompatActivity() {

    private var lithoView: LithoView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep the screen awake during the FPS benchmark.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Initialize SoLoader (Litho + Soloader shim).
        SoLoader.init(this, 0)

        // ComponentContext drives every Litho spec in this tree.
        val c = ComponentContext(this)

        // The "first ever" Litho + DragonBones hybrid: 600 GPU surfaces in a
        // Litho background-laid-out Recycler.
        lithoView = LithoView.create(
            this,
            PhotoListSpec.create(c)
                .photos(PhotoListSpec.BENCHMARK_COUNT)
                .build()
        )
        setContentView(lithoView)
    }

    override fun onResume() {
        super.onResume()
        // Litho + DragonBones hybrid: nothing extra needed on resume; each
        // mounted GL surface manages its own render thread.
    }

    override fun onPause() {
        super.onPause()
        // The LithoView (and its mounted GL surfaces) will be detached and
        // cleaned up by Android as normal.
    }

    override fun onDestroy() {
        super.onDestroy()
        lithoView = null
    }
}