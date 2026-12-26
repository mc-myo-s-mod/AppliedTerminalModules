<h1 align="center">Applied Terminal Modules</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Forge-1.20.1-43536B?style=flat-square" alt="Forge 1.20.1">
  <img src="https://img.shields.io/badge/NeoForge-1.21.1%20%7C%2026.1.2-D65F25?style=flat-square" alt="NeoForge 1.21.1 and 26.1.2">
</p>

<p align="center">
  <a href="readme/README.ko.md">한국어</a> ·
  <a href="#module-recipes">Module recipes</a> ·
  <a href="#ender-chest-cards">Ender chest cards</a> ·
  <a href="#jei--emi--pf-emi">Recipe transfers</a> ·
  <a href="#building-from-source">Build instructions</a>
</p>

**Applied Terminal Modules** adds movable workstations, equipment slots, supply tools and ender chest access to Applied Energistics 2 terminals. Each card opens a compact panel beside your terminal. The current source includes 16 module types across its supported versions and optional integrations.

Missing a few planks halfway through a recipe? Leave the ingredients in the ME Crafting Terminal, turn logs into planks in the **Crafting Module**, then finish the original recipe.

![An ME Crafting Terminal with twelve module panels arranged on both sides](readme/applied_terminal_modules_ingame.png)

*Earlier NeoForge 1.21.1 screenshot showing 12 panels, including Curios and Accessories. The server’s Myotus settings determine how many cards fit in a terminal.*

## Getting started

Install Applied Terminal Modules, [Applied Energistics 2](https://modrinth.com/mod/ae2), [Myotus Lib](https://modrinth.com/mod/myotus-lib) and [GuideME](https://modrinth.com/mod/guideme) on the client and server. Match the Minecraft version and loader on both sides. Use the regular Myotus mod JAR with terminal module support.

1. Combine an AE2 **Basic Card** and a **Crafting Table** in any crafting grid.
2. Open an AE2 terminal and click **Show Upgrade Terminal Panel** on the toolbar. If the button is hidden, enable it in Myotus settings or bind **Toggle Upgrade Terminal Panel**.
3. Insert the **Crafting Module** in the Myotus **card column**. If you also see View Cell slots, those are for storage filters.
4. Drag the panel by its title bar to snap it into place. Add a different card to open another panel. Each terminal accepts one of each type.

Hold **G** over a module card to open its recipe and instructions. The **Applied Terminal Modules** category in the AE2 guide covers every card in English and Korean. You can also open the index with `/guidemec ae2:guide open appliedterminalmodules:index.md`.

## Module recipes

The recipes below are shapeless. Combine the listed AE2 card with one of each additional ingredient. See [Ender chest cards](#ender-chest-cards) for their recipes.

| Module | AE2 card | Additional ingredients | What it does |
| --- | --- | --- | --- |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/crafting_module.png) **Crafting** | Basic | Crafting Table | Use a second 3×3 grid without clearing the terminal’s recipe. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/stonecutting_module.png) **Stonecutting** | Basic | Stonecutter | Pick a cut and preview the result before taking it. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/smithing_module.png) **Smithing** | Basic | Smithing Table | Apply armor trims or upgrade diamond gear. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/anvil_module.png) **Anvil** | Basic | Anvil | Rename, repair or combine items for the usual level cost. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/grindstone_module.png) **Grindstone** | Basic | Grindstone | Repair tools or remove enchantments. Curses stay on the item. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/loom_module.png) **Loom** | Basic | Loom | Choose a pattern for a banner and apply dye. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/cartography_module.png) **Cartography** | Basic | Cartography Table | Expand, copy or lock a map. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/equipment_module.png) **Equipment** | Basic | Iron Chestplate + Shield + Logic Processor | Swap armor and your offhand item. Normal equipment restrictions apply. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/charging_module.png) **Charging** | Advanced | Charger + Engineering Processor | Charge an AE2 or Forge Energy (FE) tool with ME network power. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/restock_module.png) **Restock** | Advanced | Hopper + Calculation Processor | Set up to nine targets and refill your inventory and hotbar on demand. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/curios_module.png) **Curios** | Advanced | Ender Pearl + Logic Processor | Access your existing Curios slots on all three versions. |
| ![](common/src/main/resources/assets/appliedterminalmodules/textures/item/accessories_module.png) **Accessories** | Advanced | Ender Pearl + Calculation Processor | Access your existing Accessories slots on NeoForge 1.21.1. |

**Restock example.** Set a target of 64 torches. If you have 17 in your inventory and hotbar, pressing **Restock** takes up to 47 from ME storage. It only runs when you press the button and uses available stock. Locked slots count toward the target and stay untouched.

**Optional equipment mods.** The Curios and Accessories recipes require their corresponding mods. On NeoForge 1.21.1, native Curios and Accessories slots can appear in separate panels. With the Accessories Curios compatibility layer, use the Accessories Module for both. The Curios Module is disabled in that setup.

## Ender chest cards

![Four linked chest panels beside a crafting terminal, with color codes and DimStorage channel 37](readme/ender_chest_modules.png)

Craft the **Ender Chest Module** with an AE2 **Advanced Card** and a vanilla **Ender Chest**. For a modded chest, combine a fresh Ender Chest Module with the matching AE2 processor. These recipes are shapeless. Each upgrade requires its corresponding mod.

| Card | Recipe | Forge 1.20.1 | NeoForge 1.21.1 | NeoForge 26.1.2 |
| --- | --- | --- | --- | --- |
| Ender Chest | Advanced Card + Ender Chest | Yes | Yes | Yes |
| EnderChests | Ender Chest Module + Logic Processor | Yes | Yes | — |
| Ender Storage | Ender Chest Module + Calculation Processor | Yes | Yes | Yes |
| DimStorage | Ender Chest Module + Engineering Processor | Yes | Yes | Yes |

These are the support targets in this checkout. On Minecraft 26.1.2, the Ender Storage integration requires **Ender Storage 2.15.0.197 or later**. Ender Storage 2.15 and CodeChickenLib 4.8 require **NeoForge 26.1.2.114 or later**.

- **Vanilla.** Insert the card directly into a Myotus terminal card slot. Each player sees their own 27 Ender Chest slots, even on a shared terminal. Click to move items or Shift-click a stack into your inventory.
- **Modded chests.** Configure the chest’s channel and access first. Hold the matching card and **sneak + right-click** the chest, then install the card. Check the three colors in the panel header for EnderChests or Ender Storage, or the channel number for DimStorage. Click slots to deposit or withdraw items and scroll to see more rows.
- **Channel access.** Public channels are shared when allowed by the storage mod. Private channels are owner-only. EnderChests team channels require current membership in the linked team and must be enabled in EnderChests.
- **Changing channels.** The card remembers one channel. If you change the chest settings, remove the card and bind it again to use the new channel. Items stay in their original storage when you remove the card. If the channel changes while you have the terminal open, reopen it. This prevents a pending click from reaching the new chest.
- **Taking items.** Click a chest slot or Shift-click to move its stack to your inventory. Double-click collection skips remote chests, including hidden rows.

## Moving panels and removing cards

- Click an exposed part of an overlapping panel to bring it forward. Scroll through long equipment lists with the mouse wheel or scrollbar.
- Chest panels fit nine, six or four columns beside the terminal. The four-column view shows two rows at a time. Hover over a short title for the full name or the channel indicator for the exact address. Use the mouse wheel or scrollbar to reach other rows.
- Myotus saves positions on your client. Choose **Reset Positions** in Myotus settings to restore automatic placement. If a panel cannot fit, lower the GUI scale or enlarge the window.
- Remove a card to close its panel. Workstation inputs, the tool in the charger and restock targets travel with their cards. Reinstall the same card to resume.
- **Players using the same terminal share workstation inputs and charging tools on its installed cards.** Armor, offhand items, accessories and vanilla Ender Chest contents belong to each player. Modded chest access follows the linked channel’s permissions.

## JEI / EMI / PF-EMI

Recipe viewers are optional. To fill a **Crafting**, **Stonecutting** or **Smithing** panel, install its card, keep the panel visible and **Alt + click** the viewer’s **+** or **Fill** button. You can change the modifier in Myotus settings.

For a 3×3 recipe in an **ME Crafting Terminal** with the Crafting Module visible, the destination depends on the viewer.

| Minecraft | Viewer | Click | Alt + click |
| --- | --- | --- | --- |
| 1.20.1 | JEI or EMI | AE2 grid | Crafting Module |
| 1.21.1 | JEI | Crafting Module | Crafting Module |
| 1.21.1 | EMI | AE2 grid | Crafting Module |
| 26.1.2 | JEI | AE2 grid | Crafting Module |
| 26.1.2 | PF-EMI | Crafting Module | Crafting Module |

In **United Terminal on 1.21.1 with JEI**, a regular click fills the United crafting grid. Install the matching card in this terminal and **Alt + click** to fill the Crafting, Stonecutting or Smithing Module. For stonecutting and smithing, hold the Myotus transfer key to activate **+**.

The stonecutting and smithing buttons in United Terminal require a Myotus build that includes generic module transfer support (commit `14e6544`). The original Myotus 19.2.0 release does not include it.

- **Alt + click** requests one set. If ingredients are missing, the module can still receive the available ones.
- **Shift + Alt + click** fills as many sets as stock and input stack limits allow. Use **Shift + click** when the viewer already targets the module.
- Matching ingredients stay in place. The module checks ME storage first, then your inventory and hotbar. It skips locked slots and leaves an incompatible item in place if there is nowhere to return it.
- Where the viewer has no other destination, a regular click can fill a Stonecutting or Smithing Module. Stonecutting also selects the requested output. EMI on 1.20.1 and 1.21.1 can show direct module buttons with `show-recipe-decorators`.

**Take the result from the panel to finish.** A transfer only loads ingredients. Shift-clicking the Crafting Module output crafts one batch if the entire result fits in your inventory.

**Forge 1.20.1 troubleshooting.** If the stonecutting or loom choices disappear after returning from a recipe viewer, close and reopen the terminal. The inputs stay on the card. See the [verification notes](VERIFICATION.md) for the tested cases.

## Building from source

Enable each chest mod independently in development runs with the Gradle flags `-Penable_ender_storage=true`, `-Penable_dim_storage=true`, `-Penable_ender_chests=true`. All three are off by default. Enabling Ender Storage on 26.1.2 selects NeoForge `26.1.2.114` for development.

The versions below are the build inputs for this checkout. The linked properties files contain the loader and integration versions.

| Minecraft | Loader | Java | AE2 | Myotus | GuideME |
| --- | --- | --- | --- | --- | --- |
| [1.20.1](forge-1.20.1/gradle.properties) | Forge | 17 | 15.4.10 | `15.2.0` | 20.1.15 |
| [1.21.1](neoforge-1.21.1/gradle.properties) | NeoForge | 21 | 19.2.17 | `19.2.0` | 21.1.16 |
| [26.1.2](neoforge-26.1.2/gradle.properties) | NeoForge | 25 | 26.1.10-beta | `26.1.0` | 26.1.12-beta |

Gradle resolves `me.myogoo:myotus` from Maven Central for each loader.

From the Applied Terminal Modules root, build `common`, Forge 1.20.1 and NeoForge 1.21.1 with the root Gradle 8 wrapper. For NeoForge 26.1.2, use the separate Gradle 9 wrapper and JDK 25.

```bat
cmd.exe /c "gradlew.bat build --console=plain"
cmd.exe /c "cd neoforge-26.1.2 && gradlew.bat build --no-configuration-cache --console=plain"
```

Each loader writes its JARs to its own `build/libs/` directory. See the [Korean development notes](readme/README.ko.md#개발) for project layout, data generation, GameTests and client launch options.

[License](LICENSE) · [Modrinth description](readme/modrinth-readme.md) · [CurseForge description](readme/curseforge-readme.md)
