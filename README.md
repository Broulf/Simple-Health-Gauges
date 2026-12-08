# Simple Health Gauges

Simple Health Gauges is a client-side NeoForge mod for Minecraft 26.1, 26.1.1, and 26.1.2. It shows a pixel-art heart and a shaded health bar above mobs and players. Player gauges sit directly above their name tags.

<img src="health-display-logo.png" alt="Full-health gauge with a red pixel heart and a stepped red bar" width="240">

The bar shrinks with damage and refills with healing. The heart and bar fill change color together.

| Remaining health | Color |
| --- | --- |
| 66%–100% | Red |
| 33% to under 66% | Green |
| Below 33% | Black |

When an entity is injured, gold absorption fill starts where its regular health ends and extends right using the same health scale. At full health, gold fills a layer over the same bar based on how much of the entity’s maximum absorption remains. Mob absorption works in single-player and on servers running the mod. Player absorption uses Minecraft’s built-in synchronization.

## Installation

1. Use Minecraft 26.1, 26.1.1, or 26.1.2 with the matching NeoForge release. The project builds against NeoForge 26.1.0.19-beta.
2. Put the mod JAR in that instance’s `mods` folder.
3. Keep your existing `config/bit_health_gauges-client.toml` or launch the game to generate it.

## Configuration

Edit `config/bit_health_gauges-client.toml` in your Minecraft instance. The development client uses `run/config/bit_health_gauges-client.toml`. These are the defaults.

```toml
[rendering]
renderDistance = 32
maxDisplays = 32

[blacklist]
mobs = ["minecraft:ender_dragon"]
mods = []
```

| Setting | Effect |
| --- | --- |
| `renderDistance` | Maximum distance from the camera in blocks. |
| `maxDisplays` | Maximum gauges drawn at once. The closest eligible entities get priority. Set it to `0` to hide all gauges. |
| `mobs` | Hide gauges for individual mob types. Use full IDs such as `minecraft:zombie` or `examplemod:troll`. Remove `minecraft:ender_dragon` to show the Ender Dragon’s gauge. |
| `mods` | Hide gauges for all mobs in the listed namespaces, such as `examplemod`. |

## Build from source

Install JDK 25, set `JAVA_HOME` to that JDK, and run the Gradle wrapper from the project root.

**Windows PowerShell**

```powershell
.\gradlew.bat build
```

**macOS and Linux**

```sh
sh ./gradlew build
```

The build produces `build/libs/bit_health_gauges-1.0.5.jar`. To launch the development client, run the same wrapper command with `runClient` in place of `build`.
