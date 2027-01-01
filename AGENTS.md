# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`serverlist` is a client-side [Forge](https://files.minecraftforge.net/) mod for Minecraft: Java Edition 1.8.9 that makes the multiplayer server list more usable: drag-and-drop reordering, rebindable shortcuts for editing and deleting servers, a search box, faster and more informative server pings, quick access from the pause menu and from in game, reconnecting after a lost connection, actions after joining a server, and a shared area on the screen for adding and editing servers where other mods can add their buttons without overlapping each other.

It is the 1.8.9 Forge counterpart of [urntt/serverlist](https://github.com/urntt/serverlist), the Fabric mod for current Minecraft versions, and its first version ports the behavior of serverlist `1.2.0+26.4.1`. The build, layout, OneConfig integration, tests, and CI follow [urntt/invisibility-forge](https://github.com/urntt/invisibility-forge), the 1.8.9 Forge counterpart of urntt/invisibility. Consult those repositories for the intended behavior and keep the mods consistent where they overlap; their code targets a different loader or mod, so port the logic rather than copying files.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- The only target is Minecraft 1.8.9 with Forge 11.15.1.2318, the final Forge build for 1.8.9. This repository is never ported to other Minecraft versions; newer versions are covered by urntt/serverlist.
- `gradle.properties` is the single source of truth for the mod, Minecraft, Forge, MCP mappings, Gradle plugin, Mixin, OneConfig, JUnit, and Java versions. `settings.gradle.kts`, `build.gradle.kts`, `mcmod.info`, `version.properties` (where Forge reads the mod version), the mixin configs, and the CI workflows read them from there; do not restate them elsewhere. The one exception is `@Mod(acceptedMinecraftVersions = "[1.8.9]")`, which must be a compile-time constant and repeats the fixed target.
- Java: the mod is compiled for and runs on Java 8 (`java_version`), which Gradle provisions as a toolchain. Gradle itself runs on a newer JDK (`gradle_jdk_version`), because Loom requires it.
- Build setup: Essential's fork of Architectury Loom (the `gg.essential.loom` plugin) with MCP `stable_22` mappings and the Gradle Kotlin DSL, as in urntt/invisibility-forge, plus the Gradle Shadow plugin (`com.gradleup.shadow`), which bundles Mixin into the jar before Loom remaps it.
- Pin every plugin version to a release; do not use dynamic versions such as `0.10.0.+`.

### Identity

| Item | Value |
| --- | --- |
| Mod ID | `serverlist` |
| Display name | `serverlist` |
| Maven group | `com.urntt` |
| Base package | `com.urntt.serverlist` |
| Version format | `<SemVer>+1.8.9`, for example `1.0.0+1.8.9` |
| License | MIT |

The mod version itself follows [Semantic Versioning](https://semver.org/); the `+1.8.9` suffix is build metadata naming the Minecraft version. Version numbers start at `1.0.0`, independent of urntt/serverlist's releases. The public API in `com.urntt.serverlist.api` is part of the versioned surface: breaking it requires a major version bump.

### Distribution

- Releases are published only as GitHub Releases. Do not publish to Modrinth, CurseForge, or any other mod platform, and do not add publishing tooling for them.

### Scope and behavior

- Client-only: `@Mod(clientSideOnly = true, acceptableRemoteVersions = "*")`. There is no server-side component and no networking of its own, and joining a server never depends on whether it has this mod. The mod changes the client's menus, how the client pings servers in the server list, reconnecting, and, through the join actions the player sets up, what the client sends after joining. It does not change gameplay otherwise.
- Features:
  - Drag-and-drop reordering of saved servers in the server list, saved immediately. While it is on, dragging a saved server no longer scrolls the list, as it does in vanilla 1.8.9.
  - Rebindable "edit server" (default: right mouse button on a server) and "delete server" (default: Delete with a server selected) actions. They are exactly equivalent to selecting the server and pressing the vanilla Edit or Delete button, including the confirmation dialog. They are listed in the vanilla Controls screen and never conflict with in-game key bindings, because they only act inside the server list.
  - A search box above the footer buttons that filters saved servers by name or address (only by name while the "hide address" option is on). While a filter is active, every way of reordering (drag-and-drop, vanilla move arrows, Shift+arrow keys, other mods' drag-and-drop) is disabled, because vanilla and other mods use the visible position as the saved position.
  - A "Multiplayer" button in the pause menu, in the row of the "Open to LAN" button, which becomes half as wide so that no other button moves, and a key binding (unbound by default) that opens the server list in game. The current world stays open while the list is shown; "Cancel" returns to where the player came from. Joining a server from that list first leaves the current world like the vanilla Disconnect button (saving a singleplayer world), then connects.
  - Server pings: more concurrent pings than vanilla's five (bounded, idle threads time out), no failed pings while the first one after the start creates the network threads (a race in vanilla; part of the "faster pings" switch), no reverse DNS lookups for literal IP addresses, and the latency in milliseconds shown on each server entry.
  - A Reconnect button on the disconnected screen, for servers only (never for singleplayer worlds or Realms). It also works after joining with the `--server` launch argument.
  - Automatic reconnecting with a countdown the player can skip or stop. Escape stops it too, on the disconnected screen and while an attempt is connecting, because with a delay of 0 no button can be pressed in time. It requires all of these: it is on (globally or for the server), the disconnect reason contains a keyword, and attempts are left. Failed attempts go through the same check. Attempts reset only after one minute online, so a server that kicks right after joining cannot cause an endless loop. The keywords are presets that players can edit and restore; vanilla's own messages also match in English in every game language.
  - Per-server settings: follow the global automatic reconnecting setting or turn it on or off, and a list of join actions (send a command or chat message, use a hotbar item, click a menu slot with a choice of mouse button and Shift, press a key or mouse button) with a trigger (every join, or only after an automatic reconnect). They run once per connection, not again when a proxy moves the player, and stop with a local chat message if one cannot run within ten seconds.
  - Key and mouse actions behave like the player's own input: any key or mouse button, with Shift, Ctrl and Alt, pressed once, for a time, or without a limit (a negative number). They wait until no screen is open; keys, but not mouse buttons, also go to a menu the server opened. They work while the window is in the background, where they close and hold back the pause menu that opens by itself, but never one the player opened. Keys held without a limit are released when the connection is lost, when join actions are turned off, and when the player presses the same key; a screen only interrupts them. They reach key bindings only, so what vanilla does for a key without one, such as the debug screen, is not available.
  - A shared area on the screen for adding and editing servers (`GuiScreenAddServer`) for other mods' buttons: a public API, plus automatic placement of buttons that other mods add without the API (for example Essential's "Show to Friends" button). Done and Cancel always sit side by side at the bottom of the screen (two 150-pixel buttons, 8 pixels apart), with or without extra buttons; vanilla's resource pack button keeps its vanilla position while the rows fit.
- Every feature that changes vanilla behavior has a switch in the configuration file, enabled by default. Automatic reconnecting is the exception: it is off by default, because it acts without the player and some servers forbid it. The edit, delete, and open-server-list bindings have no switch: unbinding them turns them off.
- Configuration mode, shown as the first button of the configuration screen:
  - Disabled: every feature is off. The server list, the pause menu, the disconnected screen, and server pings work like vanilla, join actions do not run, and the edit, delete, and open-server-list bindings do nothing. The shared area on the screen for adding and editing servers stays active, because other mods' buttons rely on it.
  - Custom: the mod's own settings apply.
  - OneConfig (default): the settings registered with OneConfig apply, and the mod's own settings are shown greyed out with the values OneConfig currently applies. Turning the mod off on its OneConfig card works like Disabled. This mode is only offered when OneConfig is installed. If the configuration file selects it but OneConfig is missing, the mod behaves as in Custom mode and keeps the saved mode until the player changes it. So by default OneConfig applies when it is installed and the custom settings apply when it is not.
- The configuration screen opens through the "Config" button in Forge's mod list (`ServerListGuiFactory`) or a key binding, which is unbound by default. It links to vanilla's Controls screen, where the key bindings are changed. OneConfig 0.2.2 has no link back to a mod's own screen.
- Every slider has a text box to its right (`ui.NumberInput`) that is always visible. The slider keeps its range and whole numbers; typed numbers are not limited to that range. `NumberRules` defines what each setting accepts: seconds take decimals and 0 (at once) but no negative number; a count takes whole numbers, where 0 means never and a negative number means without a limit. Text that is not accepted turns red and is not saved. OneConfig limits the text box next to its sliders to the slider's range, so its page uses `@Number` instead of `@Slider`.
- Settings are saved to the configuration file immediately when changed.
- Per-server settings are not in the configuration file: they are attached to vanilla's `ServerData` and saved in `servers.dat` under a `serverlist` tag, in the same format as urntt/serverlist, so they follow a server when it is renamed or moved. The Done button of the screen for adding and editing servers saves them and its Cancel discards them. The text of a join action can be a password: never write it to the log or show it outside of the editing screen.
- Out of scope: anything else that changes gameplay, and anything sent to a server that is not vanilla's status ping, vanilla's own join, or a join action the player set up.

### Compatibility

- Essential (mod id `essential`) has its own drag-and-drop for the server list. Before starting a drag, check whether Essential's handler exists on the screen (`essential$getDragHandlerOrNull()`, via reflection): if it does, let Essential handle the drag; if it does not, use this mod's. Never run both.
- Essential adds a "Show to Friends" button to `GuiScreenAddServer` at hard-coded positions. The shared area must place it like any other foreign button.
- Server Pinger Fixer and similar mods overlap with the ping features, and other reconnecting mods overlap with reconnecting and join actions. Each overlapping feature has a switch, so players can turn ours off.
- Read other mods' source code only for compatibility research. Never copy it.

### Localization

- All user-facing text, including key binding names, the key binding category, the search box hint, and the configuration screens, uses translation keys. `SettingKeys` and `AutomationKeys` hold most of them. Never hard-code display strings. Reuse vanilla translation keys where vanilla already has the exact text (for example `menu.multiplayer`, `options.controls`, `options.on`, and `options.off`).
- The keys and their English and Simplified Chinese texts follow urntt/serverlist's `en_us.json` and `zh_cn.json`, with the wording adapted where 1.8.9 differs.
- Provide translations in `assets/serverlist/lang/en_US.lang` and `zh_CN.lang` (the 1.8.9 `.lang` format), and keep both complete whenever a translation key is added or changed. A unit test checks that both hold exactly the keys the code uses.
- Do not use fullwidth opening parentheses in translations: vanilla 1.8.9 misreads the size of glyphs that start in the right half of their cell and draws the text after them far outside of the screen. A unit test checks every character against vanilla's glyph sizes.
- The one exception is the mod's page in OneConfig: OneConfig 0.2.2 shows the names and descriptions in its option annotations as they are, so they are English constants in `compat.oneconfig.OneConfigLabels`. Where a label repeats a text of the configuration screen, `OneConfigLabels.TRANSLATED` names its translation key, and a unit test checks that it equals the English translation.
- The description in `mcmod.info` is English only, because Forge does not translate mod metadata.

### Dependencies

- Required: Minecraft Forge only.
- Bundled: [Mixin](https://github.com/SpongePowered/Mixin) `0.7.11-SNAPSHOT`, approved by the user for this mod, the version Forge 1.8.9 mods bundle. Forge 1.8.9 does not ship Mixin, so the jar contains its runtime classes (without its annotation processor), and its manifest names Mixin's tweaker (`TweakClass`) and the mod's mixin config (`MixinConfigs`), with `FMLCorePluginContainsFMLMod` and `ForceLoadAsMod` so Forge still loads the jar as a mod. Mixin's own license travels with it as `META-INF/LICENSE_mixin.txt`. The refmap is written at build time by the annotation processor of the Mixin `0.8.5` release (`mixin_processor_version`, its `processor` jar), with Loom's legacy mixin annotation processor integration.
- Optional: [OneConfig](https://modrinth.com/mod/oneconfig), approved by the user, in its legacy 0.2.2 line, the only one released for Forge 1.8.9 (players install Polyfrost's OneConfig bootstrap jar, which downloads OneConfig when the game starts, or a mod that ships it). The build only compiles against its API jar from Polyfrost's Maven repository (`modCompileOnly`, without its dependencies); it is never bundled. OneConfig classes may only be referenced from the `com.urntt.serverlist.compat.oneconfig` package, which the mod enters only when `Loader.isModLoaded("oneconfig")`, so the mod loads and works normally without it. The rest of the mod reaches it only through `compat.OneConfigBridge`.
- Test-only: Polyfrost's launch wrapper (`oneconfig_wrapper_version`), loaded into the development client together with its `--tweakClass` only with `-PoneConfigRuntime=true`. It downloads OneConfig from Polyfrost when the game starts.
- Configuration is hand-written without a config library: a JSON file in Forge's config directory, serialized with the Gson bundled with Minecraft. The configuration screens use vanilla widgets. Do not use Forge's `Configuration` or `GuiConfig`.
- Code must work with the libraries bundled with Minecraft 1.8.9 (for example Guava 17 and Gson 2.2.4) and with the Java 8 language level.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds the mod, `src/test` the JUnit tests, and `src/gametest` a development-only test mod with its own mixins that only the `runClientGameTest` task loads. Forge finds a development mod's assets next to its classes, so the build puts resources into the classes directory.
- The icon is the same as urntt/serverlist's. Its source is `art/icon.svg`. `src/main/resources/assets/serverlist/icon.png` is rendered from it at 512 x 512 pixels with a transparent background; render it again whenever the SVG changes, and keep both identical to urntt/serverlist's.
- Mixins: Mixin 0.7 has no MixinExtras, so prefer `@Inject` and the `@Modify...` injectors, and avoid `@Redirect` and `@Overwrite`, which clash with other mods' mixins. The one `@Redirect`, in `OldServerPingerMixin`, is there because vanilla only resolves the address inside of the call. Injection points in Netty need `remap = false`. Prefix handler methods and added members with `serverlist$`. Use Forge's events where they exist (`ClientEventHandler`).
- Vanilla 1.8.9 only lets one key binding react to a key. `ServerListKeyBindings` therefore takes the bindings that only act inside the server list out of the game's own handling, so the right mouse button and Delete keep working for the bindings that use them while playing.
- `ServerSession` is the single place that knows the current server connection, whether automatic reconnecting started it, and how long the player has been online. A proxy that moves the player to another server makes the client join again, so anything that must happen once per connection is tied to the session.
- Vanilla closes a connection before it stores the disconnect reason, so the main thread sometimes shows a generic "Disconnected" instead. `NetworkManagerMixin` stores the reason first, because automatic reconnecting depends on it. It also names the reason when the server closes the connection without one, which vanilla loses.
- Vanilla 1.8.9 shows a failed connection attempt from the thread that connects, which can happen before the main thread has opened the connecting screen. That screen then stays open forever. `MinecraftMixin` shows such failures from the main thread instead.
- `SavedServers` finds the saved server for a connection that did not start from the list, so its settings also apply after Direct Connect and `--server`, as in current Minecraft versions.
- `SimulatedInput` presses the key bindings of vanilla and other mods directly (`KeyBinding.setKeyBindState` and `onTick`) and then sends Forge's input event once, because LWJGL offers no way to press a key in a way the game and other mods would see. In a menu the server opened, it calls the menu's `keyTyped`. It presses at the start of a tick and releases at the end of one, because vanilla handles key bindings in the middle. Vanilla looks at a few of its bindings (perspective, cinematic camera) only while the player presses a key, so presses that nobody handled are dropped at the end of the tick. `GuiScreenMixin` makes simulated Shift, Ctrl and Alt count, except in the player's own screens.
- The stored form of a join action in `servers.dat` is shared with urntt/serverlist, including the key names of current Minecraft versions joined with `+`. `KeyNames` maps them to LWJGL's codes, and `ServerAutomationTest` holds the exact form. Keep both mods able to read each other's settings.
- `PauseMenuButton` is added after other mods have changed the pause menu. If the "Open to LAN" button is gone or not as wide as in vanilla by then, another mod uses its row, and the button is left out; the key binding still opens the server list.
- `WorldSwitch` leaves a singleplayer world in a different order than vanilla's Disconnect button: vanilla can wait forever for the integrated server if it stops too quickly.
- The API is announced through `FMLInterModComms`, because Forge 1.8.9 has no entrypoints for other mods. The key and the format of the message are part of the API.
- `ui.WidgetListScreen` is the base of the mod's own screens, with rows of vanilla-style widgets in a scrolling list.
- OneConfig 0.2.2 reads its settings from the config's fields and has no list option: the reconnect keywords are one `String` field behind `@Text`, separated by commas. The toggle on the mod's card is OneConfig's own `enabled` field. OneConfig stores its file in each of its profiles (`OneConfig/profiles/<profile>/serverlist-oneconfig.json` in the game directory), apart from the mod's own `config/serverlist.json`. Its `@Number` boxes ignore the minus key, so a negative number is only reached with the box's down arrow, and they write numbers outside of their range to the field although they show them in red. `ServerListOneConfig` therefore replaces a negative delay with the default.

### Testing

- The JUnit tests in `src/test` cover what works without a running game: the configuration file (defaults, partial, damaged, and unreadable files), the configuration modes with a stand-in for OneConfig, the translations, the stored format of the per-server settings and damaged ones, which join actions are valid, the search, the keywords, the layout of the shared area, literal IP addresses, the pinger threads, the saved server of an address, the names of keys, and pause menus changed by other mods. `./gradlew build` runs them.
- The client game tests in `src/gametest` start Minecraft and check every feature through real mouse and keyboard input, in groups (`ServerListClientGameTest`): `config`, `serverList`, `search`, `serverInfo`, `multiplayer`, `reconnect`, `joinActions`, `joinInputs`, and `vanillaServer`. `-PgameTests=<groups>` runs only some of them. The groups do not depend on each other, so separate copies of the project can run them at the same time (on four cores, at most three: overloaded runs hit rare races in vanilla's connection code); two runs in the same copy would share the run directory.
- `VanillaServerGameTest` runs Mojang's own 1.8.9 server (`VanillaServer`) in a separate process, from the jar Loom downloads, for what depends on a real server: pinging, joining, kicks, a restart, and leaving. Extend it when such behavior changes.
- The other tests use doubles instead of real mods and networks: `TestServer` (a small server made of vanilla's packet classes, which answers pings, lets the player join, kicks the player, opens a menu, moves the player like a proxy, and can put ground under the player), `OldTestServer` (a server that does not understand 1.8.9's ping), `SlowServers` (servers whose pings hold a pinger thread, like a slow DNS lookup), `SlowNetworkThreads` (makes the next ping create the network threads of the pings slowly, like the first ping after the start), `ConnectionRecorder` (the addresses the client connects to), `TestServerInfoExtension` (a mod using the API), `ForeignButtons` (a mod placing buttons by hand, like Essential), and `FakeEssential` (Essential's drag handler).
- `SimulatedInput` puts events into LWJGL's own buffers, so the game handles them like real input. Vanilla's lists use the mouse position of the last drawn frame, so wait for a frame after moving the cursor (`ClientGameTestContext.moveCursor` does), and presses on the same server within 250 ms count as a double click.
- `ClientGameTestContext.setFocused` moves the window to the background, as far as the game knows, by setting a field of LWJGL's Linux display: LWJGL's classes are out of reach for mixins. The tests turn `pauseOnLostFocus` off at the start, so a test of the background has to turn it on.
- Widgets in the mod's lists update their text when they are drawn, so scroll a row into view (`TestSupport.showButton`) before reading it.
- `ClientGameTestContext.atSpeed` makes the client run more ticks per second, to shorten countdowns. Do not use it where the test compares times.
- Vanilla 1.8.9 can never show the answer to its ping for old versions, because it releases the request twice and closes the connection. The tests only check that this ping is sent.
- To check that the tests can fail, break one feature at a time (for example remove a mixin from `mixins.serverlist.json`), run its group, confirm the expected assertion fails, and restore the code.
- Run the client game tests with `./gradlew runClientGameTest`, which starts from a fresh run directory and fails if the game exits with a non-zero code. Run them twice: without extra mods, and with `-PoneConfigRuntime=true`, which also checks OneConfig mode and the "Open in OneConfig" button; CI does both.
- Keep both test suites passing and extend them when behavior changes. A successful build does not prove that the mixins have the intended effect; only the client game tests do.
- `README.md` describes how to run the tests, including on a headless machine.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project, runs the unit tests and the client game tests without extra mods and with OneConfig on every push and pull request, and uploads the jar and both sets of screenshots.
- Both workflows cache Gradle's dependencies through `actions/setup-java` and share that cache. The cache key covers the Gradle files and `gradle.properties` without `mod_version`, so a release build restores what the CI build of the same commit downloaded, and a release commit reuses the cache of the commit before it.
- Maintain `CHANGELOG.md` following [Keep a Changelog](https://keepachangelog.com/). Record every user-visible change under `Unreleased` in the same change that introduces it.
- `.github/workflows/release.yml` builds the mod and publishes a GitHub Release for the project version, with the jar attached and the matching `CHANGELOG.md` section as release notes. It runs when a tag `v<version>` (for example `v1.0.0+1.8.9`) is pushed, or when started manually on a branch, in which case it creates that tag on the branch's latest commit. It fails if a pushed tag does not match the project version, if the changelog has no section for the version, or if the release already exists.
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
