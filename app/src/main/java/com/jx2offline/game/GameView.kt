package com.jx2offline.game

import android.content.Context
import android.util.AttributeSet
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

import com.jx2offline.R

private data class Mob(
    var x: Float, var y: Float, var hp: Int = 50, var alive: Boolean = true,
    var hitFlash: Float = 0f
)

class GameView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : SurfaceView(context, attrs), SurfaceHolder.Callback, Runnable {
    private val prefs = context.getSharedPreferences("jx2_save", Context.MODE_PRIVATE)
    private var loop: Thread? = null
    @Volatile private var running = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val world = GameWorld(context, prefs)
    private var lastFrame = 0L
    private var joystickPointer = -1
    private var joyX = 0f
    private var joyY = 0f
    private var moveX = 0f
    private var moveY = 0f
    private var panel = Panel.NONE
    private var showMenu = false
    private var attackPulse = 0f
    private var toast = ""
    private var toastTime = 0f

    init {
        holder.addCallback(this)
        isFocusable = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) { startLoop() }
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
    override fun surfaceDestroyed(holder: SurfaceHolder) { stopLoop() }

    private fun startLoop() {
        if (running) return
        running = true
        loop = Thread(this, "JX2-GameLoop").also { it.start() }
    }

    private fun stopLoop() {
        running = false
        try { loop?.join(500) } catch (_: InterruptedException) {}
        loop = null
    }

    override fun run() {
        while (running) {
            val now = System.nanoTime()
            val dt = if (lastFrame == 0L) 0.016f else min(0.05f, (now - lastFrame) / 1_000_000_000f)
            lastFrame = now
            world.update(dt, moveX, moveY)
            if (attackPulse > 0f) attackPulse -= dt
            if (toastTime > 0f) toastTime -= dt else toast = ""
            if (holder.surface.isValid) {
                var canvas: Canvas? = null
                try {
                    canvas = holder.lockCanvas()
                    if (canvas != null) drawGame(canvas)
                } catch (_: Exception) {
                } finally {
                    if (canvas != null) holder.unlockCanvasAndPost(canvas)
                }
            }
            try { Thread.sleep(16) } catch (_: InterruptedException) {}
        }
    }

    fun pauseAndSave() {
        world.save()
        running = false
    }

    fun resumeGame() {
        if (holder.surface.isValid) startLoop()
    }

    fun toggleMenu() { showMenu = !showMenu }

    private fun drawGame(c: Canvas) {
        val w = c.width.toFloat()
        val h = c.height.toFloat()
        c.drawColor(0xFF17251E.toInt())
        val scale = min(w / 900f, h / 500f)
        val ox = (w - 900f * scale) / 2f
        val oy = (h - 500f * scale) / 2f
        c.save()
        c.translate(ox, oy)
        c.scale(scale, scale)
        drawMap(c)
        drawMobs(c)
        drawPlayer(c)
        drawNpc(c)
        drawHud(c)
        drawControls(c)
        if (panel != Panel.NONE) drawPanel(c)
        if (showMenu) drawMenu(c)
        if (toast.isNotEmpty()) {
            rounded(c, 320f, 80f, 580f, 120f, 12f, 0xDD101010.toInt())
            text(c, toast, 450f, 105f, 18f, 0xFFFFE8B0.toInt(), true)
        }
        c.restore()
    }

    private fun drawMap(c: Canvas) {
        // Original placeholder terrain painted at runtime; asset pipeline will replace these tiles.
        val offsetX = world.playerX * 0.12f
        val offsetY = world.playerY * 0.12f
        for (row in -2..18) for (col in -2..24) {
            val x = 450f + (col - row) * 28f - offsetX
            val y = 245f + (col + row) * 14f - offsetY
            val color = when {
                world.mapIndex == 1 -> if ((row + col) % 4 == 0) 0xFF376344.toInt() else 0xFF47784C.toInt()
                world.mapIndex == 2 -> if ((row + col) % 3 == 0) 0xFF66513C.toInt() else 0xFF806447.toInt()
                else -> if ((row + col) % 4 == 0) 0xFF66824D.toInt() else 0xFF78945B.toInt()
            }
            paint.color = color
            val p = Path().apply {
                moveTo(x, y); lineTo(x + 28f, y + 14f); lineTo(x, y + 28f); lineTo(x - 28f, y + 14f); close()
            }
            c.drawPath(p, paint)
            paint.color = 0x22301F12
            c.drawLine(x - 28f, y + 14f, x + 28f, y + 14f, paint)
        }
        // Simple path and scenery landmarks
        for (i in 0..5) {
            val x = 170f + i * 115f
            val y = 165f + (i % 2) * 22f
            paint.color = 0xFF60452F.toInt()
            c.drawOval(x, y + 18, x + 48, y + 30, paint)
            paint.color = 0xFF4B783E.toInt()
            c.drawCircle(x + 23, y + 5, 22f, paint)
            paint.color = 0xFF6F9B50.toInt()
            c.drawCircle(x + 14, y - 3, 12f, paint)
        }
        val mapName = world.mapName()
        rounded(c, 345f, 12f, 555f, 43f, 8f, 0xAA101A14.toInt())
        text(c, mapName, 450f, 29f, 18f, 0xFFFFE6B4.toInt(), true)
    }

    private fun drawMobs(c: Canvas) {
        world.mobs.forEachIndexed { index, mob ->
            if (!mob.alive) return@forEachIndexed
            val px = 450f + (mob.x - world.playerX) * 18f - (mob.y - world.playerY) * 18f
            val py = 260f + (mob.x - world.playerX) * 9f + (mob.y - world.playerY) * 9f
            if (px !in -40f..940f || py !in -30f..520f) return@forEachIndexed
            paint.color = if (mob.hitFlash > 0f) 0xFFFFE7D0.toInt() else 0xFF654638.toInt()
            c.drawOval(px - 12, py - 4, px + 12, py + 5, paint)
            paint.color = if (world.mapIndex == 1) 0xFF697D73.toInt() else 0xFF8C5141.toInt()
            c.drawCircle(px, py - 19, 10f, paint)
            paint.color = 0xFFFFD8B8.toInt()
            c.drawCircle(px - 3, py - 21, 2f, paint)
            paint.color = 0xFF211B18.toInt()
            c.drawRect(px - 13, py - 37, px + 13, py - 33, paint)
            paint.color = 0xFFB83B32.toInt()
            c.drawRect(px - 12, py - 36, px - 12 + 24f * mob.hp / 50f, py - 34, paint)
        }
    }

    private fun drawPlayer(c: Canvas) {
        val x = 450f
        val y = 260f
        paint.color = 0x88503A22.toInt()
        c.drawOval(x - 17, y - 5, x + 17, y + 7, paint)
        paint.color = 0xFF2E4F83.toInt()
        c.drawRoundRect(x - 10, y - 30, x + 10, y - 7, 5f, 5f, paint)
        paint.color = 0xFFEAC39A.toInt()
        c.drawCircle(x, y - 39, 9f, paint)
        paint.color = 0xFF34251F.toInt()
        c.drawArc(x - 10, y - 48, x + 10, y - 30, 180f, 180f, true, paint)
        paint.color = 0xFFD8D4C7.toInt()
        c.drawLine(x + 8, y - 24, x + 25, y - 41, paint)
        if (attackPulse > 0f) {
            paint.color = 0x99FFF0A0.toInt()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            c.drawArc(x - 43, y - 75, x + 43, y + 8, 205f, 115f, false, paint)
            paint.style = Paint.Style.FILL
        }
        text(c, world.playerName, x, y - 58, 12f, 0xFFFFFFFF.toInt(), true)
    }

    private fun drawNpc(c: Canvas) {
        val nx = 540f - (world.playerX * 2f)
        val ny = 235f - (world.playerY * 2f)
        paint.color = 0xFF8A633E.toInt()
        c.drawCircle(nx, ny - 20, 10f, paint)
        paint.color = 0xFFB99A58.toInt()
        c.drawRect(nx - 10, ny - 10, nx + 10, ny + 5, paint)
        text(c, context.getString(R.string.npc_elder), nx, ny - 40, 12f, 0xFFFFF1C6.toInt(), true)
    }

    private fun drawHud(c: Canvas) {
        rounded(c, 12f, 12f, 230f, 85f, 10f, 0xDD111820.toInt())
        text(c, "${world.playerName}  Lv.${world.level}", 24f, 29f, 15f, 0xFFFFE4B0.toInt(), true)
        bar(c, 24f, 43f, 205f, 10f, world.hp / world.maxHp.toFloat(), 0xFFC94B43.toInt())
        bar(c, 24f, 59f, 205f, 8f, world.mp / world.maxMp.toFloat(), 0xFF477FC0.toInt())
        text(c, "EXP ${world.exp}/${world.expNext}   ${world.coins} lượng", 24f, 82f, 11f, 0xFFE8E0D0.toInt())
        rounded(c, 760f, 12f, 888f, 43f, 8f, 0xAA101A14.toInt())
        text(c, context.getString(R.string.offline_label), 824f, 29f, 12f, 0xFFBCE6B7.toInt(), true)
    }

    private fun drawControls(c: Canvas) {
        // Joystick
        paint.color = 0x55303030
        c.drawCircle(105f, 395f, 64f, paint)
        paint.color = 0x997E8A8D.toInt()
        c.drawCircle(105f + moveX * 28f, 395f + moveY * 28f, 27f, paint)
        // Action buttons
        button(c, 785f, 390f, 82f, 0xFF9C493A.toInt(), context.getString(R.string.button_attack))
        button(c, 690f, 430f, 62f, 0xFF536D91.toInt(), context.getString(R.string.button_skill))
        button(c, 785f, 295f, 66f, 0xFF806B45.toInt(), context.getString(R.string.button_quest))
        button(c, 690f, 335f, 66f, 0xFF536C59.toInt(), context.getString(R.string.button_bag))
    }

    private fun drawPanel(c: Canvas) {
        rounded(c, 250f, 75f, 650f, 430f, 14f, 0xF0182028.toInt())
        val title = when (panel) {
            Panel.INVENTORY -> context.getString(R.string.panel_inventory)
            Panel.QUEST -> context.getString(R.string.panel_quest)
            Panel.CHARACTER -> context.getString(R.string.panel_character)
            else -> ""
        }
        text(c, title, 450f, 103f, 21f, 0xFFFFE3A5.toInt(), true)
        when (panel) {
            Panel.INVENTORY -> {
                text(c, context.getString(R.string.item_potion) + " x${world.potions}", 285f, 155f, 17f, 0xFFEDE5D5.toInt())
                text(c, context.getString(R.string.item_coin) + ": ${world.coins}", 285f, 195f, 17f, 0xFFEDE5D5.toInt())
                text(c, "Vũ khí: ${world.weaponName}", 285f, 235f, 17f, 0xFFEDE5D5.toInt())
            }
            Panel.QUEST -> {
                text(c, context.getString(R.string.quest_title), 285f, 155f, 18f, 0xFFFFDFA0.toInt(), true)
                text(c, context.getString(R.string.quest_description), 285f, 190f, 14f, 0xFFEDE5D5.toInt())
                text(c, "${context.getString(R.string.quest_progress)}: ${world.questKills}/3", 285f, 235f, 16f, 0xFFEDE5D5.toInt())
                text(c, context.getString(R.string.quest_reward), 285f, 275f, 14f, 0xFFBDE4B7.toInt())
            }
            Panel.CHARACTER -> {
                text(c, "Môn phái: ${world.className}", 285f, 155f, 17f, 0xFFEDE5D5.toInt())
                text(c, "Sinh lực: ${world.hp}/${world.maxHp}", 285f, 195f, 16f, 0xFFEDE5D5.toInt())
                text(c, "Nội lực: ${world.mp}/${world.maxMp}", 285f, 230f, 16f, 0xFFEDE5D5.toInt())
                text(c, "Sức mạnh ${world.strength}   Thân pháp ${world.agility}", 285f, 265f, 15f, 0xFFEDE5D5.toInt())
            }
            else -> {}
        }
        button(c, 570f, 370f, 66f, 0xFF8C493D.toInt(), context.getString(R.string.button_close))
    }

    private fun drawMenu(c: Canvas) {
        rounded(c, 280f, 115f, 620f, 390f, 14f, 0xF0182028.toInt())
        text(c, context.getString(R.string.game_title), 450f, 155f, 22f, 0xFFFFE3A5.toInt(), true)
        text(c, "Chọn khu vực để khám phá", 450f, 205f, 15f, 0xFFEDE5D5.toInt())
        button(c, 450f, 250f, 210f, 0xFF536C59.toInt(), world.mapName())
        button(c, 450f, 325f, 150f, 0xFF8C493D.toInt(), context.getString(R.string.button_close))
        text(c, context.getString(R.string.save_label), 450f, 385f, 13f, 0xFFBDE4B7.toInt())
    }

    private fun button(c: Canvas, x: Float, y: Float, r: Float, color: Int, label: String) {
        paint.color = color
        c.drawCircle(x, y, r / 2f, paint)
        paint.color = 0xAA171717.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        c.drawCircle(x, y, r / 2f, paint)
        paint.style = Paint.Style.FILL
        text(c, label, x, y + 4f, if (label.length > 7) 11f else 13f, 0xFFFFFFFF.toInt(), true)
    }

    private fun bar(c: Canvas, x: Float, y: Float, width: Float, height: Float, value: Float, color: Int) {
        paint.color = 0xFF242424.toInt()
        c.drawRoundRect(x, y, x + width, y + height, 4f, 4f, paint)
        paint.color = color
        c.drawRoundRect(x, y, x + width * value.coerceIn(0f, 1f), y + height, 4f, 4f, paint)
    }

    private fun rounded(c: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float, color: Int) {
        paint.color = color
        c.drawRoundRect(l, t, r, b, radius, radius, paint)
    }

    private fun text(c: Canvas, value: String, x: Float, y: Float, size: Float, color: Int, center: Boolean = false) {
        paint.color = color
        paint.textSize = size
        paint.typeface = if (center) android.graphics.Typeface.create("sans-serif-medium", 0) else android.graphics.Typeface.create("sans-serif", 0)
        paint.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        c.drawText(value, x, y, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val scale = min(width / 900f, height / 500f)
        val ox = (width - 900f * scale) / 2f
        val oy = (height - 500f * scale) / 2f
        val x = (event.x - ox) / scale
        val y = (event.y - oy) / scale
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                val px = (event.getX(index) - ox) / scale
                val py = (event.getY(index) - oy) / scale
                if (panel == Panel.NONE && !showMenu && px < 190f && py > 315f) {
                    joystickPointer = event.getPointerId(index)
                    updateJoystick(px, py)
                } else handleTap(px, py)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (joystickPointer >= 0) {
                    val index = (0 until event.pointerCount).firstOrNull { event.getPointerId(it) == joystickPointer }
                    if (index != null) updateJoystick((event.getX(index) - ox) / scale, (event.getY(index) - oy) / scale)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                if (event.getPointerId(event.actionIndex) == joystickPointer || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                    joystickPointer = -1
                    moveX = 0f
                    moveY = 0f
                }
                return true
            }
        }
        return true
    }

    private fun updateJoystick(x: Float, y: Float) {
        moveX = ((x - 105f) / 45f).coerceIn(-1f, 1f)
        moveY = ((y - 395f) / 45f).coerceIn(-1f, 1f)
    }

    private fun handleTap(x: Float, y: Float) {
        if (showMenu) {
            if (y in 220f..290f) {
                world.nextMap()
                showMenu = false
            } else if (y > 295f) showMenu = false
            return
        }
        if (panel != Panel.NONE) {
            if (x in 525f..620f && y in 335f..415f) panel = Panel.NONE
            return
        }
        when {
            x > 735f && y in 340f..445f -> {
                world.attack()
                attackPulse = 0.25f
                if (world.lastMessage.isNotEmpty()) showToast(world.lastMessage)
            }
            x in 650f..735f && y in 395f..475f -> {
                world.useSkill()
                showToast(world.lastMessage)
            }
            x > 740f && y in 255f..330f -> panel = Panel.QUEST
            x in 650f..735f && y in 300f..375f -> panel = Panel.INVENTORY
            x < 245f && y < 110f -> panel = Panel.CHARACTER
            x > 840f && y < 70f -> showMenu = true
            x in 465f..620f && y in 170f..300f -> {
                if (world.nearNpc()) {
                    world.acceptQuest()
                    showToast(world.lastMessage)
                }
            }
            else -> {
                if (world.nearPortal()) {
                    world.nextMap()
                    showToast(world.mapName())
                }
            }
        }
    }

    private fun showToast(value: String) {
        toast = value
        toastTime = 2.5f
    }
}

private enum class Panel { NONE, INVENTORY, QUEST, CHARACTER }

private class GameWorld(private val context: Context, private val prefs: android.content.SharedPreferences) {
    var playerX = prefs.getFloat("x", 0f)
    var playerY = prefs.getFloat("y", 0f)
    var mapIndex = prefs.getInt("map", 0).coerceIn(0, 2)
    var level = prefs.getInt("level", 1)
    var hp = prefs.getInt("hp", 100)
    var mp = prefs.getInt("mp", 60)
    var exp = prefs.getInt("exp", 0)
    var coins = prefs.getInt("coins", 0)
    var potions = prefs.getInt("potions", 3)
    var questKills = prefs.getInt("questKills", 0)
    var questAccepted = prefs.getBoolean("questAccepted", false)
    var strength = prefs.getInt("strength", 10)
    var agility = prefs.getInt("agility", 10)
    val maxHp = 100 + (level - 1) * 12
    val maxMp = 60 + (level - 1) * 5
    val expNext = 100 + (level - 1) * 50
    val playerName = context.getString(R.string.player_name)
    val className = context.getString(R.string.class_swordsman)
    val weaponName = "Thiết kiếm tân thủ"
    var lastMessage = ""
    val mobs = mutableListOf<Mob>()

    init { spawnMobs() }

    fun mapName() = when (mapIndex) {
        1 -> context.getString(R.string.map_forest)
        2 -> context.getString(R.string.map_cave)
        else -> context.getString(R.string.map_village)
    }

    private fun spawnMobs() {
        mobs.clear()
        val count = if (mapIndex == 0) 5 else 8
        repeat(count) { i ->
            mobs.add(Mob(2.5f + (i % 4) * 2.2f, 2.5f + (i / 4) * 3.0f))
        }
    }

    fun update(dt: Float, dx: Float, dy: Float) {
        val length = sqrt(dx * dx + dy * dy)
        if (length > 0.08f) {
            playerX += dx / max(1f, length) * dt * 3.2f
            playerY += dy / max(1f, length) * dt * 3.2f
        }
        playerX = playerX.coerceIn(-12f, 12f)
        playerY = playerY.coerceIn(-12f, 12f)
        mobs.forEach { if (it.hitFlash > 0f) it.hitFlash -= dt }
    }

    fun attack() {
        val target = mobs.filter { it.alive }.minByOrNull { abs(it.x - playerX) + abs(it.y - playerY) }
        if (target == null) {
            lastMessage = "Không có mục tiêu gần đây."
            return
        }
        val distance = abs(target.x - playerX) + abs(target.y - playerY)
        if (distance > 10f) {
            lastMessage = "Mục tiêu ở quá xa."
            return
        }
        target.hp -= 25 + strength
        target.hitFlash = 0.2f
        if (target.hp <= 0) {
            target.alive = false
            exp += 20
            coins += 5
            if (questAccepted && questKills < 3 && mapIndex == 0) questKills++
            if (exp >= expNext) {
                exp -= expNext
                level++
                strength += 2
                hp = 100 + (level - 1) * 12
                mp = 60 + (level - 1) * 5
                lastMessage = "Lên cấp! Cấp độ $level."
            } else lastMessage = "Đã đánh bại quái. +20 EXP, +5 lượng."
            if (mobs.none { it.alive }) spawnMobs()
        } else lastMessage = "Đã tấn công mục tiêu."
    }

    fun useSkill() {
        if (mp < 10) { lastMessage = "Không đủ nội lực."; return }
        mp -= 10
        mobs.filter { it.alive }.forEach {
            val d = abs(it.x - playerX) + abs(it.y - playerY)
            if (d < 8f) {
                it.hp -= 45
                it.hitFlash = 0.3f
                if (it.hp <= 0) {
                    it.alive = false
                    exp += 20
                    coins += 5
                    if (questAccepted && questKills < 3 && mapIndex == 0) questKills++
                }
            }
        }
        lastMessage = "Thi triển chiêu thức!"
        if (mobs.none { it.alive }) spawnMobs()
    }

    fun nearNpc() = abs(playerX - 4f) + abs(playerY + 1f) < 8f
    fun nearPortal() = abs(playerX + 10f) + abs(playerY - 8f) < 5f

    fun acceptQuest() {
        if (!questAccepted) {
            questAccepted = true
            lastMessage = "Đã nhận nhiệm vụ: Dẹp loạn sơn tặc."
        } else if (questKills >= 3) {
            coins += 50
            exp += 120
            questAccepted = false
            questKills = 0
            lastMessage = "Hoàn thành nhiệm vụ! Nhận 120 EXP và 50 lượng."
        } else lastMessage = "Hãy đánh bại 3 tên sơn tặc."
    }

    fun nextMap() {
        mapIndex = (mapIndex + 1) % 3
        playerX = 0f
        playerY = 0f
        spawnMobs()
    }

    fun save() {
        prefs.edit()
            .putFloat("x", playerX).putFloat("y", playerY).putInt("map", mapIndex)
            .putInt("level", level).putInt("hp", hp).putInt("mp", mp)
            .putInt("exp", exp).putInt("coins", coins).putInt("potions", potions)
            .putInt("questKills", questKills).putBoolean("questAccepted", questAccepted)
            .putInt("strength", strength).putInt("agility", agility).apply()
    }
}
