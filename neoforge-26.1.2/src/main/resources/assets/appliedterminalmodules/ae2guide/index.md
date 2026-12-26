---
navigation:
  title: Applied Terminal Modules
  icon: appliedterminalmodules:equipment_module
  position: 81
---

# Applied Terminal Modules

Applied Terminal Modules adds equipment, crafting, restocking, workstation and accessory panels to AE2 terminals through Myotus.

## Modules

<CategoryIndex category="applied terminal modules" />

## Ender chests

The [Ender Chest Module](ender_chest_module.md) follows the player using the terminal. For a modded chest, hold its matching card and **sneak and right-click** the chest before installation. Each card remembers one channel. The items stay in their original storage. Different cards work side by side.

## Install a module card

1. Craft the card for the panel you want. Each module page below includes its recipe.
2. Open a supported AE2 terminal, then open **Myotus's Terminal Upgrade Panel** using its terminal toolbar button or the configured key: <KeyBind id="key.myotus.toggle.upgrade_terminal_panel" />.
3. Place the card in an empty **Myotus terminal card slot**. If View Cell slots are also shown, use the card column, rather than the View Cell column.
4. The module panel appears while the card is installed. Different module types can be used together; only one card of each item type can be installed in a terminal.

Remove a card from its slot to close that panel. Equipment and accessories stay equipped. Each card retains its inputs, charging item or restock targets. Players using the same terminal share the items on its cards.

If the toolbar button is hidden, enable it in [Myotus's Terminal Settings](myotus:feature/terminal-settings.md), or use the configured panel key. If there is no room for a module panel, reduce the GUI scale or make room around the terminal.

## Move and reset panels

Myotus places panels in the space around the terminal. Click an exposed part of a panel to bring it to the front. Myotus settings control movement animations and edge snapping.

Drag a title bar to move a panel. Positions are saved on this client. **Position Reset** in Myotus settings clears saved positions, including those of uninstalled modules, and restores automatic placement.

## Open the guide

Hover over a module card in your inventory and hold **G**, GuideME's default guide key, to open that card's page in the AE2 guide. Your current guide key is <KeyBind id="key.guideme.guide" />. If you changed the key, check **Options → Controls → Key Binds → GuideME**. Minecraft's language setting selects the Korean pages when set to Korean, with English as the fallback.

You can also open this section directly with `/guidemec ae2:guide open appliedterminalmodules:index.md`. This client command does not require cheats. `/guidemec ae2:guide open` opens the AE2 guide at your previous page.
