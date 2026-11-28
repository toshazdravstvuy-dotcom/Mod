package com.rareenchantments.init;

import com.mojang.serialization.Codec;
import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.loot.AutoSmeltModifier;
import com.rareenchantments.loot.ChestBookModifier;
import com.rareenchantments.loot.GoldenHookModifier;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModLootModifiers {
    private ModLootModifiers() {}

    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, RareEnchantmentsMod.MODID);

    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> CHEST_BOOKS =
            LOOT_MODIFIERS.register("chest_books", ChestBookModifier.CODEC);
    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> AUTO_SMELT =
            LOOT_MODIFIERS.register("auto_smelt", AutoSmeltModifier.CODEC);
    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> GOLDEN_HOOK =
            LOOT_MODIFIERS.register("golden_hook", GoldenHookModifier.CODEC);
}
