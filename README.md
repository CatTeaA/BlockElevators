# BlockElevators

A modern, lightweight, and customizable elevator plugin for Minecraft

Create elevators by stacking blocks vertically. Jump to travel up and sneak to travel down. No commands, signs, or redstone required!

## Features

- **Folia support** – Fully compatible with Folia servers.
- **Future-ready** – Designed with compatibility across future Minecraft versions in mind.
- **Simple to use** – Jump to go up and sneak to go down.
- **Customizable blocks** – Choose which blocks can be used as elevators.
- **Flexible distance settings** – Configure minimum and maximum distances for each elevator block.
- **Custom sounds** – Set different sounds, volumes, and pitches for upward and downward travel.
- **Cooldown** – Configure a cooldown between elevator uses.
- **World control** – Disable elevators in specific worlds.
- **Lightweight** – Designed to keep overhead low.
- **Easy configuration** – Customize everything through YAML configuration files.

## Requirements

- Minecraft 1.20+
- Paper or Folia (and compatible forks)

## Installation

1. Download the latest BlockElevators release.
2. Place the `.jar` file into your server's `plugins` folder.
3. Restart your server.
4. Edit `plugins/BlockElevators/config.yml` to customize the plugin.

## How to Use

1. Place two or more elevator blocks vertically aligned.
2. Stand on an elevator block.
3. Jump to travel to an elevator above.
4. Sneak to travel to an elevator below.

## Configuration

### config.yml

```yaml
# Cooldown duration in seconds (Default: 0)
Cooldown: 0

# Worlds where elevators are disabled. Empty to allow all worlds.
Disabled-Worlds: []

# Elevator blocks
Elevators:
  # https://jd.papermc.io/paper/org/bukkit/Sound.html
  # Sound format: [sound, volume, pitch]
  # Default: [ENTITY_IRON_GOLEM_ATTACK, 2, 0]
  # min-distance cannot be less than 2.
  IRON_BLOCK:
    enabled: true
    min-distance: 2
    max-distance: 16
    up-sound: [ENTITY_IRON_GOLEM_ATTACK, 2, 0]
    down-sound: [ENTITY_IRON_GOLEM_ATTACK, 2, 0]
  DIAMOND_BLOCK:
    enabled: true
    min-distance: 2
    max-distance: 32
    up-sound: [ENTITY_IRON_GOLEM_ATTACK, 2, 0]
    down-sound: [ENTITY_IRON_GOLEM_ATTACK, 2, 0]
  NETHERITE_BLOCK:
    enabled: true
    min-distance: 2
    max-distance: 64
    up-sound: [ENTITY_IRON_GOLEM_ATTACK, 2, 0]
    down-sound: [ENTITY_IRON_GOLEM_ATTACK, 2, 0]
```

### lang.yml

Customize plugin messages and the message prefix using MiniMessage formatting.

## Commands

| Command | Description |
| --- | --- |
| `/blockelevators reload` | Reload plugin configuration and messages |

## Permissions

| Permission | Description |
| --- | --- |
| `blockelevators.use` | Allows players to use elevators (default: true) |
| `blockelevators.reload` | Allows reloading BlockElevators configuration |

## Support

Found a bug or have a suggestion?

- [Report an Issue](https://github.com/CatTeaA/BlockElevators/issues)
- [Source Code](https://github.com/CatTeaA/BlockElevators)
