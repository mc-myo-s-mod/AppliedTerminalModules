---
navigation:
  parent: index.md
  title: Cartography Module
  icon: appliedterminalmodules:cartography_module
  position: 120
categories:
  - applied terminal modules
item_ids:
  - appliedterminalmodules:cartography_module
---

# Cartography Module

<ItemImage id="appliedterminalmodules:cartography_module" scale={3} />

Install this card in a [terminal card slot](index.md) to use the vanilla cartography table from the terminal.

## Edit maps

Use the map preview and the input slots to zoom out a map, clone a map, or lock a map with a glass pane. Available operations and consumed items follow vanilla cartography table rules. Take the output to complete the operation. Unused inputs stay on the card when you close the terminal or remove the card. Reinstall it to continue.

Put a filled map in the first slot. Add paper to expand its coverage, an empty map to make a copy, or a glass pane to lock it. Locked maps cannot be expanded, and maps at the maximum scale cannot be expanded further.

JEI/EMI recipe transfer is not available for map operations because the cartography table uses vanilla interactions rather than ordinary server recipes. Configure the inputs directly in the module.

## Recipe

The shapeless recipe uses an AE2 Basic Card and a Cartography Table.

<Recipe id="appliedterminalmodules:cartography_module" />
