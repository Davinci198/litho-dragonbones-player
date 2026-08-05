package com.davinci.lithodragonbones

import android.content.Context
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.FrameLayout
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
    fun createMountContent(context: Context): FrameLayout {
        Log.d(TAG, "createMountContent")
        try {
            JniBridge.init()
        } catch (e: Exception) {
            Log.e(TAG, "JniBridge init fail", e)
        }

        // Mount container: a plain FrameLayout holding (top) a fire-overlay and
        // (bottom) the GL surface. NB: DragonBonesView is single-instance — only
        // ONE frame is ever mounted (BENCHMARK_COUNT=1), so we are golden here.
        val container = FrameLayout(context)
        container.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            600
        )

        // (bottom) GL surface
        val dbView = DragonBonesView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        container.addView(dbView)

        // (top) fire overlay
        val fireView = FireParticleView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        container.addView(fireView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        container.setTag(R.id.dragon_view_tag, dbView)
        container.setTag(R.id.fire_view_tag, fireView)
        return container
    }

    @JvmStatic
    @OnMount
    fun onMount(c: ComponentContext, container: FrameLayout, @Prop armatureName: String) {
        Log.d(TAG, "onMount container=$container armature=$armatureName")

        // Pull the children we stashed during createMountContent.
        val view = container.getTag(R.id.dragon_view_tag) as? DragonBonesView
        val fireView = container.getTag(R.id.fire_view_tag) as? FireParticleView
        if (view == null) {
            Log.e(TAG, "dragon view tag missing — cannot proceed")
            return
        }

        // Real-fire burst from the dragon's mouth on tap.
        view.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) {
                view.fadeInAnimation("attack", 0, 0, 1f)  // swap to attack pose
                fireView?.burst(e.x, e.y)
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
    fun onUnmount(c: ComponentContext, container: FrameLayout) {
        Log.d(TAG, "onUnmount")
        container.clearAnimation()
        container.removeCallbacksAndMessages(null)
        val view = container.getTag(R.id.dragon_view_tag) as? DragonBonesView
        if (view != null) {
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
        container.removeAllViews()
    }

    /** Pace the dragon left↔right across the full canvas using view translation. */
    private fun startPatrolAnimation(view: View) {
        val walk = view.animate()
            .translationX(500f)
            .setDuration(1800)
            .setStartDelay(600)
            // bounce back
        walk.withEndAction {
            view.animate()
                .translationX(0f)
                .setDuration(1800)
                .start()
        }
        walk.start()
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