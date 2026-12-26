package me.myogoo.appliedterminalmodules.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import appeng.menu.me.common.MEStorageMenu;
import com.mojang.logging.LogUtils;
import me.myogoo.appliedterminalmodules.client.ModulePanelStyle;
import me.myogoo.appliedterminalmodules.compat.recipeviewer.CraftingModuleTransfer;
import me.myogoo.appliedterminalmodules.compat.recipeviewer.ModuleRecipeTransfer;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.verification.JeiSmoke;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.client.ITerminalModuleRecipeTransfer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;

/** Preview contracts only. Actual viewer input, routing and server transfers need a connected terminal. */
public final class ViewerSmoke {
    private record Target(String name, Item card, int slots, RecipeHolder<?> recipe,
            ITerminalModuleRecipeTransfer callback) {}

    private final boolean jei;
    private final boolean emi;

    private ViewerSmoke(boolean jei, boolean emi) {
        this.jei = jei;
        this.emi = emi;
    }

    public static boolean check() {
        // EMI's JEMI bridge skips JEI callbacks for mods that already provide a native EMI plugin.
        boolean emi = ModList.get().isLoaded("emi");
        boolean jei = ModList.get().isLoaded("jei") && !emi;
        if (jei && !JeiSmoke.ready() || emi && !EmiChecks.ready()) return false;
        new ViewerSmoke(jei, emi).run(Minecraft.getInstance());
        return true;
    }

    private void run(Minecraft client) {
        var player = client.player;
        var previousMenu = player.containerMenu;
        var previousScreen = client.screen;
        int previousScale = client.options.guiScale().get();
        var inventory = player.getInventory();
        List<ItemStack> previousStacks = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) previousStacks.add(inventory.getItem(i).copy());
        try {
            client.options.guiScale().set(1);
            client.resizeDisplay();
            var menu = new MEStorageMenu(MEStorageMenu.TYPE, 70, inventory, new TestTerminals.TestHost(player));
            menu.addSlotListener(new ContainerListener() {
                @Override public void slotChanged(AbstractContainerMenu container, int slot, ItemStack stack) {}
                @Override public void dataChanged(AbstractContainerMenu container, int id, int value) {}
            });
            player.containerMenu = menu;
            var crafting = new Target("crafting", ModItems.CRAFTING_MODULE.get(), 10, recipe("crafting_table"),
                    ModuleRecipeTransfer.crafting());
            var stone = workstation("stonecutting", WorkstationKind.STONECUTTING, "stone_slab_from_stone_stonecutting");
            var smith = workstation("smithing", WorkstationKind.SMITHING, "netherite_sword_smithing");
            for (var target : List.of(crafting, stone, smith)) {
                for (int i = 0; i < inventory.getContainerSize(); i++) inventory.setItem(i, ItemStack.EMPTY);
                TestTerminals.cardSlots(menu).getFirst().set(ItemStack.EMPTY);
                var screen = PanelSmokeScreen.open(menu, "Module transfer verification");
                require(screen.panelCount() == 0, "Absent card created a panel");
                preflight(screen, target, false, -1, false);

                TestTerminals.install(menu, target.card());
                screen.renderNow();
                var panel = screen.panel(target.card());
                var slots = MyotusAPI.terminalModules().slots(menu, target.card());
                require(screen.panelCount() == 1 && slots.size() == target.slots()
                                && slots.stream().allMatch(slot -> slot.isActive() && panel.ownsSlot(slot)
                                        && PanelSmokeLayout.slotCenter(slot).isIn(panel.getBounds())),
                        "Incorrect native slot layout for " + target.name());
                preflight(screen, target, false, -1, false);

                if (target == crafting) {
                    inventory.setItem(0, new ItemStack(Items.OAK_PLANKS, 3));
                    preflight(screen, target, true, 1, false);
                    inventory.setItem(0, new ItemStack(Items.OAK_PLANKS, 4));
                } else if (target == smith) {
                    inventory.setItem(0, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 2));
                    inventory.setItem(1, new ItemStack(Items.DIAMOND_SWORD));
                    preflight(screen, target, true, 1, false);
                    require(CraftingModuleTransfer.check(menu, target.recipe()).missingSlots().equals(Set.of(2)),
                            "Smithing preflight lost template/base/addition order");
                    inventory.setItem(2, new ItemStack(Items.NETHERITE_INGOT, 3));
                } else {
                    inventory.setItem(0, new ItemStack(Items.STONE, 4));
                }
                preflight(screen, target, true, 0, false);
                var title = PanelSmokeLayout.title(panel.getBounds(), ModulePanelStyle.load(target.name()));
                int x = screen.getGuiLeft() + title.getX(), y = screen.getGuiTop() + title.getY();
                require(screen.mouseClicked(x, y, 1), "Panel title click was ignored for " + target.name());
                screen.mouseReleased(x, y, 1);
                preflight(screen, target, true, 0, true);
                for (var other : List.of(crafting, stone, smith)) {
                    if (other == target) continue;
                    require(!target.callback().supports(menu, other.recipe()),
                            target.name() + " callback accepted " + other.name());
                    preflight(screen, other, false, -1, false);
                }
                screen.constrainViewport(target.card());
                preflight(screen, target, false, -1, false);
                require(slots.stream().noneMatch(Slot::hasItem), target.name() + " preflight populated native slots");
            }
            LogUtils.getLogger().info("ATM WORKSTATION VIEWER PREFLIGHT PASS: stonecutting/smithing callbacks, partial smithing order, wrong card, hidden panel and unchanged slots");
            LogUtils.getLogger().info("ATM VIEWER PREFLIGHT PASS: crafting/workstation callbacks, absent/empty/partial/complete inputs, unchanged inventories; registered JEI previews={}, direct ATM EMI handler={}, simulation only", jei, emi);
        } finally {
            player.containerMenu = previousMenu;
            for (int i = 0; i < previousStacks.size(); i++) inventory.setItem(i, previousStacks.get(i));
            client.setScreen(previousScreen);
            client.options.guiScale().set(previousScale);
            client.resizeDisplay();
        }
    }

    private static Target workstation(String name, WorkstationKind kind, String id) {
        return new Target(name, kind.card(), kind.inputCount() + 1, recipe(id), ModuleRecipeTransfer.workstation(kind));
    }

    private static RecipeHolder<?> recipe(String id) {
        return Minecraft.getInstance().level.getRecipeManager().byKey(ResourceLocation.withDefaultNamespace(id))
                .orElseThrow(() -> new IllegalStateException("Missing fixture recipe: " + id));
    }

    private void preflight(PanelSmokeScreen screen, Target target, boolean canTransfer, int missing, boolean maxTransfer) {
        var menu = screen.getMenu();
        var recipe = target.recipe();
        var inventory = menu.getPlayerInventory();
        List<ItemStack> before = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) before.add(inventory.getItem(i).copy());
        for (var slot : menu.slots) before.add(slot.getItem().copy());
        before.add(menu.getCarried().copy());
        require(target.callback().supports(menu, recipe), target.name() + " callback rejected its recipe category");
        var check = CraftingModuleTransfer.check(menu, recipe);
        require(check.canTransfer() == canTransfer && (!canTransfer || check.missingSlots().size() == missing),
                target.name() + " shared preflight mismatch: " + check);
        var error = target.callback().getError(menu, recipe);
        require((error == null) == canTransfer && Objects.equals(error, check.error()),
                target.name() + " callback disagreed with preflight: " + error);
        boolean active = MyotusAPI.terminalModules().isInstalled(menu, target.card())
                && MyotusAPI.terminalModules().slots(menu, target.card()).stream().allMatch(Slot::isActive);
        if (jei) JeiSmoke.check(menu, recipe, active, canTransfer, missing, maxTransfer);
        if (emi) EmiChecks.check(screen, recipe, active, canTransfer, maxTransfer);

        int index = 0;
        require(before.size() == inventory.getContainerSize() + menu.slots.size() + 1, "Preview changed slot count");
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            require(ItemStack.matches(before.get(index++), inventory.getItem(i)), "Preview changed player inventory");
        }
        for (var slot : menu.slots) {
            require(ItemStack.matches(before.get(index++), slot.getItem()), "Preview changed a menu slot");
        }
        require(ItemStack.matches(before.get(index), menu.getCarried()), "Preview changed the cursor");
    }

    // EMI exposes registered recipes but no public handler lookup. Test ATM's handler directly.
    private static final class EmiChecks {
        private static boolean ready() {
            var manager = dev.emi.emi.api.EmiApi.getRecipeManager();
            return manager != null && !manager.getRecipes().isEmpty();
        }

        private static void check(PanelSmokeScreen screen, RecipeHolder<?> holder,
                boolean active, boolean canTransfer, boolean maxTransfer) {
            var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipes().stream()
                    .filter(value -> value.getBackingRecipe() != null && value.getBackingRecipe().id().equals(holder.id()))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Registered EMI recipe missing: " + holder.id()));
            var handler = new me.myogoo.appliedterminalmodules.compat.emi.CraftingModuleEmiTransferHandler<MEStorageMenu>();
            var context = new dev.emi.emi.api.recipe.handler.EmiCraftContext<>(screen, handler.getInventory(screen),
                    dev.emi.emi.api.recipe.handler.EmiCraftContext.Type.FILL_BUTTON,
                    dev.emi.emi.api.recipe.handler.EmiCraftContext.Destination.NONE, maxTransfer ? 64 : 1);
            require(handler.supportsRecipe(recipe) == active && handler.canCraft(recipe, context) == canTransfer
                            && !handler.getTooltip(recipe, context).isEmpty(),
                    "ATM EMI handler support/preview/tooltip mismatch: " + holder.id());
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
