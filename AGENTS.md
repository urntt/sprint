# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`sprint` is a client-side [Fabric](https://fabricmc.net/) mod for Minecraft: Java Edition that gives the local player more control over sprinting.

[urntt/noclip](https://github.com/urntt/noclip) is the model for the configuration modes, the configuration screen, the main toggle with its scene rules (defaults, reset rules, multiplayer modes, server list), and the optional OneConfig integration; [urntt/nojumpdelay](https://github.com/urntt/nojumpdelay) follows the same model. Keep the mods consistent in style and behavior where they overlap.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- Development started on Minecraft 26.3 with Java 25. `gradle.properties` is the single source of truth for the mod, Minecraft, Fabric Loader, Loom, Fabric API, Mod Menu, OneConfig, and Java versions. `build.gradle`, `fabric.mod.json`, the mixin config, and the CI workflows read them from there; do not restate them elsewhere.
- Follow the latest official Fabric template ([FabricMC/fabric-example-mod](https://github.com/FabricMC/fabric-example-mod), also available from the [template generator](https://fabricmc.net/develop/template/)): the `net.fabricmc.fabric-loom` Gradle plugin, Mojang's official names with no `mappings` dependency, and `implementation` (not `modImplementation`) for dependencies. Do not use Yarn.
- Pin `loom_version` to a release version instead of the template's `-SNAPSHOT`, so builds are reproducible.
- Target only the latest stable (release) Minecraft version. Updates, fixes, and new features are always developed against it. Snapshots, pre-releases, and release candidates are not supported targets.
- Do not maintain older Minecraft versions and do not set up multi-version builds (no per-version branches, no Stonecutter or other preprocessors). When a new stable version is released, port the mod to it and drop the previous one.

### Identity

| Item | Value |
| --- | --- |
| Mod ID | `sprint` |
| Display name | `sprint` |
| Maven group | `com.urntt` |
| Base package | `com.urntt.sprint` |
| Version format | `<SemVer>+<Minecraft version>`, for example `1.0.0+26.3` |
| License | MIT |

The mod version itself follows [Semantic Versioning](https://semver.org/); the `+<Minecraft version>` suffix is build metadata naming the Minecraft version the build targets. Version numbers start at `1.0.0`.

### Distribution

- Releases are published only as GitHub Releases. Do not publish to Modrinth, CurseForge, or any other mod platform, and do not add publishing tooling for them.
- `README.md` must clearly warn that this is a movement modification: it may conflict with server anti-cheat systems, and using it in multiplayer may get the player set back, kicked, or banned. It must also state that the mod does not try to bypass any anti-cheat, and that it is disabled in multiplayer until the player enables it: in custom mode through the multiplayer mode on the configuration screen, and in OneConfig mode, where the mod is off until the player turns it on and then applies on every server.
- The mod must never try to hide itself from or bypass server anti-cheat systems.

### Scope and behavior

- Client-only: `fabric.mod.json` declares `"environment": "client"`. There is no server-side component and no networking.
- The mod only changes when the local player starts and stops sprinting and how fast sprinting moves the player, through seven features. They and the main toggle are the values of the `Toggle` enum, which is the single source of their ids (feature keys in the configuration file, toggle key binding names), captions, and descriptions. `SettingKeys` holds their translation keys as compile-time constants.
  - **Force sprint** (`force_sprint`, on by default): the sprint key counts as held whenever `LocalPlayer.aiStep` decides whether to start sprinting. It is a saved setting, not vanilla's in-memory toggle state, so it survives death, teleports, dimension changes, rejoining a world, and restarting the game. The input sent to the server keeps the real key state.
  - **Sprint when hungry** (`ignore_hunger`): the food level no longer limits sprinting (vanilla needs more than 6 food points).
  - **Keep sprinting at walls** (`keep_on_collision`): a head-on horizontal collision no longer stops run sprinting.
  - **Sprint in place** (`sprint_in_place`): no movement input no longer stops run sprinting, and starting to sprint without moving is allowed when the sprint key is held or forced.
  - **Omnidirectional sprint** (`omnidirectional`): movement input without a forward component no longer stops run sprinting, and starting to sprint in such a direction is allowed when the sprint key is held or forced.
  - **Sprint while sneaking** (`sprint_while_sneaking`): sneaking no longer prevents starting to sprint or cancels the forward double-tap. Crawling still prevents it.
  - **Custom sprint speed** (`sprint_speed`): sprinting moves the player at a set percentage of the vanilla sprint speed, the sprint speed setting (`sprintSpeed` at the top level of the configuration file), 100% by default. `SprintSpeed` holds its rules. The slider covers 1% to 1000% in steps of 1%, and the arrow keys move it by one step. The input box next to it accepts any finite number within the float range (about ±3.4 × 10^38%), including 0, which stops a sprint in place, and negative values, which sprint backwards; values are rounded to 0.01%, and anything else falls back to 100%. While the local player sprints on the ground or in the air, outside creative flight and riding, the acceleration (`getFrictionInfluencedSpeed` in `LivingEntity.handleRelativeFrictionAndCalculateMovement`) and the sprint-jump boost are multiplied by the percentage, so horizontal movement scales exactly by it. Swimming, lava, elytra flight, creative flight, riding, the sprint attribute modifier, and the field of view stay vanilla. OneConfig shows the sprint speed as a number box (`@Number`, limited only to the float range) without a slider, because the number box next to a OneConfig slider limits typed values to the slider's range (verified with 1.11.2).
  - Every feature other than force sprint is off by default.
- With omnidirectional sprint or sprint in place, the sprint-jump boost follows the movement input instead of the facing direction, and a jump without movement input gets no boost. Forward sprint jumps stay vanilla apart from the custom sprint speed.
- Swim sprinting keeps its vanilla rules. Sprinting in place and in other directions only starts outside swimmable liquids (`Entity.isInSwimmableLiquid()`, water in vanilla), the test vanilla uses for swimming since 26.4, so it never turns into swimming.
- Only the local player (`LocalPlayer`) is affected. Every other entity, including other players and mobs simulated on the client, must stay vanilla.
- Configuration mode, shown as the first button of the configuration screen, as in noclip:
  - Disabled: no feature is active, and the toggle keys change nothing and say so on the action bar.
  - Custom: the mod's own settings apply: the main toggle, the features, and the scene rules (the main toggle's scene defaults, the reset rules, the multiplayer mode, and the server list).
  - OneConfig: the settings registered with OneConfig apply. OneConfig manages the main toggle, the toggle on the mod's card, which is off by default, the features, and the sprint speed, with the custom defaults. It has no scene rules: once the toggle is on, the mod applies in singleplayer and on every server, and OneConfig's profiles, each with its own values, take the place of server lists. The mod's own screen shows these settings greyed out with the values OneConfig applies, without the defaults, reset and multiplayer sections, next to an "Open in OneConfig" button, and the mode button's tooltip repeats the multiplayer warning. This mode is only offered when OneConfig is installed.
  - The mode is stored only once the player picks one with the mode button. Until then, OneConfig mode applies while OneConfig is installed and Custom mode otherwise. If the configuration file selects OneConfig mode but OneConfig is missing, the mod behaves as in Custom mode and keeps the saved mode until the player changes it.
- `SprintController` is the single owner of whether a feature is active: the main toggle and the feature are on, and the current scene (singleplayer or a multiplayer server, determined on join) is allowed. It reads the settings of the configuration mode through suppliers, so the logic game test can give it any settings. Settings without scene rules (OneConfig's) allow every scene and reset nothing. `SprintRules` holds the movement rules the mixins share.
- The main toggle is off by default. The scene rules in the next four points (`SceneRules`) exist only in custom mode. Defaults depend on the scene: a singleplayer default (worlds hosted by this client, including ones opened to LAN) and a server default (servers the multiplayer mode allows) for the main toggle. Both are off by default.
- Reset rules restore the scene's default of the main toggle when the player joins an allowed scene: "reset on world exit" for every world, and "reset on game exit" for the first allowed world after the game starts. Both are off by default. Resets happen on join so that they use the next scene's default and still work after a crash. They never change the features.
- The multiplayer mode is a hard limit: `DISABLED` (the default) rules out every server, `WHITELIST` allows only servers in the server list, and `BLACKLIST` allows every server except those in it. On a ruled-out server no feature is active and the main toggle key only reports that the mod is disabled there; the feature keys still change their settings. Joining another player's LAN world or a Realm counts as multiplayer.
- Server list entries match the connected address by host (case-insensitive, after IDN conversion, and required to be a valid domain name or IP address) and by port only when the entry specifies one.
- Configuration files from 1.0.0 had no main toggle and stored defaults per feature. They load with their feature states, the main toggle on (so the features stay active after the update), and without the per-feature defaults, which saving drops. The features keep the 1.0.0 layout in the file, one object per feature id.
- The main toggle and every feature have their own toggle key binding, unbound by default. Each toggle changes the settings of the configuration mode (the mod's own in custom mode, OneConfig's in OneConfig mode), shows the new state on the action bar, and saves it; in disabled mode it changes nothing. A further key binding, also unbound by default, opens the configuration screen.
- The configuration screen is built from vanilla widgets and opens through Mod Menu, the "open settings" key binding, and the "Original menu" link on OneConfig's page. Settings are laid out under section headers, two per row where a section has more than one. The sprint speed section holds a slider (`SprintSpeedSlider`, a vanilla `AbstractSliderButton` that labels the stored value, also outside the slider's range) and an input box; text that is not a valid speed turns red and changes nothing.

### Localization

- All user-facing text, including key binding names, the key binding category, action bar messages, and the configuration screen, uses translation keys. `SettingKeys` holds the settings' keys as compile-time constants, so OneConfig's annotations can use them. Never hard-code display strings.
- Provide translations for `en_us` and `zh_cn`, and keep both complete whenever a translation key is added or changed.

### Dependencies

- Required: Fabric Loader and Fabric API.
- Optional: Mod Menu, declared under `suggests` in `fabric.mod.json`. The mod must load and work normally without it, so Mod Menu classes may only be referenced from the Mod Menu entrypoint.
- Optional: [OneConfig](https://modrinth.com/mod/oneconfig), approved by the user and declared under `suggests`. The build only compiles against its API (`clientCompileOnly`); it is never bundled. OneConfig classes may only be referenced from the `com.urntt.sprint.compat.oneconfig` package, which OneConfig reaches through its `oneconfig:config` entrypoint, so the mod loads and works normally without it. The rest of the mod reaches it only through `compat.OneConfigBridge`.
- OneConfig settings are written through their property in the config tree (`getTree().getProp(...).setAs(...)`), never by assigning the field: OneConfig's card and menus only follow changes made through the property. A property change is not written to OneConfig's file until OneConfig saves for another reason (for example when its screen closes; verified with 1.10.4 and 1.11.2), so `SprintOneConfig` calls `save()` after each change, as every setter of the mod's own configuration saves. The property ids, which are the fields' names and the keys in OneConfig's file, and the file name are constants in `OneConfigBridge`. While the main toggle, a `@MasterToggle`, is off, OneConfig greys out and locks the features on the mod's page; that suits a switch that turns every feature off.
- OneConfig 1.11.2 shows a description's translation as it is, so a `%%` stays doubled there, but passes a unit's translation through `String.format`, where a lone `%` turns into a format error. The sprint speed's description, which both screens show, therefore contains no percent sign, and the unit's translation is `%%`.
- The mod's own configuration is hand-written without a config library: a JSON file in the Fabric config directory, serialized with Gson (bundled with Minecraft). Any configuration screen uses vanilla widgets.
- Test-only: OneConfig and its dependencies (Fabric Language Kotlin, PolyCompose), from the Modrinth Maven repository at the Modrinth version ids in `gradle.properties` next to `oneconfig_version`, are loaded into the development client only with `-PoneConfigRuntime=true`. Update the ids together with `oneconfig_version`.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds only `fabric.mod.json` and the icon. All code and client resources live in `src/client`, and the client game tests live in `src/gametest`.
- The icon follows noclip's and nojumpdelay's: the same hair clip, with a running figure in place of their pictograms. Its source is `art/icon.svg`. `src/main/resources/assets/sprint/icon.png` is rendered from it at 512 x 512 pixels with a transparent background; render it again whenever the SVG changes.
- Mixins: prefer the MixinExtras injectors bundled with Fabric Loader (for example `@ModifyExpressionValue` and `@WrapOperation`) over `@Redirect` and `@Overwrite`, to stay compatible with other mods and keep porting work small. Gate every change with `SprintRules`, which asks the controller, and with `(Object) this instanceof LocalPlayer` where the target is shared with other entities.

### Testing

- The client game tests in `src/gametest` cover the address matching, the configuration defaults, modes and upgrades, the sprint speed rules, and the controller's rules (`SprintLogicGameTest`), the configuration modes and screens, including typed sprint speeds and the slider's arrow keys (`SprintConfigScreenGameTest`), every feature measured against vanilla (the custom sprint speed as the ratio of sprint and sprint-jump distances to vanilla's at several speeds, including 0% and a negative one), the main toggle, persistence of force sprint across respawn, teleport, dimension change and rejoining, the toggle keys in each configuration mode, and reset on world exit in singleplayer (`SprintClientGameTest`), and each multiplayer mode on a local dedicated server (`SprintMultiplayerGameTest`). Keep them passing and extend them when behavior changes.
- The run directory starts empty, so `SprintConfigScreenGameTest` runs before the tests that join a world to see the configuration without a chosen mode. It leaves custom mode selected, and the world tests select custom mode themselves.
- `SprintConfigScreenGameTest` hovers every widget that has a tooltip on the configuration screen, in each configuration mode (and, without OneConfig, with OneConfig mode stored but missing) and in both languages, and checks that the whole tooltip lies inside the 854 x 480 window the tests run in, the smallest the game allows: vanilla places a tooltip above its widget when it does not fit below, and a tall one runs off the top of the screen. A test-only mixin (`GuiGraphicsExtractorMixin`, in `src/gametest` with its own mixin config) records where vanilla draws each tooltip, and the check compares its line count with the hovered widget's own tooltip. It keeps screenshots of the mode button's tooltip in each mode and of the multiplayer mode's tooltip. Keep the tooltips, in particular the OneConfig mode's, short enough to pass it; English is usually the longest. The mode button is the top widget, so its tooltip may have at most 15 lines; the skill's `tooltip-lines.py` predicts the count without starting the game.
- In OneConfig mode, `SprintClientGameTest` flips every setting with its toggle key and checks that OneConfig's file holds each new value before anything opens OneConfig's screen, whose closing would save it anyway. It also checks that OneConfig holds and saves sprint speeds outside the slider's range, negative ones, and ones a float rounds, and that the speed set there applies. It also takes a screenshot of OneConfig's mod list after the main toggle key turns the toggle on and again after it turns it off, and checks that an area the size of the card's name bar is OneConfig's blue in the first and grey in the second. The check does not depend on the mod icon, but it does depend on OneConfig's look: if it fails after a OneConfig update, look at the screenshots to tell a changed look from a card that no longer follows the toggle.
- OneConfig stores its settings in the same config directory as the mod's own `sprint.json` and watches its files, so its config file must keep a different name (`sprint-oneconfig.json`).
- Inactive vanilla buttons show a greyed copy of their label, so tests find buttons by the translation key of their label, not by comparing labels.
- Run the client game tests twice: without extra mods, and with `-PoneConfigRuntime=true`, which also checks OneConfig mode; CI does both. With OneConfig loaded, a failing test does not end the run, so run the tests under a timeout.
- While OneConfig has no build for the targeted Minecraft version, its Modrinth version ids in `gradle.properties` stay empty: `-PoneConfigRuntime=true` then fails with a message, and CI skips that run. Once OneConfig publishes a build, set the ids together with `oneconfig_version` and run the tests with OneConfig again.
- Headless machines such as CI render with Mesa's lavapipe, a Vulkan driver that runs on the CPU, because Xvfb offers no sRGB-capable OpenGL visuals. Since 26.4, Minecraft's Vulkan backend skips CPU devices unless the system property `renderpearl.vulkan.allowcpudevice` is set, so `build.gradle` sets it for the `clientGameTest` run only. Without a backend the game shows a blocking error dialog, so a headless run then hangs instead of failing.
- The dedicated server needs `eula = true` in the `configureTests` block of `build.gradle`; it accepts the Minecraft EULA only for that local test server.
- After porting to a new Minecraft version, run the client game tests. A successful build does not prove that the mixins still have the intended effect.
- `README.md` describes how to run them, including on a headless machine.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project and runs the client game tests on every push and pull request: without extra mods, and with OneConfig while it has a build for the targeted Minecraft version.
- Both workflows cache Gradle's dependencies through `actions/setup-java` and share that cache, because Maven Central rate-limits GitHub's runners. The cache key covers the Gradle files and `gradle.properties` without `mod_version`, so a release build restores what the CI build of the same commit downloaded, and a release commit reuses the cache of the commit before it.
- Maintain `CHANGELOG.md` following [Keep a Changelog](https://keepachangelog.com/). Record every user-visible change under `Unreleased` in the same change that introduces it.
- `.github/workflows/release.yml` builds the mod and publishes a GitHub Release for the project version, with the jar attached and the matching `CHANGELOG.md` section as release notes. It runs when a tag `v<version>` (for example `v1.0.0+26.3`) is pushed, or when started manually on a branch, in which case it creates that tag on the branch's latest commit. It fails if a pushed tag does not match the project version, if the changelog has no section for the version, or if the release already exists.
- Release only when the user asks. To release, set `mod_version` in `gradle.properties`, rename `Unreleased` in `CHANGELOG.md` to `[<version>] - <YYYY-MM-DD>` above a new empty `Unreleased` section, commit, and push. Then start the release workflow on `main`. Claude Code cloud sessions cannot push tags, so start the workflow through the GitHub Actions API instead.

## Engineering principles

- Fix root causes, not symptoms. Diagnose the underlying cause before implementing a permanent fix. If an immediate mitigation is necessary, treat it as temporary and follow through with a root-cause fix.
- Prefer configuration-driven design for values that are expected to vary by environment, deployment, or product requirements. Avoid unexplained or duplicated magic values, but do not introduce configuration where a well-named constant is the clearer source of truth.
- Preserve a single source of truth and clear ownership for data, state, configuration, business logic, and authoritative documentation. Avoid duplicating canonical information across multiple locations.
- Do not maintain parallel legacy and replacement implementations without an explicit migration and removal plan.

## Documentation

- Keep documentation aligned with the code. When a code change affects documented behavior, APIs, architecture, configuration, workflows, or usage, update the relevant documentation in the same change.
- Keep each document's responsibility clear. For example, use `README.md` for project overview and usage, and `VISION.md` for product direction, architectural principles, or long-term decisions.
- Always specify a language identifier for fenced code blocks in Markdown.

## Language

- Communicate with the user in Chinese, including explanations, progress updates, and user-facing planning.
- Use English for development artifacts, including source code, comments, docstrings, documentation, READMEs, Git branch names, commit messages, and other deliverables intended to live in the repository.
- As an exception, `README.md` may include a Simplified Chinese translation alongside the English text.

## Git

- Do not change or override the Git author or committer identity. When an identity must be configured for commits created during the task, use:
  - Name: `urntt`
  - Email: `urntts@gmail.com`
- Do all actions on the user's behalf. Do not rewrite existing commit authorship unless explicitly requested. Do not add `Co-Authored-By` trailers or session links to commit messages or pull request descriptions.
- Develop on `main` and push directly to it. Branches and pull requests are not required.
- Because changes land on `main` without review, make sure `./gradlew build` and the client game tests pass locally before pushing.
- If a branch is used, give it a category-based prefix that reflects the purpose of the change, such as `feat/`, `fix/`, `refactor/`, `docs/`, `test/`, or `chore/`.
- Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification for commit messages.
