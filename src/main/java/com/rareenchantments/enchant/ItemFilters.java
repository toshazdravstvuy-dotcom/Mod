package com.rareenchantments.enchant;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraftforge.common.ToolActions;

public final class ItemFilters {
    private ItemFilters() {}

    public static boolean weapon(ItemStack s) { return s.getItem() instanceof SwordItem || s.getItem() instanceof AxeItem; }
    public static boolean ranged(ItemStack s) { return s.getItem() instanceof BowItem || s.getItem() instanceof CrossbowItem; }
    public static boolean armor(ItemStack s) { return s.getItem() instanceof ArmorItem; }
    public static boolean helmet(ItemStack s) { return s.getItem() instanceof ArmorItem a && a.getEquipmentSlot() == EquipmentSlot.HEAD; }
    public static boolean boots(ItemStack s) { return s.getItem() instanceof ArmorItem a && a.getEquipmentSlot() == EquipmentSlot.FEET; }
    public static boolean tool(ItemStack s) { return s.getItem() instanceof DiggerItem; }
    public static boolean rod(ItemStack s) { return s.getItem() instanceof FishingRodItem; }
    public static boolean shield(ItemStack s) { return s.canPerformAction(ToolActions.SHIELD_BLOCK); }
}
