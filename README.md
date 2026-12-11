# JX2 Android Offline — project foundation

Native Android 2D prototype foundation for an original wuxia MMORPG inspired by the classic JX2 presentation. This is not an official JX2 port and does not contain proprietary JX2 assets or scripts.

## Current implementation
- Native Android Activity + SurfaceView game loop.
- Runtime-drawn isometric tile field and placeholder character/monster/NPC visuals.
- Landscape touch controls: joystick, attack, skill, quest and inventory.
- Three prototype areas with map cycling.
- Basic combat, XP, leveling, coins and a simple quest loop.
- Local save data using SharedPreferences.
- No network permissions or server dependency.

## Build with GitHub Actions
1. Push this project to a GitHub repository.
2. Open the repository's **Actions** tab.
3. Select **Android Debug APK**.
4. Press **Run workflow**.
5. When the run succeeds, download the APK from the **Artifacts** section at the bottom of the run page.

The workflow runs only on `workflow_dispatch`; it does not build on push or pull requests. It uses JDK 17, Android SDK 35 and Gradle 8.9.

## Local build
Open this folder in Android Studio with JDK 17 and Android SDK 35, allow Gradle sync, then run `app`.

## Important status
This is the first playable-code foundation, not a complete MMORPG. Current art is generated from primitive drawing commands and must be replaced by original sprite sheets, tile sets, animation data, sound and authored maps. The initial class list, world, quests, combat and item systems are scaffolding. Full JX2-scale content requires a substantial content-production and gameplay implementation phase.

## Next milestones
1. Separate simulation, rendering, input and persistence into independent modules.
2. Add an isometric map format, collision layers, portals and map streaming.
3. Add sprite-sheet animation, equipment layers and skill effects.
4. Implement a data-driven class/skill system and complete character creation.
5. Expand NPC dialogue, quest chains, drops, crafting, shops and boss encounters.
6. Replace SharedPreferences with versioned SQLite save data.
7. Add automated tests and device performance profiling.
8. Design a future server-authoritative networking layer without making offline mode dependent on it.
