package com.rareenchantments.init;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.enchant.ItemFilters;
import com.rareenchantments.enchant.RareEnchantment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The 22 new enchantments (second number = vanilla-style max level M).
 * Incompatibilities are declared via lazy suppliers; the symmetric check lives in EnchantUtil.compatible.
 */
public final class ModEnchantments {
    private ModEnchantments() {}

    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, RareEnchantmentsMod.MODID);
    /** All new enchantments in registration (= creative tab) order. */
    public static final List<RegistryObject<Enchantment>> NEW = new ArrayList<>();

    private static final EquipmentSlot[] MAIN = {EquipmentSlot.MAINHAND};
    private static final EquipmentSlot[] HANDS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final EquipmentSlot[] HEAD = {EquipmentSlot.HEAD};
    private static final EquipmentSlot[] FEET = {EquipmentSlot.FEET};

    private static final Supplier<List<Enchantment>> NONE = List::of;

    private static RegistryObject<Enchantment> reg(String id, Enchantment.Rarity rarity, EnchantmentCategory cat,
                                                   EquipmentSlot[] slots, int max, Predicate<ItemStack> filter,
                                                   Supplier<List<Enchantment>> incompatible) {
        RegistryObject<Enchantment> o = ENCHANTMENTS.register(id, () -> new RareEnchantment(rarity, cat, slots, max, filter, incompatible));
        NEW.add(o);
        return o;
    }

    // ---- weapons (swords, axes) ----
    public static final RegistryObject<Enchantment> BLEEDING = reg("bleeding", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.WEAPON, MAIN, 3, ItemFilters::weapon, NONE);
    public static final RegistryObject<Enchantment> EXECUTION = reg("execution", Enchantment.Rarity.RARE,
            EnchantmentCategory.WEAPON, MAIN, 3, ItemFilters::weapon, NONE);
    public static final RegistryObject<Enchantment> RETALIATION = reg("retaliation", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.WEAPON, MAIN, 3, ItemFilters::weapon, NONE);
    public static final RegistryObject<Enchantment> CHAIN_STRIKE = reg("chain_strike", Enchantment.Rarity.RARE,
            EnchantmentCategory.WEAPON, MAIN, 3, ItemFilters::weapon, () -> List.of(Enchantments.SWEEPING_EDGE));

    // ---- bows and crossbows ----
    public static final RegistryObject<Enchantment> EXPLOSIVE_TIP = reg("explosive_tip", Enchantment.Rarity.RARE,
            EnchantmentCategory.BOW, HANDS, 3, ItemFilters::ranged,
            () -> List.of(ModEnchantments.PIERCING_IMPULSE.get(), ModEnchantments.ARROW_SPLIT.get()));
    public static final RegistryObject<Enchantment> PIERCING_IMPULSE = reg("piercing_impulse", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.BOW, HANDS, 3, ItemFilters::ranged,
            () -> List.of(Enchantments.PIERCING, Enchantments.MULTISHOT, ModEnchantments.EXPLOSIVE_TIP.get()));
    public static final RegistryObject<Enchantment> ARROW_SPLIT = reg("arrow_split", Enchantment.Rarity.RARE,
            EnchantmentCategory.BOW, HANDS, 3, ItemFilters::ranged, () -> List.of(ModEnchantments.EXPLOSIVE_TIP.get()));
    public static final RegistryObject<Enchantment> HOMING = reg("homing", Enchantment.Rarity.RARE,
            EnchantmentCategory.BOW, HANDS, 3, ItemFilters::ranged, NONE);

    // ---- armor ----
    public static final RegistryObject<Enchantment> REFLECTION = reg("reflection", Enchantment.Rarity.RARE,
            EnchantmentCategory.ARMOR, ARMOR, 3, ItemFilters::armor, () -> List.of(Enchantments.THORNS));
    public static final RegistryObject<Enchantment> STEADFAST = reg("steadfast", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.ARMOR, ARMOR, 3, ItemFilters::armor, NONE);
    public static final RegistryObject<Enchantment> REGENERATION = reg("regeneration", Enchantment.Rarity.VERY_RARE,
            EnchantmentCategory.ARMOR, ARMOR, 3, ItemFilters::armor, NONE);
    public static final RegistryObject<Enchantment> ACROBATICS = reg("acrobatics", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.ARMOR, ARMOR, 3, ItemFilters::armor, () -> List.of(Enchantments.FALL_PROTECTION));

    // ---- helmet ----
    public static final RegistryObject<Enchantment> KEEN_HEARING = reg("keen_hearing", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.ARMOR_HEAD, HEAD, 3, ItemFilters::helmet, NONE);

    // ---- boots ----
    public static final RegistryObject<Enchantment> LEAP = reg("leap", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.ARMOR_FEET, FEET, 3, ItemFilters::boots, NONE);
    public static final RegistryObject<Enchantment> MAGMA_WALKER = reg("magma_walker", Enchantment.Rarity.RARE,
            EnchantmentCategory.ARMOR_FEET, FEET, 2, ItemFilters::boots, () -> List.of(Enchantments.FROST_WALKER));

    // ---- tools ----
    public static final RegistryObject<Enchantment> DEEP_DRILLING = reg("deep_drilling", Enchantment.Rarity.RARE,
            EnchantmentCategory.DIGGER, MAIN, 3, ItemFilters::tool, NONE);
    public static final RegistryObject<Enchantment> AUTOSMELT = reg("autosmelt", Enchantment.Rarity.RARE,
            EnchantmentCategory.DIGGER, MAIN, 1, ItemFilters::tool, () -> List.of(Enchantments.SILK_TOUCH));
    public static final RegistryObject<Enchantment> GATHERER = reg("gatherer", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.DIGGER, MAIN, 3, ItemFilters::tool, NONE);
    public static final RegistryObject<Enchantment> GENTLE_MINING = reg("gentle_mining", Enchantment.Rarity.UNCOMMON,
            EnchantmentCategory.DIGGER, MAIN, 3, ItemFilters::tool, NONE);

    // ---- fishing rod ----
    public static final RegistryObject<Enchantment> GOLDEN_HOOK = reg("golden_hook", Enchantment.Rarity.RARE,
            EnchantmentCategory.FISHING_ROD, HANDS, 3, ItemFilters::rod, NONE);

    // ---- shield ----
    public static final RegistryObject<Enchantment> SPIKED_SHIELD = reg("spiked_shield", Enchantment.Rarity.RARE,
            EnchantmentCategory.BREAKABLE, HANDS, 3, ItemFilters::shield, NONE);
    public static final RegistryObject<Enchantment> COUNTER_BLOCK = reg("counter_block", Enchantment.Rarity.RARE,
            EnchantmentCategory.BREAKABLE, HANDS, 3, ItemFilters::shield, NONE);
}
