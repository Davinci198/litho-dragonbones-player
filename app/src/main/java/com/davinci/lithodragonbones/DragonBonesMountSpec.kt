package com.davinci.lithodragonbones

import android.content.Context
import android.util.Log
import android.view.ViewGroup
import com.dragonbones.DragonBonesModel
import com.dragonbones.DragonBonesView
import com.dragonbones.JniBridge
import com.facebook.litho.ComponentContext
import com.facebook.litho.annotations.MountSpec
import com.facebook.litho.annotations.OnCreateMountContent
import com.facebook.litho.annotations.OnMount
import com.facebook.litho.annotations.OnUnmount
import com.facebook.litho.annotations.Prop
import java.io.File

private const val TAG = "DragonBones"

/**
 * Litho @MountSpec that owns a GPU-backed DragonBones surface.
 *
 * Mount content is the real AAR GLSurfaceView (com.dragonbones.DragonBonesView),
 * which IS a View subclass (required by Litho's @MountSpec). The DragonBoy
 * armature files live in app assets and are spilled to the app cache so the
 * native engine (which reads real file paths) can load them.
 *
 * Litho signature notes (verified via javap against the AAR):
 *  - @OnCreateMountContent takes android.content.Context.
 *  - @OnMount / @OnUnmount take ComponentContext (NOT Context) as their first
 *    param. Using Content here makes Litho 0.48's processor generate invalid
 *    Java ("cannot find symbol context"), so we pass ComponentContext.
 *  - com.dragonbones.DragonBonesView.loadModel(DragonBonesModel, Function0)
 *  - com.dragonbones.DragonBonesView.fadeInAnimation(String, int, int, float)
 *  - com.dragonbones.DragonBonesView.onResume() / onPause() / destroy()
 *
 * All methods are @JvmStatic so ComponentsProcessor generates the static
 * "componentBuilder.create(context)" entry points correctly.
 */
@MountSpec
object DragonBonesMountSpec {

    @JvmStatic
    @OnCreateMountContent
    fun createMountContent(context: Context): DragonBonesView {
        Log.d(TAG, "createMountContent")
        try {
            JniBridge.init()
        } catch (e: Exception) {
            Log.e(TAG, "JniBridge init fail", e)
        }
        return DragonBonesView(context).apply {
            // Give the GL surface an explicit size so Litho doesn't measure it 0.
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                600
            )
        }
    }

    @JvmStatic
    @OnMount
    fun onMount(c: ComponentContext, view: DragonBonesView, @Prop armatureName: String) {
        Log.d(TAG, "onMount view=$view armature=$armatureName")
        try {
            val androidContext = c.androidContext
            // Spill bundled asset files into the cache dir so the native renderer can read real paths.
            val skeleton = spillAsset(androidContext, "DragonBoy_ske.json")
            val texJson = spillAsset(androidContext, "DragonBoy_tex.json")
            val texPng = spillAsset(androidContext, "DragonBoy_tex.png")
            Log.d(TAG, "assets spilled: $skeleton $texJson $texPng")

            view.loadModel(
                DragonBonesModel(skeleton.absolutePath, texJson.absolutePath, texPng.absolutePath)
            ) {
                Log.d(TAG, "loadModel callback (armature ready)")
                val anim = armatureName.ifEmpty { "walk" }
                try {
                    view.fadeInAnimation(anim, 0, 0, 1f)
                    Log.d(TAG, "fadeInAnimation success name=$anim")
                    view.onResume()
                } catch (e: Exception) {
                    Log.e(TAG, "fadeIn/onResume failed", e)
                }
                Unit
            }
            Log.d(TAG, "loadModel request submitted")
        } catch (e: Exception) {
            Log.e(TAG, "mount failed", e)
        }
    }

    @JvmStatic
    @OnUnmount
    fun onUnmount(c: ComponentContext, view: DragonBonesView) {
        Log.d(TAG, "onUnmount")
        try {
            view.onPause()
        } catch (e: Exception) {
            Log.e(TAG, "onPause failed", e)
        }
        try {
            view.destroy()
        } catch (e: Exception) {
            Log.e(TAG, "destroy failed", e)
        }
    }

    /** Copy an asset into the app cache dir and return the resulting File. */
    private fun spillAsset(context: Context, name: String): File {
        val out = File(context.cacheDir, name)
        if (out.exists()) {
            return out
        }
        context.assets.open(name).use { input ->
            out.outputStream().use { output -> input.copyTo(output) }
        }
        return out
    }
}