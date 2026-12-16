package com.nahidwin.combat;

import com.nahidwin.NahIdWin;
import com.nahidwin.config.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;

/** Destruicao segura: so blocos da tag, respeitando gamerule, protecao de spawn e mods de claim. */
public final class BlockDamage {
    public static final TagKey<Block> BREAKABLE = TagKey.create(Registries.BLOCK, NahIdWin.id("breakable"));

    public static boolean tryBreak(ServerPlayer owner, BlockPos pos) {
        ServerLevel level = owner.serverLevel();
        if (!ServerConfig.BLOCK_DESTRUCTION.get()) return false;
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return false;
        if (!level.isLoaded(pos) || !owner.mayBuild() || !level.mayInteract(owner, pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.is(BREAKABLE) || state.hasBlockEntity()) return false;
        if (state.getDestroySpeed(level, pos) < 0) return false;
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, owner);
        if (MinecraftForge.EVENT_BUS.post(event)) return false;
        return level.destroyBlock(pos, ServerConfig.DROP_BROKEN_BLOCKS.get(), owner);
    }

    private BlockDamage() {}
}
