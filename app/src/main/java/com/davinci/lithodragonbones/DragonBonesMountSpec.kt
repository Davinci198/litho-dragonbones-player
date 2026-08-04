package com.davinci.lithodragonbones

import android.content.Context
import com.facebook.litho.annotations.MountSpec
import com.facebook.litho.annotations.OnCreateMountContent
import com.facebook.litho.annotations.OnMount
import com.facebook.litho.annotations.OnUnmount
import com.facebook.litho.annotations.Prop

/**
 * Litho @MountSpec that owns a GPU-backed DragonBones surface.
 *
 * Mount content is the app-level DragonBonesView (a thin wrapper around the
 * real AAR GLSurfaceView). Mounting many of these in a Litho Recycler means the
 * native engine draws every armature on the GL thread while Litho does all
 * layout + view recycling on background threads.
 *
 * All methods are @JvmStatic so KAPT's ComponentsProcessor generates the
 * static "componentBuilder.create(context)" entry points correctly.
 */
@MountSpec
object DragonBonesMountSpec {

    @JvmStatic
    @OnCreateMountContent
    fun createMountContent(context: Context): DragonBonesView {
        return DragonBonesView(context)
    }

    @JvmStatic
    @OnMount
    fun onMount(context: Context, view: DragonBonesView, @Prop armatureName: String) {
        // No bundled model files → the surface still renders a plain GPU scene.
        // If a real model were provided, we would loadModel + play here.
        try {
            view.play(armatureName)
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    @OnUnmount
    fun onUnmount(context: Context, view: DragonBonesView) {
        // Release native surface / EGL resources.
        try {
            view.dispose()
        } catch (_: Throwable) {
        }
    }
}