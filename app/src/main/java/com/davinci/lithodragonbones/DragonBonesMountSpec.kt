package com.davinci.lithodragonbones

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.MotionEvent
import android.view.View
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
 * Fire: a FireParticleView is added as a full-screen overlay on the Activity's
 * decorView so the flame can burst anywhere on screen without touching the
 * GL-surface mount content (which Litho wants to stay a plain View).
 *
 * NB: DragonBonesView is single-instance — only ONE frame is ever mounted
 * (BENCHMARK_COUNT=1), so only one overlay exists.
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

        // One fire overlay for the whole window (singleton, since GL surface is single-instance).
        val fireView = attachFireOverlayToWindow(view)

        // Real-fire burst + attack pose on tap anywhere on the dragon.
        view.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) {
                // The sample armature has [fall, jump, stand, walk] — "jump" is the
                // most attack-like pose on tap.
                view.fadeInAnimation("jump", 0, 0, 1f)
                fireView?.burst(e.x, e.y)                    // REAL fire from the pose
                view.postDelayed({ view.fadeInAnimation("walk", 0, 0, 1f) }, 800)
            }
            true
        }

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
                // Log the actual animation list so we don't call a name that doesn't exist.
                view.getAnimationNames { names ->
                    Log.d(TAG, "available animations: $names")
                }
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

        // Dragon paces left↔right across the whole screen.
        startPatrolAnimation(view)
    }

    @JvmStatic
    @OnUnmount
    fun onUnmount(c: ComponentContext, view: DragonBonesView) {
        Log.d(TAG, "onUnmount")
        // Don't detach the shared fire overlay — it may outlive this frame.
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

    /** Add/return a full-screen FireParticleView on the window decor. */
    private fun attachFireOverlayToWindow(view: View): FireParticleView? {
        val ctx = view.context
        if (ctx !is Activity) {
            Log.w(TAG, "context is not an Activity — skipping fire overlay")
            return null
        }
        val decor = ctx.window.decorView as? ViewGroup ?: return null

        // Already attached from a previous mount -> reuse it.
        val existing = decor.findViewWithTag<FireParticleView>(OVERLAY_TAG)
        if (existing != null) {
            return existing
        }

        val fireView = FireParticleView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            isClickable = false
            isFocusable = false
        }
        fireView.setTag(OVERLAY_TAG)
        decor.addView(fireView)
        return fireView
    }

    /** Pace the dragon left↔right across the full canvas using view translation. */
    private fun startPatrolAnimation(view: View) {
        val walk = view.animate()
            .translationX(500f)
            .setDuration(1800)
            .setStartDelay(600)
        walk.withEndAction {
            view.animate()
                .translationX(0f)
                .setDuration(1800)
                .start()
        }
        walk.start()
    }

    private const val OVERLAY_TAG = "litho_db_fire_overlay"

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