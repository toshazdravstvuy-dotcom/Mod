package com.rareenchantments.event;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.book.BookFactory;
import com.rareenchantments.enchant.RareRegistry;
import com.rareenchantments.tier.RareTier;
import com.rareenchantments.util.EnchantUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Enchanting table integration.
 *
 * New enchantments take part in the vanilla table selection through their ordinary cost / item filter.
 * Forge 1.20.1 has no hook for the table's result list, so the "rare level I" roll is applied right after the
 * table has enchanted the item: the menu's enchantment seed changes exactly when an enchant was performed and
 * the slot goes from "unenchanted" to "enchanted". The result is then (a) trimmed so that books carry exactly one
 * enchantment and (b) with RARE_CHANCE upgraded to RARE tier, displayed level I (= M+1).
 * The table never yields EPIC / LEGENDARY / MYSTIC or RARE II+.
 */
@Mod.EventBusSubscriber(modid = RareEnchantmentsMod.MODID)
public final class EnchantingTableHandler {
    private EnchantingTableHandler() {}

    public static final float RARE_CHANCE = 0.08f;

    private record State(ItemStack stack, int seed) {}

    private static final Map<UUID, State> STATES = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (!(p.containerMenu instanceof EnchantmentMenu menu)) {
            STATES.remove(p.getUUID());
            return;
        }
        ItemStack cur = menu.getSlot(0).getItem();
        int seed = menu.getEnchantmentSeed();
        State prev = STATES.get(p.getUUID());

        if (prev != null && prev.seed() != seed && wasUnenchanted(prev.stack()) && isEnchanted(cur)) {
            ItemStack replaced = process(cur, p.getRandom());
            if (replaced != null) {
                menu.getSlot(0).set(replaced);
                cur = replaced;
            }
        }
        STATES.put(p.getUUID(), new State(cur.copy(), seed));
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        STATES.remove(e.getEntity().getUUID());
    }

    private static boolean wasUnenchanted(ItemStack s) {
        return !s.isEmpty() && !s.is(Items.ENCHANTED_BOOK) && !s.isEnchanted();
    }

    private static boolean isEnchanted(ItemStack s) {
        return s.is(Items.ENCHANTED_BOOK) || s.isEnchanted();
    }

    private static ItemStack process(ItemStack cur, RandomSource rnd) {
        Map<Enchantment, Integer> map = EnchantUtil.enchantsOf(cur);
        if (map.isEmpty()) return null;

        if (cur.is(Items.ENCHANTED_BOOK)) {
            Map.Entry<Enchantment, Integer> first = map.entrySet().iterator().next();
            Enchantment en = first.getKey();
            int power = first.getValue();
            if (RareRegistry.supportsTiers(en) && rnd.nextFloat() < RARE_CHANCE) {
                power = RareTier.RARE.toPower(1, en.getMaxLevel());
            }
            return BookFactory.create(en, power);
        }

        // items: drop incompatible leftovers (vanilla's check is one-directional), maybe upgrade one enchantment
        Map<Enchantment, Integer> res = new LinkedHashMap<>();
        for (Map.Entry<Enchantment, Integer> en : map.entrySet()) {
            boolean ok = true;
            for (Enchantment ex : res.keySet()) {
                if (!EnchantUtil.compatible(ex, en.getKey())) { ok = false; break; }
            }
            if (ok) res.put(en.getKey(), en.getValue());
        }
        if (rnd.nextFloat() < RARE_CHANCE) {
            List<Enchantment> cands = new ArrayList<>();
            for (Enchantment en : res.keySet()) if (RareRegistry.supportsTiers(en)) cands.add(en);
            if (!cands.isEmpty()) {
                Enchantment pick = cands.get(rnd.nextInt(cands.size()));
                res.put(pick, RareTier.RARE.toPower(1, pick.getMaxLevel()));
            }
        }
        ItemStack out = cur.copy();
        EnchantmentHelper.setEnchantments(res, out);
        return out;
    }
}
