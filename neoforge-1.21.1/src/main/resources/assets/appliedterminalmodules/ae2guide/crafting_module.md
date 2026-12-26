---
navigation:
  parent: index.md
  title: Crafting Module
  icon: appliedterminalmodules:crafting_module
  position: 20
categories:
  - applied terminal modules
item_ids:
  - appliedterminalmodules:crafting_module
---

# Crafting Module

<ItemImage id="appliedterminalmodules:crafting_module" scale={3} />

Install this card in a [Myotus terminal card slot](index.md) to add a **3×3 crafting grid and a result slot** alongside the terminal.

## Crafting

Place ingredients in the grid, then take the result to craft. Ordinary clicks and Shift-click on the result use the terminal's menu slots. The server checks the recipe and consumes the ingredients when the result is taken.

Results are taken as a complete recipe batch. Shift-click crafts one batch only if the entire result fits in your inventory. To drop a multi-item result, use Ctrl+Q; ordinary Q cannot split a batch.

## JEI and EMI recipe transfer

Open a **shaped or shapeless recipe that fits in a 3×3 grid** and press **+ / Fill**. On an AE2 Crafting Terminal, a regular click in JEI fills the module, and a regular click in EMI fills the built-in crafting grid. On supported terminals without a built-in transfer target for the recipe, a regular click fills the module.

Press **Alt + the transfer button** to target the installed, visible Crafting Module. You can change the modifier in Myotus settings.

When EMI’s `show-recipe-decorators` option is enabled, the **crafting card +** button above the standard recipe arrow targets the module directly.

A regular module transfer fills **one recipe set**, using whatever ingredients are available. Hold **Shift** when pressing the transfer button to fill as many sets as the available stock and input slot limits allow. Use **Shift + Alt + the transfer button** to fill the module when the regular button would use the terminal's built-in transfer.

Ingredients come from **ME storage first**, then your **main inventory and hotbar**. Player inventory slots locked for the open terminal are excluded. Items already in the correct grid slots are retained. Items blocking the recipe are returned to ME storage first, then your inventory. If there is no capacity to return them, they stay in the grid.

Take the result from the module to complete the craft. Transfer does not request autocrafting for missing ingredients or continually refill the grid.

## Removing the card or closing the terminal

The Crafting Module card stores the ingredients. Other players using the same terminal can see and use those ingredients.

Unused ingredients stay on the card when you close the terminal or remove the card. The preview becomes a crafted item only when you take the result.

## Recipe

The shapeless recipe uses an AE2 Basic Card and a Crafting Table.

<Recipe id="appliedterminalmodules:crafting_module" />
