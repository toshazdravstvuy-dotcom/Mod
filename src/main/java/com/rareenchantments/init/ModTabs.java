package com.rareenchantments.init;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.book.BookFactory;
import com.rareenchantments.enchant.RareRegistry;
import com.rareenchantments.tier.RareTier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Creative tab "Редкие зачарования". Only single-enchantment books.
 * Order: all COMMON, then all RARE, EPIC, LEGENDARY, MYSTIC. Inside a tier the enchantment order is the same;
 * for every enchantment all levels ascend before moving to the next enchantment.
 */
public final class ModTabs {
    private ModTabs() {}

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RareEnchantmentsMod.MODID);

    public static final RegistryObject<CreativeModeTab> RARE_TAB = TABS.register("rare_enchantments",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.rareenchantments"))
                    .icon(() -> new ItemStack(Items.ENCHANTED_BOOK))
                    .displayItems((params, output) -> {
                        for (RareTier tier : RareTier.values()) {
                            for (Enchantment e : RareRegistry.all()) {
                                if (tier != RareTier.COMMON && !RareRegistry.supportsTiers(e)) continue;
                                int m = e.getMaxLevel();
                                for (int d = 1; d <= tier.maxDisplay(m); d++) {
                                    output.accept(BookFactory.create(e, tier.toPower(d, m)),
                                            CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                                }
                            }
                        }
                    })
                    .build());
}
