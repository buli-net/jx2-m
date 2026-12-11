package com.jx2offline.game

import com.jx2offline.R
import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.ProgressBar
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var gameView: GameView
    private lateinit var playerLabel: TextView
    private lateinit var levelLabel: TextView
    private lateinit var hpLabel: TextView
    private lateinit var mpLabel: TextView
    private lateinit var expLabel: TextView
    private lateinit var hpBar: ProgressBar
    private lateinit var mpBar: ProgressBar
    private lateinit var expBar: ProgressBar
    private val handler = Handler(Looper.getMainLooper())
    private val hudRefresh = object : Runnable {
        override fun run() {
            if (::gameView.isInitialized) {
                val state = gameView.hudSnapshot()
                playerLabel.text = state.playerName
                levelLabel.text = getString(R.string.level_value, state.level)
                hpLabel.text = getString(R.string.hp_value, state.hp, state.maxHp)
                mpLabel.text = getString(R.string.mp_value, state.mp, state.maxMp)
                expLabel.text = getString(R.string.exp_coins_value, state.exp, state.expNext, state.coins)
                hpBar.max = state.maxHp
                hpBar.progress = state.hp
                mpBar.max = state.maxMp
                mpBar.progress = state.mp
                expBar.max = state.expNext
                expBar.progress = state.exp.coerceAtMost(state.expNext)
            }
            handler.postDelayed(this, 150L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
        setContentView(R.layout.activity_main)
        gameView = findViewById(R.id.gameView)
        playerLabel = findViewById(R.id.playerLabel)
        levelLabel = findViewById(R.id.levelLabel)
        hpLabel = findViewById(R.id.hpLabel)
        mpLabel = findViewById(R.id.mpLabel)
        expLabel = findViewById(R.id.expLabel)
        hpBar = findViewById(R.id.hpBar)
        mpBar = findViewById(R.id.mpBar)
        expBar = findViewById(R.id.expBar)

        findViewById<View>(R.id.attackButton).setOnClickListener { gameView.attackFromUi() }
        findViewById<View>(R.id.skillButton).setOnClickListener { gameView.skillFromUi() }
        findViewById<View>(R.id.questButton).setOnClickListener { gameView.openQuestFromUi() }
        findViewById<View>(R.id.inventoryButton).setOnClickListener { gameView.openInventoryFromUi() }
        findViewById<View>(R.id.characterButton).setOnClickListener { gameView.openCharacterFromUi() }
        findViewById<View>(R.id.menuButton).setOnClickListener { gameView.toggleMenu() }
    }

    override fun onPause() {
        handler.removeCallbacks(hudRefresh)
        if (::gameView.isInitialized) gameView.pauseAndSave()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::gameView.isInitialized) gameView.resumeGame()
        if (::playerLabel.isInitialized) handler.post(hudRefresh)
    }

    override fun onBackPressed() {
        if (::gameView.isInitialized) gameView.toggleMenu()
    }
}
