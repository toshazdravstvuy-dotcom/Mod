package com.rareenchantments.util;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Map;

public final class EnchantUtil {
    private EnchantUtil() {}

    /** Enchantments of a stack: stored enchantments for books, regular ones otherwise. */
    public static Map<Enchantment, Integer> enchantsOf(ItemStack s) {
        if (s.is(Items.ENCHANTED_BOOK)) {
            return EnchantmentHelper.deserializeEnchantments(EnchantedBookItem.getEnchantments(s));
        }
        return EnchantmentHelper.getEnchantments(s);
    }

    public static int level(Enchantment e, ItemStack s) {
        if (s.isEmpty()) return 0;
        return EnchantmentHelper.getTagEnchantmentLevel(e, s);
    }

    /** Sum of the enchantment levels over all worn armor pieces. */
    public static int armorTotal(LivingEntity entity, Enchantment e) {
        int sum = 0;
        for (ItemStack s : entity.getArmorSlots()) sum += level(e, s);
        return sum;
    }

    /** True if the stack carries any enchantment above the vanilla maximum. */
    public static boolean hasHigh(ItemStack s) {
        for (Map.Entry<Enchantment, Integer> en : enchantsOf(s).entrySet()) {
            if (en.getValue() > en.getKey().getMaxLevel()) return true;
        }
        return false;
    }

    /** Symmetric compatibility (vanilla checks are one-directional). */
    public static boolean compatible(Enchantment a, Enchantment b) {
        return a == b || (a.isCompatibleWith(b) && b.isCompatibleWith(a));
    }

    /** Damage that is credited to {@code cause} but is not treated as a melee hit by our handlers. */
    public static DamageSource indirectMagic(LivingEntity victim, Entity cause) {
        return new DamageSource(victim.damageSources().magic().typeHolder(), null, cause);
    }

    public static String roman(int n) {
        if (n <= 0) return String.valueOf(n);
        int[] v = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] s = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            while (n >= v[i]) { n -= v[i]; sb.append(s[i]); }
        }
        return sb.toString();
    }
}
