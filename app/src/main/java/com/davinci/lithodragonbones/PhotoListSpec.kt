package com.davinci.lithodragonbones

import com.facebook.litho.Component
import com.facebook.litho.ComponentContext
import com.facebook.litho.annotations.LayoutSpec
import com.facebook.litho.annotations.OnCreateLayout
import com.facebook.litho.annotations.Prop
import com.facebook.litho.widget.LinearLayoutInfo
import com.facebook.litho.widget.Recycler
import com.facebook.litho.widget.RecyclerBinder

/**
 * Demonstrates the "600 at 60 FPS" claim: a single Litho Recycler that lays out
 * N dragon-bone GPU surfaces. Litho does layout + diffing on a background
 * thread; each row mounts one GL armature that redraws itself every frame.
 */
@LayoutSpec
object PhotoListSpec {

    @JvmStatic
    @OnCreateLayout
    fun onCreateLayout(
        context: ComponentContext,
        @Prop photos: Int
    ): Component {
        // Vertical recycle binder; Litho recycles the GL views offscreen.
        val recyclerBinder = RecyclerBinder.Builder()
            .layoutInfo(LinearLayoutInfo(context, android.widget.LinearLayout.VERTICAL, false))
            .build(context)

        for (i in 0 until photos) {
            recyclerBinder.insertItemAt(
                i,
                DragonBonesMount.create(context)
                    // DragonBoy armature from app bundles assets
                    .armatureName("walk")
                    .heightDip(600f)
                    .build()
            )
        }

        return Recycler.create(context)
            .binder(recyclerBinder)
            .build()
    }

    /** How many GPU surfaces this benchmark mounts. Single-instance: the AAR
     * DragonBonesView allows only one active instance at a time (throws
     * IllegalStateException if a second is created), so keep it at exactly 1. */
    const val BENCHMARK_COUNT = 1
}