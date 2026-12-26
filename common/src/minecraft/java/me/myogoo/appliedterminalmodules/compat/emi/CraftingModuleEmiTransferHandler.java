package me.myogoo.appliedterminalmodules.compat.emi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import appeng.menu.me.common.MEStorageMenu;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import me.myogoo.appliedterminalmodules.compat.recipeviewer.CraftingModuleTransfer;
import me.myogoo.appliedterminalmodules.compat.recipeviewer.TransferPreview;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.CraftingRecipeTransfer;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.jetbrains.annotations.Nullable;

/** Transfers recipe inputs to the installed module, leaving output collection to ordinary slot clicks. */
public final class CraftingModuleEmiTransferHandler<T extends MEStorageMenu> implements EmiRecipeHandler<T> {
    private final boolean includeCrafting;
    private final Predicate<EmiCraftContext<?>> acceptsClick;

    public CraftingModuleEmiTransferHandler() { this(true); }

    CraftingModuleEmiTransferHandler(boolean includeCrafting) { this(includeCrafting, context -> true); }

    CraftingModuleEmiTransferHandler(boolean includeCrafting, Predicate<EmiCraftContext<?>> acceptsClick) {
        this.includeCrafting = includeCrafting;
        this.acceptsClick = acceptsClick;
    }

    // EmiPlayerInventory.of(player) delegates back to this handler on PF-EMI.
    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<T> screen) {
        var menu = screen.getMenu();
        List<EmiStack> stacks = new ArrayList<>();
        boolean crafting = includeCrafting && TransferPreview.isActive(menu);
        if (crafting
                || TransferPreview.isActive(menu, WorkstationKind.STONECUTTING)
                || TransferPreview.isActive(menu, WorkstationKind.SMITHING)) {
            for (var stack : CraftingModuleTransfer.availableStacks(menu)) stacks.add(EmiStack.of(stack));
        }
        if (crafting) {
            var slots = MyotusAPI.terminalModules().slots(menu, ModItems.CRAFTING_MODULE.get());
            for (int i = 0; i < 9; i++) stacks.add(EmiStack.of(slots.get(i).getItem().copy()));
        }
        for (var kind : List.of(WorkstationKind.STONECUTTING, WorkstationKind.SMITHING)) {
            if (!TransferPreview.isActive(menu, kind)) continue;
            var slots = MyotusAPI.terminalModules().slots(menu, kind.card());
            for (int i = 0; i < kind.inputCount(); i++) stacks.add(EmiStack.of(slots.get(i).getItem().copy()));
        }
        return new EmiPlayerInventory(stacks);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        var screen = EmiApi.getHandledScreen();
        if (screen == null || !(screen.getMenu() instanceof MEStorageMenu menu) || !handlesRecipe(recipe)) return false;
        var kind = workstationKind(recipe);
        return kind != null ? TransferPreview.isActive(menu, kind)
                : TransferPreview.isActive(menu);
    }

    @Override
    public boolean alwaysDisplaySupport(EmiRecipe recipe) { return false; }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<T> context) {
        return handlesRecipe(recipe)
                && CraftingModuleTransfer.check(context.getScreenHandler(), recipe.getBackingRecipe()).canTransfer();
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
        if (!acceptsClick.test(context)) return false;
        // EMI's Shift-fill requests Integer.MAX_VALUE. Output collection stays manual.
        return handlesRecipe(recipe)
                && CraftingModuleTransfer.send(context.getScreenHandler(), recipe.getBackingRecipe(),
                        context.getAmount() == Integer.MAX_VALUE);
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(EmiRecipe recipe, EmiCraftContext<T> context) {
        var check = CraftingModuleTransfer.check(context.getScreenHandler(), recipe.getBackingRecipe());
        return List.of(ClientTooltipComponent.create(check.tooltip().getVisualOrderText()));
    }

    static @Nullable WorkstationKind workstationKind(EmiRecipe recipe) {
        var kind = CraftingRecipeTransfer.workstationKind(recipe.getBackingRecipe());
        return kind == WorkstationKind.STONECUTTING && recipe.getCategory().equals(VanillaEmiRecipeCategories.STONECUTTING)
                || kind == WorkstationKind.SMITHING && recipe.getCategory().equals(VanillaEmiRecipeCategories.SMITHING)
                        ? kind : null;
    }

    private boolean handlesRecipe(EmiRecipe recipe) {
        return workstationKind(recipe) != null || includeCrafting
                && recipe.getCategory().equals(VanillaEmiRecipeCategories.CRAFTING)
                && CraftingRecipeTransfer.workstationKind(recipe.getBackingRecipe()) == null;
    }
}
