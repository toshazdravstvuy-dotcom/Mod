package com.rareenchantments.enchant;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Generic mod enchantment: item filter, vanilla max level M and an incompatibility list. */
public class RareEnchantment extends Enchantment {
    private final int maxLevel;
    private final Predicate<ItemStack> filter;
    private final Supplier<List<Enchantment>> incompatible;

    public RareEnchantment(Enchantment.Rarity rarity, EnchantmentCategory category, EquipmentSlot[] slots,
                           int maxLevel, Predicate<ItemStack> filter, Supplier<List<Enchantment>> incompatible) {
        super(rarity, category, slots);
        this.maxLevel = maxLevel;
        this.filter = filter;
        this.incompatible = incompatible;
    }

    @Override public int getMaxLevel() { return maxLevel; }
    @Override public int getMinCost(int level) { return 5 + (level - 1) * 10; }
    @Override public int getMaxCost(int level) { return getMinCost(level) + 25; }

    @Override public boolean canEnchant(ItemStack stack) { return filter.test(stack); }

    /** Forge hook used by the enchanting table (no @Override on purpose: harmless if the signature is absent). */
    public boolean canApplyAtEnchantingTable(ItemStack stack) { return filter.test(stack); }

    @Override
    protected boolean checkCompatibility(Enchantment other) {
        return super.checkCompatibility(other) && !incompatible.get().contains(other);
    }
}
