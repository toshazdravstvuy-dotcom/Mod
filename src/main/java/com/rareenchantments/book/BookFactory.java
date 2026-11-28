package com.rareenchantments.book;

import com.rareenchantments.enchant.RareRegistry;
import com.rareenchantments.tier.RareTier;
import com.rareenchantments.util.EnchantUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Creates {@code minecraft:enchanted_book} stacks. The real power lives in StoredEnchantments (so vanilla
 * effects work). Rarity / displayed level are additionally written to the "RareEnchantments" NBT tag.
 */
public final class BookFactory {
    private BookFactory() {}

    public static final String TAG = "RareEnchantments";
    public static final float CHEST_CHANCE = 0.22f;

    public record Entry(Enchantment enchantment, int power) {}

    public static ItemStack create(Enchantment e, int power) {
        return createMulti(List.of(new Entry(e, power)));
    }

    /** All entries must share the tier of the first one (callers guarantee it). */
    public static ItemStack createMulti(List<Entry> entries) {
        ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK);
        for (Entry en : entries) {
            EnchantedBookItem.addEnchantment(stack, new EnchantmentInstance(en.enchantment(), en.power()));
        }
        Entry first = entries.get(0);
        int m = first.enchantment().getMaxLevel();
        RareTier tier = RareTier.fromPower(first.power(), m);

        CompoundTag root = new CompoundTag();
        root.putString("Rarity", tier.id());
        root.putBoolean("Multi", entries.size() > 1);
        ListTag list = new ListTag();
        for (Entry en : entries) {
            CompoundTag c = new CompoundTag();
            var key = ForgeRegistries.ENCHANTMENTS.getKey(en.enchantment());
            c.putString("Id", key == null ? "" : key.toString());
            c.putInt("Display", tier.displayOf(en.power(), en.enchantment().getMaxLevel()));
            list.add(c);
        }
        root.put("Entries", list);
        stack.getOrCreateTag().put(TAG, root);

        stack.setHoverName(Component.translatable(tier.bookNameKey())
                .withStyle(Style.EMPTY.withItalic(false).withColor(tier.color())));
        return stack;
    }

    public static boolean isModBook(ItemStack s) {
        return s.is(Items.ENCHANTED_BOOK) && s.hasTag() && s.getTag().contains(TAG, 10);
    }

    /** True for books carrying more than one enchantment. */
    public static boolean isMulti(ItemStack s) {
        return s.is(Items.ENCHANTED_BOOK) && EnchantUtil.enchantsOf(s).size() > 1;
    }

    // ------------------------------------------------------------------ loot rolls

    /** 80 / 14 / 4.5 / 1.2 / 0.3 %. */
    public static RareTier rollTier(RandomSource r) {
        double x = r.nextDouble() * 100.0;
        if (x < 80.0) return RareTier.COMMON;
        if (x < 94.0) return RareTier.RARE;
        if (x < 98.5) return RareTier.EPIC;
        if (x < 99.7) return RareTier.LEGENDARY;
        return RareTier.MYSTIC;
    }

    /** 1 enchantment 80 %, 2 enchantments 15 %, 3 enchantments 5 %. */
    public static int rollCount(RandomSource r) {
        double x = r.nextDouble() * 100.0;
        if (x < 80.0) return 1;
        if (x < 95.0) return 2;
        return 3;
    }

    /** A book with exactly one enchantment (fishing, anything that must not be multi). */
    public static ItemStack randomSingle(RandomSource r) {
        return build(r, rollTier(r), 1);
    }

    /** Loot book: random tier, 1..3 mutually compatible enchantments, all of the same tier. */
    public static ItemStack randomLootBook(RandomSource r) {
        return build(r, rollTier(r), rollCount(r));
    }

    private static ItemStack build(RandomSource r, RareTier tier, int count) {
        List<Enchantment> pool = new ArrayList<>();
        for (Enchantment e : RareRegistry.all()) {
            if (!e.isCurse()) pool.add(e);
        }
        Collections.shuffle(pool, new Random(r.nextLong()));
        List<Entry> chosen = new ArrayList<>();
        for (Enchantment e : pool) {
            if (chosen.size() >= count) break;
            boolean ok = true;
            for (Entry c : chosen) {
                if (!EnchantUtil.compatible(c.enchantment(), e)) { ok = false; break; }
            }
            if (!ok) continue;
            int m = e.getMaxLevel();
            int display = 1 + r.nextInt(tier.maxDisplay(m));
            chosen.add(new Entry(e, tier.toPower(display, m)));
        }
        return createMulti(chosen);
    }
}
