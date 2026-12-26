package me.myogoo.appliedterminalmodules.client;

import appeng.client.Point;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.Tooltip;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import me.myogoo.appliedterminalmodules.menu.ChestModuleProvider;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.client.TerminalModuleContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** A small viewport over fixed, server-owned slots. Scroll by rows without remapping slot IDs. */
final class ChestModulePanel extends SlotGridPanel {
    private final AEBaseScreen<?> screen;
    private final ModulePanelStyle wide;
    private final ModulePanelStyle narrow;
    private final ModulePanelStyle compact;
    private final MEStorageMenu menu;
    private final ChestKind kind;

    ChestModulePanel(TerminalModuleContext context, ChestKind kind) {
        super(context, ModulePanelStyle.load(kind.id));
        screen = context.screen();
        wide = style;
        narrow = ModulePanelStyle.load(kind.id + "_narrow");
        compact = ModulePanelStyle.load(kind.id + "_compact");
        this.menu = context.menu();
        this.kind = kind;
    }

    @Override
    public Rect2i getBounds() {
        // Myotus asks for bounds before arranging the panels and publishing exclusion areas.
        // Reserve the left toolbar and its gap. The host can be wider than a standard crafting terminal.
        int available = screen.getGuiLeft() - 24;
        useGridStyle(available >= wide.width() ? wide : available >= narrow.width() ? narrow : compact);
        int hiddenRows = grid.rows() - grid.visibleRows(slotCount());
        return new Rect2i(getX(), getY(), style.width(), style.height() - hiddenRows * grid.pitchY());
    }

    @Override
    protected int slotCount() {
        return Math.max(0, ChestModuleProvider.status(menu, kind));
    }

    @Override
    protected Component emptyMessage() {
        String key = switch (ChestModuleProvider.status(menu, kind)) {
            case ChestModuleProvider.UNBOUND -> "unbound";
            case ChestModuleProvider.DENIED -> "denied";
            default -> "waiting";
        };
        return Component.translatable("gui.appliedterminalmodules.chest." + key + (style == compact ? "_compact" : ""));
    }

    @Override
    protected void drawRail(PanelGraphics graphics) {
        style.image(graphics, "rail", getX() + style.x("scroll"), getY() + style.y("scroll"));
    }

    @Override
    protected void drawControls(PanelGraphics graphics, Point mouse, float layerHeight) {
        super.drawControls(graphics, mouse, layerHeight);
        if (slotCount() == 0 || kind == ChestKind.VANILLA) return;
        var card = MyotusAPI.terminalCards().installedCard(menu, kind.card());
        var link = card.map(kind.card()::link).orElse(null);
        if (link == null) return;
        if (kind == ChestKind.DIM_STORAGE) {
            String number = "#" + link.frequency();
            if (Minecraft.getInstance().font.width(number) > style.width("address")) number = "#\u2026";
            style.center(graphics, "address", getX(), getY(), Component.literal(number), 0xff41465c);
        } else if (link.frequency().length() == 3) {
            int start = getX() + style.x("address") + (style.width("address") - 20) / 2;
            for (int i = 0; i < 3; i++) {
                int colour = Character.digit(link.frequency().charAt(i), 16);
                if (colour >= 0) {
                    style.image(graphics, "dye_" + colour, start + i * 7,
                            getY() + style.y("address") + 4);
                }
            }
        }
    }

    @Override
    public @Nullable Tooltip getTooltip(int mouseX, int mouseY) {
        if (!isVisible() || isMoving() || isDragging()) return null;
        if (kind != ChestKind.VANILLA && style.hit("address", mouseX - getX(), mouseY - getY())) {
            var link = MyotusAPI.terminalCards().installedCard(menu, kind.card()).map(kind.card()::link).orElse(null);
            if (link != null) return new Tooltip(kind.card().address(link));
        }
        if (style == compact && style.hit("drag", mouseX - getX(), mouseY - getY())) {
            return new Tooltip(wide.title);
        }
        return super.getTooltip(mouseX, mouseY);
    }
}
