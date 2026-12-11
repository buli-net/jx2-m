package com.jx2offline.game

import com.jx2offline.R

import android.content.Context
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

internal data class Mob(var x: Float, var y: Float, var hp: Int = 50, var alive: Boolean = true, var hitFlash: Float = 0f)

data class GameSnapshot(
    val playerName: String, val level: Int, val hp: Int, val maxHp: Int,
    val mp: Int, val maxMp: Int, val exp: Int, val expNext: Int,
    val coins: Int, val potions: Int, val questKills: Int,
    val questAccepted: Boolean, val strength: Int, val agility: Int,
    val className: String, val weaponName: String, val mapName: String,
    val lastMessage: String
)

internal class GameWorld(private val context: Context, private val prefs: android.content.SharedPreferences) {
    var playerX = prefs.getFloat("x", 0f); var playerY = prefs.getFloat("y", 0f)
    var mapIndex = prefs.getInt("map", 0).coerceIn(0, 2); var level = prefs.getInt("level", 1)
    var hp = prefs.getInt("hp", 100); var mp = prefs.getInt("mp", 60); var exp = prefs.getInt("exp", 0)
    var coins = prefs.getInt("coins", 0); var potions = prefs.getInt("potions", 3)
    var questKills = prefs.getInt("questKills", 0); var questAccepted = prefs.getBoolean("questAccepted", false)
    var strength = prefs.getInt("strength", 10); var agility = prefs.getInt("agility", 10)
    val maxHp get() = 100 + (level - 1) * 12; val maxMp get() = 60 + (level - 1) * 5; val expNext get() = 100 + (level - 1) * 50
    val playerName = context.getString(R.string.player_name); val className = context.getString(R.string.class_swordsman)
    val weaponName get() = context.getString(R.string.default_weapon)
    var lastMessage = ""; val mobs = mutableListOf<Mob>()
    init { spawnMobs() }
    fun mapName() = context.getString(when (mapIndex) { 1 -> R.string.map_forest; 2 -> R.string.map_cave; else -> R.string.map_village })
    fun snapshot() = GameSnapshot(playerName, level, hp, maxHp, mp, maxMp, exp, expNext, coins, potions, questKills, questAccepted, strength, agility, className, weaponName, mapName(), lastMessage)
    private fun spawnMobs() { mobs.clear(); repeat(if (mapIndex == 0) 5 else 8) { i -> mobs.add(Mob(2.5f + (i % 4) * 2.2f, 2.5f + (i / 4) * 3f)) } }
    fun update(dt: Float, dx: Float, dy: Float) {
        val length = sqrt(dx * dx + dy * dy)
        if (length > 0.08f) { playerX += dx / max(1f, length) * dt * 3.2f; playerY += dy / max(1f, length) * dt * 3.2f }
        playerX = playerX.coerceIn(-12f, 12f); playerY = playerY.coerceIn(-12f, 12f)
        mobs.forEach { if (it.hitFlash > 0f) it.hitFlash -= dt }
    }
    fun attack() {
        val target = mobs.filter { it.alive }.minByOrNull { abs(it.x - playerX) + abs(it.y - playerY) }
        if (target == null) { lastMessage = context.getString(R.string.msg_no_target); return }
        if (abs(target.x - playerX) + abs(target.y - playerY) > 10f) { lastMessage = context.getString(R.string.msg_target_far); return }
        target.hp -= 25 + strength; target.hitFlash = .2f
        if (target.hp <= 0) {
            target.alive = false; exp += 20; coins += 5
            if (questAccepted && questKills < 3 && mapIndex == 0) questKills++
            if (exp >= expNext) { exp -= expNext; level++; strength += 2; hp = maxHp; mp = maxMp; lastMessage = context.getString(R.string.msg_level_up, level) }
            else lastMessage = context.getString(R.string.msg_mob_killed)
            if (mobs.none { it.alive }) spawnMobs()
        } else lastMessage = context.getString(R.string.msg_attacked)
    }
    fun useSkill() {
        if (mp < 10) { lastMessage = context.getString(R.string.msg_no_mp); return }
        mp -= 10
        mobs.filter { it.alive }.forEach { mob -> if (abs(mob.x - playerX) + abs(mob.y - playerY) < 8f) { mob.hp -= 45; mob.hitFlash = .3f; if (mob.hp <= 0) { mob.alive = false; exp += 20; coins += 5; if (questAccepted && questKills < 3 && mapIndex == 0) questKills++ } } }
        lastMessage = context.getString(R.string.msg_skill_used); if (mobs.none { it.alive }) spawnMobs()
    }
    fun nearNpc() = abs(playerX - 4f) + abs(playerY + 1f) < 8f
    fun acceptQuest() {
        if (!questAccepted) { questAccepted = true; lastMessage = context.getString(R.string.msg_quest_accepted) }
        else if (questKills >= 3) { coins += 50; exp += 120; questAccepted = false; questKills = 0; lastMessage = context.getString(R.string.msg_quest_done) }
        else lastMessage = context.getString(R.string.msg_quest_incomplete)
    }
    fun nextMap() { mapIndex = (mapIndex + 1) % 3; playerX = 0f; playerY = 0f; spawnMobs() }
    fun save() { prefs.edit().putFloat("x", playerX).putFloat("y", playerY).putInt("map", mapIndex).putInt("level", level).putInt("hp", hp).putInt("mp", mp).putInt("exp", exp).putInt("coins", coins).putInt("potions", potions).putInt("questKills", questKills).putBoolean("questAccepted", questAccepted).putInt("strength", strength).putInt("agility", agility).apply() }
}
