package com.rareenchantments.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rareenchantments.init.ModEnchantments;
import com.rareenchantments.util.EnchantUtil;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.Optional;
import java.util.function.Supplier;

/** Autosmelt: ore drops become smelted results. Levels above 1 give a chance of one extra item. */
public class AutoSmeltModifier extends LootModifier {
    public static final Supplier<Codec<AutoSmeltModifier>> CODEC = Suppliers.memoize(
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, AutoSmeltModifier::new)));

    public AutoSmeltModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (tool == null || state == null || !state.is(Tags.Blocks.ORES)) return loot;
        int level = EnchantUtil.level(ModEnchantments.AUTOSMELT.get(), tool);
        if (level <= 0) return loot;

        ServerLevel sl = context.getLevel();
        ObjectArrayList<ItemStack> out = new ObjectArrayList<>();
        for (ItemStack drop : loot) {
            Optional<SmeltingRecipe> recipe = sl.getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(drop), sl);
            if (recipe.isEmpty()) {
                out.add(drop);
                continue;
            }
            ItemStack result = recipe.get().getResultItem(sl.registryAccess()).copy();
            result.setCount(result.getCount() * drop.getCount());
            if (level > 1 && context.getRandom().nextFloat() < Math.min(0.9f, 0.1f * (level - 1))) {
                result.grow(1);
            }
            out.add(result);
        }
        return out;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
