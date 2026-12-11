# JX2 Android Offline — native Android prototype

A native Android landscape prototype for an original wuxia game inspired by the presentation and gameplay loop of classic JX2. This is not an official JX2 port and contains no proprietary JX2 source code, assets, maps or audio.

## Project structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/jx2offline/game/
│   ├── MainActivity.kt       # Activity lifecycle and XML UI wiring
│   ├── GameView.kt           # Real-time isometric world renderer only
│   ├── GameWorld.kt          # Character/world state, combat, quest and save
│   └── JoystickView.kt       # Touch-only movement input; visuals are XML
└── res/
    ├── layout/activity_main.xml
    ├── drawable/             # Reusable panel, HUD and toast backgrounds
    └── values/               # Strings, colors, dimensions/styles and theme
```

## UI/rendering boundary

All regular interface elements are Android XML: character HUD, HP/MP/EXP bars, map label, offline indicator, action buttons, information panels, menu and toast. Canvas is reserved for the isometric terrain, player, NPCs, mobs and real-time attack effect. The joystick is a touch-only container: its base and knob are ordinary XML child views with drawable resources. No Canvas is used for HUD, controls, panels, or joystick visuals. UI dimensions are centralized in dimens.xml; UI colors are centralized in colors.xml.

## Prototype features

- Landscape, immersive full-screen play.
- Three placeholder map themes.
- Touch movement, basic attack and area skill.
- Character, inventory and quest panels.
- Simple NPC quest interaction, combat, XP, level and coin rewards.
- Local save/restore using SharedPreferences.

## Build

Open the project root in Android Studio with JDK 17 and Android SDK 35. The project uses Android Gradle Plugin 8.7.3 and Kotlin 2.0.21; Gradle 8.9 is used by the included GitHub Actions workflow.

To build in GitHub Actions, run **Actions → Android Debug APK → Run workflow**. The workflow is manual-only (`workflow_dispatch`), with no push or pull-request trigger. Download the generated debug APK from the workflow artifacts.

## Not yet implemented

Original production sprite sheets and animations, authentic JX2 maps/audio, full class and skill progression, collision/pathfinding, complete item/equipment/crafting/shop systems, SQLite migrations, multiplayer/server, automated tests and release signing. The current art and game rules remain prototype placeholders.
