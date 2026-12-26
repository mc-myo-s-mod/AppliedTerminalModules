package me.myogoo.appliedterminalmodules.gametest;

import codechicken.enderstorage.api.Frequency;
import codechicken.enderstorage.tile.TileEnderChest;
import codechicken.lib.colour.EnumColour;
import edivad.dimstorage.blockentities.BlockEntityDimChest;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import shetiphian.enderchests.common.tileentity.TileEntityEnderChest;

import static me.myogoo.appliedterminalmodules.gametest.ChestModuleChecks.checkPrivateChest;
import static me.myogoo.appliedterminalmodules.gametest.ChestModuleChecks.checkPublicChest;
import static me.myogoo.appliedterminalmodules.gametest.ChestModuleChecks.checkTeamChest;
import static me.myogoo.appliedterminalmodules.gametest.ChestModuleChecks.placeChest;

@GameTestHolder(AppliedTerminalModules.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChestModuleGameTests {
    private ChestModuleGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void vanillaEnderChestUsesLivePlayerStorageAndRejectsStaleClicks(GameTestHelper helper) {
        ChestModuleChecks.checkVanilla(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void enderStorageBindsAndEnforcesOwnership(GameTestHelper helper) {
        if (ModList.get().isLoaded("enderstorage")) {
            EnderStorageChecks.run(helper);
        } else {
            ChestModuleChecks.checkUnavailable(helper, ChestKind.ENDER_STORAGE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void enderChestsBindsAndEnforcesOwnership(GameTestHelper helper) {
        if (ModList.get().isLoaded("enderchests")) {
            EnderChestsChecks.run(helper);
        } else {
            ChestModuleChecks.checkUnavailable(helper, ChestKind.ENDER_CHESTS);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void dimStorageBindsAndEnforcesOwnership(GameTestHelper helper) {
        if (ModList.get().isLoaded("dimstorage")) {
            DimStorageChecks.run(helper);
        } else {
            ChestModuleChecks.checkUnavailable(helper, ChestKind.DIM_STORAGE);
        }
        helper.succeed();
    }

    // Keep optional API references in nested classes reached only after the ModList guards.
    private static final class EnderStorageChecks {
        private static void run(GameTestHelper helper) {
            var owner = TestTerminals.player(helper);
            var other = TestTerminals.player(helper);
            var kind = ChestKind.ENDER_STORAGE;
            var chest = (TileEnderChest) placeChest(helper, "enderstorage", "ender_chest");
            var frequency = new Frequency(EnumColour.RED, EnumColour.CYAN, EnumColour.BROWN);
            chest.setFreq(frequency);
            var publicInventory = chest.getStorage();
            var publicCard = checkPublicChest(helper, owner, other, kind, chest.getBlockPos(), "e9c", publicInventory);
            chest.setFreq(frequency.copy().setOwner(owner));
            checkPrivateChest(helper, publicCard, owner, other, kind, chest.getBlockPos(), "e9c",
                    chest.getStorage(), publicInventory);
        }
    }

    private static final class EnderChestsChecks {
        private static void run(GameTestHelper helper) {
            var owner = TestTerminals.player(helper);
            var other = TestTerminals.player(helper);
            var kind = ChestKind.ENDER_CHESTS;
            var chest = (TileEntityEnderChest) placeChest(helper, "enderchests", "ender_chest");
            String frequency = "B6D";
            chest.setCode(frequency);
            var publicInventory = chest.getChest();
            var publicCard = checkPublicChest(helper, owner, other, kind, chest.getBlockPos(), frequency, publicInventory);
            chest.setOwner(owner, new ItemStack(Items.DIAMOND));
            checkPrivateChest(helper, publicCard, owner, other, kind, chest.getBlockPos(), frequency,
                    chest.getChest(), publicInventory);
            // The embedded menu connection does not negotiate ShetiPhianCore's team sync payload.
            var leader = new FakePlayer(helper.getLevel(), owner.getGameProfile());
            checkTeamChest(helper, owner, leader, chest.getBlockPos(), frequency, team -> {
                chest.setOwner(team, team, new ItemStack(Items.EMERALD));
                return chest.getChest();
            });
        }
    }

    private static final class DimStorageChecks {
        private static void run(GameTestHelper helper) {
            var owner = TestTerminals.player(helper);
            var other = TestTerminals.player(helper);
            var kind = ChestKind.DIM_STORAGE;
            var chest = (BlockEntityDimChest) placeChest(helper, "dimstorage", "dimensional_chest");
            int channel = 37;
            String frequency = Integer.toString(channel);
            chest.setFrequency(new edivad.dimstorage.api.Frequency(channel));
            var publicInventory = chest.getStorage();
            var publicCard = checkPublicChest(helper, owner, other, kind, chest.getBlockPos(), frequency, publicInventory);
            chest.setFrequency(new edivad.dimstorage.api.Frequency(owner, channel));
            checkPrivateChest(helper, publicCard, owner, other, kind, chest.getBlockPos(), frequency,
                    chest.getStorage(), publicInventory);
        }
    }
}
