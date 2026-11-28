package com.rareenchantments.event;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.book.BookFactory;
import com.rareenchantments.tier.RareTier;
import com.rareenchantments.util.EnchantUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tooltips: replaces vanilla enchantment lines (which would print "enchantment.level.18" for boosted levels)
 * with "<name> <displayed level> (<rarity>)" in the rarity colour.
 */
@Mod.EventBusSubscriber(modid = RareEnchantmentsMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        ItemStack stack = e.getItemStack();
        Map<Enchantment, Integer> map = EnchantUtil.enchantsOf(stack);
        if (map.isEmpty()) return;
        if (!BookFactory.isModBook(stack) && !EnchantUtil.hasHigh(stack)) return;

        List<Component> tip = e.getToolTip();
        int insertAt = -1;
        for (Map.Entry<Enchantment, Integer> en : map.entrySet()) {
            String vanilla = en.getKey().getFullname(en.getValue()).getString();
            for (int i = 0; i < tip.size(); i++) {
                if (tip.get(i).getString().equals(vanilla)) {
                    if (insertAt < 0 || i < insertAt) insertAt = i;
                    tip.remove(i);
                    break;
                }
            }
        }
        if (insertAt < 0) insertAt = Math.min(1, tip.size());

        List<Component> lines = new ArrayList<>();
        for (Map.Entry<Enchantment, Integer> en : map.entrySet()) {
            Enchantment ench = en.getKey();
            int m = ench.getMaxLevel();
            RareTier tier = RareTier.fromPower(en.getValue(), m);
            lines.add(Component.translatable("tooltip.rareenchantments.entry",
                            Component.translatable(ench.getDescriptionId()),
                            EnchantUtil.roman(tier.displayOf(en.getValue(), m)),
                            Component.translatable(tier.nameKey()))
                    .withStyle(tier.color()));
        }
        tip.addAll(Math.min(insertAt, tip.size()), lines);
    }
}
