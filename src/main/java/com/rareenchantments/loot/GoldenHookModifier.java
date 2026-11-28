package com.rareenchantments.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rareenchantments.book.BookFactory;
import com.rareenchantments.init.ModEnchantments;
import com.rareenchantments.util.EnchantUtil;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/**
 * Golden Hook: extra roll of the vanilla fishing TREASURE table (chance 12 % per power, max 75 %) and a small
 * chance of an extra rare-enchantment book (1.5 % per power, max 25 %).
 */
public class GoldenHookModifier extends LootModifier {
    public static final Supplier<Codec<GoldenHookModifier>> CODEC = Suppliers.memoize(
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, GoldenHookModifier::new)));

    public GoldenHookModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!BuiltInLootTables.FISHING.equals(context.getQueriedLootTableId())) return loot;
        ItemStack rod = context.getParamOrNull(LootContextParams.TOOL);
        if (rod == null) return loot;
        int level = EnchantUtil.level(ModEnchantments.GOLDEN_HOOK.get(), rod);
        if (level <= 0) return loot;

        if (context.getRandom().nextFloat() < Math.min(0.75f, 0.12f * level)) {
            LootTable treasure = context.getLevel().getServer().getLootData().getLootTable(BuiltInLootTables.FISHING_TREASURE);
            treasure.getRandomItemsRaw(context, loot::add); // "Raw" = does not re-enter global loot modifiers
        }
        if (context.getRandom().nextFloat() < Math.min(0.25f, 0.015f * level)) {
            loot.add(BookFactory.randomSingle(context.getRandom()));
        }
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
