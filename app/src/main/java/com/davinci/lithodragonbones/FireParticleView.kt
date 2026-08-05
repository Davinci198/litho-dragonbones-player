package com.davinci.lithodragonbones

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.random.Random

/**
 * Real-fire particle overlay drawn on top of the DragonBones surface.
 * Pure Canvas 2D, no GL — cheap to run every frame via postInvalidateOnAnimation.
 */
class FireParticleView(context: Context) : View(context) {

    data class Particle(
        var x: Float, var y: Float,
        var vx: Float, var vy: Float,
        var life: Float, var radius: Float
    )

    val particles = mutableListOf<Particle>()
    val paint = Paint().apply { isAntiAlias = true }
    val colors = intArrayOf(Color.YELLOW, Color.rgb(255, 100, 0), Color.RED, Color.TRANSPARENT)

    fun burst(startX: Float, startY: Float) {
        repeat(80) {
            particles.add(
                Particle(
                    x = startX, y = startY,
                    vx = (Math.random() * 400 - 200).toFloat(),
                    vy = (Math.random() * -600).toFloat(),
                    life = 1f,
                    radius = Random.nextInt(15, 36).toFloat()
                )
            )
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.x += p.vx * 0.016f
            p.y += p.vy * 0.016f
            p.vy += 15f
            p.life -= 0.02f
            if (p.life <= 0) {
                iter.remove()
                continue
            }

            paint.shader = RadialGradient(p.x, p.y, p.radius, colors, null, Shader.TileMode.CLAMP)
            paint.alpha = (p.life * 255).toInt()
            c.drawCircle(p.x, p.y, p.radius * p.life, paint)
        }
        if (particles.isNotEmpty()) postInvalidateOnAnimation()
    }
}
