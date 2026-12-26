package me.myogoo.appliedterminalmodules.client;

import java.util.List;
import java.util.function.Function;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.datafixers.util.Pair;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import me.myogoo.appliedterminalmodules.network.ModNetwork;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

/** Version-specific recipe representation, preview renderers and server requests. */
public final class WorkstationModulePanel extends WorkstationPanel<StonecutterRecipe> {
    private static final ResourceLocation CARTOGRAPHY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/container/cartography_table.png");
    private ModelPart bannerFlag;

    public WorkstationModulePanel(TerminalModuleContext context, WorkstationKind kind) {
        super(context, kind);
    }

    @Override
    protected boolean hasInfiniteMaterials() {
        return menu.getPlayer().getAbilities().instabuild;
    }

    @Override
    protected List<StonecutterRecipe> recipes() {
        return WorkstationModuleProvider.recipes(menu);
    }

    @Override
    protected Function<StonecutterRecipe, ItemStack> outputResolver() {
        var registries = menu.getPlayer().level().registryAccess();
        return recipe -> recipe.getResultItem(registries);
    }

    @Override
    protected boolean isSelected(StonecutterRecipe recipe, int index) {
        return recipe.getId().equals(WorkstationModuleProvider.selectedRecipe(menu));
    }

    @Override
    protected boolean isSelected(Holder<BannerPattern> pattern) {
        var selected = WorkstationModuleProvider.selectedPattern(menu);
        return pattern.unwrapKey().map(key -> key.location().equals(selected)).orElse(false);
    }

    @Override
    protected void selectRecipe(StonecutterRecipe recipe, int index) {
        ModNetwork.CHANNEL.sendToServer(new WorkstationPackets.SelectRecipe(menu.containerId, recipe.getId()));
    }

    @Override
    protected void selectPattern(Holder<BannerPattern> pattern) {
        pattern.unwrapKey().ifPresent(key -> ModNetwork.CHANNEL.sendToServer(
                new WorkstationPackets.SelectPattern(menu.containerId, key.location())));
    }

    @Override
    protected @Nullable Component patternName(Holder<BannerPattern> pattern) {
        var key = pattern.unwrapKey();
        if (key.isEmpty()) return null;
        var id = key.get().location();
        return Component.translatable("block." + id.getNamespace() + ".banner." + id.getPath() + ".white");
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
                    bannerFlag, ModelBakery.BANNER_BASE, true, List.of(Pair.of(pattern, DyeColor.WHITE)));
            graphics.flush();
        } finally {
            graphics.pose().popPose();
            Lighting.setupFor3DItems();
        }
    }

    @Override
    protected void drawMap(PanelGraphics panel, float layerHeight) {
        var graphics = panel.gui();
        var input = getSlots().get(0).getItem();
        Integer id = input.is(Items.FILLED_MAP) ? MapItem.getMapId(input) : null;
        var data = id == null ? null : MapItem.getSavedData(id, menu.getPlayer().level());
        var addition = getSlots().get(1).getItem();
        boolean invalid = data != null && (addition.is(Items.PAPER) && (data.locked || data.scale >= 4)
                || addition.is(Items.GLASS_PANE) && data.locked);
        int x = getX() + style.x("map"), y = getY() + style.y("map");
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0, 0, layerHeight * 0.1F);
            if (addition.is(Items.PAPER) && !invalid) {
                graphics.blit(CARTOGRAPHY_TEXTURE, x, y, 176, 66, 66, 66);
                renderMap(graphics, id, data, x + 18, y + 18, 0.226F);
            } else if (addition.is(Items.MAP)) {
                graphics.blit(CARTOGRAPHY_TEXTURE, x + 16, y, 176, 132, 50, 66);
                renderMap(graphics, id, data, x + 19, y + 3, 0.34F);
                graphics.pose().translate(0, 0, 1);
                graphics.blit(CARTOGRAPHY_TEXTURE, x, y + 16, 176, 132, 50, 66);
                renderMap(graphics, id, data, x + 3, y + 19, 0.34F);
            } else {
                graphics.blit(CARTOGRAPHY_TEXTURE, x, y, 176, 0, 66, 66);
                renderMap(graphics, id, data, x + 4, y + 4, 0.45F);
                if (addition.is(Items.GLASS_PANE)) {
                    graphics.pose().translate(0, 0, 1);
                    graphics.blit(CARTOGRAPHY_TEXTURE, x - 1, y - 1, 0, 166, 66, 66);
                }
            }
            graphics.flush();
        } finally {
            graphics.pose().popPose();
        }
        if (invalid) {
            style.image(panel, "invalid", getX() + style.x("invalid"), getY() + style.y("invalid"));
        }
    }

    private static void renderMap(GuiGraphics graphics, @Nullable Integer id, @Nullable MapItemSavedData data,
            int x, int y, float scale) {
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
