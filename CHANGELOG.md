# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+1.8.9`.

## [Unreleased]

## [1.1.0+1.8.9] - 2027-01-01

### Added

- A text box next to every slider, for the delay and the number of attempts of automatic reconnecting and for the wait of a join action. It also takes numbers outside of the slider's range, and decimals for seconds. A delay of 0 reconnects at once, 0 attempts never reconnect automatically, and a negative number of attempts never gives up. In OneConfig, the two reconnect numbers are number boxes instead of sliders.
- A join action that presses a key or mouse button, also together with Shift, Ctrl or Alt. It can press once, hold for some time, or hold until you leave the server, and works while the game is in the background.
- A choice of how the join action for menu slots clicks: left, right, Shift + left or Shift + right.
- Escape stops automatic reconnecting, on the disconnected screen and while an attempt is connecting.

### Changed

- On the Auto-Reconnect & Join Actions screen, the wait of an action has a line of its own.
- Settings saved by earlier versions still work, but going back to an earlier version can lose settings: it ignores a server's settings if they contain the new kind of join action or a wait above 60 seconds, and the whole configuration file if the reconnect delay has decimals.

### Fixed

- Automatic reconnecting also works when the server closes the connection without a reason, for example because it crashed. The screen now shows "End of stream" instead of "Disconnected", which matches a default keyword.
- The game no longer stays on the "Connecting to the server..." screen when an attempt fails at once, for example because a server on the same computer is down. Automatic reconnecting stopped there.
- The join action for menu slots no longer takes the creative inventory for a menu from the server.

## [1.0.0+1.8.9] - 2027-01-01

### Added

- Bring [serverlist](https://github.com/urntt/serverlist) to Minecraft 1.8.9 with Forge. The features match serverlist `1.2.0+26.4.1` for Fabric.
- Reorder saved servers by dragging them in the server list. The new order is saved immediately.
- Add rebindable shortcuts to edit a server (right mouse button by default) and to delete it (<kbd>Delete</kbd> by default). They only act inside the server list and never conflict with in-game key bindings.
- Add a search box that filters saved servers by name or address, with <kbd>Ctrl</kbd>+<kbd>F</kbd> to jump to it. Servers cannot be reordered while a search is active.
- Add a Multiplayer button to the pause menu, next to Open to LAN, which becomes half as wide, and a key binding (unbound by default) that open the server list while playing. Joining a server from there leaves the current world or server first.
- Ping up to 32 servers at once instead of five, skip reverse DNS lookups for servers entered as IP addresses, and show each server's latency in milliseconds. Servers no longer look offline until a refresh when they are pinged while the first ping after starting the game sets up the network threads.
- Add a Reconnect button to the screen shown after losing the connection to a server, and automatic reconnecting with a countdown, editable keywords, and a limit of attempts. Automatic reconnecting is off by default and can be set for each server. Both also work after Direct Connect and the `--server` launch argument.
- Add join actions, which run after joining a server: send a command or chat message, use a hotbar item, or click a slot in a menu.
- Place Done and Cancel side by side on the screen for adding and editing servers, and arrange the buttons that other mods add there, with an API for other mods.
- Add a configuration screen, which opens from Forge's mod list or with a key binding (unbound by default), with configuration modes (**Disabled**, **Custom**, and **OneConfig**) and a switch for every feature.
- Add optional [OneConfig](https://modrinth.com/mod/oneconfig) support for OneConfig 0.2.2, the version for Forge 1.8.9. OneConfig mode is the default and applies when OneConfig is installed. OneConfig shows the mod's page in English and the reconnect keywords as one text, separated by commas.
- Add English and Simplified Chinese translations.
