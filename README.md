# sprint

## English

English | [中文](#中文)

A simple client-side Fabric mod for Minecraft: Java Edition that gives the player more control over sprinting. Only your own player is affected.

## Multiplayer warning

**This mod is disabled in multiplayer by default.**

In custom mode, it stays off on every server until you allow servers in the multiplayer settings on its configuration screen. In OneConfig mode, the mod is off until you turn it on in OneConfig, and then it applies on every server you join.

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

## 中文

[English](#english) | 中文

一个让玩家更好地控制疾跑的客户端模组。只对自己有效。

## 多人游戏警告

**该模组在多人游戏下默认禁用。**

在自定义模式下，它会在所有服务器上保持关闭，但是可以在配置界面的多人游戏设置中针对相关服务器手动开启。在 OneConfig 模式下，模组默认关闭，但是可以在 OneConfig 的界面中手动开启，并在每个服务器上生效。

该模组会影响玩家的移动，使用它也可能违反服务器规则。运行反作弊系统的服务器可能会检测到它，从而导致你的移动被拉回、踢出或封禁。在它的各项改动中，自定义疾跑速度最容易被检测到。有些服务器和游戏模式明确禁止这类改动。**此模组不会尝试对任何反作弊系统隐藏自身或绕过反作弊系统**。请在启用前查看各服务器的规则。在多人游戏中使用需自行承担风险。

## 功能

该模组默认关闭，需要手动开启它的总开关**疾跑控制**。总开关开启时，每项功能都可以单独开启或关闭。

| 功能 | 默认值 | 作用 |
| --- | --- | --- |
| 强制疾跑 | 开启 | 只要原版允许疾跑就会疾跑，相当于一直按住疾跑键。与原版的“疾跑：切换”不同，它是一项会保存的设置，因此死亡、传送、切换维度、重进世界和重启游戏后都会保持开启。 |
| 饥饿时可疾跑 | 关闭 | 饥饿值在 3 格及以下（6 点及以下）时也能疾跑，原版不允许这样做。 |
| 撞墙不停止疾跑 | 关闭 | 跑着撞到墙时不会再停止疾跑。 |
| 原地保持疾跑 | 关闭 | 站着不动时不会再停止疾跑；按住疾跑键或开启强制疾跑时，不移动也会开始疾跑。原地跳跃不会被向前推。 |
| 全方向疾跑 | 关闭 | 按住疾跑键或开启强制疾跑时，向任意方向移动都能疾跑，而不只是向前。疾跑跳跃会朝移动方向加速。 |
| 潜行时可疾跑 | 关闭 | 潜行时也能开始疾跑，无论是按疾跑键、开启强制疾跑还是双击前进键。 |
| 自定义疾跑速度 | 关闭 | 疾跑时按设定的**疾跑速度**移动，该速度以原版疾跑速度的百分比表示（默认为 100%）。它对地面、空中和疾跑跳跃都生效。0% 时疾跑会停在原地，负数速度会让你向后疾跑。 |

疾跑的其他方面都保持原版行为。例如，失明、使用物品或使用鞘翅飞行时仍然无法疾跑，游泳也遵循原版规则。自定义疾跑速度不会改变游泳、鞘翅飞行、创造模式飞行、骑乘或视场角。

## 安装

1. 安装 [Fabric Loader](https://fabricmc.net/use/) 和 [Fabric API](https://modrinth.com/mod/fabric-api)。
2. 从仓库的[发布页](https://github.com/urntt/sprint/releases)下载模组。每个模组版本都支持一个特定的 Minecraft 版本（模组版本号中加号后面那部分就对应这个版本的模组支持的 Minecraft 版本，比如模组版本 `1.0.0+26.3` 对应 Minecraft 26.3）。
3. 将下载的模组 jar 放进 `.minecraft/mods` 文件夹。

可选安装 [Mod Menu](https://modrinth.com/mod/modmenu)。安装后，该模组的配置界面可以从它的模组列表中打开。

可选安装 [OneConfig](https://modrinth.com/mod/oneconfig)。安装后，可以通过它管理该模组的设置，详见下方[配置模式](#配置模式)。

## 使用

该模组默认禁用，需要手动开启疾跑控制。在自定义模式下，在多人游戏中使用需要额外的手动开启步骤。

该模组在**选项 → 按键控制 → 按键绑定**中添加了以下可绑定项，默认均未绑定：

- **切换疾跑控制**会开启或关闭模组并在动作栏中提示新的状态。在被多人游戏设置排除的服务器中使用则会提示该模组已禁用。
- 每项功能都有一个切换快捷键，例如**切换强制疾跑**。每个快捷键都会开启或关闭对应功能，并在动作栏中提示新的状态。
- **打开 sprint 设置**会打开配置界面。若安装了 Mod Menu，可以从模组列表打开配置界面；若安装了 OneConfig，可以从该模组的 OneConfig 界面上的 **Original menu** 链接打开配置界面。

切换快捷键会根据当前配置模式修改对应设置：在自定义模式下会修改模组自己的设置，在 OneConfig 模式下则会修改 OneConfig 中的设置。在禁用模式下它们不会修改任何设置，只会提示模组已在配置中禁用。

### 配置模式

配置界面的第一个按钮用于选择模组设置的来源。

| 模式 | 说明 |
| --- | --- |
| 禁用 | 所有功能都不生效，切换快捷键也不会改变任何设置。 |
| 自定义 | 使用模组自身配置界面中的设置。 |
| OneConfig | 使用 OneConfig 中的设置：模组卡片上的开关控制疾跑控制的开启和关闭，默认关闭（在 OneConfig 的模组列表中，这个开关就是模组卡片底部的名称栏，开启时显示为蓝色；右键点击卡片弹出的菜单中也有 **Enable** 和 **Disable**），它下面的各项功能与自定义模式的默认值相同。疾跑控制关闭时，OneConfig 会将该模组页面上的功能显示为灰色。OneConfig 不提供默认值、恢复默认规则或多人游戏设置：在 OneConfig 中启用模组后，它会在单人游戏和加入的所有服务器上生效。如需按服务器区分，请使用 OneConfig profile。该模式下，模组自身的配置界面会显示 OneConfig 当前生效的值，但不能在这里修改。**在 OneConfig 中打开**按钮会打开该模组的 OneConfig 页面。只有安装了 OneConfig 后才能选择此模式。 |

在手动选择配置模式之前，如果已经安装了 OneConfig，默认会使用 OneConfig 模式。如果没有安装 OneConfig，则默认使用自定义模式。选择的配置模式会被保存。如果选择了 OneConfig 模式，但随后卸载了 OneConfig，那么模组会暂时使用自定义设置，直到重新安装 OneConfig 或选择其他模式。

### 设置

模组自身的设置保存在 `config/sprint.json`。每次修改设置时，配置文件都会立即保存。在 OneConfig 模式下，设置由 OneConfig 自行保存。

| 设置 | 默认值 | 说明 |
| --- | --- | --- |
| 疾跑控制 | 关闭 | 总开关，和它的切换快捷键控制的是同一个设置。只有总开关开启时各项功能才会生效。 |
| 功能 | 见[功能](#功能) | 每项功能的状态，和各自的切换快捷键控制的是同一组设置。 |
| 疾跑速度 | 100% | 自定义疾跑速度使用的速度，以原版疾跑速度的百分比表示。可以在 1% 到 1000% 之间拖动滑块，或选中滑块后用左右方向键每次调整 1%。其他数值（最多两位小数，包括 0 和负数）可以在旁边的输入框里输入；不是数字的文本会显示为红色，且不会改变任何设置。在 OneConfig 中，速度是一个没有滑块的数字输入框，同样可以输入任意数值。 |
| 单人模式默认启用 | 关闭 | 需要恢复默认时，单人世界里疾跑控制恢复成的状态，包括开放至局域网的世界。 |
| 服务器默认启用 | 关闭 | 需要恢复默认时，在多人模式允许的服务器上疾跑控制恢复成的状态。 |
| 退出世界时恢复默认 | 关闭 | 每个世界都从默认状态开始，而不是沿用上次的状态。 |
| 退出游戏时恢复默认 | 关闭 | 重启游戏后，第一个允许生效的世界从默认状态开始。 |
| 多人模式 | 全部禁用 | **全部禁用**：在所有多人服务器上都不允许生效。**白名单**：只在服务器列表中的服务器上允许生效。**黑名单**：在服务器列表以外的服务器上允许生效。 |
| 服务器列表 | 空 | 白名单和黑名单模式使用的服务器地址。 |

最后六项设置（从单人模式默认启用到服务器列表）只存在于自定义模式中。恢复默认只会改变疾跑控制，各项功能会保持各自的状态。

多人模式限制是一个强限制。如果当前服务器被多人模式排除，那么无论设置如何，所有功能都不会生效。加入其他玩家开放的局域网世界或 Realm 也视为多人游戏。

服务器列表中的条目会与实际连接的服务器地址进行比较，不区分大小写。不带端口的条目（例如 `mc.example.com`）会匹配该服务器的所有端口，而带端口的条目（例如 `mc.example.com:25566`）只会匹配指定端口。服务器列表界面会以红色标记无效地址，在修正或删除这些地址之前无法保存。

从 1.0.0 更新时，原有设置会被保留：各项功能保持原来的状态，疾跑控制默认开启，因此它们会继续生效。1.0.0 中每项功能各自的单人模式和服务器默认值会被疾跑控制的默认值取代。

## 开发

构建模组需要使用 `gradle.properties` 中 `java_version` 指定的 JDK 版本。

构建模组：

```bash
./gradlew build
```

生成的 jar 文件位于 `build/libs/`。

运行会启动 Minecraft，并检查以下内容的客户端游戏测试：每项功能与原版行为的对比（自定义疾跑速度通过在多个速度下与原版比较疾跑距离来检查）、总开关、重生、传送、切换维度和重进世界后的强制疾跑、快捷键绑定、配置模式和设置界面、恢复默认规则、本地专用服务器上的多人模式以及配置文件的保存情况：

```bash
./gradlew runClientGameTest
```

在开发客户端中同时加载 OneConfig 及其依赖（Fabric Language Kotlin 和 PolyCompose），再次运行测试，以检查 OneConfig 模式。这些依赖的 Modrinth 版本 ID 在 `gradle.properties` 中与 `oneconfig_version` 一起配置：

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

如果 OneConfig 尚未提供适用于 `gradle.properties` 中指定 Minecraft 版本的构建，这些版本 ID 将为空，因此该测试会显示相应提示并停止运行，CI 也会跳过此测试。

游戏测试需要图形显示环境。在无图形界面的 Linux 机器上，需要通过 Xvfb 运行测试。由于 Xvfb 不提供支持 sRGB 的 OpenGL 图形配置，因此需要安装 Mesa 的 Vulkan 驱动（Ubuntu 上的软件包为 `mesa-vulkan-drivers`），以使用 CPU 进行渲染。测试运行时会允许游戏的 Vulkan 后端使用这类通常会被跳过的 CPU 设备：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

测试生成的截图保存在 `build/run/clientGameTest/screenshots/`。

多人游戏测试会启动本地专用服务器，因此 `build.gradle` 中的测试配置会为该测试服务器接受 [Minecraft EULA](https://aka.ms/MinecraftEULA)。

## 许可证

[MIT](LICENSE)
