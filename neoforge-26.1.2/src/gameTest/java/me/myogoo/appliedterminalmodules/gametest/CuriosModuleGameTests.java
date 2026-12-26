package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import top.theillusivec4.curios.api.CuriosApi;

final class CuriosModuleGameTests {
    private CuriosModuleGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("curios_module_reflects_availability_and_slots",
                        CuriosModuleGameTests::reflectsAvailabilityAndSlots)
        );
    }

    private static void reflectsAvailabilityAndSlots(GameTestHelper helper) {
        helper.assertTrue(!ModItems.ACCESSORIES_MODULE.get().isAvailable(),
                "Accessories module must be unavailable on 26.1.2");
        boolean curiosLoaded = ModList.get().isLoaded("curios");
        helper.assertTrue(ModItems.CURIOS_MODULE.get().isAvailable() == curiosLoaded,
                "Curios module availability must match Curios mod presence");

        var fixture = TestTerminals.open(helper, ModItems.CURIOS_MODULE.get());
        if (!curiosLoaded) {
            helper.assertTrue(fixture.slots(ModuleSemantics.CURIOS).isEmpty(),
                    "Unavailable curios module must not register terminal slots");
            fixture.close();
            helper.succeed();
            return;
        }

        int expected = CuriosApi.getCuriosInventory(fixture.player()).map(inv -> inv.getCurios().values().stream()
                .filter(handler -> handler.isVisible())
                .mapToInt(handler -> handler.getStacks().getSlots()).sum()).orElse(0);
        var slots = fixture.slots(ModuleSemantics.CURIOS);
        helper.assertTrue(slots.size() == expected,
                "Curios slots should match visible Curios inventory (expected=" + expected + ", got=" + slots.size() + ")");
        fixture.reopen();
        helper.assertTrue(fixture.slots(ModuleSemantics.CURIOS).size() == expected,
                "Reopened terminal should preserve Curios slots");
        fixture.close();
        helper.succeed();
    }
}
