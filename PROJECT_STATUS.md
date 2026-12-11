# Project status — 0.2.0 (UI and source-structure refactor)

## Source organization
- `MainActivity.kt`: Android activity, XML view wiring, panel/menu state, HUD refresh and lifecycle.
- `GameView.kt`: world-only `SurfaceView` renderer and frame loop. It draws the isometric terrain, player, NPC, mobs and attack effect only.
- `GameWorld.kt`: local game state, combat, quest progress, map transitions and persistence.
- `JoystickView.kt`: dedicated two-axis movement input. Its size and placement are declared in XML.
- `res/layout/activity_main.xml`: all regular game UI: character HUD, HP/MP bars, map/status area, action buttons, information panel, menu and toast.
- `res/values`: strings, colors, styles and theme.
- `res/drawable`: reusable HUD, panel and toast backgrounds.

## Included prototype behavior
- Landscape Android app shell and immersive full-screen mode.
- Isometric placeholder terrain with three map themes.
- Player, NPC and monster rendering.
- Touch joystick, attack and skill buttons.
- Character, inventory and quest panels; map menu.
- Basic combat, XP, level, coins and a repeatable quest.
- Local save/restore through SharedPreferences.
- GitHub Actions debug APK workflow triggered only manually (`workflow_dispatch`).

## Deliberate boundary
Canvas is retained only for the real-time isometric world and its animated entities/effects. HUD, labels, progress bars, controls, menus and information panels are Android XML views. No attempt is made to reproduce proprietary JX2 assets or claim this prototype is a complete JX2 port.

## Not implemented
Original JX2 art/maps/audio, full classes and skill trees, complete equipment/economy/crafting systems, collision/pathfinding, SQLite migrations, multiplayer/server, automated instrumentation tests and release signing.
