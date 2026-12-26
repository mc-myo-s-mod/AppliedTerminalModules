<div style="text-align: center">
  <h1>Applied Terminal Modules</h1>
</div>

<p style="text-align: center">
  <img src="https://img.shields.io/badge/Forge-1.20.1-43536B?style=flat-square" alt="Forge 1.20.1">
  <img src="https://img.shields.io/badge/NeoForge-1.21.1%20%7C%2026.1.2-D65F25?style=flat-square" alt="NeoForge 1.21.1 and 26.1.2">
</p>

**Craft, repair gear and restock supplies without closing your ME terminal.** Applied Terminal Modules adds ten cards to Applied Energistics 2, plus optional cards for Curios and Accessories. Install a card to open a movable panel beside your terminal.

## Required mods

Install Applied Terminal Modules and these three dependencies on **both the client and server**. Choose matching builds for **Forge 1.20.1**, **NeoForge 1.21.1** or **NeoForge 26.1.2**.

- [Applied Energistics 2](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2) provides the terminal and ME network.
- [Myotus Lib](https://www.curseforge.com/minecraft/mc-mods/myotus-lib) provides the terminal card slots and panel controls.
- [GuideME](https://www.curseforge.com/minecraft/mc-mods/guideme) displays recipes and instructions inside the AE2 guide.

## Start with a second crafting grid

1. Combine an AE2 **Basic Card** with a **Crafting Table** in your inventory.
2. Open a compatible AE2 terminal. Click **Show Upgrade Terminal Panel** on its toolbar.
3. Insert the **Crafting Module** into the Myotus **card column**. If you also see View Cell slots, those are for storage filters.
4. Drag the panel by its title bar. Try crafting planks in the new grid while leaving a recipe in your ME Crafting Terminal.

You can use several different modules together, one of each type per terminal. Hold **G** over any card for its recipe or open **Applied Terminal Modules** in the AE2 guide. The guide includes English and Korean.

## What can you install?

- **Crafting** gives you a separate 3×3 grid.
- **Equipment** lets you swap armor and your offhand item.
- **Charging** uses ME power to charge compatible AE2 and FE tools.
- **Restock** saves up to nine item targets. Set a goal of 64 torches, carry 17 and press **Restock** to withdraw up to 47 from storage. It only runs on demand.
- **Stonecutting** lets you select a cut before taking the result.
- **Smithing** lets you trim armor and upgrade gear with smithing templates.
- **Anvil** lets you repair, combine and rename items for the usual level cost.
- **Grindstone** repairs tools and removes enchantments while keeping curses.
- **Loom** lets you choose a banner pattern and apply dye.
- **Cartography** lets you expand, copy or lock maps.

### Optional equipment mods

The **Curios Module** works with Curios on all three versions. The **Accessories Module** works with Accessories on NeoForge 1.21.1. Both panels use the slots your mods already provide.

If you use the Accessories Curios compatibility layer, install the Accessories Module for those slots. The Curios Module is disabled in that configuration.

## JEI, EMI and PF-EMI

Recipe viewers are optional. Install a **Crafting**, **Stonecutting** or **Smithing** card and keep its panel visible.

- **Alt + click** the recipe’s **+** or **Fill** button to send ingredients to the matching module.
- **Shift + Alt + click** to fill as many sets as your stock and input slots allow.
- Take the output from the panel to finish crafting. You can change the transfer modifier in Myotus settings.

For a 3×3 recipe in an ME Crafting Terminal with both grids visible, the destination of a regular click depends on your setup.

- **Forge 1.20.1** — JEI and EMI fill the AE2 grid.
- **NeoForge 1.21.1** — JEI fills the Crafting Module. EMI fills the AE2 grid.
- **NeoForge 26.1.2** — JEI fills the AE2 grid. PF-EMI fills the Crafting Module.

## Multiplayer and saved items

**Players using the same terminal share the items on its installed cards.** When you remove a card, the ingredients, charging tool or restock targets stay on that card. Reinstall it to pick up where you left off. Equipped armor, offhand items and accessories stay on the player.

Myotus saves panel positions on your client. Choose **Reset Positions** in Myotus settings to restore automatic placement. If a panel cannot fit, lower the GUI scale or make the window larger.

[Source code](https://github.com/mc-myo-s-mod/AppliedTerminalModules)
