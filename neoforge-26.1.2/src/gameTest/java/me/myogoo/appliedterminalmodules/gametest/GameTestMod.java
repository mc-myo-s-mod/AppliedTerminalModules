package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod("appliedterminalmodules_gametest")
public final class GameTestMod {
    public static final Identifier STRUCTURE = Identifier.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "empty");
    private static final Holder<TestEnvironmentDefinition<?>> DEFAULT_ENV =
            Holder.direct(new TestEnvironmentDefinition.AllOf());

    public record TestRegistration(String name, int timeoutTicks, Consumer<GameTestHelper> runner) {
        public TestRegistration(String name, Consumer<GameTestHelper> runner) {
            this(name, 100, runner);
        }
    }

    public GameTestMod(IEventBus modEventBus) {
        modEventBus.addListener(RegisterEvent.class, event -> {
            if (event.getRegistryKey() == Registries.TEST_INSTANCE_TYPE) {
                event.register(Registries.TEST_INSTANCE_TYPE,
                        Identifier.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "gametest"),
                        () -> AtmGameTestInstance.CODEC);
            }
        });
        modEventBus.addListener(RegisterGameTestsEvent.class, GameTestMod::registerTests);
        modEventBus.addListener(RegisterCapabilitiesEvent.class, ChargingModuleGameTests::registerCapabilities);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "default"));
        Stream.of(
                EquipmentModuleGameTests.registrations(),
                ChestModuleGameTests.registrations(),
                CraftingModuleGameTests.registrations(),
                WorkstationModuleGameTests.registrations(),
                LoomCartographyGameTests.registrations(),
                ChargingModuleGameTests.registrations(),
                RestockModuleGameTests.registrations(),
                RecipeTransferGameTests.registrations(),
                WorkstationTransferGameTests.registrations(),
                CuriosModuleGameTests.registrations()
        ).flatMap(List::stream).forEach(reg -> event.registerTest(
                Identifier.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, reg.name()),
                new AtmGameTestInstance(
                        new TestData<>(env, STRUCTURE, reg.timeoutTicks(), 0, true, Rotation.NONE, false, 1, 1, false, 0),
                        reg.runner())));
    }

    private static final class AtmGameTestInstance extends GameTestInstance {
        public static final MapCodec<AtmGameTestInstance> CODEC = MapCodec.unit(new AtmGameTestInstance(
                new TestData<>(DEFAULT_ENV, STRUCTURE, 100, 0, true, Rotation.NONE, false, 1, 1, false, 0),
                helper -> {}));
        private final Consumer<GameTestHelper> runner;

        private AtmGameTestInstance(TestData<Holder<TestEnvironmentDefinition<?>>> info,
                Consumer<GameTestHelper> runner) {
            super(info);
            this.runner = runner;
        }

        @Override
        public void run(GameTestHelper helper) {
            runner.accept(helper);
        }

        @Override
        public MapCodec<? extends GameTestInstance> codec() {
            return CODEC;
        }

        @Override
        protected net.minecraft.network.chat.MutableComponent typeDescription() {
            return Component.literal("Applied Terminal Modules GameTest");
        }
    }
}
