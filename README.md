# Pocket Dimension (Fabric, Minecraft Java 1.21.1)

## Build the .jar
- **On your computer:** install JDK 21, open a terminal in this folder, run `gradlew build`
  (Windows) or `./gradlew build` (Mac/Linux). The first build takes several minutes.
- **No install:** upload this folder (including `.github`) to a GitHub repository,
  open the Actions tab, and download `pocketdim-jar` when the run finishes.

The mod is `build/libs/pocketdim-1.0.0.jar` (not the `-sources` one).

## Install
Install Fabric Loader for 1.21.1, then put this jar and Fabric API in your `mods` folder.

## Play
1. Craft the Pocket Key (or take it from the Tools creative tab):

       .        Ender Pearl     .
       Gold     Amethyst Shard  Gold
       .        Gold            .

2. Right-click to open a portal, then walk into it.
3. You land on your own floating island in Creative mode.
4. Right-click the key again and walk through to go home. Your original portal reopens.
   If you lose the key, type `/pocket leave`.

Items you take in Creative stay in your inventory when you leave. To stay in your normal
game mode, set `CREATIVE_INSIDE = false` in `PocketManager.java` and rebuild.
