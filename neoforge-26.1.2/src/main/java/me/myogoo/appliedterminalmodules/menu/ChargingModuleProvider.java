package me.myogoo.appliedterminalmodules.menu;

import java.util.List;
import java.util.WeakHashMap;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnit;
import appeng.api.implementations.items.IAEItemPowerStorage;
import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.api.networking.energy.IEnergyService;
import appeng.core.AEConfig;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.terminal.ITerminalModuleProvider;
import me.myogoo.myotus.api.terminal.TerminalModuleSlot;
import net.minecraft.server.level.ServerPlayer;
import me.myogoo.myotus.api.terminal.TerminalModuleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** A card-backed tool slot; only the connected ME grid supplies energy. */
public final class ChargingModuleProvider implements ITerminalModuleProvider {
    // The AE2 charger replenishes up to 800 AE from its grid per work call.
    private static final double MAX_AE_PER_TICK = 800;
    private static final WeakHashMap<TerminalModuleContainer, Long> LAST_CHARGE_TICK = new WeakHashMap<>();

    @Override
    public List<? extends Slot> createSlots(MEStorageMenu menu) {
        var storage = MyotusAPI.terminalModules().getOrCreateContainer(menu, ModItems.CHARGING_MODULE.get(), 1);
        return List.of(new Slot(storage, 0, -10000, -10000) {
            @Override
            public boolean mayPlace(ItemStack stack) { return storage.canPlaceItem(0, stack) && isChargeable(stack); }

            @Override
            public int getMaxStackSize() { return 1; }
        });
    }

    public static void tick(MEStorageMenu menu) {
        if (menu.isClientSide() || !menu.isValidMenu() || !menu.getPlayer().isAlive()
                || ((ServerPlayer) menu.getPlayer()).hasDisconnected()
                || menu.getPlayer().containerMenu != menu) return;
        if (menu.getHost() instanceof ItemMenuHost<?> host && !host.isValid()) return;
        var slot = slot(menu);
        if (slot == null || !slot.isInteractionAllowed(menu.getPlayer())
                || !menu.getHost().getLinkStatus().connected()) return;
        var node = menu.getGridNode();
        if (node == null || !node.isActive()) return;
        ItemStack stack = slot.getItem();
        if (!isChargeable(stack)) return;
        var storage = (TerminalModuleContainer) slot.getDelegate().container;
        long gameTime = menu.getPlayer().level().getGameTime();
        if (Long.valueOf(gameTime).equals(LAST_CHARGE_TICK.put(storage, gameTime))) return;
        var energy = node.getGrid().getEnergyService();
        if (stack.getItem() instanceof IAEItemPowerStorage power) {
            chargeAE(stack, power, energy);
        } else {
            chargeFE(slot, energy);
        }
        slot.setChanged();
    }

    private static TerminalModuleSlot slot(MEStorageMenu menu) {
        var slots = MyotusAPI.terminalModules().slots(menu, ModItems.CHARGING_MODULE.get());
        return slots.isEmpty() ? null : (TerminalModuleSlot) slots.getFirst();
    }

    private static boolean isChargeable(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof IAEItemPowerStorage power) {
            return power.getPowerFlow(stack).isAllowInsertion()
                    && Double.isFinite(power.getAEMaxPower(stack)) && power.getAEMaxPower(stack) > 0;
        }
        var power = stack.getCapability(Capabilities.Energy.ITEM, ItemAccess.forStack(stack));
        if (power == null || power.getCapacityAsLong() <= 0) return false;
        if (power.getAmountAsLong() >= power.getCapacityAsLong()) return true;
        try (var tx = Transaction.openRoot()) {
            return power.insert(1, tx) > 0;
        }
    }

    private static void chargeAE(ItemStack stack, IAEItemPowerStorage power, IEnergyService energy) {
        double budget = Math.min(MAX_AE_PER_TICK,
                power.getChargeRate(stack) * AEConfig.instance().getChargerChargeRate());
        budget = Math.min(budget, power.getAEMaxPower(stack) - power.getAECurrentPower(stack));
        if (!Double.isFinite(budget) || budget <= 0) return;
        double accepted = budget - power.injectAEPower(stack, budget, Actionable.SIMULATE);
        if (!Double.isFinite(accepted) || accepted <= 0) return;
        double available = energy.extractAEPower(Math.min(budget, accepted), Actionable.SIMULATE, PowerMultiplier.ONE);
        if (available <= 0) return;
        double extracted = energy.extractAEPower(available, Actionable.MODULATE, PowerMultiplier.ONE);
        if (extracted <= 0) return;
        double remainder = power.injectAEPower(stack, extracted, Actionable.MODULATE);
        if (remainder > 0) energy.injectPower(Math.min(extracted, remainder), Actionable.MODULATE);
    }

    private static void chargeFE(TerminalModuleSlot slot, IEnergyService energy) {
        var nativeSlot = slot.getDelegate();
        var power = ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(nativeSlot.container),
                nativeSlot.getContainerSlot()).getCapability(Capabilities.Energy.ITEM);
        if (power == null || power.getAmountAsLong() >= power.getCapacityAsLong()) return;
        double budget = Math.min(MAX_AE_PER_TICK,
                MAX_AE_PER_TICK * AEConfig.instance().getChargerChargeRate());
        double converted = PowerUnit.AE.convertTo(PowerUnit.FE, budget);
        if (!Double.isFinite(converted) || converted < 1) return;
        int limit = (int) Math.min(Integer.MAX_VALUE, converted);
        int accepted;
        try (var sim = Transaction.openRoot()) {
            accepted = Math.min(limit, power.insert(limit, sim));
        }
        if (accepted <= 0) return;
        double available = energy.extractAEPower(PowerUnit.FE.convertTo(PowerUnit.AE, accepted),
                Actionable.SIMULATE, PowerMultiplier.ONE);
        // FE is integral: never withdraw power for a fraction that cannot reach the tool.
        int deliverable = (int) Math.min(accepted, PowerUnit.AE.convertTo(PowerUnit.FE, available));
        if (deliverable <= 0) return;
        double extracted = energy.extractAEPower(PowerUnit.FE.convertTo(PowerUnit.AE, deliverable),
                Actionable.MODULATE, PowerMultiplier.ONE);
        int supplied = (int) Math.min(deliverable, PowerUnit.AE.convertTo(PowerUnit.FE, extracted));
        int received = 0;
        if (supplied > 0) {
            try (var tx = Transaction.openRoot()) {
                received = Math.max(0, Math.min(supplied, power.insert(supplied, tx)));
                if (received > 0) tx.commit();
            }
        }
        double refund = extracted - PowerUnit.FE.convertTo(PowerUnit.AE, received);
        if (refund > 0) energy.injectPower(refund, Actionable.MODULATE);
    }
}
