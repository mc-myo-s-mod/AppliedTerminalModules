---
navigation:
  parent: index.md
  title: Restock Module
  icon: appliedterminalmodules:restock_module
  position: 100
categories:
  - applied terminal modules
item_ids:
  - appliedterminalmodules:restock_module
---

# Restock Module

<ItemImage id="appliedterminalmodules:restock_module" scale={3} />

Install this card in a [terminal card slot](index.md). Its nine ghost slots store item templates and target totals on the card itself.

## Set targets

With an item on your cursor, left-click a ghost slot to copy its item and components as a template; the carried item is not consumed. With an empty cursor, left-click a configured slot to select it. Right-click a slot to clear it. Use the **+ / −** buttons or the mouse wheel to change its target. Changes are 1 at a time, or 64 while holding Shift. A new target defaults to the cursor stack's count and can be set from 1 to 2,304.

Targets match exact item components. If multiple slots target the same exact item, the highest target applies; their quantities are not added together. Current counts include matching items already in your main inventory and hotbar, even in locked slots. The module never changes locked slots.

Restock cards cannot be used as templates, to avoid storing nested copies of their configuration.

## Restock

Press **Restock** to take only the amount needed from ME storage and place it into available space in your main inventory and hotbar. It respects the terminal's connection, network power, storage permissions and view filter. It stops when the target is met, no matching stock remains, or no inventory space is available. Excess items are never extracted, and this does not request autocrafting or run in the background.

## Recipe

The shapeless recipe uses an AE2 Advanced Card, a Hopper and an AE2 Calculation Processor.

<Recipe id="appliedterminalmodules:restock_module" />
