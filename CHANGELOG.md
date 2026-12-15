# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+26.3`.

## [Unreleased]

## [1.2.0+26.4] - 2026-12-15

### Added

- Add **Custom Sprint Speed**, a feature that is off by default, with its own toggle key, unbound by default. While it is on, sprinting on the ground, in the air, and sprint jumps move you at the **Sprint Speed** you set, a percentage of the vanilla sprint speed (100% by default). Its slider covers 1% to 1000%, and the arrow keys change it by 1%; the box next to it accepts any other value, including 0 and negative values, which sprint backwards. Swimming, elytra flight, creative flight, and riding stay vanilla. In OneConfig mode, OneConfig manages the feature and the speed, which it shows as a number box that takes any value.

## [1.1.1+26.4] - 2026-12-13

### Changed

- Update to Minecraft 26.4.
- New mod icon: the hair clip of the author's other mods above a running figure.
- The tooltip of OneConfig mode is shorter, so that it fits on the screen at the smallest window size, and says where OneConfig's switch for Sprint Control is: the name bar of the mod's card in OneConfig's mod list.

### Fixed

- In OneConfig mode, the toggle keys now also update the mod's card in OneConfig's mod list, which kept showing the old state until the game restarted.

## [1.1.0+26.3] - 2026-12-03

### Added

- Add **Sprint Control**, a main toggle with its own key binding, unbound by default. The features only work while it is on.
- Add a configuration mode as the first button of the configuration screen. **Disabled** turns every feature off and makes the toggle keys change nothing, **Custom** uses the mod's own settings, and **OneConfig** uses the settings in OneConfig.
- Add optional [OneConfig](https://modrinth.com/mod/oneconfig) support. OneConfig manages Sprint Control, the toggle on the mod's card, which is off by default, and the features. It has no defaults, reset rules, or multiplayer settings: once the mod is turned on there, it applies in singleplayer and on every server, and OneConfig profiles take the place of server lists. In OneConfig mode, the toggle keys change OneConfig's settings.

### Changed

- The mod is now off by default, and so are the singleplayer and server defaults. Settings from 1.0.0 are kept: the features keep their states, and Sprint Control starts on, so they keep working.
- The singleplayer and server defaults and the reset rules now apply to Sprint Control instead of to each feature, and the per-feature defaults are gone.
- Until a configuration mode is chosen, OneConfig mode applies when OneConfig is installed, and custom mode otherwise.
- The configuration screen shows the settings two per row and only lets you change them in custom mode. In the other modes it shows the values that apply.
- On a server that the multiplayer mode rules out, only the Sprint Control key is blocked. The feature keys change their settings, which take effect where the mod is allowed.
- The multiplayer warning in the tooltips now also says that servers with anti-cheat may set you back, and the OneConfig mode's tooltip repeats it.

## [1.0.0+26.3] - 2026-10-02

### Added

- Force Sprint, on by default: sprint whenever vanilla allows it, as if the sprint key were always held. It is a saved setting, so it stays on after death, teleports, dimension changes, rejoining a world, and restarting the game.
- Sprint When Hungry: allow sprinting with 3 or fewer hunger shanks.
- Keep Sprinting at Walls: running into a wall no longer stops the sprint.
- Sprint in Place: stay sprinting while standing still, and start sprinting without moving. Jumping in place does not push the player forward.
- Omnidirectional Sprint: sprint in every direction, with sprint jumps following the movement direction.
- Sprint While Sneaking: allow starting to sprint while sneaking, including by double-tapping forward.
- Add a toggle key binding for each feature and an "Open sprint Settings" key binding, all unbound by default. Toggling shows the feature's new state on the action bar.
- Add a configuration screen built from vanilla widgets, available through the key binding and through Mod Menu, which is optional. It has the current state of each feature, per-feature defaults for singleplayer worlds and allowed servers, and options to reset to the defaults on world exit or game exit.
- Add multiplayer modes (disabled, whitelist, blacklist) and a server list screen. The mod is disabled on multiplayer servers by default.
- Save all settings to `config/sprint.json`.
- Add English and Simplified Chinese translations.
