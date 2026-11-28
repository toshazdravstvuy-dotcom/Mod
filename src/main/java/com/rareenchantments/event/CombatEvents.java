package com.rareenchantments.event;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.init.ModEnchantments;
import com.rareenchantments.util.EnchantUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;

/** Damage related effects: weapons, armor, shields, plus the extended vanilla protection cap. */
@Mod.EventBusSubscriber(modid = RareEnchantmentsMod.MODID)
public final class CombatEvents {
    private CombatEvents() {}

    static final String RET_UNTIL = "re_ret_until", RET_MULT = "re_ret_mult";
    static final String CB_UNTIL = "re_cb_until", CB_MULT = "re_cb_mult";
    static final String BLEED_T = "re_bleed_t", BLEED_DMG = "re_bleed_dmg", BLEED_SRC = "re_bleed_src";

    // ------------------------------------------------------------------ LivingHurtEvent

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) return;
        DamageSource src = e.getSource();
        long now = victim.level().getGameTime();
        float amount = e.getAmount();

        // Retaliation: taking damage arms the player's next melee attack.
        if (victim instanceof Player pv) {
            int r = EnchantUtil.level(ModEnchantments.RETALIATION.get(), pv.getMainHandItem());
            if (r > 0) {
                CompoundTag d = pv.getPersistentData();
                d.putLong(RET_UNTIL, now + 100);
                d.putFloat(RET_MULT, (float) Math.min(5.0, 1.0 + 0.12 * r));
            }
        }

        // Reflection: part of the damage goes back to the attacker (sum over armor pieces).
        int refl = EnchantUtil.armorTotal(victim, ModEnchantments.REFLECTION.get());
        if (refl > 0 && src.getEntity() instanceof LivingEntity a && a != victim && !src.is(DamageTypes.THORNS)) {
            a.hurt(victim.damageSources().thorns(victim), amount * (float) Math.min(0.9, 0.06 * refl));
        }

        // Melee attacker side.
        if (src.getEntity() instanceof LivingEntity att && src.getDirectEntity() == att
                && !src.is(DamageTypes.THORNS) && !src.is(DamageTypeTags.IS_PROJECTILE)) {
            ItemStack weapon = att.getMainHandItem();

            int ex = EnchantUtil.level(ModEnchantments.EXECUTION.get(), weapon);
            if (ex > 0 && victim.getHealth() <= victim.getMaxHealth() * 0.35f) {
                amount *= (float) Math.min(6.0, 1.0 + 0.12 * ex);
            }

            CompoundTag ad = att.getPersistentData();
            if (ad.getLong(RET_UNTIL) > now) { amount *= ad.getFloat(RET_MULT); ad.remove(RET_UNTIL); }
            if (ad.getLong(CB_UNTIL) > now) { amount *= ad.getFloat(CB_MULT); ad.remove(CB_UNTIL); }

            int bl = EnchantUtil.level(ModEnchantments.BLEEDING.get(), weapon);
            if (bl > 0) applyBleed(victim, att, bl);

            int ch = EnchantUtil.level(ModEnchantments.CHAIN_STRIKE.get(), weapon);
            if (ch > 0 && victim.level() instanceof ServerLevel sl) chain(sl, victim, att, amount, ch);
        }
        e.setAmount(amount);
    }

    private static void applyBleed(LivingEntity victim, LivingEntity attacker, int level) {
        CompoundTag d = victim.getPersistentData();
        int dur = (int) (Math.min(20, 3 + level) * 20);
        float dps = (float) (0.5 + 0.4 * level);
        d.putInt(BLEED_T, Math.max(d.getInt(BLEED_T), dur));
        d.putFloat(BLEED_DMG, Math.max(d.getFloat(BLEED_DMG), dps));
        d.putUUID(BLEED_SRC, attacker.getUUID());
    }

    private static void chain(ServerLevel sl, LivingEntity victim, LivingEntity att, float amount, int level) {
        double radius = 3.0 + Math.min(level, 10) * 0.5;
        int count = 1 + (level - 1) / 3;
        float part = amount * (float) Math.min(0.8, 0.15 + 0.07 * level);
        List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(radius),
                t -> t != victim && t != att && t.isAlive() && t instanceof Enemy);
        near.sort(Comparator.comparingDouble(victim::distanceToSqr));
        for (int i = 0; i < Math.min(count, near.size()); i++) {
            LivingEntity t = near.get(i);
            t.hurt(EnchantUtil.indirectMagic(t, att), part);
            sl.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY(0.5), t.getZ(), 6, 0.2, 0.2, 0.2, 0.1);
        }
    }

    // ------------------------------------------------------------------ shields

    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent e) {
        LivingEntity blocker = e.getEntity();
        if (blocker.level().isClientSide) return;
        ItemStack shield = blocker.getUseItem();

        int sp = EnchantUtil.level(ModEnchantments.SPIKED_SHIELD.get(), shield);
        if (sp > 0 && e.getDamageSource().getDirectEntity() instanceof LivingEntity attacker && attacker != blocker) {
            attacker.hurt(blocker.damageSources().thorns(blocker), 2.0f + 1.5f * sp);
        }
        int cb = EnchantUtil.level(ModEnchantments.COUNTER_BLOCK.get(), shield);
        if (cb > 0) {
            CompoundTag d = blocker.getPersistentData();
            d.putLong(CB_UNTIL, blocker.level().getGameTime() + 100);
            d.putFloat(CB_MULT, (float) Math.min(5.0, 1.0 + 0.15 * cb));
        }
    }

    // ------------------------------------------------------------------ protection above vanilla's cap

    /**
     * Vanilla clamps the total enchantment protection (EPF) at 20, i.e. 80 % reduction, so Protection VI+ on a
     * full set would do nothing extra. Beyond 20 EPF the reduction keeps growing, up to EPF 23 (92 %).
     */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent e) {
        LivingEntity v = e.getEntity();
        DamageSource src = e.getSource();
        if (v.level().isClientSide || src.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) return;
        int epf = EnchantmentHelper.getDamageProtection(v.getArmorSlots(), src);
        if (epf <= 20) return;
        double vanilla = 1.0 - 20.0 / 25.0;
        double ours = 1.0 - Math.min(epf, 23) / 25.0;
        e.setAmount((float) (e.getAmount() * ours / vanilla));
    }

    // ------------------------------------------------------------------ armor: knockback / fall

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent e) {
        int s = EnchantUtil.armorTotal(e.getEntity(), ModEnchantments.STEADFAST.get());
        if (s > 0) e.setStrength(e.getStrength() * (float) Math.max(0.0, 1.0 - 0.18 * s));
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        int a = EnchantUtil.armorTotal(e.getEntity(), ModEnchantments.ACROBATICS.get());
        if (a > 0) e.setDamageMultiplier(e.getDamageMultiplier() * (float) Math.max(0.0, 1.0 - 0.12 * a));
    }

    // ------------------------------------------------------------------ jumping (client and server)

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        LivingEntity en = e.getEntity();
        int leap = EnchantUtil.level(ModEnchantments.LEAP.get(), en.getItemBySlot(EquipmentSlot.FEET));
        int acro = EnchantUtil.armorTotal(en, ModEnchantments.ACROBATICS.get());
        double bonus = Math.min(1.2, 0.07 * leap) + Math.min(0.3, 0.015 * acro);
        if (bonus <= 0) return;
        var m = en.getDeltaMovement();
        en.setDeltaMovement(m.x, m.y + bonus, m.z);
    }
}
