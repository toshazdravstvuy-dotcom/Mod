package com.rareenchantments.init;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.block.CooledLavaBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    private ModBlocks() {}

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, RareEnchantmentsMod.MODID);

    public static final RegistryObject<Block> COOLED_LAVA = BLOCKS.register("cooled_lava",
            () -> new CooledLavaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(0.5f)
                    .sound(SoundType.STONE)
                    .lightLevel(s -> 7)
                    .noLootTable()));
}
