package me.myogoo.appliedterminalmodules.integration.enderchests;

import java.util.regex.Pattern;

import me.myogoo.appliedterminalmodules.integration.ChestIntegration;
import me.myogoo.appliedterminalmodules.integration.ChestLink;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import shetiphian.enderchests.common.misc.ChestHelper;
import shetiphian.enderchests.common.tileentity.TileEntityEnderChest;

public final class EnderChestsIntegration implements ChestIntegration {
    private static final Pattern FREQUENCY = Pattern.compile("[0-9A-F]{3}");
    // ShetiPhianCore converts team ID namespace separators to '-' and path separators to '.'.
    private static final Pattern TEAM_OWNER = Pattern.compile("#[a-z0-9_.-]+");

    @Override
    public @Nullable ChestLink bind(ServerPlayer player, BlockEntity chest) {
        if (!player.isShiftKeyDown() || !(chest instanceof TileEntityEnderChest enderChest)) {
            return null;
        }
        ServerLevel level = player.serverLevel();
        if (enderChest.getLevel() != level || enderChest.isRemoved()) {
            return null;
        }
        var pos = enderChest.getBlockPos();
        var chunk = level.getChunkSource().getChunkNow(
                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        if (chunk == null || chunk.getBlockEntity(pos) != enderChest
                || enderChest.hasError() || !enderChest.canLink(player) || !enderChest.canUse(player)) {
            return null;
        }

        String owner = enderChest.isPublic() ? ChestLink.PUBLIC : enderChest.getOwnerID();
        String frequency = enderChest.getCode();
        return isValidFrequency(frequency) && canAccess(player, owner) ? ChestLink.parse(owner, frequency) : null;
    }

    @Override
    public @Nullable Container resolve(ServerPlayer player, ChestLink link) {
        if (link == null || !isValidFrequency(link.frequency()) || !canAccess(player, link.owner())) {
            return null;
        }
        return ChestHelper.getChest(player.serverLevel(), link.owner(), link.frequency());
    }

    private static boolean isValidFrequency(@Nullable String frequency) {
        return frequency != null && FREQUENCY.matcher(frequency).matches();
    }

    private static boolean canAccess(ServerPlayer player, @Nullable String owner) {
        if (owner == null) {
            return false;
        }
        if (ChestLink.PUBLIC.equals(owner)) {
            return EnderChestsAccess.allowsPublicAccess();
        }
        // Linked terminals require current membership or exact UUID ownership even with native locks disabled.
        if (TEAM_OWNER.matcher(owner).matches()) {
            String team = EnderChestsAccess.getPlayerTeamId(player);
            return team != null && !team.isEmpty() && owner.equals("#" + team)
                    && EnderChestsAccess.allowsTeamAccess();
        }
        return owner.equals(player.getUUID().toString()) && EnderChestsAccess.allowsPrivateAccess();
    }
}
