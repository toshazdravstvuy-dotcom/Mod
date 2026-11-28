package com.rareenchantments.tier;

import net.minecraft.ChatFormatting;

/**
 * Five rarity tiers.
 * Let M be the vanilla max level of an enchantment. Real power ("actual level") of a tier:
 *   COMMON    1..M          display I..M
 *   RARE      M+1..M+4      display I..IV
 *   EPIC      M+5..M+8      display I..IV
 *   LEGENDARY M+9..M+12     display I..IV
 *   MYSTIC    M+13..M+17    display I..V
 * Everything is derived from the real power, so the tier can never desync from the effect.
 */
public enum RareTier {
    COMMON("common", ChatFormatting.WHITE, 0, 0),
    RARE("rare", ChatFormatting.AQUA, 0, 4),
    EPIC("epic", ChatFormatting.LIGHT_PURPLE, 4, 4),
    LEGENDARY("legendary", ChatFormatting.GOLD, 8, 4),
    MYSTIC("mystic", ChatFormatting.RED, 12, 5);

    private final String id;
    private final ChatFormatting color;
    private final int shift;
    private final int displayCount;

    RareTier(String id, ChatFormatting color, int shift, int displayCount) {
        this.id = id;
        this.color = color;
        this.shift = shift;
        this.displayCount = displayCount;
    }

    public String id() { return id; }
    public ChatFormatting color() { return color; }
    public String nameKey() { return "rarity.rareenchantments." + id; }
    public String bookNameKey() { return "book.rareenchantments.name." + id; }

    /** Highest displayed level of this tier for an enchantment with vanilla max M. */
    public int maxDisplay(int m) { return this == COMMON ? m : displayCount; }

    /** Real enchantment power for a displayed level. */
    public int toPower(int display, int m) { return this == COMMON ? display : m + shift + display; }

    /** Displayed level for a real power (power must belong to this tier). */
    public int displayOf(int power, int m) { return this == COMMON ? power : power - m - shift; }

    public static RareTier fromPower(int power, int m) {
        if (power <= m) return COMMON;
        int o = power - m;
        if (o <= 4) return RARE;
        if (o <= 8) return EPIC;
        if (o <= 12) return LEGENDARY;
        return MYSTIC;
    }

    public static RareTier byId(String id) {
        for (RareTier t : values()) if (t.id.equals(id)) return t;
        return COMMON;
    }

    /**
     * Anvil merge of two identical single-enchant books of the given power.
     * Returns the resulting real power, or -1 if the merge is forbidden.
     * Rules: X + X = X+1 inside a tier; max of COMMON/RARE/EPIC rolls over into level I of the next tier;
     * max LEGENDARY (cannot make MYSTIC) and max MYSTIC (top) are forbidden.
     */
    public static int mergedPower(int power, int m) {
        RareTier t = fromPower(power, m);
        int d = t.displayOf(power, m);
        boolean atMax = d >= t.maxDisplay(m);
        if (atMax && (t == LEGENDARY || t == MYSTIC)) return -1;
        return power + 1;
    }
}
