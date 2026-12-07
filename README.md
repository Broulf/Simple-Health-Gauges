# Simple Health Gauges

Simple Health Gauges is a client-side NeoForge mod for Minecraft 1.21.1. It shows a pixel-art heart and a shaded health bar above mobs and players. Player gauges sit above their name tags.

<img src="health-display-logo.png" alt="Full-health gauge with a red pixel heart and a stepped red bar" width="240">

The bar shrinks with damage and refills with healing. The heart and bar fill change color together.

| Remaining health | Color |
| --- | --- |
| 66%–100% | Red |
| 33% to under 66% | Green |
| Below 33% | Black |

## Installation

1. Use a Minecraft 1.21.1 instance with NeoForge. The project builds against NeoForge 21.1.268.
2. Put the mod JAR in that instance’s `mods` folder.
3. Launch the game to generate the client config.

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

Install JDK 21, set `JAVA_HOME` to that JDK, and run the Gradle wrapper from the repository root.

**Windows PowerShell**

```powershell
.\gradlew.bat build
```

**macOS and Linux**

```sh
sh ./gradlew build
```

The build produces `build/libs/simple_health_gauges-1.0.0.jar`. To launch the development client, run the same wrapper command with `runClient` in place of `build`.
