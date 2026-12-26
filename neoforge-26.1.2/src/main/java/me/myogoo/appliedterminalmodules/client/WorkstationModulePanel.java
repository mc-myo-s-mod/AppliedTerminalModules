package me.myogoo.appliedterminalmodules.client;

import java.util.List;
import java.util.function.Function;

import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import me.myogoo.appliedterminalmodules.network.WorkstationPackets;
import me.myogoo.myotus.api.client.TerminalModuleContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Version-specific recipe representation, preview renderers and server requests. */
public final class WorkstationModulePanel extends WorkstationPanel<SelectableRecipe.SingleInputEntry<StonecutterRecipe>> {
    private final MapRenderState mapRenderState = new MapRenderState();

    public WorkstationModulePanel(TerminalModuleContext context, WorkstationKind kind) {
        super(context, kind);
    }

    @Override
    protected boolean hasInfiniteMaterials() {
        return menu.getPlayer().hasInfiniteMaterials();
    }

    @Override
    protected List<SelectableRecipe.SingleInputEntry<StonecutterRecipe>> recipes() {
        return WorkstationModuleProvider.recipeEntries(menu);
    }

    @Override
    protected Function<SelectableRecipe.SingleInputEntry<StonecutterRecipe>, ItemStack> outputResolver() {
        var context = SlotDisplayContext.fromLevel(menu.getPlayer().level());
        return recipe -> recipe.recipe().optionDisplay().resolveForFirstStack(context);
    }

    @Override
    protected boolean isSelected(SelectableRecipe.SingleInputEntry<StonecutterRecipe> recipe, int index) {
        return index == WorkstationModuleProvider.selectedRecipeIndex(menu);
    }

    @Override
    protected boolean isSelected(Holder<BannerPattern> pattern) {
        var selected = WorkstationModuleProvider.selectedPattern(menu);
        return pattern.unwrapKey().map(key -> key.identifier().equals(selected)).orElse(false);
    }

    @Override
    protected void selectRecipe(SelectableRecipe.SingleInputEntry<StonecutterRecipe> recipe, int index) {
        ClientPacketDistributor.sendToServer(new WorkstationPackets.SelectRecipe(menu.containerId, index));
    }

    @Override
    protected void selectPattern(Holder<BannerPattern> pattern) {
        pattern.unwrapKey().ifPresent(key -> ClientPacketDistributor.sendToServer(
                new WorkstationPackets.SelectPattern(menu.containerId, key.identifier())));
    }

    @Override
    protected Component patternName(Holder<BannerPattern> pattern) {
        return Component.translatable(pattern.value().translationKey() + ".white");
    }

    @Override
    protected void drawPattern(PanelGraphics panel, Holder<BannerPattern> pattern, int x, int y, float layerHeight) {
        // Loom buttons use the flag region of the atlas. The result-only banner renderer ignores the GUI pose.
        var gui = panel.gui();
        var sprite = gui.getSprite(Sheets.getBannerSprite(pattern));
        gui.fill(x + 4, y + 1, x + 12, y + 15, DyeColor.GRAY.getTextureDiffuseColor());
        gui.blit(sprite.atlasLocation(), x + 4, y + 1, x + 12, y + 15,
                sprite.getU0(), sprite.getU(21 / 64f), sprite.getV(1 / 64f), sprite.getV(41 / 64f));
    }

    @Override
    protected void drawMap(PanelGraphics panel, float layerHeight) {
        var graphics = panel.gui();
        var slots = getSlots();
        if (slots.size() < 2) return;
        ItemStack mapStack = slots.getFirst().getItem();
        var mapId = mapStack.get(DataComponents.MAP_ID);
        var data = MapItem.getSavedData(mapStack, menu.getPlayer().level());
        var addition = slots.get(1).getItem();
        boolean invalid = data != null && (addition.is(Items.PAPER) && (data.locked || data.scale >= 4)
                || addition.is(Items.GLASS_PANE) && data.locked);
        if (mapId != null && data != null) {
            Minecraft.getInstance().getMapRenderer().extractRenderState(mapId, data, mapRenderState);
            int mx = getX() + style.x("map") + 1;
            int my = getY() + style.y("map") + 1;
            float scaleX = (style.width("map") - 2) / 128.0F;
            float scaleY = (style.height("map") - 2) / 128.0F;
            graphics.pose().pushMatrix();
            graphics.pose().translate(mx, my);
            graphics.pose().scale(scaleX, scaleY);
            graphics.map(mapRenderState);
            graphics.pose().popMatrix();
        }
        if (invalid) {
            style.image(panel, "invalid", getX() + style.x("invalid"), getY() + style.y("invalid"));
        }
    }
}
