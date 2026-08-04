package com.davinci.lithodragonbones

import android.content.Context
import com.dragonbones.DragonBonesView
import com.dragonbones.JniBridge
import com.facebook.litho.ComponentContext
import com.facebook.litho.annotations.MountSpec
import com.facebook.litho.annotations.OnCreateMountContent
import com.facebook.litho.annotations.OnMount
import com.facebook.litho.annotations.OnUnmount
import com.facebook.litho.annotations.Prop

/**
 * Litho @MountSpec that owns a GPU-backed DragonBones surface.
 *
 * Mount content is the real DragonBones GLSurfaceView (com.dragonbones.
 * DragonBonesView), which IS a View subclass (required by Litho's @MountSpec).
 *
 * Litho signature notes:
 *  - @OnCreateMountContent takes android.content.Context.
 *  - @OnMount / @OnUnmount take ComponentContext (NOT Context) as first param.
 *    Using Context here makes Litho 0.48's processor generate invalid Java
 *    ("cannot find symbol context"), so we must pass ComponentContext.
 *
 * All methods are @JvmStatic so ComponentsProcessor generates the static
 * "componentBuilder.create(context)" entry points correctly.
 */
@MountSpec
object DragonBonesMountSpec {

    @JvmStatic
    @OnCreateMountContent
    fun createMountContent(context: Context): DragonBonesView {
        // Ensure native engine is loaded before any surface renders.
        try {
            JniBridge.init()
        } catch (_: Throwable) {
        }
        return DragonBonesView(context)
    }

    @JvmStatic
    @OnMount
    fun onMount(c: ComponentContext, view: DragonBonesView, @Prop armatureName: String) {
        // No bundled model files → the surface still renders a plain GPU scene.
        try {
            view.fadeInAnimation(armatureName, 0, 0, 1f)
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    @OnUnmount
    fun onUnmount(c: ComponentContext, view: DragonBonesView) {
        // Release native surface / EGL resources.
        try {
            view.destroy()
        } catch (_: Throwable) {
        }
    }
}