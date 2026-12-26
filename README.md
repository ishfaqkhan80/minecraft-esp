# Spillersporing

A **Minecraft Java Edition 26.4.1** mod that shows where the other players are: through walls when they are close, and with a calculated distance when they are far away. It also has X-ray for the blocks and items you choose.

![Five players shown with name and distance](skjermbilder/6-flere-spillere.png)

| Choose who to track | X-ray |
|---|---|
| ![The player menu](skjermbilder/7-meny-spillere.png) | ![Ores and chests shown through stone](skjermbilder/8-xray.png) |

**Use it on your own server, or where you have permission.** Many servers forbid mods like this and ban players who use them. The mod does not try to hide itself.

## Install

You need Minecraft Java Edition. Open the launcher at least once, then **close it** before you install.

1. Download the repo: **Code → Download ZIP**, and unzip it. Or run `git clone https://github.com/ishfaqkhan80/minecraft-esp`.
2. Run the installer:
   - **Windows:** double-click `installer.cmd`.
   - **Mac and Linux:** open a terminal in the folder and run `bash installer.sh`.
3. Open the launcher, choose **Spillersporing** and press **Play**.

The installer adds Fabric, Fabric API and the mod. You don't need Java first. Your worlds and other mods are left alone.

### Keys

| Key | Does |
|:-:|---|
| **M** | Opens the menu |
| **N** | X-ray on and off |
| **K** | Everything on and off |
| **H** | Outline on and off |
| **J** | Player list on and off |

In the menu you choose who to track, the color of each player, what X-ray looks for, and the rest of the settings. The [user guide](spillersporing/README.md) explains how to find distant players, and the limits.

### If something goes wrong

| Problem | Do this |
|---|---|
| "Could not find Minecraft Java Edition" | Open the launcher once and close it. If Minecraft is somewhere else, give the folder: `installer.cmd -Mappe "D:\Games\.minecraft"` or `bash installer.sh "/path/to/.minecraft"` |
| The game does not start | Move other mods out of the `mods` folder. They must support 26.4.1 |
| "Spillersporing" is missing in the launcher | Make a new installation and choose the version `fabric-loader-0.20.1-26.4.1` |
| Black screen with a shader pack | Press **H** |
| You use Prism, Modrinth App or similar | Make a Fabric instance for 26.4.1, add Fabric API, and copy the file in `ferdig` to the instance's `mods` folder |

**Uninstall:** delete `spillersporing-*.jar` from the `mods` folder, and delete the "Spillersporing" installation in the launcher.

## For Claude Code

Open Claude Code in this folder and write: *"Read README.md and install the mod."*

Steps for Claude:

1. Check that the Minecraft folder has `launcher_profiles.json` or `launcher_profiles_microsoft_store.json`. The default folder is `%APPDATA%\.minecraft` on Windows, `~/Library/Application Support/minecraft` on Mac and `~/.minecraft` on Linux. If both are missing, ask the user to open and close the launcher. Do not create the files yourself.
2. If the launcher is open, ask the user to close it. Do not stop it yourself.
3. Run the installer from the root of the repo:
   - Windows: `powershell -NoProfile -ExecutionPolicy Bypass -File installer.ps1`
   - Mac and Linux: `bash installer.sh`
4. Check that it exited with code 0, and that the Minecraft folder has:
   - `versions/fabric-loader-0.20.1-26.4.1/fabric-loader-0.20.1-26.4.1.json`
   - `mods/fabric-api-0.170.1+26.4.1.jar`
   - `mods/spillersporing-*.jar` (exactly one)
   - a profile with the key `spillersporing` in the profile file
5. If the installer says there are other mods, tell the user which ones. Do not delete or move them without asking.
6. Ask the user to open the launcher, choose "Spillersporing" and press Play.

## Try the demo

The demo opens its own world with five artificial players and shows the mod in about 90 seconds. It needs Java 25, and downloads Minecraft for developers the first time.

- **Windows:** `demo.cmd`
- **Mac and Linux:** `cd spillersporing && bash gradlew runDemo`

## Contents

| Folder | Contents |
|---|---|
| `ferdig` | The finished mod file |
| `spillersporing` | Source code, tests and user guide |
| `skjermbilder` | Screenshots |
| `reports` and `research_notes` | The research behind the mod (in Norwegian) |

The mod is tested in real Minecraft with artificial players, but not on a real multiplayer server.
