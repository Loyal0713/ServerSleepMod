# Server Sleep Mod

A minimal Minecraft Fabric mod for controlling night skipping based on player sleep percentage.

## Requirements

- Minecraft 1.19.x
- Fabric Loader
- Fabric API
- Java 17+

## Installation

1. Place the mod jar in your server's `mods` folder.
2. Ensure Fabric Loader and Fabric API are installed for your server version.

## Configuration

- The mod uses a config file: `config/serversleepmod.cfg`
- Format: `sleepPercentage=[int]` (e.g., `sleepPercentage=50`)

## Commands (OP only)

- `/serversleep` — Show current sleep percentage.
- `/serversleep percent [0-100]` — Set required sleep percentage and save to config.
- `/serversleep reloadConfig` — Reload config file and update sleep percentage (generates config file if non-existant)

## Features

- Skips night when required percentage of players are sleeping (0 = one player required) (does NOT reset day count).
- Resets phantom timer for sleeping players.
- Clears weather after night skip.
- Respects daylight and weather cycle game rules.

## License

See `LICENSE` file (MIT).
