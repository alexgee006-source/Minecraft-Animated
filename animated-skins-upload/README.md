# Animated Skins (Fabric mod)

Cycles your player skin through a sequence of PNG frames, so it looks animated in game.

## Setup

1. Build or install the mod with Fabric Loader and Fabric API for Minecraft 1.21.4 (or update `gradle.properties` for your version).
2. Run the game once so `config/animated-skins/config.json` is created.
3. Create a skin folder, for example `config/animated-skins/example/`, and add frames:
   - `frame_01.png`, `frame_02.png`, ... (names are sorted numerically, so `frame_2` comes before `frame_10`)
   - Every frame must be **64x64** or **64x32**. Other sizes are skipped with a warning.
4. (Optional) add `skin.json` to set speed:
   ```json
   { "frameMs": 100 }
   ```
5. Set `"active"` in `config/animated-skins/config.json` to your folder name, then restart the game.

To turn it off, set `"enabled": false`.

## Making frames from a GIF

Any tool that exports a GIF as separate PNG frames works, for example GIMP ("Export as > frames") or an online GIF splitter. Make sure the output is the skin layout (64x64) and keep the frame order.

## Limitations

- **Only you see the animation.** The skin change happens on your client, and servers do not receive it. Other players see your normal skin.
- Changing `config.json` or the frames requires a restart.
- Frame timing uses the wall clock, so the speed stays constant even when the game lags.

## Building

Use the Fabric example mod generator (https://fabricmc.net/develop/) to create the Gradle wrapper (`gradlew`), then run:

```
./gradlew build
```

The jar appears in `build/libs/`. Check the versions in `gradle.properties` against the Fabric versions page before building. This code was written without being compiled, so you may need to adjust a method or constructor signature for your exact Minecraft version. The likely spots are `NativeImageBackedTexture`'s constructor, the `SkinTextures` record fields, and the `getSkinTextures` method name.
