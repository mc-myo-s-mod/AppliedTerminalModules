package me.myogoo.appliedterminalmodules.compat.emi;

import java.util.List;

import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.menu.me.items.WirelessCraftingTermMenu;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import me.myogoo.appliedterminalmodules.compat.recipeviewer.CraftingModuleTransfer;
import me.myogoo.appliedterminalmodules.compat.recipeviewer.TransferPreview;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Direct module transfer in EMI's standard crafting, stonecutting and smithing layouts. */
final class ModuleEmiButton extends Widget {
    private static final Bounds HIDDEN = new Bounds(0, 0, 0, 0);
    private final EmiRecipe recipe;
    private final @Nullable WorkstationKind kind;
    private final ItemStack icon;
    private final Bounds bounds;

    static void registerCraftingMenus(EmiRegistry registry) {
        registry.addRecipeHandler(CraftingTermMenu.TYPE, new CraftingModuleEmiTransferHandler<CraftingTermMenu>(false));
        registry.addRecipeHandler(WirelessCraftingTermMenu.TYPE,
                new CraftingModuleEmiTransferHandler<WirelessCraftingTermMenu>(false));
        registry.addRecipeHandler(PatternEncodingTermMenu.TYPE,
                new CraftingModuleEmiTransferHandler<PatternEncodingTermMenu>(false));
        // These extra buttons are opt-in. The standard fill button works without EMI's recipe decorators.
        registry.addRecipeDecorator(VanillaEmiRecipeCategories.CRAFTING, (recipe, widgets) -> {
            if (recipe instanceof EmiCraftingRecipe && widgets.getWidth() == 118 && widgets.getHeight() == 54) {
                widgets.add(new ModuleEmiButton(recipe, null, 60, 0));
            }
        });
        registry.addRecipeDecorator(VanillaEmiRecipeCategories.STONECUTTING, (recipe, widgets) -> {
            if (widgets.getWidth() == 76 && widgets.getHeight() == 18
                    && CraftingModuleEmiTransferHandler.workstationKind(recipe) == WorkstationKind.STONECUTTING) {
                widgets.add(new ModuleEmiButton(recipe, WorkstationKind.STONECUTTING, 29, 1));
            }
        });
        registry.addRecipeDecorator(VanillaEmiRecipeCategories.SMITHING, (recipe, widgets) -> {
            if (widgets.getWidth() == 112 && widgets.getHeight() == 18
                    && CraftingModuleEmiTransferHandler.workstationKind(recipe) == WorkstationKind.SMITHING) {
                widgets.add(new ModuleEmiButton(recipe, WorkstationKind.SMITHING, 66, 1));
            }
        });
    }

    ModuleEmiButton(EmiRecipe recipe, @Nullable WorkstationKind kind, int x, int y) {
        this.recipe = recipe;
        this.kind = kind;
        icon = (kind == null ? ModItems.CRAFTING_MODULE.get() : kind.card()).getDefaultInstance();
        bounds = new Bounds(x, y, kind == null ? 28 : 16, 16);
    }

    private @Nullable MEStorageMenu menu() {
        var screen = EmiApi.getHandledScreen();
        if (screen == null || !(screen.getMenu() instanceof MEStorageMenu menu)) return null;
        boolean active = kind == null ? TransferPreview.isActive(menu) : TransferPreview.isActive(menu, kind);
        return active ? menu : null;
    }

    @Override
    public Bounds getBounds() { return menu() == null ? HIDDEN : bounds; }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        var menu = menu();
        if (menu == null) return;
        var check = CraftingModuleTransfer.check(menu, recipe.getBackingRecipe());
        int color = !check.canTransfer() ? 0xff703838
                : !check.missingSlots().isEmpty() ? 0xffa87524 : 0xff555555;
        graphics.fill(bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), color);
        graphics.renderItem(icon, bounds.x(), bounds.y());
        if (kind == null) {
            graphics.drawString(Minecraft.getInstance().font, "+", bounds.x() + 18, bounds.y() + 4,
                    check.canTransfer() ? 0xffffffff : 0xffaaaaaa, false);
        }
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        var menu = menu();
        if (menu == null) return List.of();
        var check = CraftingModuleTransfer.check(menu, recipe.getBackingRecipe());
        var label = kind == null ? TransferPreview.text("transfer") : icon.getHoverName();
        return List.of(ClientTooltipComponent.create(label.getVisualOrderText()),
                ClientTooltipComponent.create(check.tooltip().getVisualOrderText()));
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        var menu = menu();
        if (menu == null || button != 0 || !bounds.contains(mouseX, mouseY)) return false;
        if (CraftingModuleTransfer.send(menu, recipe.getBackingRecipe(), Screen.hasShiftDown())) {
            Minecraft.getInstance().setScreen(EmiApi.getHandledScreen());
        }
        return true;
    }
}
