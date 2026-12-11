package com.jx2offline.game

import com.jx2offline.R

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var game: GameView
    private lateinit var joystick: JoystickView
    private lateinit var infoPanel: View
    private lateinit var menuPanel: View
    private lateinit var panelTitle: TextView
    private lateinit var panelBody: TextView
    private lateinit var panelAction: Button
    private lateinit var toast: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var toastGeneration = 0
    private val refresh = object : Runnable {
        override fun run() {
            if (!isFinishing && ::game.isInitialized) {
                renderHud()
                handler.postDelayed(this, 250)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        setContentView(R.layout.activity_main)
        game = findViewById(R.id.gameWorld)
        joystick = findViewById(R.id.joystick)
        infoPanel = findViewById(R.id.infoPanel)
        menuPanel = findViewById(R.id.menuPanel)
        panelTitle = findViewById(R.id.txtPanelTitle)
        panelBody = findViewById(R.id.txtPanelBody)
        panelAction = findViewById(R.id.btnPanelAction)
        toast = findViewById(R.id.txtToast)
        joystick.onMove = game::setMovement

        findViewById<Button>(R.id.btnAttack).setOnClickListener { game.attack(); showMessage(game.snapshot().lastMessage) }
        findViewById<Button>(R.id.btnSkill).setOnClickListener { game.useSkill(); showMessage(game.snapshot().lastMessage) }
        findViewById<Button>(R.id.btnBag).setOnClickListener { showInfoPanel(PanelType.INVENTORY) }
        findViewById<Button>(R.id.btnQuest).setOnClickListener { showInfoPanel(PanelType.QUEST) }
        findViewById<Button>(R.id.btnCharacter).setOnClickListener { showInfoPanel(PanelType.CHARACTER) }
        findViewById<Button>(R.id.btnMenu).setOnClickListener { toggleMenu() }
        findViewById<Button>(R.id.btnPanelClose).setOnClickListener { infoPanel.visibility = View.GONE }
        findViewById<Button>(R.id.btnPanelAction).setOnClickListener {
            game.useQuestNpc(); refreshInfoPanel(); showMessage(game.snapshot().lastMessage); renderHud()
        }
        findViewById<Button>(R.id.btnMenuClose).setOnClickListener { menuPanel.visibility = View.GONE }
        findViewById<Button>(R.id.btnNextMap).setOnClickListener {
            game.nextMap(); menuPanel.visibility = View.GONE; renderHud(); showMessage(game.snapshot().mapName)
        }
        renderHud()
    }

    private fun renderHud() {
        val s = game.snapshot()
        findViewById<TextView>(R.id.txtPlayer).text = getString(R.string.level_value, s.playerName, s.level)
        findViewById<TextView>(R.id.txtHp).text = getString(R.string.hp_value, s.hp, s.maxHp)
        findViewById<TextView>(R.id.txtMp).text = getString(R.string.mp_value, s.mp, s.maxMp)
        findViewById<TextView>(R.id.txtExp).text = getString(R.string.exp_value, s.exp, s.expNext, s.coins)
        findViewById<ProgressBar>(R.id.progressHp).progress = (s.hp * 100 / s.maxHp.coerceAtLeast(1)).coerceIn(0, 100)
        findViewById<ProgressBar>(R.id.progressMp).progress = (s.mp * 100 / s.maxMp.coerceAtLeast(1)).coerceIn(0, 100)
        findViewById<TextView>(R.id.txtMap).text = s.mapName
        findViewById<TextView>(R.id.txtMenuMap).text = s.mapName
    }

    private fun showInfoPanel(type: PanelType) {
        menuPanel.visibility = View.GONE
        infoPanel.visibility = View.VISIBLE
        panelAction.visibility = if (type == PanelType.QUEST) View.VISIBLE else View.GONE
        panelAction.text = getString(R.string.button_interact)
        when (type) {
            PanelType.CHARACTER -> panelTitle.text = getString(R.string.panel_character)
            PanelType.INVENTORY -> panelTitle.text = getString(R.string.panel_inventory)
            PanelType.QUEST -> panelTitle.text = getString(R.string.panel_quest)
        }
        refreshInfoPanel(type)
    }

    private var currentPanel = PanelType.CHARACTER
    private fun refreshInfoPanel(type: PanelType = currentPanel) {
        currentPanel = type
        val s = game.snapshot()
        panelBody.text = when (type) {
            PanelType.CHARACTER -> getString(R.string.character_details, s.className, s.hp, s.maxHp, s.mp, s.maxMp, s.strength, s.agility, s.weaponName)
            PanelType.INVENTORY -> getString(R.string.inventory_details, s.potions, s.coins, s.weaponName)
            PanelType.QUEST -> if (s.questAccepted) getString(R.string.quest_details_active, getString(R.string.quest_title), getString(R.string.quest_progress), s.questKills, getString(R.string.quest_reward))
                else getString(R.string.quest_details_inactive, getString(R.string.quest_title), getString(R.string.quest_description))
        }
    }

    private fun toggleMenu() {
        infoPanel.visibility = View.GONE
        menuPanel.visibility = if (menuPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun showMessage(message: String) {
        if (message.isBlank()) return
        toast.text = message
        toast.visibility = View.VISIBLE
        val generation = ++toastGeneration
        handler.postDelayed({ if (generation == toastGeneration) toast.visibility = View.GONE }, 2400)
    }

    override fun onResume() {
        super.onResume()
        if (::game.isInitialized) game.resumeGame()
        handler.removeCallbacks(refresh)
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        if (::game.isInitialized) { game.setMovement(0f, 0f); game.pauseAndSave() }
        super.onPause()
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        when {
            infoPanel.visibility == View.VISIBLE -> infoPanel.visibility = View.GONE
            menuPanel.visibility == View.VISIBLE -> menuPanel.visibility = View.GONE
            else -> toggleMenu()
        }
    }

    private enum class PanelType { CHARACTER, INVENTORY, QUEST }
}
