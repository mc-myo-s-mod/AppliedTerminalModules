package me.myogoo.appliedterminalmodules.gametest;

import appeng.menu.me.common.MEStorageMenu;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.slot.ExtraSlotTypeProperties;
import io.wispforest.accessories.api.slot.SlotReference;
import io.wispforest.accessories.data.EntitySlotLoader;
import io.wispforest.accessories.data.SlotTypeLoader;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.compat.accessories.AccessoriesModuleProvider;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.terminal.TerminalModuleSlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@GameTestHolder(AppliedTerminalModules.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = AppliedTerminalModules.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class AccessoriesModuleGameTests {
    private static final ResourceLocation RESTRICTED_ITEM =
            ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "gametest_restricted_accessory");

    @SubscribeEvent
    public static void registerTestAccessoryItem(RegisterEvent event) {
        if (GameTestHooks.isGametestServer() && ModList.get().isLoaded("accessories")) {
            event.register(Registries.ITEM, RESTRICTED_ITEM, () -> new Item(new Item.Properties()));
        }
    }
    private AccessoriesModuleGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void accessoriesAvailabilityMatchesOptionalDependency(GameTestHelper helper) {
        boolean loaded = ModList.get().isLoaded("accessories");
        var menu = TestTerminals.create(helper).menu();
        helper.assertTrue(ModItems.ACCESSORIES_MODULE.get().isAvailable() == loaded,
                "Accessories card availability follows the optional dependency");
        if (!loaded) {
            helper.assertTrue(TestTerminals.cardSlots(menu).stream().noneMatch(slot -> slot.mayPlace(ModItems.ACCESSORIES_MODULE.toStack()))
                    && MyotusAPI.terminalModules().slots(menu, ModItems.ACCESSORIES_MODULE.get()).isEmpty(),
                    "Without Accessories the card is not installable and no optional provider loads");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void accessoriesUsesOrderedFunctionalSlotsAndNativeRestrictions(GameTestHelper helper) {
        if (ModList.get().isLoaded("accessories")) AccessoriesChecks.validation(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void accessoriesRebindsReplacementAndPreservesGearOnCardRemoval(GameTestHelper helper) {
        if (ModList.get().isLoaded("accessories")) AccessoriesChecks.replacementAndRemoval(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void accessoriesShrinkDisablesStaleSlotsAndClosesMenu(GameTestHelper helper) {
        if (ModList.get().isLoaded("accessories")) AccessoriesChecks.shrink(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void accessoriesRejectsSameCountIdentifierReplacement(GameTestHelper helper) {
        if (ModList.get().isLoaded("accessories")) AccessoriesChecks.identifierReplacement(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void accessoriesCloneCopiesVanillaStackAndProtectsWirelessHost(GameTestHelper helper) {
        if (ModList.get().isLoaded("accessories")) AccessoriesChecks.cloneAndHostLock(helper);
        helper.succeed();
    }

    /** Keep optional types out of the outer class, which is scanned with Accessories absent too. */
    private static final class AccessoriesChecks {
        private static final String PRIMARY = "appliedterminalmodules_test_a";
        private static final String OTHER = "appliedterminalmodules_test_z";
        private static final Accessory RESTRICTED =
                new Accessory() {
                    @Override
                    public boolean canEquip(ItemStack stack, SlotReference reference) {
                        return false;
                    }

                    @Override
                    public boolean canUnequip(ItemStack stack, SlotReference reference) {
                        return false;
                    }

                    @Override
                    public int maxStackSize(ItemStack stack) { return 2; }
                };

        private record Fixture(ServerPlayer player, MEStorageMenu menu, AccessoriesCapability capability,
                AccessoriesContainer primary) {
            AccessoriesContainer container(String name) {
                var container = capability.getContainers().get(name);
                if (container == null) throw new IllegalStateException("Accessories did not load test slot " + name);
                return container;
            }
        }

        private static void withSlots(GameTestHelper helper, Consumer<Fixture> check) {
            helper.assertTrue(GameTestHooks.isGametestServer(), "Accessories fixture requires the isolated GameTest server");
            var original = helper.getLevel().getServer().getResourceManager();
            var originalBindings = snapshotEntityBindings();
            try {
                loadLayout(PRIMARY);
                var player = TestTerminals.player(helper);
                var capability = AccessoriesCapability.get(player);
                helper.assertTrue(capability != null, "Player must have an Accessories capability");
                var primary = capability.getContainers().get(PRIMARY);
                var other = capability.getContainers().get(OTHER);
                helper.assertTrue(primary != null && primary.getSize() == 2 && other != null && other.getSize() == 1,
                        "The test datapack must create the two native test containers with sizes two and one");
                helper.assertTrue(EntitySlotLoader.getEntitySlots(player).keySet().stream().limit(2).toList()
                                .equals(List.of(OTHER, PRIMARY)),
                        "Native bindings must present the equal-priority test slots in reverse identifier order");
                check.accept(new Fixture(player, TestTerminals.menu(helper, player), capability, primary));
            } finally {
                reload(SlotTypeLoader.INSTANCE, original);
                try (var resources = packResources(bindingResources(originalBindings))) {
                    reload(EntitySlotLoader.INSTANCE, resources);
                }
                helper.assertTrue(snapshotEntityBindings().equals(originalBindings),
                        "The test must restore the original Accessories entity bindings");
            }
        }

        private static Map<ResourceLocation, List<String>> snapshotEntityBindings() {
            // Runtime reloads have no Accessories tag lookup context. Save the resolved entity IDs and order.
            Map<ResourceLocation, List<String>> bindings = new LinkedHashMap<>();
            EntitySlotLoader.INSTANCE.getEntitySlotData(false).forEach((entity, slots) ->
                    bindings.put(BuiltInRegistries.ENTITY_TYPE.getKey(entity), List.copyOf(slots.keySet())));
            return bindings;
        }

        private static Map<String, String> bindingResources(Map<ResourceLocation, List<String>> bindings) {
            Map<String, String> resources = new LinkedHashMap<>();
            bindings.forEach((id, slots) -> {
                var entities = new JsonArray();
                entities.add(id.toString());
                var names = new JsonArray();
                // Accessories registers strict slots itself and rejects their use in data packs.
                slots.stream().filter(slot -> !ExtraSlotTypeProperties.getProperty(slot, false).strictMode())
                        .forEach(names::add);
                if (names.isEmpty()) return;
                var binding = new JsonObject();
                binding.add("entities", entities);
                binding.add("slots", names);
                resources.put("accessories/entity/" + id.getNamespace() + "/" + id.getPath() + ".json",
                        binding.toString());
            });
            return resources;
        }

        private static void loadLayout(String primary) {
            // Reverse the slot binding order to exercise the terminal's identifier tie-break.
            try (var resources = packResources(Map.of(
                    "accessories/slot/" + primary + ".json", slotDefinition(2),
                    "accessories/slot/" + OTHER + ".json", slotDefinition(1),
                    "accessories/entity/player.json", """
                            {"entities":["minecraft:player"],"slots":["%s","%s"]}
                            """.formatted(OTHER, primary)))) {
                reload(SlotTypeLoader.INSTANCE, resources);
                reload(EntitySlotLoader.INSTANCE, resources);
            }
        }

        private static String slotDefinition(int size) {
            return """
                    {"amount":%d,"operation":"set","order":0,"validators":["accessories:all"]}
                    """.formatted(size);
        }

        private static MultiPackResourceManager packResources(Map<String, String> data) {
            return new MultiPackResourceManager(PackType.SERVER_DATA, List.of(new SlotPack(data)));
        }

        private static void reload(PreparableReloadListener listener, ResourceManager resources) {
            listener.reload(CompletableFuture::completedFuture, resources, InactiveProfiler.INSTANCE,
                    InactiveProfiler.INSTANCE, Runnable::run, Runnable::run).join();
        }

        private static void resetContainers(Fixture fixture) {
            var player = fixture.player();
            var connection = player.connection;
            try {
                // The embedded player has no negotiated Accessories payloads.
                player.connection = null;
                AccessoriesCapability.get(player).reset(true);
            } finally {
                player.connection = connection;
            }
        }

        private record SlotPack(Map<String, String> data) implements PackResources {
            private static final String NAMESPACE = AppliedTerminalModules.MOD_ID;

            private static IoSupplier<InputStream> stream(String json) {
                return () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
            }

            @Override public IoSupplier<InputStream> getRootResource(String... path) { return null; }

            @Override
            public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
                if (type != PackType.SERVER_DATA || !NAMESPACE.equals(id.getNamespace())) return null;
                var json = data.get(id.getPath());
                return json == null ? null : stream(json);
            }

            @Override
            public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
                if (type != PackType.SERVER_DATA || !NAMESPACE.equals(namespace)) return;
                data.forEach((name, json) -> {
                    if (name.startsWith(path + "/")) {
                        output.accept(ResourceLocation.fromNamespaceAndPath(namespace, name), stream(json));
                    }
                });
            }

            @Override
            public Set<String> getNamespaces(PackType type) {
                return type == PackType.SERVER_DATA ? Set.of(NAMESPACE) : Set.of();
            }

            @Override public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) { return null; }

            @Override
            public PackLocationInfo location() {
                return new PackLocationInfo("atm_accessories_gametest", Component.literal("ATM Accessories GameTest"),
                        PackSource.DEFAULT, Optional.empty());
            }

            @Override public void close() {}
        }

        private static void validation(GameTestHelper helper) {
            withSlots(helper, fixture -> {
                var menu = fixture.menu();
                var slots = menu.getSlots(ModuleSemantics.ACCESSORIES);
                int functionalSlots = fixture.capability().getContainers().values().stream()
                        .mapToInt(AccessoriesContainer::getSize).sum();
                helper.assertTrue(slots.size() == functionalSlots && slots.stream().noneMatch(Slot::isActive),
                        "Every functional slot, including native armor slots, is registered and inactive without the card");
                fixture.primary().getAccessories().setItem(0, new ItemStack(Items.IRON_INGOT));
                fixture.primary().getAccessories().setItem(1, new ItemStack(Items.GOLD_INGOT));
                fixture.primary().getCosmeticAccessories().setItem(0, new ItemStack(Items.EMERALD));
                fixture.container(OTHER).getAccessories().setItem(0, new ItemStack(Items.REDSTONE));
                TestTerminals.install(menu, ModItems.ACCESSORIES_MODULE.get());
                helper.assertTrue(slots.get(0).getItem().is(Items.IRON_INGOT)
                        && slots.get(1).getItem().is(Items.GOLD_INGOT)
                        && slots.get(2).getItem().is(Items.REDSTONE)
                        && new AccessoriesModuleProvider().isLayoutValid(menu),
                        "Equal-priority types sort by identifier, then functional slot index");
                var slot = slots.getFirst();
                var item = BuiltInRegistries.ITEM.getOptional(RESTRICTED_ITEM).orElseThrow();
                AccessoriesAPI.registerAccessory(item, RESTRICTED);
                var restricted = new ItemStack(item);
                helper.assertTrue(slot.mayPlace(new ItemStack(Items.STICK))
                        && !slot.mayPlace(restricted)
                        && slot.getMaxStackSize(restricted) == 2,
                        "Native Accessories canEquip and maxStackSize remain authoritative");
                fixture.primary().getAccessories().setItem(0, restricted);
                helper.assertTrue(!slot.mayPickup(fixture.player()) && slot.remove(1).isEmpty(),
                        "Accessory-specific canUnequip blocks direct removal");
                var cursed = new ItemStack(Items.IRON_HELMET);
                cursed.enchant(fixture.player().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.BINDING_CURSE), 1);
                fixture.primary().getAccessories().setItem(0, cursed);
                menu.clicked(slot.index, 0, ClickType.PICKUP, fixture.player());
                menu.quickMoveStack(fixture.player(), slot.index);
                helper.assertTrue(!slot.mayPickup(fixture.player()) && slot.remove(1).isEmpty()
                        && ItemStack.matches(slot.getItem(), cursed) && menu.getCarried().isEmpty(),
                        "Binding curse blocks pickup, shift-click and direct removal");
            });
        }

        private static void replacementAndRemoval(GameTestHelper helper) {
            withSlots(helper, fixture -> {
                var menu = fixture.menu();
                var slots = menu.getSlots(ModuleSemantics.ACCESSORIES);
                int count = menu.slots.size();
                int index = slots.getFirst().index;
                TestTerminals.install(menu, ModItems.ACCESSORIES_MODULE.get());
                fixture.primary().getAccessories().setItem(0, new ItemStack(Items.IRON_INGOT));
                helper.assertTrue(slots.getFirst().getItem().is(Items.IRON_INGOT), "Bind initial live inventory");
                resetContainers(fixture);
                var replacement = fixture.container(PRIMARY);
                helper.assertTrue(replacement != fixture.primary(), "Native reset must replace the full container");
                replacement.getAccessories().setItem(0, new ItemStack(Items.GOLD_INGOT));
                helper.assertTrue(new AccessoriesModuleProvider().isLayoutValid(menu)
                        && slots.getFirst().getItem().is(Items.GOLD_INGOT),
                        "Same-layout full container replacement rebinds permanent slots");
                slots.getFirst().set(new ItemStack(Items.REDSTONE));
                helper.assertTrue(replacement.getAccessories().getItem(0).is(Items.REDSTONE)
                        && fixture.primary().getAccessories().getItem(0).is(Items.IRON_INGOT),
                        "Writes after replacement affect only the new live inventory");
                TestTerminals.cardSlot(menu).set(ItemStack.EMPTY);
                helper.assertTrue(slots.stream().noneMatch(Slot::isActive)
                        && slots.getFirst().remove(1).isEmpty() && !slots.getFirst().mayPlace(new ItemStack(Items.STICK)),
                        "Card removal disables stale slot IDs without deleting equipment");
                slots.getFirst().set(new ItemStack(Items.LAPIS_LAZULI));
                helper.assertTrue(replacement.getAccessories().getItem(0).is(Items.LAPIS_LAZULI)
                        && menu.slots.size() == count && slots.getFirst().index == index,
                        "Authoritative updates still write live contents with the card removed; packet indices stay fixed");
                TestTerminals.install(menu, ModItems.ACCESSORIES_MODULE.get());
                helper.assertTrue(slots.stream().allMatch(Slot::isActive), "Reinstall activates unchanged slots");
            });
        }

        private static void shrink(GameTestHelper helper) {
            withSlots(helper, fixture -> {
                var menu = fixture.menu();
                var slots = menu.getSlots(ModuleSemantics.ACCESSORIES);
                TestTerminals.install(menu, ModItems.ACCESSORIES_MODULE.get());
                fixture.primary().getAccessories().setItem(0, new ItemStack(Items.IRON_INGOT));
                var oldInventory = fixture.primary().getAccessories();
                fixture.primary().addTransientModifier(new AttributeModifier(
                        ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "test_shrink"),
                        -1, AttributeModifier.Operation.ADD_VALUE));
                helper.assertTrue(fixture.primary().getSize() == 1
                        && fixture.primary().getAccessories() != oldInventory
                        && slots.getFirst().getItem().is(Items.IRON_INGOT)
                        && !slots.get(1).isActive() && slots.get(1).getItem().isEmpty()
                        && slots.get(1).remove(1).isEmpty() && !new AccessoriesModuleProvider().isLayoutValid(menu),
                        "Native resize rebinds remaining inventory and disables the removed slot safely");
                TestTerminals.broadcast(helper, menu);
                helper.assertTrue(fixture.player().containerMenu == fixture.player().inventoryMenu,
                        "Changed Accessories slot count closes the menu instead of changing packet indices");
            });
        }

        private static void identifierReplacement(GameTestHelper helper) {
            withSlots(helper, fixture -> {
                var menu = fixture.menu();
                var slots = menu.getSlots(ModuleSemantics.ACCESSORIES);
                TestTerminals.install(menu, ModItems.ACCESSORIES_MODULE.get());
                fixture.primary().getAccessories().setItem(0, new ItemStack(Items.IRON_INGOT));
                String replacementName = PRIMARY + "_replacement";
                loadLayout(replacementName);
                resetContainers(fixture);
                var replacement = fixture.container(replacementName);
                replacement.getAccessories().setItem(0, new ItemStack(Items.GOLD_INGOT));
                var nativeBindings = EntitySlotLoader.getEntitySlots(fixture.player());
                helper.assertTrue(!nativeBindings.containsKey(PRIMARY) && nativeBindings.containsKey(replacementName),
                        "The native reload must replace the old entity slot binding");
                int replacementSlotCount = new AccessoriesModuleProvider().createSlots(menu).size();
                helper.assertTrue(replacement.getSize() == fixture.primary().getSize()
                                && replacementSlotCount == slots.size(),
                        "The new identifier must preserve the old layout's slot count");
                helper.assertTrue(!new AccessoriesModuleProvider().isLayoutValid(menu)
                        && !slots.getFirst().isActive() && slots.getFirst().getItem().isEmpty()
                        && slots.getFirst().remove(1).isEmpty()
                        && replacement.getAccessories().getItem(0).is(Items.GOLD_INGOT),
                        "Same-count identifier replacement invalidates layout and cannot mutate replacement gear");
                TestTerminals.broadcast(helper, menu);
                helper.assertTrue(fixture.player().containerMenu == fixture.player().inventoryMenu,
                        "Identifier replacement requests reopening");
            });
        }

        private static void cloneAndHostLock(GameTestHelper helper) {
            withSlots(helper, fixture -> {
                var menu = fixture.menu();
                TestTerminals.install(menu, ModItems.ACCESSORIES_MODULE.get());
                var slot = menu.getSlots(ModuleSemantics.ACCESSORIES).getFirst();
                var source = new ItemStack(Items.EMERALD);
                source.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                        net.minecraft.network.chat.Component.literal("Accessories clone"));
                fixture.primary().getAccessories().setItem(0, source);
                fixture.player().getAbilities().instabuild = true;
                menu.clicked(slot.index, 2, ClickType.CLONE, fixture.player());
                helper.assertTrue(menu.getCarried() != source
                        && ItemStack.isSameItemSameComponents(menu.getCarried(), source)
                        && menu.getCarried().getCount() == source.getMaxStackSize() && source.getCount() == 1,
                        "Creative clone preserves components, copies at vanilla item max, and does not unequip");
                menu.setCarried(ItemStack.EMPTY);
                var hostStack = new ItemStack(Items.STICK);
                fixture.primary().getAccessories().setItem(0, hostStack);
                var lockedMenu = TestTerminals.menu(helper, fixture.player(), new LockedHost(fixture.player(), hostStack));
                TestTerminals.install(lockedMenu, ModItems.ACCESSORIES_MODULE.get());
                var locked = lockedMenu.getSlots(ModuleSemantics.ACCESSORIES).getFirst();
                for (var click : new ClickType[]{ClickType.PICKUP, ClickType.QUICK_MOVE, ClickType.SWAP,
                        ClickType.CLONE, ClickType.THROW, ClickType.PICKUP_ALL}) {
                    lockedMenu.clicked(locked.index, click == ClickType.CLONE ? 2 : 0, click, fixture.player());
                }
                helper.assertTrue(!locked.mayPickup(fixture.player()) && !locked.mayPlace(new ItemStack(Items.STICK))
                        && locked.remove(1).isEmpty() && lockedMenu.getCarried().isEmpty()
                        && locked.getItem() == hostStack
                        && new AccessoriesModuleProvider().getCloneStack(((TerminalModuleSlot) locked).getDelegate()).isEmpty(),
                        "An equipped wireless menu host cannot be picked up, shifted, swapped, thrown, or cloned");
            });
        }

        private static final class LockedHost extends TestTerminals.TestHost {
            private ItemStack stack;

            private LockedHost(ServerPlayer player, ItemStack stack) {
                super(player);
                this.stack = stack;
            }

            @Override
            public ItemStack getItemStack() { return stack == null ? super.getItemStack() : stack; }
        }
    }
}
