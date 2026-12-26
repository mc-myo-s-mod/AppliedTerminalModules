package me.myogoo.appliedterminalmodules.gametest;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Future;

import com.google.common.collect.ImmutableSet;
import com.google.gson.stream.JsonWriter;
import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.GridFlags;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridConnection;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeService;
import appeng.api.networking.IGridService;
import appeng.api.networking.IGridVisitor;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingRequester;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.crafting.ICraftingSubmitResult;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.events.GridEvent;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.AEKeyFilter;
import appeng.api.util.AEColor;
import net.minecraft.CrashReportCategory;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A one-node terminal grid with no crafting CPUs or craftable items. */
final class TestGrid implements IGrid {
    private static final ICraftingService NO_CRAFTING = new NoCrafting();

    private final Node node;
    private final Energy energy;

    TestGrid(ServerPlayer player, double storedPower) {
        this.node = new Node(player);
        this.energy = new Energy(storedPower);
    }

    IGridNode node() { return node; }
    void setActive(boolean active) { node.active = active; }
    void setStoredPower(double storedPower) { energy.storedPower = storedPower; }
    double storedPower() { return energy.storedPower; }

    @Override
    public <C extends IGridService> C getService(Class<C> serviceType) {
        if (serviceType == ICraftingService.class) return serviceType.cast(NO_CRAFTING);
        if (serviceType == IEnergyService.class) return serviceType.cast(energy);
        throw new UnsupportedOperationException("Unexpected test grid service: " + serviceType.getName());
    }

    @Override public <T extends GridEvent> T postEvent(T event) { return event; }
    @Override public Iterable<Class<?>> getMachineClasses() { return List.of(); }
    @Override public Iterable<IGridNode> getMachineNodes(Class<?> machineClass) { return List.of(); }
    @Override public <T> Set<T> getMachines(Class<T> machineClass) { return Set.of(); }
    @Override public <T> Set<T> getActiveMachines(Class<T> machineClass) { return Set.of(); }
    @Override public Iterable<IGridNode> getNodes() { return List.of(node); }
    @Override public boolean isEmpty() { return false; }
    @Override public IGridNode getPivot() { return node; }
    @Override public int size() { return 1; }
    @Override
    public void export(JsonWriter writer) {
        throw new UnsupportedOperationException("Fixture grid cannot be exported");
    }

    private final class Node implements IGridNode {
        private final ServerPlayer player;
        private boolean active = true;

        Node(ServerPlayer player) { this.player = player; }

        @Override public <T extends IGridNodeService> @Nullable T getService(Class<T> serviceType) { return null; }
        @Override public Object getOwner() { return player; }
        @Override public void beginVisit(IGridVisitor visitor) { visitor.visitNode(this); }
        @Override public IGrid getGrid() { return TestGrid.this; }
        @Override public ServerLevel getLevel() { return player.level(); }
        @Override public Set<Direction> getConnectedSides() { return Set.of(); }
        @Override public Map<Direction, IGridConnection> getInWorldConnections() { return Map.of(); }
        @Override public List<IGridConnection> getConnections() { return List.of(); }
        @Override public boolean hasGridBooted() { return true; }
        @Override public boolean isPowered() { return active; }
        @Override public boolean meetsChannelRequirements() { return true; }
        @Override public boolean hasFlag(GridFlags flag) { return false; }
        @Override public int getOwningPlayerId() { return -1; }
        @Override public UUID getOwningPlayerProfileId() { return player.getUUID(); }
        @Override public double getIdlePowerUsage() { return 0; }
        @Override public @Nullable AEItemKey getVisualRepresentation() { return null; }
        @Override public AEColor getGridColor() { return AEColor.TRANSPARENT; }
        @Override public void fillCrashReportCategory(CrashReportCategory category) {}
        @Override public int getMaxChannels() { return 0; }
        @Override public int getUsedChannels() { return 0; }
    }

    private static final class Energy implements IEnergyService {
        private static final double CAPACITY = 1_000_000.0;
        private double storedPower;

        Energy(double storedPower) { this.storedPower = storedPower; }

        @Override
        public double extractAEPower(double amount, Actionable mode, PowerMultiplier multiplier) {
            double taken = Math.max(0, Math.min(multiplier.multiply(amount), storedPower));
            if (mode == Actionable.MODULATE) storedPower -= taken;
            return multiplier.divide(taken);
        }

        @Override
        public double injectPower(double amount, Actionable mode) {
            double accepted = Math.max(0, Math.min(amount, CAPACITY - storedPower));
            if (mode == Actionable.MODULATE) storedPower += accepted;
            return amount - accepted;
        }

        @Override public double getIdlePowerUsage() { return 0; }
        @Override public double getChannelPowerUsage() { return 0; }
        @Override public double getAvgPowerUsage() { return 0; }
        @Override public double getAvgPowerInjection() { return 0; }
        @Override public boolean isNetworkPowered() { return storedPower > 0; }
        @Override public double getStoredPower() { return storedPower; }
        @Override public double getMaxStoredPower() { return CAPACITY; }
        @Override public double getEnergyDemand(double maxRequired) { return Math.min(maxRequired, CAPACITY - storedPower); }
    }

    private static final class NoCrafting implements ICraftingService {
        @Override public Collection<IPatternDetails> getCraftingFor(AEKey key) { return List.of(); }
        @Override public void refreshNodeCraftingProvider(IGridNode node) {}
        @Override public void addGlobalCraftingProvider(ICraftingProvider provider) {}
        @Override public void removeGlobalCraftingProvider(ICraftingProvider provider) {}
        @Override public void refreshGlobalCraftingProvider(ICraftingProvider provider) {}
        @Override public @Nullable AEKey getFuzzyCraftable(AEKey key, AEKeyFilter filter) { return null; }

        @Override
        public Future<ICraftingPlan> beginCraftingCalculation(Level level, ICraftingSimulationRequester requester,
                AEKey key, long amount, CalculationStrategy strategy) {
            throw new UnsupportedOperationException("Fixture has no craftable items");
        }

        @Override
        public ICraftingSubmitResult submitJob(ICraftingPlan job, @Nullable ICraftingRequester requester,
                @Nullable ICraftingCPU target, boolean prioritizePower, IActionSource source) {
            throw new UnsupportedOperationException("Fixture has no crafting CPUs");
        }

        @Override public ImmutableSet<ICraftingCPU> getCpus() { return ImmutableSet.of(); }
        @Override public boolean canEmitFor(AEKey key) { return false; }
        @Override public Set<AEKey> getCraftables(AEKeyFilter filter) { return Set.of(); }
        @Override public boolean isRequesting(AEKey key) { return false; }
        @Override public long getRequestedAmount(AEKey key) { return 0; }
        @Override public boolean isRequestingAny() { return false; }
    }
}
