# Redstone Tutor

Learn redstone by building things you'll actually use. Redstone Tutor is a client-only Fabric mod for Minecraft 26.4.1 that walks you through real survival builds: ghost blocks show where each piece goes, a short card explains what each part does the first time you meet it, and at the end the mod checks that your build really works.

It's client-only, so you can use it in singleplayer or on a friend's LAN world or server without them installing anything.

## Builds

| # | Build | What you learn |
|---|-------|----------------|
| 1 | **Plate & button door**: iron door, plate outside, button inside | Inputs and outputs, power sources, powering through blocks, OR |
| 2 | **Combination lock door**: opens only for lever A on, lever B off | Redstone dust, NOT (torch inverter), AND |
| 3 | **Hidden piston door**: a hidden lever slides a wall open | Sticky pistons |
| 4 | **Sugar cane farm with a clock**: a piston chops cane on a timer | Repeaters, clocks |

All four use overworld materials only (build 3 needs 2 slime balls for the sticky pistons).

## How to use it

| Key | What it does |
|-----|--------------|
| **R** | Open the build picker: what each build does, what it teaches, and the materials you have and need. "Handbook" opens your redstone cheat sheet. |
| **G** | Look at the ground and press G to place the picked build there, facing the way you're facing. Press G again to hide it. |

Keys can be changed under Options → Controls → Key Binds → Redstone Tutor.

1. Press **R**, pick a build, press **Build this**. In creative, this also puts the build's materials in your hotbar (anything already there is moved into your inventory).
2. Look at the spot on the ground where it should go and press **G**.
3. Place the light-blue ghost blocks. A red box means the wrong block (or the right block facing the wrong way). Where any kind will do (any button, any solid block for walls), the step says so. The box in the top-left says what to place next and, in survival, what you're still missing.
4. When everything is placed, the mod asks you to try it ("Press the button") and watches for the right result ("the door opens"). If nothing happens, you get a hint.
5. Every idea you meet goes into the handbook (R → Handbook).

Commands: `/redstonetutor list`, `/redstonetutor pick <build>`, `/redstonetutor stop`, `/redstonetutor reset` (forget learned concepts and finished builds).

## Install

You need Fabric Loader and Fabric API for Minecraft 26.4.1, plus the mod jar from the [releases page](https://github.com/jed-richards/redstone-tutor/releases).

### Prism Launcher

1. Create an instance for Minecraft 26.4.1 with the Fabric loader (or use an existing Fabric 26.4.1 instance).
2. Edit the instance → **Mods** → **Download mods** → search for **Fabric API** → select it → **Review and confirm**.
3. Back in **Mods**, click **Add file** and pick the `redstone-tutor-<version>.jar`.
4. Launch.

If you see "requires fabric-api, which is missing", step 2 was skipped.

### Official Minecraft Launcher (macOS)

1. Download the Fabric installer (Universal .jar) from [fabricmc.net/use](https://fabricmc.net/use/installer/) and open it. If macOS blocks it, go to System Settings → Privacy & Security and click **Open Anyway**.
2. Pick Minecraft **26.4.1**, keep **Create profile** checked, click **Install**.
3. Download **Fabric API** for 26.4.1 from [Modrinth](https://modrinth.com/mod/fabric-api) and the Redstone Tutor jar from the releases page.
4. Put both jars in `~/Library/Application Support/minecraft/mods` (create the `mods` folder if it isn't there). In Finder: Go → Go to Folder… and paste the path.
5. In the launcher, pick the **fabric-loader-26.4.1** profile and play.

On Windows the mods folder is `%appdata%\.minecraft\mods`.

When updating, delete the old Redstone Tutor jar so only one version is in the mods folder.

## Adding builds

Builds and handbook entries are JSON files, so you can add your own with a resource pack:

- `assets/<namespace>/builds/<id>.json`: steps (blocks to place, relative to the spot you press G on, authored facing south) and checks (do this, expect that). See the built-in builds in `src/main/resources/assets/redstonetutor/builds/` and the format in [SPEC.md](SPEC.md).
- `assets/<namespace>/concepts/<id>.json`: a handbook entry (title, card, body, expand).

F3+T reloads them in game.

## Building from source

```sh
./gradlew build              # jar in build/libs/
./gradlew runClient          # dev client
./gradlew runClientGameTest  # in-game test: builds every build and checks it works
```

Requires Java 25. On a Linux machine without a display: `xvfb-run -a ./gradlew runClientGameTest`.

Versioning: a minor release per milestone, v1.0.0 once it's been tested in a real survival world. Bumping `version=` in `gradle.properties` on `main` publishes a GitHub release; `-dev` versions are never released.

## License

MIT
