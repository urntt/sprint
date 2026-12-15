# sprint

A simple client-side Fabric mod for Minecraft: Java Edition that gives the player more control over sprinting. Only your own player is affected.

## Multiplayer warning

**This mod is disabled in multiplayer by default.** In custom mode, it stays off on every server until you allow servers in the multiplayer settings on its configuration screen. In OneConfig mode, the mod is off until you turn it on in OneConfig, and then it applies on every server you join.

This mod changes player movement. Servers that run anti-cheat systems may detect it, which can get your movement set back, get you kicked, or get you banned, and using it may break a server's rules. A custom sprint speed is the easiest of its changes to detect. Some servers and game modes forbid exactly these changes. **The mod does not try to hide itself from or bypass any anti-cheat.** Check each server's rules before enabling it there. Use it in multiplayer at your own risk.

## Features

The mod is off until you turn on **Sprint Control**, its main toggle. While it is on, each feature can be turned on and off on its own.

| Feature | Default | What it does |
| --- | --- | --- |
| Force Sprint | On | You sprint whenever vanilla would let you, as if the sprint key were always held. Unlike vanilla's "Toggle Sprint", it is a saved setting, so it stays on after death, teleports, dimension changes, rejoining a world, and restarting the game. |
| Sprint When Hungry | Off | You can sprint with 3 or fewer hunger shanks (6 or fewer food points), which vanilla does not allow. |
| Keep Sprinting at Walls | Off | Running into a wall no longer stops your sprint. |
| Sprint in Place | Off | Standing still no longer stops your sprint, and with the sprint key held or Force Sprint on you start sprinting without moving. Jumping in place does not push you forward. |
| Omnidirectional Sprint | Off | With the sprint key held or Force Sprint on, you sprint in every direction, not only forward. Sprint jumps push you in the direction you move. |
| Sprint While Sneaking | Off | You can start sprinting while sneaking, with the sprint key, Force Sprint, or by double-tapping forward. |
| Custom Sprint Speed | Off | Sprinting moves you at the **Sprint Speed** you set, a percentage of the vanilla sprint speed (100% by default). It applies on the ground, in the air, and to sprint jumps. 0% keeps you in place while sprinting, and a negative speed sprints backwards. |

Everything else about sprinting stays vanilla. For example, blindness, using an item, or flying with an elytra still prevent sprinting, and swimming follows the vanilla rules. The custom sprint speed does not change swimming, elytra flight, creative flight, riding, or the field of view.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the jar from this repository's [Releases](https://github.com/urntt/sprint/releases) page. Each release supports a single Minecraft version, shown after the `+` in its version number. For example, `1.0.0+26.3` is for Minecraft 26.3.
3. Put the jar into your `.minecraft/mods` folder.

[Mod Menu](https://modrinth.com/mod/modmenu) is optional. When installed, it opens the mod's configuration screen from its mod list.

[OneConfig](https://modrinth.com/mod/oneconfig) is optional. When installed, it can manage the mod's settings; see [Configuration modes](#configuration-modes).

## Usage

The mod is off until you turn on Sprint Control. In custom mode, it stays off on multiplayer servers until you allow them in the multiplayer settings.

The mod adds these key bindings in **Options → Controls → Key Binds**, all unbound by default:

- **Toggle Sprint Control** turns the mod on or off and shows the new state on the action bar. On a server that the multiplayer settings rule out, it only shows that the mod is disabled there.
- One toggle key per feature, for example **Toggle Force Sprint**. Each turns its feature on or off and shows the new state on the action bar.
- **Open sprint Settings** opens the configuration screen. With Mod Menu installed, you can also open it from the mod list, and with OneConfig installed, from the **Original menu** link on the mod's OneConfig page.

The toggle keys change the settings of the current configuration mode: the mod's own settings in custom mode, and OneConfig's in OneConfig mode. In disabled mode they change nothing and only show that the mod is disabled in its settings.

### Configuration modes

The first button on the configuration screen chooses where the settings come from:

| Mode | Meaning |
| --- | --- |
| Disabled | No feature is active, and the toggle keys change nothing. |
| Custom | The settings on the mod's own configuration screen apply. |
| OneConfig | The settings in OneConfig apply: the toggle on the mod's card, which is off by default, turns Sprint Control on and off (in OneConfig's mod list, it is the name bar at the bottom of the mod's card, blue while on, and the card's right-click menu offers **Enable** and **Disable**), and the features below it have the same defaults as in custom mode. While Sprint Control is off, OneConfig greys out the features on the mod's page. OneConfig has no defaults, reset rules, or multiplayer settings: once you turn the mod on there, it applies in singleplayer and on every server you join. To use different settings on some servers, use OneConfig profiles. The mod's own screen then shows the values OneConfig applies without letting you change them, and its **Open in OneConfig** button opens the mod's OneConfig page. This mode is only offered when OneConfig is installed. |

Until you choose a mode, OneConfig mode applies when OneConfig is installed, and custom mode otherwise. Your choice is saved, and if you choose OneConfig mode and later remove OneConfig, the custom settings apply until you install it again or choose another mode.

### Settings

The mod's own settings are saved to `config/sprint.json` as soon as you change them. In OneConfig mode, OneConfig saves its settings itself.

| Setting | Default | Meaning |
| --- | --- | --- |
| Sprint Control | Off | The main toggle, the same one its toggle key switches. The features only work while it is on. |
| Features | See [Features](#features) | The state of each feature, the same ones their toggle keys switch. |
| Sprint Speed | 100% | The speed of Custom Sprint Speed, as a percentage of the vanilla sprint speed. Drag the slider between 1% and 1000%, or select it and press the left and right arrow keys to change it by 1%. Type any other value, with up to two decimal places, into the box next to it, including 0 and negative values; text that is not a number turns red and changes nothing. In OneConfig, the speed is a number box without a slider, which also takes any value. |
| Singleplayer Default | Off | The state of Sprint Control a reset restores in singleplayer worlds, including worlds you open to LAN. |
| Server Default | Off | The state of Sprint Control a reset restores on servers that the multiplayer mode allows. |
| Reset on World Exit | Off | Every world starts from its default state instead of keeping the last state. |
| Reset on Game Exit | Off | After restarting the game, the first world where the mod is allowed starts from its default state. |
| Multiplayer Mode | Disabled | **Disabled**: never active on servers. **Whitelist**: active only on servers in the server list. **Blacklist**: active on all servers except those in the server list. |
| Server List | Empty | The addresses the whitelist and blacklist modes use. |

The last six settings, from Singleplayer Default to Server List, only exist in custom mode. Resets only change Sprint Control; the features keep their states.

The multiplayer mode is a hard limit: on a server it rules out, no feature is active whatever the settings are. Joining another player's LAN world or a Realm counts as multiplayer.

Server list entries are compared with the address you connect to, ignoring upper and lower case. An entry without a port, such as `mc.example.com`, matches the server on any port, while an entry with a port, such as `mc.example.com:25566`, matches only that port. The server list screen marks invalid addresses in red and does not save until they are fixed or removed.

Settings from 1.0.0 are kept when you update: the features keep their states, and Sprint Control starts on, so they keep working. 1.0.0's per-feature singleplayer and server defaults are replaced by the defaults of Sprint Control.

## Development

Building requires the JDK version set by `java_version` in `gradle.properties`.

Build the mod:

```bash
./gradlew build
```

The jar is written to `build/libs/`.

Run the client game tests, which start Minecraft and check every feature against vanilla behavior (the custom sprint speed by comparing sprint distances with vanilla's at several speeds), the main toggle, force sprint after respawning, teleporting, changing dimension and rejoining a world, the key bindings, the configuration modes and settings screens, the reset rules, the multiplayer modes on a local dedicated server, and the saved configuration:

```bash
./gradlew runClientGameTest
```

Run them again with OneConfig and its dependencies (Fabric Language Kotlin and PolyCompose) loaded in the development client, which also checks OneConfig mode. Their Modrinth version ids are set next to `oneconfig_version` in `gradle.properties`:

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

While OneConfig has no build for the Minecraft version in `gradle.properties`, those ids are empty, so this run stops with a message saying so, and CI skips it.

The game tests need a display. On a headless Linux machine, run them under Xvfb. Xvfb offers no sRGB-capable OpenGL visuals, so install Mesa's Vulkan driver (`mesa-vulkan-drivers` on Ubuntu), which renders on the CPU. The test run lets the game's Vulkan backend use such a CPU device, which it skips otherwise:

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

The multiplayer tests start a local dedicated server, so the test setup in `build.gradle` accepts the [Minecraft EULA](https://aka.ms/MinecraftEULA) for that test server.

## License

[MIT](LICENSE)
