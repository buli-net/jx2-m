package com.jx2offline.game

import com.jx2offline.R

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.SurfaceHolder
import android.util.AttributeSet
import android.view.SurfaceView
import kotlin.math.min

/** Renders only the live isometric world. All ordinary UI is defined in XML. */
class GameView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : SurfaceView(context, attrs), SurfaceHolder.Callback, Runnable {
    private val prefs = context.getSharedPreferences("jx2_save", Context.MODE_PRIVATE)
    private var loop: Thread? = null
    @Volatile private var running = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tilePath = Path() // Reused for every ground tile to avoid per-frame allocations.
    private val worldLock = Any()
    private val world = GameWorld(context, prefs)
    private var lastFrame = 0L
    @Volatile private var moveX = 0f
    @Volatile private var moveY = 0f
    @Volatile private var attackPulse = 0f

    init { holder.addCallback(this); isFocusable = true }
    override fun surfaceCreated(holder: SurfaceHolder) = startLoop()
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit
    override fun surfaceDestroyed(holder: SurfaceHolder) = stopLoop()

    @Synchronized private fun startLoop() {
        if (running || !holder.surface.isValid) return
        running = true
        lastFrame = 0L
        loop = Thread(this, "JX2-WorldLoop").also { it.start() }
    }
    private fun stopLoop() {
        val oldLoop = synchronized(this) {
            running = false
            loop.also { loop = null }
        }
        oldLoop?.interrupt()
        try { oldLoop?.join(1000) } catch (_: InterruptedException) { Thread.currentThread().interrupt() }
    }
    override fun run() {
        while (running) {
            val now = System.nanoTime()
            val dt = if (lastFrame == 0L) 0.016f else min(0.05f, (now - lastFrame) / 1_000_000_000f)
            lastFrame = now
            synchronized(worldLock) { world.update(dt, moveX, moveY) }
            if (attackPulse > 0f) attackPulse -= dt
            if (holder.surface.isValid) {
                var canvas: Canvas? = null
                try { canvas = holder.lockCanvas(); if (canvas != null) drawWorld(canvas) }
                catch (_: Exception) { /* Surface may be recreated while a frame is being rendered. */ }
                finally { if (canvas != null) try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) { /* Surface was destroyed. */ } }
            }
            try { Thread.sleep(16) } catch (_: InterruptedException) { Thread.currentThread().interrupt(); break }
        }
    }

    fun setMovement(x: Float, y: Float) { moveX = x.coerceIn(-1f, 1f); moveY = y.coerceIn(-1f, 1f) }
    fun pauseAndSave() {
        synchronized(worldLock) { world.save() }
        stopLoop()
    }
    fun resumeGame() = startLoop()
    fun snapshot() = synchronized(worldLock) { world.snapshot() }
    fun attack() { synchronized(worldLock) { world.attack() }; attackPulse = 0.25f }
    fun useSkill() = synchronized(worldLock) { world.useSkill() }
    fun useQuestNpc() = synchronized(worldLock) {
        if (world.nearNpc()) world.acceptQuest() else world.lastMessage = context.getString(R.string.msg_npc_far)
    }
    fun nextMap() = synchronized(worldLock) { world.nextMap() }

    private fun drawWorld(c: Canvas) {
        val w = c.width.toFloat(); val h = c.height.toFloat()
        c.drawColor(0xFF17251E.toInt())
        val scale = min(w / 900f, h / 500f)
        val ox = (w - 900f * scale) / 2f; val oy = (h - 500f * scale) / 2f
        c.save(); c.translate(ox, oy); c.scale(scale, scale)
        synchronized(worldLock) { drawMap(c); drawMobs(c); drawPlayer(c); drawNpc(c) }
        c.restore()
    }
    private fun drawMap(c: Canvas) {
        val offsetX = world.playerX * 0.12f; val offsetY = world.playerY * 0.12f
        for (row in -2..18) for (col in -2..24) {
            val x = 450f + (col - row) * 28f - offsetX
            val y = 245f + (col + row) * 14f - offsetY
            paint.color = when (world.mapIndex) {
                1 -> if ((row + col) % 4 == 0) 0xFF376344.toInt() else 0xFF47784C.toInt()
                2 -> if ((row + col) % 3 == 0) 0xFF66513C.toInt() else 0xFF806447.toInt()
                else -> if ((row + col) % 4 == 0) 0xFF66824D.toInt() else 0xFF78945B.toInt()
            }
            tilePath.reset(); tilePath.moveTo(x, y); tilePath.lineTo(x + 28f, y + 14f); tilePath.lineTo(x, y + 28f); tilePath.lineTo(x - 28f, y + 14f); tilePath.close()
            c.drawPath(tilePath, paint); paint.color = 0x22301F12; c.drawLine(x - 28f, y + 14f, x + 28f, y + 14f, paint)
        }
        for (i in 0..5) {
            val x = 170f + i * 115f; val y = 165f + (i % 2) * 22f
            paint.color = 0xFF60452F.toInt(); c.drawOval(x, y + 18, x + 48, y + 30, paint)
            paint.color = 0xFF4B783E.toInt(); c.drawCircle(x + 23, y + 5, 22f, paint)
            paint.color = 0xFF6F9B50.toInt(); c.drawCircle(x + 14, y - 3, 12f, paint)
        }
    }
    private fun drawMobs(c: Canvas) {
        world.mobs.forEach { mob ->
            if (!mob.alive) return@forEach
            val px = 450f + (mob.x - world.playerX) * 18f - (mob.y - world.playerY) * 18f
            val py = 260f + (mob.x - world.playerX) * 9f + (mob.y - world.playerY) * 9f
            if (px !in -40f..940f || py !in -30f..520f) return@forEach
            paint.color = if (mob.hitFlash > 0f) 0xFFFFE7D0.toInt() else 0xFF654638.toInt(); c.drawOval(px - 12, py - 4, px + 12, py + 5, paint)
            paint.color = if (world.mapIndex == 1) 0xFF697D73.toInt() else 0xFF8C5141.toInt(); c.drawCircle(px, py - 19, 10f, paint)
            paint.color = 0xFFFFD8B8.toInt(); c.drawCircle(px - 3, py - 21, 2f, paint)
            paint.color = 0xFF211B18.toInt(); c.drawRect(px - 13, py - 37, px + 13, py - 33, paint)
            paint.color = 0xFFB83B32.toInt(); c.drawRect(px - 12, py - 36, px - 12 + 24f * mob.hp.coerceAtLeast(0) / 50f, py - 34, paint)
        }
    }
    private fun drawPlayer(c: Canvas) {
        val x = 450f; val y = 260f
        paint.color = 0x88503A22.toInt(); c.drawOval(x - 17, y - 5, x + 17, y + 7, paint)
        paint.color = 0xFF2E4F83.toInt(); c.drawRoundRect(x - 10, y - 30, x + 10, y - 7, 5f, 5f, paint)
        paint.color = 0xFFEAC39A.toInt(); c.drawCircle(x, y - 39, 9f, paint)
        paint.color = 0xFF34251F.toInt(); c.drawArc(x - 10, y - 48, x + 10, y - 30, 180f, 180f, true, paint)
        paint.color = 0xFFD8D4C7.toInt(); c.drawLine(x + 8, y - 24, x + 25, y - 41, paint)
        if (attackPulse > 0f) { paint.color = 0x99FFF0A0.toInt(); paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f; c.drawArc(x - 43, y - 75, x + 43, y + 8, 205f, 115f, false, paint); paint.style = Paint.Style.FILL }
        drawText(c, world.playerName, x, y - 58, 12f, 0xFFFFFFFF.toInt(), true)
    }
    private fun drawNpc(c: Canvas) {
        val nx = 540f - world.playerX * 2f; val ny = 235f - world.playerY * 2f
        paint.color = 0xFF8A633E.toInt(); c.drawCircle(nx, ny - 20, 10f, paint)
        paint.color = 0xFFB99A58.toInt(); c.drawRect(nx - 10, ny - 10, nx + 10, ny + 5, paint)
        drawText(c, context.getString(R.string.npc_elder), nx, ny - 40, 12f, 0xFFFFF1C6.toInt(), true)
    }
    private fun drawText(c: Canvas, value: String, x: Float, y: Float, size: Float, color: Int, center: Boolean) {
        paint.color = color; paint.textSize = size
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", 0)
        paint.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        c.drawText(value, x, y, paint)
    }
}

