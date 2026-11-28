package com.rareenchantments.event;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.book.BookFactory;
import com.rareenchantments.enchant.RareRegistry;
import com.rareenchantments.tier.RareTier;
import com.rareenchantments.util.EnchantUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Anvil rules.
 *  - book + book: only two IDENTICAL single-enchant books (same enchantment, tier and displayed level) merge.
 *    X + X = X+1 inside a tier, max COMMON/RARE/EPIC rolls into level I of the next tier,
 *    max LEGENDARY and max MYSTIC are forbidden. Multi-enchant books never merge.
 *  - item + book / item + item: vanilla caps merged levels at the vanilla maximum, which would destroy
 *    boosted enchantments, so any combination that involves a level above the maximum is handled here.
 */
@Mod.EventBusSubscriber(modid = RareEnchantmentsMod.MODID)
public final class AnvilHandler {
    private AnvilHandler() {}

    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent e) {
        ItemStack left = e.getLeft();
        ItemStack right = e.getRight();
        if (left.isEmpty() || right.isEmpty()) return;

        boolean lb = left.is(Items.ENCHANTED_BOOK);
        boolean rb = right.is(Items.ENCHANTED_BOOK);
        if (lb && rb) {
            books(e, left, right);
            return;
        }
        if (lb) return;
        if (!EnchantUtil.hasHigh(left) && !EnchantUtil.hasHigh(right)) return; // plain vanilla case
        if (!rb && right.getItem() != left.getItem()) return;
        items(e, left, right);
    }

    private static void books(AnvilUpdateEvent e, ItemStack left, ItemStack right) {
        Map<Enchantment, Integer> a = EnchantUtil.enchantsOf(left);
        Map<Enchantment, Integer> b = EnchantUtil.enchantsOf(right);
        if (a.isEmpty() || b.isEmpty()) return;
        if (a.size() != 1 || b.size() != 1) { e.setCanceled(true); return; } // multi-enchant books never merge

        Map.Entry<Enchantment, Integer> ea = a.entrySet().iterator().next();
        Map.Entry<Enchantment, Integer> eb = b.entrySet().iterator().next();
        if (ea.getKey() != eb.getKey() || !ea.getValue().equals(eb.getValue())) { e.setCanceled(true); return; }

        Enchantment en = ea.getKey();
        int m = en.getMaxLevel();
        int np = RareTier.mergedPower(ea.getValue(), m);
        if (np < 0 || (np > m && !RareRegistry.supportsTiers(en))) { e.setCanceled(true); return; }

        ItemStack out = BookFactory.create(en, np);
        RareTier t = RareTier.fromPower(np, m);
        e.setOutput(out);
        e.setCost(Math.min(39, 2 + t.ordinal() * 4 + t.displayOf(np, m)));
        e.setMaterialCost(1);
    }

    private static void items(AnvilUpdateEvent e, ItemStack left, ItemStack right) {
        Map<Enchantment, Integer> result = new LinkedHashMap<>(EnchantUtil.enchantsOf(left));
        Map<Enchantment, Integer> source = EnchantUtil.enchantsOf(right);
        int cost = 0;
        boolean changed = false;

        for (Map.Entry<Enchantment, Integer> en : source.entrySet()) {
            Enchantment ench = en.getKey();
            int lvl = en.getValue();
            if (!ench.canEnchant(left)) continue;
            boolean conflict = false;
            for (Enchantment ex : result.keySet()) {
                if (ex != ench && !EnchantUtil.compatible(ex, ench)) { conflict = true; break; }
            }
            if (conflict) { cost++; continue; }

            int cur = result.getOrDefault(ench, 0);
            int next = (cur == lvl) ? (lvl < ench.getMaxLevel() ? lvl + 1 : lvl) : Math.max(cur, lvl);
            if (next == cur) continue;
            result.put(ench, next);
            changed = true;
            RareTier t = RareTier.fromPower(next, ench.getMaxLevel());
            cost += 1 + t.ordinal() * 3 + t.displayOf(next, ench.getMaxLevel());
        }
        if (!changed) { e.setCanceled(true); return; }

        ItemStack out = left.copy();
        EnchantmentHelper.setEnchantments(result, out);
        String name = e.getName();
        if (name != null && !name.isBlank() && !name.equals(left.getHoverName().getString())) {
            out.setHoverName(Component.literal(name));
        }
        out.setRepairCost(Math.min(left.getBaseRepairCost() * 2 + 1, 100000));
        e.setOutput(out);
        e.setCost(Math.max(1, Math.min(39, cost)));
        e.setMaterialCost(1);
    }
}
