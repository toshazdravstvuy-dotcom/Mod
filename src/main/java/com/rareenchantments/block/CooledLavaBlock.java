package com.rareenchantments.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Temporary solid surface made by Magma Walker. Turns back into lava via a scheduled tick (saved with the world). */
public class CooledLavaBlock extends Block {
    public CooledLavaBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
    }
}
