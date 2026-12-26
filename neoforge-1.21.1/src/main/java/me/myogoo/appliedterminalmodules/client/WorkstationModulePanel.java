package me.myogoo.appliedterminalmodules.client;

import java.util.List;
import java.util.function.Function;

import com.mojang.blaze3d.platform.Lighting;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import me.myogoo.appliedterminalmodules.network.WorkstationPackets;
import me.myogoo.myotus.api.client.TerminalModuleContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/** Version-specific recipe representation, preview renderers and server requests. */
public final class WorkstationModulePanel extends WorkstationPanel<RecipeHolder<StonecutterRecipe>> {
    private ModelPart bannerFlag;

    public WorkstationModulePanel(TerminalModuleContext context, WorkstationKind kind) {
        super(context, kind);
    }

    @Override
    protected boolean hasInfiniteMaterials() {
        return menu.getPlayer().getAbilities().instabuild;
    }

    @Override
    protected List<RecipeHolder<StonecutterRecipe>> recipes() {
        return WorkstationModuleProvider.recipes(menu);
    }

    @Override
    protected Function<RecipeHolder<StonecutterRecipe>, ItemStack> outputResolver() {
        var registries = menu.getPlayer().registryAccess();
        return recipe -> recipe.value().getResultItem(registries);
    }

    @Override
    protected boolean isSelected(RecipeHolder<StonecutterRecipe> recipe, int index) {
        return recipe.id().equals(WorkstationModuleProvider.selectedRecipe(menu));
    }

    @Override
    protected boolean isSelected(Holder<BannerPattern> pattern) {
        var selected = WorkstationModuleProvider.selectedPattern(menu);
        return pattern.unwrapKey().map(key -> key.location().equals(selected)).orElse(false);
    }

    @Override
    protected void selectRecipe(RecipeHolder<StonecutterRecipe> recipe, int index) {
        PacketDistributor.sendToServer(new WorkstationPackets.SelectRecipe(menu.containerId, recipe.id()));
    }

    @Override
    protected void selectPattern(Holder<BannerPattern> pattern) {
        pattern.unwrapKey().ifPresent(key -> PacketDistributor.sendToServer(
                new WorkstationPackets.SelectPattern(menu.containerId, key.location())));
    }

    @Override
    protected Component patternName(Holder<BannerPattern> pattern) {
        return Component.translatable(pattern.value().translationKey() + ".white");
    }

    @Override
    protected void drawPattern(PanelGraphics panel, Holder<BannerPattern> pattern, int x, int y, float layerHeight) {
        var graphics = panel.gui();
        if (bannerFlag == null) {
            bannerFlag = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.BANNER).getChild("flag");
        }
        Lighting.setupForFlatItems();
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(x + 3.5F, y + 17F, layerHeight * 0.1F);
            graphics.pose().scale(6, -6, layerHeight / 1000);
            graphics.pose().translate(1, 1, 0.5F);
            graphics.pose().scale(0.6666667F, -0.6666667F, -0.6666667F);
            bannerFlag.xRot = 0;
            bannerFlag.y = -32;
            BannerRenderer.renderPatterns(graphics.pose(), graphics.bufferSource(), 15728880, OverlayTexture.NO_OVERLAY,
                    bannerFlag, ModelBakery.BANNER_BASE, true, DyeColor.GRAY,
                    new BannerPatternLayers.Builder().add(pattern, DyeColor.WHITE).build());
            graphics.flush();
        } finally {
            graphics.pose().popPose();
            Lighting.setupFor3DItems();
        }
    }

    @Override
    protected void drawMap(PanelGraphics panel, float layerHeight) {
        var graphics = panel.gui();
        var input = getSlots().getFirst().getItem();
        var id = input.get(DataComponents.MAP_ID);
        var data = MapItem.getSavedData(input, menu.getPlayer().level());
        var addition = getSlots().get(1).getItem();
        boolean invalid = data != null && (addition.is(Items.PAPER) && (data.locked || data.scale >= 4)
                || addition.is(Items.GLASS_PANE) && data.locked);
        int x = getX() + style.x("map"), y = getY() + style.y("map");
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0, 0, layerHeight * 0.1F);
            if (addition.is(Items.PAPER) && !invalid) {
                sprite(graphics, "scaled_map", x, y, 66, 66);
                renderMap(graphics, id, data, x + 18, y + 18, 0.226F);
            } else if (addition.is(Items.MAP)) {
                sprite(graphics, "duplicated_map", x + 16, y, 50, 66);
                renderMap(graphics, id, data, x + 19, y + 3, 0.34F);
                graphics.pose().translate(0, 0, 1);
                sprite(graphics, "duplicated_map", x, y + 16, 50, 66);
                renderMap(graphics, id, data, x + 3, y + 19, 0.34F);
            } else {
                sprite(graphics, "map", x, y, 66, 66);
                renderMap(graphics, id, data, x + 4, y + 4, 0.45F);
                if (addition.is(Items.GLASS_PANE)) sprite(graphics, "locked", x + 51, y + 47, 10, 14);
            }
            graphics.flush();
        } finally {
            graphics.pose().popPose();
        }
        if (invalid) {
            style.image(panel, "invalid", getX() + style.x("invalid"), getY() + style.y("invalid"));
        }
    }

    private static void sprite(GuiGraphics graphics, String name, int x, int y, int width, int height) {
        graphics.blitSprite(ResourceLocation.withDefaultNamespace("container/cartography_table/" + name),
                x, y, width, height);
    }

    private static void renderMap(GuiGraphics graphics, MapId id, MapItemSavedData data, int x, int y, float scale) {
        if (id == null || data == null) return;
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(x, y, 1);
            graphics.pose().scale(scale, scale, 1);
            Minecraft.getInstance().gameRenderer.getMapRenderer().render(
                    graphics.pose(), graphics.bufferSource(), id, data, true, 15728880);
            graphics.flush();
        } finally {
            graphics.pose().popPose();
        }
    }
}
