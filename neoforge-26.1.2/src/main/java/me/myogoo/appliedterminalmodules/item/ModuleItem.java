package me.myogoo.appliedterminalmodules.item;

import java.util.function.Consumer;

import me.myogoo.myotus.api.ITerminalModuleCard;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

public class ModuleItem extends Item implements ITerminalModuleCard {
    private final @Nullable String requiredMod;

    public ModuleItem(Properties properties) {
        this(properties, null);
    }

    public ModuleItem(Properties properties, @Nullable String requiredMod) {
        super(properties.stacksTo(1));
        this.requiredMod = requiredMod;
    }

    @Override
    public boolean isAvailable() {
        return (requiredMod == null || ModList.get().isLoaded(requiredMod)) && !usesAccessoriesBridge();
    }

    protected void appendModuleDetails(ItemStack stack, Consumer<Component> tooltip) {}

    private boolean usesAccessoriesBridge() {
        return "curios".equals(requiredMod) && ModList.get().isLoaded("accessories_compat_layer");
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.translatable("tooltip.appliedterminalmodules.install").withStyle(ChatFormatting.DARK_GRAY));
        appendModuleDetails(stack, tooltipAdder);
        if (!isAvailable()) {
            tooltipAdder.accept(Component.translatable(usesAccessoriesBridge()
                    ? "tooltip.appliedterminalmodules.curios_bridge"
                    : "tooltip.appliedterminalmodules.requires_" + requiredMod)
                    .withStyle(ChatFormatting.RED));
        }
    }
}
