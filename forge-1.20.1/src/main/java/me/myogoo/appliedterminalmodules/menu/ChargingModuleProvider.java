package me.myogoo.appliedterminalmodules.menu;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnits;
import appeng.api.implementations.items.IAEItemPowerStorage;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.security.IActionHost;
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
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/** The installed module stores one tool; only the connected ME grid supplies energy. */
public final class ChargingModuleProvider implements ITerminalModuleProvider {
    // The AE2 charger replenishes up to 800 AE from its grid per work call.
    private static final double MAX_AE_PER_TICK = 800;
    private static final Map<TerminalModuleContainer, Long> LAST_CHARGE = new WeakHashMap<>();

    @Override
    public List<? extends Slot> createSlots(MEStorageMenu menu) {
        var storage = MyotusAPI.terminalModules().getOrCreateContainer(menu, ModItems.CHARGING_MODULE.get(), 1);
        return List.of(new Slot(storage, 0, -10000, -10000) {
            @Override
            public boolean mayPlace(ItemStack stack) { return isChargeable(stack) && storage.canPlaceItem(0, stack); }

            @Override
            public int getMaxStackSize() { return 1; }
        });
    }

    public static void tick(MEStorageMenu menu) {
        if (menu.isClientSide() || !menu.isValidMenu() || !menu.getPlayer().isAlive()
                || ((ServerPlayer) menu.getPlayer()).hasDisconnected()
                || menu.getPlayer().containerMenu != menu) return;
        var host = menu.getHost();
        if (host.getInventory() == null) return;
        if (host instanceof IActionHost actionHost && actionHost.getActionableNode() == null) return;
        var slot = slot(menu);
        if (slot == null || !slot.isInteractionAllowed(menu.getPlayer())) return;
        var node = menu.getNetworkNode();
        if (node == null && host instanceof IActionHost actionHost) {
            node = actionHost.getActionableNode();
        }
        if (node == null || !node.isActive()) return;
        ItemStack stack = slot.getItem();
        if (!isChargeable(stack)) return;
        var storage = (TerminalModuleContainer) slot.getDelegate().container;
        synchronized (LAST_CHARGE) {
            long gameTime = menu.getPlayer().level().getGameTime();
            if (Long.valueOf(gameTime).equals(LAST_CHARGE.get(storage))) return;
            LAST_CHARGE.put(storage, gameTime);
        }
        var energy = node.getGrid().getEnergyService();
        if (stack.getItem() instanceof IAEItemPowerStorage power) {
            chargeAE(stack, power, energy);
        } else {
            chargeFE(stack, energy);
        }
        slot.setChanged();
    }

    private static TerminalModuleSlot slot(MEStorageMenu menu) {
        var slots = MyotusAPI.terminalModules().slots(menu, ModItems.CHARGING_MODULE.get());
        return slots.isEmpty() ? null : (TerminalModuleSlot) slots.get(0);
    }

    private static boolean isChargeable(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof IAEItemPowerStorage power) {
            return power.getPowerFlow(stack).isAllowInsertion()
                    && Double.isFinite(power.getAEMaxPower(stack)) && power.getAEMaxPower(stack) > 0;
        }
        var power = stack.getCapability(ForgeCapabilities.ENERGY).resolve().orElse(null);
        return power != null && power.canReceive() && power.getMaxEnergyStored() > 0;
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

    private static void chargeFE(ItemStack stack, IEnergyService energy) {
        var power = stack.getCapability(ForgeCapabilities.ENERGY).resolve().orElse(null);
        if (power == null || !power.canReceive() || power.getEnergyStored() >= power.getMaxEnergyStored()) return;
        double budget = Math.min(MAX_AE_PER_TICK,
                MAX_AE_PER_TICK * AEConfig.instance().getChargerChargeRate());
        double converted = PowerUnits.AE.convertTo(PowerUnits.FE, budget);
        if (!Double.isFinite(converted) || converted < 1) return;
        int limit = (int) Math.min(Integer.MAX_VALUE, converted);
        int accepted = Math.min(limit, power.receiveEnergy(limit, true));
        if (accepted <= 0) return;
        double available = energy.extractAEPower(PowerUnits.FE.convertTo(PowerUnits.AE, accepted),
                Actionable.SIMULATE, PowerMultiplier.ONE);
        // FE is integral: never withdraw power for a fraction that cannot reach the tool.
        int deliverable = (int) Math.min(accepted, PowerUnits.AE.convertTo(PowerUnits.FE, available));
        if (deliverable <= 0) return;
        double extracted = energy.extractAEPower(PowerUnits.FE.convertTo(PowerUnits.AE, deliverable),
                Actionable.MODULATE, PowerMultiplier.ONE);
        int supplied = (int) Math.min(deliverable, PowerUnits.AE.convertTo(PowerUnits.FE, extracted));
        int received = supplied > 0 ? Math.max(0, Math.min(supplied, power.receiveEnergy(supplied, false))) : 0;
        double refund = extracted - PowerUnits.FE.convertTo(PowerUnits.AE, received);
        if (refund > 0) energy.injectPower(refund, Actionable.MODULATE);
    }
}
