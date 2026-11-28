package com.rareenchantments.enchant;

import com.rareenchantments.init.ModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/** Canonical ordered list of every enchantment that takes part in the rarity system. */
public final class RareRegistry {
    private RareRegistry() {}

    private static final String[] VANILLA = {
            // weapons
            "sharpness", "smite", "bane_of_arthropods", "knockback", "fire_aspect", "looting", "sweeping",
            // tools
            "efficiency", "silk_touch", "fortune",
            // universal
            "unbreaking", "mending",
            // bow / crossbow
            "power", "punch", "flame", "infinity", "multishot", "quick_charge", "piercing",
            // trident
            "impaling", "riptide", "loyalty", "channeling",
            // fishing rod
            "luck_of_the_sea", "lure",
            // armor
            "protection", "fire_protection", "blast_protection", "projectile_protection", "feather_falling",
            "thorns", "respiration", "aqua_affinity", "depth_strider", "frost_walker", "soul_speed", "swift_sneak",
            // curses (common tier only)
            "binding_curse", "vanishing_curse"
    };

    private static List<Enchantment> all;

    public static synchronized List<Enchantment> all() {
        if (all == null) {
            List<Enchantment> l = new ArrayList<>();
            for (String p : VANILLA) {
                Enchantment e = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation("minecraft", p));
                if (e != null) l.add(e);
            }
            for (RegistryObject<Enchantment> r : ModEnchantments.NEW) l.add(r.get());
            all = List.copyOf(l);
        }
        return all;
    }

    /** Curses exist only as ordinary (common) enchantments. */
    public static boolean supportsTiers(Enchantment e) { return !e.isCurse(); }
}
