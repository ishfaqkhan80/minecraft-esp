# User guide

A Fabric mod for **Minecraft Java Edition 26.4.1**. To install it, see the [README in the root folder](../README.md).

## Players

| What is known about the player | What you see |
|---|---|
| Near you (usually 128–160 blocks) | Outline through walls, name, distance and health |
| Further away, same dimension | A marker with the distance. When the server only sends the direction, the distance is calculated while you move |
| Gone | "Last seen", with an area that grows |
| Online, but hidden or in another dimension | Name in the list, "unknown location" |

Players outside the view get an arrow. Every player gets a different color.

### Find a player far away

If it says "over 332 m, move sideways", only the direction is known. Move **sideways** compared to the marker. After a while you get the distance, for example `~1240 m ±30 m`.

- The further away the player is, the longer you have to move.
- Turn and go back if the player is moving. That gives a much better estimate.
- `±` means that the player is probably within that distance. It is an estimate, not a guarantee.

## Keys

| Key | Does |
|:-:|---|
| **M** | Opens the menu |
| **N** | X-ray on and off |
| **K** | Everything on and off |
| **H** | Outline on and off |
| **J** | Player list on and off |

You can change the keys under *Controls*.

## Menu

- **Players:** choose who to track, and click the color box to change color. *Track none* hides everyone, so you can turn on only the ones you want.
- **X-ray:** search for any block or item, and turn on the ones you want to see. An ore also covers its deepslate version.
- **Settings:** outline, name tags, list, arrows, X-ray range and more.

Everything is saved in `config/spillersporing.json`.

## Limits

- The mod only shows what the server sends. Players in other dimensions cannot be located.
- Long distances need the locator bar on the server. It is on by default.
- Players who sneak, are invisible or wear a pumpkin or head disappear from the locator bar.
- X-ray reaches as far as the world is loaded around you, up to 512 blocks. Raise *Render Distance* to see further. The server can set a lower limit.
- Items on the ground are only sent when they are fairly close. What is inside a chest is not sent until you open it.
- Some servers hide ores or send false ones. The mod does not get around that.
- If a shader pack gives a black screen, press **H**. With shader packs, the X-ray boxes may also be hidden behind walls. The labels still work.

## For developers

Needs Java 25. Set `JAVA_HOME` to its folder.

```powershell
.\gradlew build                # build and unit tests
.\gradlew runClientGameTest    # test in real Minecraft, with screenshots
.\gradlew runDemo              # demo with five artificial players, same as ..\demo.cmd
```

- `src/main`: the calculations, without Minecraft code. `PosisjonsFilter` estimates the position, and `Sporer` combines the sources.
- `src/client`: the connection to the game, the menu, X-ray and the drawing.
- `Simulering` (under `src/test`) measures the error against simple triangulation.
