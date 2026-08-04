package com.davinci.lithodragonbones

import com.dragonbones.JniBridge
import com.facebook.litho.annotations.MountSpec
import com.facebook.litho.annotations.OnCreateMountContent
import com.facebook.litho.annotations.OnMount
import com.facebook.litho.annotations.OnUnmount
import com.facebook.litho.annotations.Prop

/**
 * Litho @MountSpec that owns a GPU-backed DragonBones surface.
 *
 * Mount content is the real DragonBones GLSurfaceView (com.dragonbones.
 * DragonBonesView). Mounting 600 of these in a Litho Recycler means the native
 * engine draws every armature on the GL thread while Litho does all layout +
 * view recycling on background threads — the core of the "first ever" hybrid.
 */
@MountSpec
object DragonBonesMountSpec {

    @JvmStatic
    @OnCreateMountContent
    fun createMountContent(context: android.content.Context): com.dragonbones.DragonBonesView {
        // Ensure native engine is loaded before any surface renders.
        try {
            JniBridge.init()
        } catch (t: Throwable) {
            // ignored: surface still renders clear color
        }
        return com.dragonbones.DragonBonesView(context)
    }

    @JvmStatic
    @OnMount
    fun onMount(
        context: android.content.Context,
        view: com.dragonbones.DragonBonesView,
        @Prop skeletonPath: String?,
        @Prop textureJsonPath: String?,
        @Prop textureImagePath: String?,
        @Prop(optional = true) animation: String?
    ) {
        if (skeletonPath != null && textureJsonPath != null && textureImagePath != null) {
            try {
                view.loadModel(
                    com.dragonbones.DragonBonesModel(
                        skeletonPath,
                        textureJsonPath,
                        textureImagePath
                    )
                ) {
                    // model loaded; play default animation
                    val name = animation ?: DragonBonesView.DEFAULT_ANIMATION
                    try {
                        view.fadeInAnimation(name, 0, 0, 1f)
                    } catch (_: Throwable) {
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    @OnUnmount
    fun onUnmount(
        context: android.content.Context,
        view: com.dragonbones.DragonBonesView
    ) {
        // Release native surface / EGL resources.
        try {
            view.destroy()
        } catch (_: Throwable) {
        }
    }
}