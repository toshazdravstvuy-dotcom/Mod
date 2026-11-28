package com.rareenchantments.event;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.init.ModEnchantments;
import com.rareenchantments.util.EnchantUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Tool related effects: Deep Drilling, plus vanilla enchantments that need a push above their max level. */
@Mod.EventBusSubscriber(modid = RareEnchantmentsMod.MODID)
public final class ToolEvents {
    private ToolEvents() {}

    private static boolean drilling = false; // re-entrancy guard: destroyBlock fires BreakEvent again

    // ------------------------------------------------------------------ Deep Drilling

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (drilling || !(e.getPlayer() instanceof ServerPlayer sp) || sp.isCreative()) return;
        ItemStack tool = sp.getMainHandItem();
        int l = EnchantUtil.level(ModEnchantments.DEEP_DRILLING.get(), tool);
        if (l <= 0) return;
        BlockState origin = e.getState();
        if (!origin.is(Tags.Blocks.ORES)) return;

        ServerLevel level = sp.serverLevel();
        int limit = Math.min(96, 3 + 4 * l);
        List<BlockPos> vein = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(e.getPos());
        queue.add(e.getPos());
        while (!queue.isEmpty() && vein.size() < limit) {
            BlockPos cur = queue.poll();
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                BlockPos n = cur.offset(dx, dy, dz);
                if (!seen.add(n)) continue;
                if (level.getBlockState(n).is(origin.getBlock())) {
                    vein.add(n);
                    queue.add(n);
                    if (vein.size() >= limit) break;
                }
            }
        }
        drilling = true;
        try {
            for (BlockPos p : vein) {
                ItemStack held = sp.getMainHandItem();
                if (held.isEmpty() || !held.isCorrectToolForDrops(level.getBlockState(p))) break;
                sp.gameMode.destroyBlock(p); // proper drops, tool damage and events
            }
        } finally {
            drilling = false;
        }
    }

    // ------------------------------------------------------------------ break speed bonuses for binary vanilla enchantments

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed e) {
        Player p = e.getEntity();
        float speed = e.getNewSpeed();
        int aqua = EnchantUtil.level(Enchantments.AQUA_AFFINITY, p.getItemBySlot(EquipmentSlot.HEAD));
        if (aqua > 1 && p.isEyeInFluid(FluidTags.WATER)) speed *= 1.0f + 0.25f * (aqua - 1);
        int silk = EnchantUtil.level(Enchantments.SILK_TOUCH, p.getMainHandItem());
        if (silk > 1) speed *= 1.0f + 0.10f * (silk - 1);
        e.setNewSpeed(speed);
    }

    // ------------------------------------------------------------------ Mending above I

    /** Vanilla repairs 2 durability per XP point per orb regardless of level; each extra level repairs another 2. */
    @SubscribeEvent
    public static void onXp(PlayerXpEvent.PickupXp e) {
        Player p = e.getEntity();
        int value = e.getOrb().getValue();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack s = p.getItemBySlot(slot);
            int l = EnchantUtil.level(Enchantments.MENDING, s);
            if (l > 1 && s.isDamaged()) {
                int extra = Math.min(s.getDamageValue(), value * 2 * (l - 1));
                s.setDamageValue(s.getDamageValue() - extra);
            }
        }
    }
}
