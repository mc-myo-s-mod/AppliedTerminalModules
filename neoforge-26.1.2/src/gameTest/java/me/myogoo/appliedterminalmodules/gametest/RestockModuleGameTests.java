package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.RestockModule;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class RestockModuleGameTests {
    private RestockModuleGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("restock_card_edits_are_isolated",
                        RestockModuleGameTests::cardEditsAreIsolated),
                new GameTestMod.TestRegistration("restock_configures_adjusts_fills_and_clears",
                        RestockModuleGameTests::configuresAdjustsFillsAndClears),
                new GameTestMod.TestRegistration("restock_persists_across_reopen_and_respects_link",
                        RestockModuleGameTests::persistsAndRespectsLink)
        );
    }

    private static void cardEditsAreIsolated(GameTestHelper helper) {
        var module = ModItems.RESTOCK_MODULE.get();
        var fixture = TestTerminals.open(helper, module);
        var menu = fixture.menu();
        var cards = MyotusAPI.terminalCards();
        cards.installedCard(menu, module).orElseThrow().setCount(0);
        helper.assertTrue(cards.canEditInstalledCard(menu, module)
                        && !cards.updateInstalledCard(menu, module, draft -> draft.setCount(0)),
                "Reading or editing the card count must not remove the installed card");

        var retained = new AtomicReference<ItemStack>();
        helper.assertTrue(cards.updateInstalledCard(menu, module, draft -> {
            retained.set(draft);
            draft.set(DataComponents.CUSTOM_NAME, Component.literal("first"));
        }), "A live card should accept a metadata edit");
        retained.get().setCount(0);
        helper.assertTrue(RestockModule.cardSnapshot(menu).getHoverName().getString().equals("first"),
                "The editor cannot keep a mutable reference to the installed stack");

        boolean stale = cards.updateInstalledCard(menu, module, draft -> {
            draft.set(DataComponents.CUSTOM_NAME, Component.literal("stale"));
            cards.updateInstalledCard(menu, module, newer -> newer.set(DataComponents.CUSTOM_NAME, Component.literal("newer")));
        });
        helper.assertTrue(!stale && RestockModule.cardSnapshot(menu).getHoverName().getString().equals("newer"),
                "A stale edit must not overwrite a newer replacement");
        fixture.close();
        helper.succeed();
    }

    private static void configuresAdjustsFillsAndClears(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.RESTOCK_MODULE.get());
        int id = fixture.menu().containerId;

        fixture.menu().setCarried(new ItemStack(Items.COBBLESTONE, 16));
        RestockModule.handle(fixture.player(), id, RestockModule.CONFIGURE, 0, 0);
        fixture.menu().setCarried(ItemStack.EMPTY);

        var entry = RestockModule.entries(fixture.menu()).getFirst();
        helper.assertTrue(entry.template().is(Items.COBBLESTONE) && entry.target() == 16,
                "Configure should set template cobblestone with target 16");

        RestockModule.handle(fixture.player(), id, RestockModule.ADJUST, 0, 64);
        RestockModule.handle(fixture.player(), id, RestockModule.ADJUST, 0, -1);
        RestockModule.handle(fixture.player(), id, RestockModule.ADJUST, 0, 5); // invalid delta ignored
        helper.assertTrue(RestockModule.entries(fixture.menu()).getFirst().target() == 79,
                "Adjust should update target to 79");

        fixture.player().getInventory().getNonEquipmentItems().set(0, new ItemStack(Items.COBBLESTONE, 10));
        fixture.storage().add(Items.COBBLESTONE, 200);
        RestockModule.handle(fixture.player(), id, RestockModule.FILL, 0, 0);

        int count = RestockModule.count(fixture.menu(), new ItemStack(Items.COBBLESTONE));
        helper.assertTrue(count == 79, "Restock fill should top inventory up to 79 (got " + count + ")");
        helper.assertTrue(fixture.storage().amount(Items.COBBLESTONE) == 131,
                "ME storage should have 131 cobblestone left (got " + fixture.storage().amount(Items.COBBLESTONE) + ")");

        RestockModule.handle(fixture.player(), id, RestockModule.CLEAR, 0, 0);
        helper.assertTrue(RestockModule.entries(fixture.menu()).getFirst().template().isEmpty(),
                "Clear should wipe restock entry");
        fixture.close();
        helper.succeed();
    }

    private static void persistsAndRespectsLink(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.RESTOCK_MODULE.get());
        int id = fixture.menu().containerId;
        fixture.menu().setCarried(new ItemStack(Items.TORCH, 32));
        RestockModule.handle(fixture.player(), id, RestockModule.CONFIGURE, 2, 0);
        fixture.menu().setCarried(ItemStack.EMPTY);

        fixture.reopen();
        var restored = RestockModule.entries(fixture.menu()).get(2);
        helper.assertTrue(restored.template().is(Items.TORCH) && restored.target() == 32,
                "Restock configuration should persist on card across terminal reopen");

        fixture.storage().add(Items.TORCH, 64);
        fixture.host().setConnected(false);
        RestockModule.handle(fixture.player(), fixture.menu().containerId, RestockModule.FILL, 0, 0);
        helper.assertTrue(RestockModule.count(fixture.menu(), new ItemStack(Items.TORCH)) == 0,
                "Disconnected terminal must not restock");

        fixture.host().setConnected(true);
        RestockModule.handle(fixture.player(), fixture.menu().containerId, RestockModule.FILL, 0, 0);
        helper.assertTrue(RestockModule.count(fixture.menu(), new ItemStack(Items.TORCH)) == 32,
                "Reconnected terminal should restock 32 torches");
        fixture.close();
        helper.succeed();
    }
}
