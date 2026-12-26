package me.myogoo.appliedterminalmodules.item;

import java.util.function.Consumer;

import me.myogoo.appliedterminalmodules.integration.ChestIntegrations;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import me.myogoo.appliedterminalmodules.integration.ChestLink;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.jetbrains.annotations.Nullable;

public final class ChestModuleItem extends ModuleItem {
    private final ChestKind kind;

    public ChestModuleItem(Properties properties, ChestKind kind) {
        super(properties, kind.mod);
        this.kind = kind;
    }

    @Override
    public boolean isAvailable() {
        return super.isAvailable() && kind.supported();
    }

    public @Nullable ChestLink link(ItemStack stack) {
        return stack.is(this) ? ChestData.read(stack) : null;
    }

    public MutableComponent address(ChestLink link) {
        String scope = link.publicAccess() ? "public" : link.owner().startsWith("#") ? "team" : "private";
        return Component.translatable("gui.appliedterminalmodules.link." + scope, link.frequency());
    }

    @Override
    protected void appendModuleDetails(ItemStack stack, Consumer<Component> tooltip) {
        var link = link(stack);
        if (link != null) tooltip.accept(address(link).withStyle(ChatFormatting.AQUA));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!context.isSecondaryUseActive() || kind == ChestKind.VANILLA || !isAvailable()) {
            return InteractionResult.PASS;
        }
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        var stack = context.getItemInHand();
        var pos = context.getClickedPos();
        var level = context.getLevel();
        if (level != player.level() || player.isSpectator() || !player.isAlive()
                || !level.mayInteract(player, pos) || !level.hasChunkAt(pos)
                || player.getItemInHand(context.getHand()) != stack || !stack.is(this)) return InteractionResult.FAIL;
        var chest = level.getBlockEntity(pos);
        var adapter = ChestIntegrations.get(kind);
        var link = adapter == null || chest == null || chest.isRemoved() ? null : adapter.bind(player, chest);
        if (link == null || adapter.resolve(player, link) == null) {
            ChestData.notify(player, Component.translatable("message.appliedterminalmodules.link_failed", getName(stack)));
            return InteractionResult.FAIL;
        }
        ChestData.write(stack, link);
        ChestData.notify(player, Component.translatable("message.appliedterminalmodules.linked", address(link)));
        return InteractionResult.SUCCESS;
    }
}
