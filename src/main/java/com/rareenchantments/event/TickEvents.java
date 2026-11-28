package com.rareenchantments.event;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.init.ModBlocks;
import com.rareenchantments.init.ModEnchantments;
import com.rareenchantments.util.EnchantUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;

/** Per-tick effects: Bleeding, Regeneration, Keen Hearing, Gatherer, Gentle Mining, Magma Walker, Depth Strider+. */
@Mod.EventBusSubscriber(modid = RareEnchantmentsMod.MODID)
public final class TickEvents {
    private TickEvents() {}

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    private static final String TOSSED = "re_tossed";
    private static final String GM_SLOT = "re_gm_slot", GM_DMG = "re_gm_dmg";

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        LivingEntity en = e.getEntity();
        Level level = en.level();

        if (en instanceof Player p) depthStriderPlus(p); // movement runs on the client, so both sides

        if (level.isClientSide || !(level instanceof ServerLevel sl)) return;
        bleed(sl, en);
        magmaWalker(sl, en);
        if (en instanceof ServerPlayer sp) {
            regeneration(sp);
            keenHearing(sl, sp);
            gatherer(sl, sp);
            gentleMining(sp);
        }
    }

    // ------------------------------------------------------------------ Bleeding

    private static void bleed(ServerLevel sl, LivingEntity en) {
        CompoundTag d = en.getPersistentData();
        int t = d.getInt(CombatEvents.BLEED_T);
        if (t <= 0) return;
        d.putInt(CombatEvents.BLEED_T, t - 1);
        if (en.tickCount % 20 != 0 || !en.isAlive()) return;
        Entity src = d.hasUUID(CombatEvents.BLEED_SRC) ? sl.getEntity(d.getUUID(CombatEvents.BLEED_SRC)) : null;
        DamageSource ds = src != null ? EnchantUtil.indirectMagic(en, src) : en.damageSources().magic();
        en.invulnerableTime = 0;
        en.hurt(ds, d.getFloat(CombatEvents.BLEED_DMG));
        sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, en.getX(), en.getY(0.5), en.getZ(), 3, 0.2, 0.2, 0.2, 0.1);
    }

    // ------------------------------------------------------------------ Regeneration (armor, needs food >= 18)

    private static void regeneration(ServerPlayer p) {
        int r = EnchantUtil.armorTotal(p, ModEnchantments.REGENERATION.get());
        if (r <= 0 || p.getFoodData().getFoodLevel() < 18 || p.getHealth() >= p.getMaxHealth()) return;
        if (p.tickCount % Math.max(10, 140 / (r + 1)) != 0) return;
        p.heal(1.0f + r / 8);
        p.causeFoodExhaustion(0.2f);
    }

    // ------------------------------------------------------------------ Keen Hearing (action bar compass to nearest hostile)

    private static void keenHearing(ServerLevel sl, ServerPlayer p) {
        if (p.tickCount % 20 != 0) return;
        int l = EnchantUtil.level(ModEnchantments.KEEN_HEARING.get(), p.getItemBySlot(EquipmentSlot.HEAD));
        if (l <= 0) return;
        double range = Math.min(96, 10 + 6 * l);
        List<Mob> mobs = sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(range),
                m -> m instanceof Enemy && m.isAlive());
        if (mobs.isEmpty()) return;
        Mob nearest = mobs.stream().min(Comparator.comparingDouble(p::distanceToSqr)).get();
        double dx = nearest.getX() - p.getX();
        double dz = nearest.getZ() - p.getZ();
        float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float rel = Mth.wrapDegrees(targetYaw - p.getYRot());
        String arrow = ARROWS[Math.floorMod(Math.round(rel / 45.0f), 8)];
        int dist = (int) Math.round(Math.sqrt(p.distanceToSqr(nearest)));
        p.displayClientMessage(Component.translatable("message.rareenchantments.keen_hearing",
                nearest.getDisplayName(), arrow, dist), true);
    }

    // ------------------------------------------------------------------ Gatherer

    @SubscribeEvent
    public static void onToss(ItemTossEvent e) {
        e.getEntity().getPersistentData().putBoolean(TOSSED, true); // never pull items the player dropped
    }

    private static void gatherer(ServerLevel sl, ServerPlayer p) {
        if (p.tickCount % 2 != 0) return;
        int l = EnchantUtil.level(ModEnchantments.GATHERER.get(), p.getMainHandItem());
        if (l <= 0) return;
        double r = Math.min(24, 3 + 2 * l);
        Vec3 target = p.position().add(0, p.getBbHeight() * 0.5, 0);
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(r),
                i -> i.isAlive() && !i.getPersistentData().getBoolean(TOSSED))) {
            Vec3 d = target.subtract(item.position());
            if (d.lengthSqr() < 0.25) continue;
            item.setDeltaMovement(d.normalize().scale(0.35));
            item.hurtMarked = true;
        }
    }

    // ------------------------------------------------------------------ Gentle Mining (durability refund)

    private static void gentleMining(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        int l = EnchantUtil.level(ModEnchantments.GENTLE_MINING.get(), s);
        CompoundTag d = p.getPersistentData();
        if (l <= 0 || !s.isDamageableItem()) { d.remove(GM_SLOT); return; }
        int slot = p.getInventory().selected;
        int dmg = s.getDamageValue();
        if (d.contains(GM_SLOT) && d.getInt(GM_SLOT) == slot && dmg > d.getInt(GM_DMG)) {
            int spent = dmg - d.getInt(GM_DMG);
            double keep = l / (l + 1.5);
            int refund = 0;
            for (int i = 0; i < spent; i++) if (p.getRandom().nextDouble() < keep) refund++;
            if (refund > 0) { s.setDamageValue(dmg - refund); dmg -= refund; }
        }
        d.putInt(GM_SLOT, slot);
        d.putInt(GM_DMG, dmg);
    }

    // ------------------------------------------------------------------ Magma Walker

    private static void magmaWalker(ServerLevel sl, LivingEntity en) {
        if (en.tickCount % 2 != 0 || !en.onGround()) return;
        int l = EnchantUtil.level(ModEnchantments.MAGMA_WALKER.get(), en.getItemBySlot(EquipmentSlot.FEET));
        if (l <= 0) return;
        int r = Math.min(6, 1 + l);
        BlockPos base = en.blockPosition();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r + 1) continue;
                BlockPos pos = base.offset(dx, -1, dz);
                BlockState st = sl.getBlockState(pos);
                if (st.is(Blocks.LAVA) && st.getValue(LiquidBlock.LEVEL) == 0 && sl.getBlockState(pos.above()).isAir()) {
                    sl.setBlockAndUpdate(pos, ModBlocks.COOLED_LAVA.get().defaultBlockState());
                    sl.scheduleTick(pos, ModBlocks.COOLED_LAVA.get(), Mth.nextInt(sl.getRandom(), 60, 120));
                }
            }
        }
    }

    // ------------------------------------------------------------------ Depth Strider above III

    /** Vanilla clamps Depth Strider at III. Every level above it adds a little extra horizontal speed in water. */
    private static void depthStriderPlus(Player p) {
        int ds = EnchantUtil.level(Enchantments.DEPTH_STRIDER, p.getItemBySlot(EquipmentSlot.FEET));
        if (ds <= 3 || !p.isInWater()) return;
        Vec3 m = p.getDeltaMovement();
        double h = Math.hypot(m.x, m.z);
        if (h < 0.02 || h > 0.7) return;
        double f = 1.0 + Math.min(0.5, 0.02 * (ds - 3));
        p.setDeltaMovement(m.x * f, m.y, m.z * f);
    }
}
