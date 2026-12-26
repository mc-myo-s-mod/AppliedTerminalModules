package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import appeng.api.config.PowerUnit;
import appeng.core.definitions.AEItems;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

final class ChargingModuleGameTests {
    private static final String MODE_KEY = "atm_fe_test";
    private static final String ENERGY_KEY = "energy";
    private static final int TEST_CAPACITY = 1000;

    private ChargingModuleGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("charging_module_charges_ae_and_fe_items",
                        ChargingModuleGameTests::chargesAeAndFe),
                new GameTestMod.TestRegistration("charging_module_respects_grid_link_and_refunds",
                        ChargingModuleGameTests::respectsGridLinkAndRefunds),
                new GameTestMod.TestRegistration("charging_module_persists_item_on_close_and_removal",
                        ChargingModuleGameTests::persistsItemOnCloseAndRemoval)
        );
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> new TestEnergy(stack, access), Items.BLAZE_ROD);
    }

    private static ItemStack feItem(String mode, int energy) {
        var stack = new ItemStack(Items.BLAZE_ROD);
        var tag = new CompoundTag();
        tag.putString(MODE_KEY, mode);
        tag.putInt(ENERGY_KEY, energy);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    private static int readEnergy(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(ENERGY_KEY, 0);
    }

    private static void chargesAeAndFe(GameTestHelper helper) {
        var player = TestTerminals.player(helper);
        var host = new TestTerminals.StorageHost(player, 50_000.0);
        var fixture = TestTerminals.open(helper, player, host, ModItems.CHARGING_MODULE.get());
        var slot = fixture.slot(ModuleSemantics.CHARGING, 0);

        // AE item (Energy Cell / Portable Cell or Dense Energy Cell / Wireless Terminal)
        ItemStack aeItem = new ItemStack(AEItems.WIRELESS_TERMINAL.asItem());
        helper.assertTrue(slot.mayPlace(aeItem), "Charging slot must accept AE2 wireless terminal");
        slot.set(aeItem);
        double beforePower = host.storedPower();
        tickCharge(fixture);
        double afterAe = AEItems.WIRELESS_TERMINAL.asItem().getAECurrentPower(slot.getItem());
        helper.assertTrue(afterAe > 0, "Charging module should inject AE power into AE item");
        helper.assertTrue(host.storedPower() < beforePower, "Grid should lose AE power when charging");

        // Swapping the item into the same card in the same tick must not claim another charge budget.
        ItemStack fe = feItem("normal", 0);
        helper.assertTrue(slot.mayPlace(fe), "Charging slot must accept chargeable FE item");
        slot.set(fe);
        beforePower = host.storedPower();
        tickCharge(fixture);
        helper.assertTrue(readEnergy(slot.getItem()) == 0 && Math.abs(host.storedPower() - beforePower) < 0.001,
                "A second charge attempt against the same installed card must not spend power in the same tick");
        fixture.close();

        // A new player/card has its own budget; the real FE transfer is independent of the previous AE charge.
        player = TestTerminals.player(helper);
        host = new TestTerminals.StorageHost(player, 50_000.0);
        fixture = TestTerminals.open(helper, player, host, ModItems.CHARGING_MODULE.get());
        slot = fixture.slot(ModuleSemantics.CHARGING, 0);
        slot.set(feItem("normal", 0));
        beforePower = host.storedPower();
        tickCharge(fixture);
        int chargedFe = readEnergy(slot.getItem());
        helper.assertTrue(chargedFe > 0, "Charging module should inject FE into FE item (got " + chargedFe + ")");
        helper.assertTrue(host.storedPower() < beforePower, "Grid should lose AE power when charging FE item");

        helper.assertTrue(!slot.mayPlace(new ItemStack(Items.STICK)), "Non-chargeable item must be rejected");
        helper.assertTrue(!slot.mayPlace(feItem("readonly", 0)), "Read-only FE item must be rejected");
        helper.assertTrue(!slot.mayPlace(feItem("cap_zero", 0)), "Zero-capacity FE item must be rejected");

        fixture.close();
        helper.succeed();
    }

    private static void tickCharge(TestTerminals.TerminalFixture fixture) {
        fixture.tick();
        ModItems.CHARGING_MODULE.get().onTerminalTick(fixture.menu(), new ItemStack(ModItems.CHARGING_MODULE.get()));
    }

    private static void respectsGridLinkAndRefunds(GameTestHelper helper) {
        var player = TestTerminals.player(helper);
        var host = new TestTerminals.StorageHost(player, 10_000.0);
        var fixture = TestTerminals.open(helper, player, host, ModItems.CHARGING_MODULE.get());
        var slot = fixture.slot(ModuleSemantics.CHARGING, 0);

        // Disconnected link
        host.setConnected(false);
        slot.set(feItem("normal", 0));
        tickCharge(fixture);
        helper.assertTrue(readEnergy(slot.getItem()) == 0, "Disconnected terminal must not charge");

        // Inactive / absent grid
        host.setConnected(true);
        host.setGridActive(false);
        tickCharge(fixture);
        helper.assertTrue(readEnergy(slot.getItem()) == 0, "Inactive grid must not charge");
        host.setGridActive(true);
        host.setGridPresent(false);
        tickCharge(fixture);
        helper.assertTrue(readEnergy(slot.getItem()) == 0, "Missing grid must not charge");
        host.setGridPresent(true);

        // Refused FE insertion refunds extracted AE power cleanly
        slot.set(feItem("refuse", 0));
        double beforeRefuse = host.storedPower();
        tickCharge(fixture);
        helper.assertTrue(readEnergy(slot.getItem()) == 0, "Refuse test item should receive 0 FE");
        helper.assertTrue(Math.abs(host.storedPower() - beforeRefuse) < 0.001,
                "Refused FE insertion must refund full AE energy (before=" + beforeRefuse
                        + ", after=" + host.storedPower() + ")");
        fixture.close();

        // The refused attempt consumed this tick's attempt budget. A separate card tests actual partial insertion.
        player = TestTerminals.player(helper);
        host = new TestTerminals.StorageHost(player, 10_000.0);
        fixture = TestTerminals.open(helper, player, host, ModItems.CHARGING_MODULE.get());
        slot = fixture.slot(ModuleSemantics.CHARGING, 0);
        slot.set(feItem("partial", 0));
        double beforePartial = host.storedPower();
        tickCharge(fixture);
        int accepted = readEnergy(slot.getItem());
        helper.assertTrue(accepted == 3, "Partial test item should receive exactly 3 FE (got " + accepted + ")");
        double spent = beforePartial - host.storedPower();
        double expected = PowerUnit.FE.convertTo(PowerUnit.AE, accepted);
        helper.assertTrue(Math.abs(spent - expected) < 0.001,
                "Partial FE insertion must refund unused AE (spent=" + spent + ", expected=" + expected + ")");

        fixture.close();
        helper.succeed();
    }

    private static void persistsItemOnCloseAndRemoval(GameTestHelper helper) {
        var player = TestTerminals.player(helper);
        // Opening sends a real broadcast/tick, which must not recharge the persisted fixture item.
        var host = new TestTerminals.StorageHost(player, 0.0);
        var fixture = TestTerminals.open(helper, player, host, ModItems.CHARGING_MODULE.get());
        fixture.slot(ModuleSemantics.CHARGING, 0).set(feItem("normal", 10));
        fixture.reopen();
        var reopened = fixture.slot(ModuleSemantics.CHARGING, 0).getItem();
        helper.assertTrue(reopened.is(Items.BLAZE_ROD) && readEnergy(reopened) == 10,
                "Charging item and energy must persist after reopening (got " + reopened + ", "
                        + readEnergy(reopened) + " FE)");
        ItemStack card = fixture.removeCard(ModItems.CHARGING_MODULE.get());
        fixture.installCard(card);
        var reinstalled = fixture.slot(ModuleSemantics.CHARGING, 0).getItem();
        helper.assertTrue(reinstalled.is(Items.BLAZE_ROD) && readEnergy(reinstalled) == 10,
                "Charging item and energy must stay on the removed card (got " + reinstalled + ", "
                        + readEnergy(reinstalled) + " FE)");
        fixture.close();
        helper.succeed();
    }

    private static final class TestEnergy extends SnapshotJournal<Integer> implements EnergyHandler {
        private final ItemAccess access;
        private final String mode;
        private int energy;
        private int insertCalls;

        private TestEnergy(ItemStack stack, ItemAccess access) {
            this.access = access;
            var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            this.mode = tag.getStringOr(MODE_KEY, "");
            this.energy = tag.getIntOr(ENERGY_KEY, 0);
        }

        @Override
        public long getAmountAsLong() {
            return energy;
        }

        @Override
        public long getCapacityAsLong() {
            return "cap_zero".equals(mode) ? 0 : TEST_CAPACITY;
        }

        @Override
        public int insert(int amount, TransactionContext tx) {
            TransferPreconditions.checkNonNegative(amount);
            int call = insertCalls++;
            if (amount == 0 || "readonly".equals(mode) || "cap_zero".equals(mode)) return 0;
            if (call > 0 && "refuse".equals(mode)) return 0;
            int cap = TEST_CAPACITY - energy;
            int max = (call > 0 && "partial".equals(mode)) ? Math.min(3, amount) : amount;
            int added = Math.max(0, Math.min(cap, max));
            if (added > 0) {
                updateSnapshots(tx);
                energy += added;
                var current = access.getResource().toStack().copy();
                var tag = current.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                tag.putInt(ENERGY_KEY, energy);
                current.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                access.exchange(ItemResource.of(current), 1, tx);
            }
            return added;
        }

        @Override
        public int extract(int amount, TransactionContext tx) {
            return 0;
        }

        @Override
        protected Integer createSnapshot() {
            return energy;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            energy = snapshot;
        }
    }
}
