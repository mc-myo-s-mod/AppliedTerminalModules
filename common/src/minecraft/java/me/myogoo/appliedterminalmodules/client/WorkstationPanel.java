package me.myogoo.appliedterminalmodules.client;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.IntPredicate;

import appeng.client.Point;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.Tooltip;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import me.myogoo.myotus.api.client.TerminalModuleContext;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerPattern;
import org.jetbrains.annotations.Nullable;

/** Workstation controls use dialog-relative coordinates. Myotus handles the panel and its real slots. */
abstract class WorkstationPanel<R> extends StyledSlotPanel {
    private final AEBaseScreen<?> screen;
    protected final MEStorageMenu menu;
    private final WorkstationKind kind;
    private final @Nullable PanelGrid grid;
    private int page;

    WorkstationPanel(TerminalModuleContext context, WorkstationKind kind) {
        super(context, ModulePanelStyle.load(kind.name().toLowerCase(Locale.ROOT)));
        screen = context.screen();
        menu = context.menu();
        this.kind = kind;
        grid = switch (kind) {
            case STONECUTTING, LOOM -> style.slotGrid();
            default -> null;
        };
    }

    protected abstract boolean hasInfiniteMaterials();
    protected abstract List<R> recipes();
    protected abstract Function<R, ItemStack> outputResolver();
    protected abstract boolean isSelected(R recipe, int index);
    protected abstract boolean isSelected(Holder<BannerPattern> pattern);
    protected abstract void selectRecipe(R recipe, int index);
    protected abstract void selectPattern(Holder<BannerPattern> pattern);
    protected abstract @Nullable Component patternName(Holder<BannerPattern> pattern);
    protected abstract void drawPattern(PanelGraphics graphics, Holder<BannerPattern> pattern,
            int x, int y, float layerHeight);
    protected abstract void drawMap(PanelGraphics graphics, float layerHeight);

    @Override
    protected final void drawControls(PanelGraphics graphics, Point mouse, float layerHeight) {
        int x = mouse.getX() - getX(), y = mouse.getY() - getY();
        boolean hover = !isDragging() && !isMoving() && y >= dragHandleHeight();
        if (kind == WorkstationKind.ANVIL) {
            drawAnvil(graphics, hover && style.hit("rename", x, y));
        } else if (kind == WorkstationKind.CARTOGRAPHY) {
            drawMap(graphics, layerHeight);
        } else if (grid != null) {
            int hovered = hover ? grid.cellAt(x, y) : -1;
            if (kind == WorkstationKind.STONECUTTING) {
                var recipes = recipes();
                int start = drawGrid(graphics, recipes.size(), i -> isSelected(recipes.get(i), i), hovered);
                graphics.drawItems(layerHeight, () -> {
                    var output = outputResolver();
                    for (int i = start; i < Math.min(start + grid.capacity(), recipes.size()); i++) {
                        var stack = output.apply(recipes.get(i));
                        if (stack.isEmpty()) continue;
                        graphics.item(stack, getX() + grid.x(i - start) + 1, getY() + grid.y(i - start) + 1, null);
                    }
                });
                drawPager(graphics, recipes.size(), x, y, hover);
            } else if (WorkstationModuleProvider.hasMaximumPatterns(menu)) {
                int left = getX() + grid.left(), top = getY() + grid.top();
                graphics.gui().fill(left, top, left + style.width("grid"), top + style.height("grid"), 0xff9a9fb4);
                style.center(graphics, "grid", getX(), getY(),
                        Component.translatable("gui.appliedterminalmodules.loom.limit"), 0xffa02020);
            } else {
                var patterns = WorkstationModuleProvider.patterns(menu);
                int start = drawGrid(graphics, patterns.size(), i -> isSelected(patterns.get(i)), hovered);
                for (int i = start; i < Math.min(start + grid.capacity(), patterns.size()); i++) {
                    drawPattern(graphics, patterns.get(i), getX() + grid.x(i - start) + 1,
                            getY() + grid.y(i - start) + 1, layerHeight);
                }
                drawPager(graphics, patterns.size(), x, y, hover);
            }
        }
    }

    private void drawAnvil(PanelGraphics graphics, boolean hovered) {
        style.button(graphics, "rename", getX(), getY(), canRename(), hovered,
                Component.translatable("gui.appliedterminalmodules.anvil.rename"));
        int cost = WorkstationModuleProvider.anvilCost(menu);
        if (cost <= 0) return;
        boolean creative = hasInfiniteMaterials();
        var label = cost >= 40 && !creative ? Component.translatable("container.repair.expensive")
                : Component.translatable("gui.appliedterminalmodules.anvil.cost", cost);
        int color = creative || menu.getPlayer().experienceLevel >= cost ? 0xff1e7b1e : 0xffb02020;
        style.center(graphics, "cost", getX(), getY(), label, color);
    }

    private boolean canRename() {
        return !getSlots().isEmpty() && getSlots().get(0).hasItem();
    }

    private int drawGrid(PanelGraphics graphics, int count, IntPredicate selected, int hovered) {
        page = Math.min(page, grid.lastPage(count));
        int start = page * grid.capacity();
        for (int cell = 0; cell < grid.capacity(); cell++) {
            int x = getX() + grid.x(cell), y = getY() + grid.y(cell);
            style.image(graphics, "slot", x, y);
            int i = start + cell;
            if (i >= count) continue;
            if (selected.test(i)) style.image(graphics, "selected", x, y);
            if (cell == hovered) style.image(graphics, "hover", x, y);
        }
        return start;
    }

    private void drawPager(PanelGraphics graphics, int count, int x, int y, boolean hover) {
        int last = grid.lastPage(count);
        if (last == 0) return;
        style.button(graphics, "previous", getX(), getY(), page > 0, hover && style.hit("previous", x, y), null);
        style.button(graphics, "next", getX(), getY(), page < last, hover && style.hit("next", x, y), null);
        style.center(graphics, "page", getX(), getY(), Component.literal((page + 1) + "/" + (last + 1)), 0xff404040);
    }

    @Override
    protected final boolean onContentMouseDown(Point mouse, int button) {
        if (button != 0) return super.onContentMouseDown(mouse, button);
        int x = mouse.getX() - getX(), y = mouse.getY() - getY();
        if (kind == WorkstationKind.ANVIL && style.hit("rename", x, y)) {
            if (canRename()) AnvilRenameScreen.open(screen, getSlots().get(0).getItem().getHoverName().getString());
            return true;
        }
        if (grid != null && !loomFull()) {
            int cell = grid.cellAt(x, y);
            if (cell >= 0) {
                int index = page * grid.capacity() + cell;
                if (kind == WorkstationKind.STONECUTTING) {
                    var recipes = recipes();
                    if (index < recipes.size()) selectRecipe(recipes.get(index), index);
                } else {
                    var patterns = WorkstationModuleProvider.patterns(menu);
                    if (index < patterns.size()) selectPattern(patterns.get(index));
                }
                return true;
            }
            if (style.hit("previous", x, y)) return changePage(-1);
            if (style.hit("next", x, y)) return changePage(1);
        }
        return super.onContentMouseDown(mouse, button);
    }

    @Override
    protected final boolean onContentMouseWheel(Point mouse, double delta) {
        return grid != null && !loomFull() && delta != 0 && changePage(delta > 0 ? -1 : 1);
    }

    private boolean changePage(int step) {
        int count = kind == WorkstationKind.STONECUTTING ? recipes().size()
                : WorkstationModuleProvider.patterns(menu).size();
        page = Math.max(0, Math.min(grid.lastPage(count), page + step));
        return true;
    }

    private boolean loomFull() {
        return kind == WorkstationKind.LOOM && WorkstationModuleProvider.hasMaximumPatterns(menu);
    }

    @Override
    public final @Nullable Tooltip getTooltip(int mouseX, int mouseY) {
        if (!isVisible() || isMoving() || isDragging()) return null;
        int x = mouseX - getX(), y = mouseY - getY();
        if (y < dragHandleHeight()) return new Tooltip(style.title);
        if (kind == WorkstationKind.ANVIL) {
            if (style.hit("rename", x, y)) {
                return new Tooltip(Component.translatable("gui.appliedterminalmodules.anvil.rename"));
            }
            int cost = WorkstationModuleProvider.anvilCost(menu);
            if (cost > 0 && style.hit("cost", x, y)) {
                return new Tooltip(Component.translatable("gui.appliedterminalmodules.anvil.cost", cost));
            }
        }
        int cell = grid == null ? -1 : grid.cellAt(x, y);
        if (cell >= 0) {
            int index = page * grid.capacity() + cell;
            if (kind == WorkstationKind.STONECUTTING) {
                var recipes = recipes();
                if (index < recipes.size()) {
                    var stack = outputResolver().apply(recipes.get(index));
                    if (!stack.isEmpty()) return new Tooltip(stack.getHoverName());
                }
            } else if (loomFull()) {
                return new Tooltip(Component.translatable("gui.appliedterminalmodules.loom.limit"));
            } else {
                var patterns = WorkstationModuleProvider.patterns(menu);
                if (index < patterns.size()) {
                    var name = patternName(patterns.get(index));
                    if (name != null) return new Tooltip(name);
                }
            }
        }
        return super.getTooltip(mouseX, mouseY);
    }
}
