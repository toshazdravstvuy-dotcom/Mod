package com.rareenchantments.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rareenchantments.book.BookFactory;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.Set;
import java.util.function.Supplier;

/**
 * Adds at most ONE mod book (about 22 %) to the loot of the listed structure chests.
 *
 * Why this cannot run twice for one chest: a Global Loot Modifier runs while the loot table is being rolled.
 * Vanilla rolls a chest's loot table exactly once, then clears the table id from the block entity / minecart,
 * so re-opening the chest never rolls (or modifies) anything again. Additionally, if the rolled loot already
 * contains a mod book, nothing more is added.
 */
public class ChestBookModifier extends LootModifier {
    public static final Supplier<Codec<ChestBookModifier>> CODEC = Suppliers.memoize(
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, ChestBookModifier::new)));

    private static final Set<String> TABLES = Set.of(
            "minecraft:chests/simple_dungeon",          // dungeons
            "minecraft:chests/desert_pyramid",          // desert temples
            "minecraft:chests/jungle_temple",           // jungle temples
            "minecraft:chests/abandoned_mineshaft",     // mineshafts
            "minecraft:chests/nether_bridge",           // nether fortresses
            "minecraft:chests/stronghold_corridor",     // strongholds
            "minecraft:chests/stronghold_crossing",
            "minecraft:chests/stronghold_library",
            "minecraft:chests/shipwreck_supply",        // ships
            "minecraft:chests/shipwreck_map",
            "minecraft:chests/shipwreck_treasure",
            "minecraft:chests/buried_treasure",         // buried treasure
            "minecraft:chests/woodland_mansion",        // woodland mansions
            "minecraft:chests/bastion_treasure",        // bastions
            "minecraft:chests/bastion_other",
            "minecraft:chests/bastion_bridge",
            "minecraft:chests/bastion_hoglin_stable",
            "minecraft:chests/ancient_city",            // ancient cities
            "minecraft:chests/ancient_city_ice_box");

    public ChestBookModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!TABLES.contains(context.getQueriedLootTableId().toString())) return loot;
        for (ItemStack s : loot) {
            if (BookFactory.isModBook(s)) return loot;
        }
        if (context.getRandom().nextFloat() >= BookFactory.CHEST_CHANCE) return loot;
        loot.add(BookFactory.randomLootBook(context.getRandom()));
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
