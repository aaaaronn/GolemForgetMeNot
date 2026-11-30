![Golem Forget Me Not icon](src/main/resources/assets/golemforgetmenot/icon.png)

# Golem Forget Me Not


Copper golem QOL Mod allowing them to sort items into matching chests first, remember more chests when searching, and reach chests higher off the ground.

[Download on Modrinth](https://modrinth.com/mod/golem-forget-me-not)

## Features

- **Matching chests first.** A golem carrying an item chooses the closest available chest that already contains that item and has room for more. If no matching chest has room, it chooses the closest empty chest.
  - This nullifies `visitsUntilCooldown`, because it skips the entire searching phase.
- **Fill partial stacks first.** Golems top up compatible stacks before using empty slots.
- **Remember more chests.** Golems can remember up to 24 visited chests before taking a break and clearing their chest memory. (Vanilla remembers 10)
  - Does nothing with `prioritizeMatchingChests` enabled
- **Reach higher chests.** The default vertical reach is increased from 2 to 3 blocks.

## Configuration

Config is stored in `config/golem_forget_me_not.json`.
Install both Mod Menu and Cloth Config API to edit the settings in-game.<br>
`NOTE: On a dedicated server config can only be modified through the json`

| Setting | Default | Effect |
| --- | --- | --- |
| `prioritizeMatchingChests` | `true` | Set to `false` to restore the original chest searching behavior. |
| `completeStacks` | `true` | Fill compatible partial stacks before using empty slots. |
| `visitsUntilCooldown` | `24` | Maximum number of visited chests the golem remembers before cooldown. |
| `heightReach` | `3` | Vertical reach in blocks, configurable from 2 to 4. |
