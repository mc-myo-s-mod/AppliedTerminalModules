package me.myogoo.appliedterminalmodules.verification;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import com.mojang.logging.LogUtils;
import guideme.Guides;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import guideme.color.SymbolicColor;
import guideme.document.block.LytVisitor;
import guideme.document.flow.LytFlowContent;
import guideme.indices.ItemIndex;
import guideme.indices.CategoryIndex;
import guideme.ui.GuideUiHost;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.client.ModulePanelStyle;
import me.myogoo.appliedterminalmodules.gametest.ViewerSmoke;
import me.myogoo.appliedterminalmodules.gametest.PanelSmoke;
import me.myogoo.appliedterminalmodules.gametest.WorkstationPanelSmoke;
import me.myogoo.appliedterminalmodules.gametest.RestockPanelSmoke;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Development source set only; opt in with -Pclient_smoke=true. Never included in normal builds. */
@EventBusSubscriber(modid = AppliedTerminalModules.MOD_ID, value = Dist.CLIENT)
public final class ClientSmoke {
    private static final String[] LANGUAGES = {"en_us", "ko_kr"};
    private static final String[] PAGES = {"index", "equipment_module", "crafting_module", "curios_module",
            "stonecutting_module", "anvil_module", "charging_module", "smithing_module", "grindstone_module",
            "accessories_module", "restock_module", "loom_module", "cartography_module",
            "ender_chest_module", "ender_chests_module", "ender_storage_module", "dim_storage_module"};
    private static boolean started;
    private static CardPreview cardPreview;
    private static Screen previousScreen;
    private static boolean cardsChecked;
    private static boolean viewerChecked;
    private static boolean panelsChecked;
    private static boolean workstationsChecked;
    private static boolean restockChecked;
    private static int ticks, languageIndex, pageIndex, pageTicks;
    private static CompletableFuture<Void> reload;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("appliedterminalmodules.clientSmoke")) return;
        // Minecraft can finish another tick after stop() has been requested.
        if (languageIndex >= LANGUAGES.length) return;
        var client = Minecraft.getInstance();
        if (++ticks > 3600) throw new IllegalStateException("ATM client smoke timed out");
        if (!started) {
            if (!(client.screen instanceof TitleScreen) || client.getOverlay() != null) return;
            started = true;
            client.options.pauseOnLostFocus = false;
            client.createWorldOpenFlows().openWorld("ATM-Smoke", () -> {
                throw new IllegalStateException("Cannot open isolated ATM-Smoke world");
            });
            return;
        }
        if (client.level == null || client.player == null || client.getOverlay() != null) return;
        if (!cardsChecked && !captureCards(client)) return;
        if (!viewerChecked) {
            viewerChecked = ViewerSmoke.check();
            if (!viewerChecked) {
                if (ticks % 100 == 0) LogUtils.getLogger().info("ATM smoke waiting for recipe viewer runtime");
                return;
            }
        }
        if (!panelsChecked) {
            panelsChecked = PanelSmoke.tick();
            if (!panelsChecked) return;
        }
        if (!workstationsChecked) {
            workstationsChecked = WorkstationPanelSmoke.tick();
            if (!workstationsChecked) return;
        }
        if (!restockChecked) {
            restockChecked = RestockPanelSmoke.tick();
            if (!restockChecked) return;
        }
        if (reload == null && pageTicks == 0 && pageIndex == 0) {
            client.getLanguageManager().setSelected(LANGUAGES[languageIndex]);
            reload = client.reloadResourcePacks();
            pageTicks = -1;
            return;
        }
        if (reload != null) {
            if (!reload.isDone()) return;
            reload.join();
            checkChestTitles(client);
            reload = null;
            pageTicks = 0;
        }
        var guide = Guides.getById(ResourceLocation.fromNamespaceAndPath("ae2", "guide"));
        if (guide == null) throw new IllegalStateException("AE2 guide missing");
        var id = ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, PAGES[pageIndex] + ".md");
        if (pageTicks++ == 0) {
            if (pageIndex == 0) {
                var expected = Arrays.stream(PAGES).skip(1)
                        .map(path -> ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, path + ".md"))
                        .collect(Collectors.toSet());
                var category = guide.getNavigationTree().getNodeById(id);
                var indexed = guide.getIndex(CategoryIndex.class).get("applied terminal modules").stream()
                        .map(PageAnchor::pageId).collect(Collectors.toSet());
                if (category == null || !guide.getNavigationTree().getRootNodes().contains(category)
                        || !category.title().equals("Applied Terminal Modules")
                        || !category.children().stream().map(node -> node.pageId()).collect(Collectors.toSet()).equals(expected)
                        || !indexed.equals(expected)) {
                    throw new IllegalStateException("AE2 module category or child pages missing: " + indexed);
                }
                var text = guide.getPage(id).document().getTextContent();
                if (category.children().stream().anyMatch(node -> !text.contains(node.title()))) {
                    throw new IllegalStateException("AE2 module category links did not render");
                }
                LogUtils.getLogger().info("ATM AE2 CATEGORY PASS: {} / root category and {} indexed module links", LANGUAGES[languageIndex], PAGES.length - 1);
            }
            if (pageIndex > 0) {
                var entry = guide.getIndex(ItemIndex.class).get(
                        ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, PAGES[pageIndex]));
                if (entry == null || !entry.pageId().equals(id)) {
                    throw new IllegalStateException("Missing card guide index: " + id);
                }
            }
            var parsed = guide.getParsedPage(id);
            if (parsed == null || !parsed.getLanguage().equals(LANGUAGES[languageIndex])) {
                throw new IllegalStateException("Missing translated guide page: " + id);
            }
            var document = guide.getPage(id).document();
            if (document.getTextContent().contains("Failed to parse GuideME page")) {
                throw new IllegalStateException("Invalid guide Markdown: " + id);
            }
            document.visit(new LytVisitor() {
                @Override
                public Result beforeFlowContent(LytFlowContent content) {
                    if (content.getStyle().color() == SymbolicColor.ERROR_TEXT) {
                        throw new IllegalStateException("Guide compilation error: " + id + " / " + document.getTextContent());
                    }
                    return Result.CONTINUE;
                }
            });
            GuidesCommon.openGuide(client.player, guide.getId(), PageAnchor.page(id));
        }
        if (!(client.screen instanceof GuideUiHost host) || host.getGuide() != guide) {
            throw new IllegalStateException("Expected the AE2 guide screen for " + id);
        }
        if (pageTicks < 12) return;
        try (var screenshot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            var viewer = System.getProperty("appliedterminalmodules.recipeViewer", "none");
            Path path = Path.of("../build/reports/client-smoke", viewer,
                    LANGUAGES[languageIndex] + "-" + PAGES[pageIndex] + ".png");
            Files.createDirectories(path.getParent());
            screenshot.writeToFile(path);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot save guide screenshot", e);
        }
        LogUtils.getLogger().info("ATM GUIDE PAGE PASS: {} / {}", LANGUAGES[languageIndex], id);
        pageTicks = 0;
        if (++pageIndex < PAGES.length) return;
        pageIndex = 0;
        if (++languageIndex < LANGUAGES.length) return;
        LogUtils.getLogger().info("ATM CLIENT SMOKE PASS: {} guide pages rendered with recipes and card item indices", LANGUAGES.length * PAGES.length);
        client.stop();
    }

    private static void checkChestTitles(Minecraft client) {
        for (String name : List.of("ender_chest", "ender_chests", "ender_storage", "dim_storage")) {
            for (String suffix : List.of("", "_narrow", "_compact")) {
                String key = name + (suffix.equals("_compact") ? suffix : "");
                int width = client.font.width(Component.translatable("gui.appliedterminalmodules." + key));
                var style = ModulePanelStyle.load(name + suffix);
                if (width > style.width("title") || style.x("title") + width > style.x("address")
                        || style.x("badge") + style.width("badge") > style.x("title")) {
                    throw new IllegalStateException("Chest title overlaps or clips: " + name + suffix
                            + " / " + LANGUAGES[languageIndex] + " / " + width + "px");
                }
            }
        }
        LogUtils.getLogger().info("ATM CHEST TITLES PASS: {} / 4 cards in three layouts", LANGUAGES[languageIndex]);
    }

    private static boolean captureCards(Minecraft client) {
        if (cardPreview == null) {
            List<Card> cards = Arrays.stream(PAGES).skip(1).map(id -> {
                String name = id.substring(0, id.length() - "_module".length());
                var style = ModulePanelStyle.load(name);
                if (style.width() <= 0 || style.height() <= 0
                        || style.dragHeight() <= 0 || style.dragHeight() >= style.height()) {
                    throw new IllegalStateException("Invalid module panel style: " + name);
                }
                var key = ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, id);
                return new Card(name, new ItemStack(BuiltInRegistries.ITEM.getOptional(key).orElseThrow()));
            }).toList();
            LogUtils.getLogger().info("ATM PANEL STYLE PASS: loaded {} module styles", cards.size());
            previousScreen = client.screen;
            cardPreview = new CardPreview(cards);
            client.setScreen(cardPreview);
            return false;
        }
        // Client tick catch-up can run multiple ticks before the first frame.
        if (!cardPreview.rendered) return false;
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            var viewer = System.getProperty("appliedterminalmodules.recipeViewer", "none");
            Path path = Path.of("../build/reports/client-smoke", viewer, "module-items.png");
            Files.createDirectories(path.getParent());
            image.writeToFile(path);
        } catch (Exception error) {
            throw new IllegalStateException("Cannot save module item smoke screenshot", error);
        } finally {
            client.setScreen(previousScreen);
        }
        cardsChecked = true;
        return true;
    }

    private record Card(String label, ItemStack stack) {}

    private static final class CardPreview extends Screen {
        private static final int COLUMNS = 4;
        private final List<Card> cards;
        private boolean rendered;

        private CardPreview(List<Card> cards) {
            super(Component.literal("Applied Terminal Modules"));
            this.cards = cards;
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xff20242b);
            graphics.drawCenteredString(font, getTitle(), width / 2, 10, 0xffffffff);
            int rows = (cards.size() + COLUMNS - 1) / COLUMNS;
            int cellWidth = width / COLUMNS;
            int cellHeight = (height - 24) / rows;
            int scale = Math.clamp(Math.min((cellWidth - 8) / 16, (cellHeight - 16) / 16), 1, 6);
            int iconSize = 16 * scale;
            for (int i = 0; i < cards.size(); i++) {
                var card = cards.get(i);
                int x = i % COLUMNS * cellWidth + cellWidth / 2;
                int y = 24 + i / COLUMNS * cellHeight + (cellHeight - iconSize - 12) / 2;
                graphics.pose().pushPose();
                graphics.pose().translate(x - iconSize / 2, y, 0);
                graphics.pose().scale(scale, scale, 1);
                graphics.renderItem(card.stack(), 0, 0);
                graphics.pose().popPose();
                graphics.drawCenteredString(font, card.label(), x, y + iconSize + 3, 0xffe5e7eb);
            }
            rendered = true;
        }
    }
}
