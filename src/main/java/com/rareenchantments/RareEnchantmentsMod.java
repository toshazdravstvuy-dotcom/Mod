package com.rareenchantments;

import com.rareenchantments.init.ModBlocks;
import com.rareenchantments.init.ModEnchantments;
import com.rareenchantments.init.ModLootModifiers;
import com.rareenchantments.init.ModTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Rare Enchantments: main mod class. Event handlers are auto-registered via @Mod.EventBusSubscriber. */
@Mod(RareEnchantmentsMod.MODID)
public class RareEnchantmentsMod {
    public static final String MODID = "rareenchantments";

    public RareEnchantmentsMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEnchantments.ENCHANTMENTS.register(bus);
        ModBlocks.BLOCKS.register(bus);
        ModTabs.TABS.register(bus);
        ModLootModifiers.LOOT_MODIFIERS.register(bus);
    }
}
