# Project status — 0.4.0 XML HUD migration

- Preserved the 0.3.0 stable-recovery GameView/SurfaceView world renderer and original GameWorld gameplay model.
- Moved the player HUD (name, level, HP, MP, EXP, coins), offline indicator, character/menu controls, and bottom action buttons into `activity_main.xml`.
- Added resource-backed colors, dimensions, strings, button styles, and shape drawables.
- MainActivity now binds XML controls to small public GameView actions and refreshes HUD values on the main thread.
- World rendering, joystick touch/visual, map interaction, and the remaining inventory/quest/character/menu panels are still in GameView for the next incremental migration.
- Build/device verification must be run in the user's Android/Gradle environment.
