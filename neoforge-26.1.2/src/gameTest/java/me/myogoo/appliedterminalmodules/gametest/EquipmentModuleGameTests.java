package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class EquipmentModuleGameTests {
    private EquipmentModuleGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("equipment_module_slots_reflect_armor_and_offhand",
                        EquipmentModuleGameTests::slotsReflectArmorAndOffhand),
                new GameTestMod.TestRegistration("equipment_module_reopen_keeps_live_bindings",
                        EquipmentModuleGameTests::reopenKeepsLiveBindings)
        );
    }

    private static void slotsReflectArmorAndOffhand(GameTestHelper helper) {
        var player = TestTerminals.player(helper);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        player.getInventory().getNonEquipmentItems().set(0, new ItemStack(Items.DIAMOND_CHESTPLATE));

        var fixture = TestTerminals.open(helper, player, ModItems.EQUIPMENT_MODULE.get());
        var slots = fixture.slots(ModuleSemantics.EQUIPMENT);
        helper.assertTrue(slots.size() == 5, "Expected 5 equipment slots");
        helper.assertTrue(slots.get(0).getItem().is(Items.IRON_HELMET), "Slot 0 should mirror helmet");
        helper.assertTrue(slots.get(4).getItem().is(Items.SHIELD), "Slot 4 should mirror offhand");

        var chestSlot = slots.get(1);
        var invSlot = player.containerMenu.slots.stream()
                .filter(s -> s.container == player.getInventory() && s.getContainerSlot() == 0)
                .findFirst().orElseThrow();
        fixture.click(invSlot, ContainerInput.PICKUP);
        fixture.click(chestSlot, ContainerInput.PICKUP);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE),
                "Chestplate placed in equipment slot should equip onto player");

        fixture.click(slots.get(4), ContainerInput.QUICK_MOVE);
        helper.assertTrue(player.getOffhandItem().isEmpty(), "Shift-click should unequip offhand");
        fixture.close();
        helper.succeed();
    }

    private static void reopenKeepsLiveBindings(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.EQUIPMENT_MODULE.get());
        fixture.player().setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
        helper.assertTrue(fixture.slot(ModuleSemantics.EQUIPMENT, 3).getItem().is(Items.GOLDEN_BOOTS),
                "Boots slot should update live");
        fixture.reopen();
        helper.assertTrue(fixture.slots(ModuleSemantics.EQUIPMENT).size() == 5,
                "Reopened terminal should restore all 5 equipment slots");
        helper.assertTrue(fixture.slot(ModuleSemantics.EQUIPMENT, 3).getItem().is(Items.GOLDEN_BOOTS),
                "Reopened slot 3 should preserve equipped boots");
        fixture.close();
        helper.succeed();
    }
}
