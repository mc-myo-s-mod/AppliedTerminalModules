package me.myogoo.appliedterminalmodules.client;

import appeng.client.gui.Tooltip;
import me.myogoo.myotus.api.client.TerminalModuleContext;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

public final class ChargingModulePanel extends StyledSlotPanel {
    public ChargingModulePanel(TerminalModuleContext context) {
        super(context, ModulePanelStyle.load("charging"));
    }

    @Override
    public @Nullable Tooltip getTooltip(int mouseX, int mouseY) {
        if (!isVisible() || isDragging() || isMoving() || mouseY < getY() + dragHandleHeight()) return null;
        var slots = getSlots();
        if (!slots.isEmpty()) {
            Slot slot = slots.get(0);
            if (slot.isActive() && !slot.hasItem()
                    && mouseX >= slot.x - 1 && mouseX < slot.x + 17
                    && mouseY >= slot.y - 1 && mouseY < slot.y + 17) {
                return new Tooltip(Component.translatable("gui.appliedterminalmodules.charging"));
            }
        }
        return super.getTooltip(mouseX, mouseY);
    }
}
