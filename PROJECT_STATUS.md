# JX2 Android Offline — 0.2.2

## UI de-hardcoding and XML boundary
- All visible labels, hints, accessibility descriptions and gameplay messages are sourced from `res/values/strings.xml`.
- UI colors are centralized in `res/values/colors.xml`.
- UI dimensions (dp/sp), including panel spacing, text sizes, joystick size and drawable strokes, are centralized in `res/values/dimens.xml`.
- HUD, progress bars, action buttons, map/status labels, information panels, menu, toast and joystick artwork are XML-defined.
- `JoystickView` is now touch/input logic only. Its base and movable knob are XML child views with drawable resources; it no longer draws UI with Canvas.
- Canvas remains in `GameView` for the live isometric game world: terrain, character, NPC, mobs and combat effects.
- Kotlin updates visible text only through Android string resources and formatted string resources.

## Build-fix carryover
- Explicit `com.jx2offline.R` imports are present where the game package accesses generated resources.
- Joystick outline color is defined in XML resources; the previous Long-to-Int paint assignment no longer exists because joystick visuals are XML.

## Validation performed
- All Android XML files parse successfully.
- All referenced string, color, dimension, drawable and style resources resolve in the source audit.
- No literal `android:text`, `android:hint` or `android:contentDescription` values remain in layout XML.
- No Canvas drawing remains in the joystick or ordinary UI.
- Full Gradle/Android build has not been run in this environment; verify with the included GitHub Actions `workflow_dispatch` build.
