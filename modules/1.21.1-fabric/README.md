# Simple Health Gauges

Simple Health Gauges shows a pixel-art heart and a shaded health bar above mobs and players. Player gauges sit directly above their name tags.

| Remaining health | Color |
| --- | --- |
| 66%?100% | Red |
| 33% to under 66% | Green |
| Below 33% | Black |

When an entity is injured, gold absorption fill starts where its health ends and uses the same scale. At full health, gold fills from the left based on how much of the entity's maximum absorption remains.

## Installation

Install Fabric Loader and Fabric API for your Minecraft version, then put the matching Simple Health Gauges JAR in the instance's `mods` folder. This project targets Minecraft Java Edition 1.21 through 1.21.11, with a separate JAR for each release.

Health and player absorption are available with a client installation. Mob absorption works in single-player and on multiplayer servers that also run the mod. Servers running the mod can still accept clients without it.

## Configuration

The client creates `config/bit_health_gauges-client.toml`. Existing files from the NeoForge edition use the same settings. The mod reloads the file when you save changes.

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
| `maxDisplays` | Maximum gauges drawn at once. The closest eligible entities get priority. Set to `0` to hide all gauges. |
| `mobs` | Mob IDs to hide, such as `minecraft:zombie` or `examplemod:troll`. Remove `minecraft:ender_dragon` to show the Ender Dragon's gauge. |
| `mods` | Namespaces whose mobs should be hidden, such as `examplemod`. |

## Build from source

Use JDK 25 for Gradle. The default target is Minecraft 1.21.1. Select another release with `-Pminecraft_version=<version>`.

```powershell
.\gradlew.bat build -Pminecraft_version=1.21.11
```

```sh
./gradlew build -Pminecraft_version=1.21.11
```

Use the regular JAR in `build/libs`, for example `simple_health_gauges-1.0.4+fabric.1.21.11.jar`. To run the development client, use `runClient` in place of `build`.
