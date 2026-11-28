package com.rareenchantments.event;

import com.rareenchantments.RareEnchantmentsMod;
import com.rareenchantments.init.ModEnchantments;
import com.rareenchantments.util.EnchantUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Bows, crossbows and tridents. At launch the weapon's enchantments are snapshotted into the projectile's
 * persistent data; impact / tick handlers then act on that snapshot.
 *
 * Also fixes vanilla limits: Quick Charge V+ (vanilla's charge time becomes 0 or negative and the crossbow
 * can no longer load), Flame/Infinity/Multishot/Channeling levels above I (which do nothing in vanilla).
 */
@Mod.EventBusSubscriber(modid = RareEnchantmentsMod.MODID)
public final class RangedEvents {
    private RangedEvents() {}

    private static final Set<AbstractArrow> HOMING = Collections.newSetFromMap(new WeakHashMap<>());

    private static final String DONE = "re_done", EXPL = "re_expl", SPLIT = "re_split", HOME = "re_homing",
            FLAME = "re_flame", CHANNEL = "re_channel", MS_TICK = "re_ms_tick";

    // ------------------------------------------------------------------ launch

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide) return;
        Entity en = e.getEntity();

        if (en instanceof ThrownTrident tr) {
            if (tr.getOwner() instanceof LivingEntity o && !tr.getPersistentData().contains(CHANNEL)) {
                int ch = Math.max(EnchantUtil.level(Enchantments.CHANNELING, o.getMainHandItem()),
                        EnchantUtil.level(Enchantments.CHANNELING, o.getOffhandItem()));
                tr.getPersistentData().putInt(CHANNEL, ch);
            }
            return;
        }
        if (!(en instanceof AbstractArrow arrow)) return;
        CompoundTag d = arrow.getPersistentData();
        if (d.getBoolean(DONE) || !(arrow.getOwner() instanceof LivingEntity shooter)) return;

        ItemStack w = shooter.getMainHandItem();
        if (!(w.getItem() instanceof BowItem || w.getItem() instanceof CrossbowItem)) w = shooter.getOffhandItem();
        if (!(w.getItem() instanceof BowItem || w.getItem() instanceof CrossbowItem)) return;
        d.putBoolean(DONE, true);

        int expl = EnchantUtil.level(ModEnchantments.EXPLOSIVE_TIP.get(), w);
        if (expl > 0) d.putInt(EXPL, expl);

        int pierce = EnchantUtil.level(ModEnchantments.PIERCING_IMPULSE.get(), w);
        if (pierce > 0) arrow.setPierceLevel((byte) Math.min(127, Math.max(arrow.getPierceLevel(), (pierce + 1) / 2)));

        int split = EnchantUtil.level(ModEnchantments.ARROW_SPLIT.get(), w);
        if (split > 0) d.putInt(SPLIT, split);

        int home = EnchantUtil.level(ModEnchantments.HOMING.get(), w);
        if (home > 0) { d.putInt(HOME, home); HOMING.add(arrow); }

        int flame = EnchantUtil.level(Enchantments.FLAMING_ARROWS, w);
        if (flame > 1) d.putInt(FLAME, flame);

        int inf = EnchantUtil.level(Enchantments.INFINITY_ARROWS, w);
        if (inf > 1 && w.getItem() instanceof BowItem) arrow.setBaseDamage(arrow.getBaseDamage() * (1.0 + 0.05 * (inf - 1)));

        int ms = EnchantUtil.level(Enchantments.MULTISHOT, w);
        if (ms > 1 && w.getItem() instanceof CrossbowItem) {
            long now = shooter.level().getGameTime();
            if (shooter.getPersistentData().getLong(MS_TICK) != now) { // vanilla's own multishot siblings share this tick
                shooter.getPersistentData().putLong(MS_TICK, now);
                spawnExtraArrows(shooter.level(), shooter, arrow, Math.min(14, ms - 1));
            }
        }
    }

    /** Multishot above I: (level - 1) extra arrows fanned out left and right of the main one. */
    private static void spawnExtraArrows(Level level, LivingEntity shooter, AbstractArrow src, int count) {
        Vec3 v = src.getDeltaMovement();
        for (int i = 0; i < count; i++) {
            float angle = (float) Math.toRadians(((i / 2) + 1) * 8.0 * (i % 2 == 0 ? 1 : -1));
            Arrow a = new Arrow(level, shooter);
            a.setPos(src.getX(), src.getY(), src.getZ());
            a.setDeltaMovement(v.yRot(angle));
            a.setBaseDamage(src.getBaseDamage());
            a.setCritArrow(src.isCritArrow());
            a.setPierceLevel(src.getPierceLevel());
            a.setShotFromCrossbow(true);
            a.pickup = AbstractArrow.Pickup.DISALLOWED;
            a.getPersistentData().merge(src.getPersistentData()); // carries DONE, so no recursion
            level.addFreshEntity(a);
        }
    }

    // ------------------------------------------------------------------ impact

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent e) {
        Projectile p = e.getProjectile();
        if (!(p.level() instanceof ServerLevel sl)) return;
        HitResult hr = e.getRayTraceResult();
        Vec3 loc = hr.getLocation();
        CompoundTag d = p.getPersistentData();

        if (p instanceof ThrownTrident) {
            int ch = d.getInt(CHANNEL);
            if (ch > 1 && hr instanceof EntityHitResult ehr && !sl.isThundering()
                    && sl.random.nextFloat() < Math.min(1.0, 0.12 * (ch - 1))) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.moveTo(Vec3.atBottomCenterOf(ehr.getEntity().blockPosition()));
                    if (p.getOwner() instanceof net.minecraft.server.level.ServerPlayer sp) bolt.setCause(sp);
                    sl.addFreshEntity(bolt);
                }
            }
            return;
        }
        if (!(p instanceof AbstractArrow arrow)) return;
        Entity owner = arrow.getOwner();

        int flame = d.getInt(FLAME);
        if (flame > 1 && hr instanceof EntityHitResult ehr) ehr.getEntity().setSecondsOnFire(5 * flame);

        int expl = d.getInt(EXPL);
        if (expl > 0 && d.getInt("re_expl_tick") != arrow.tickCount) {
            d.putInt("re_expl_tick", arrow.tickCount);
            blast(sl, arrow, owner, loc, expl);
        }
        int split = d.getInt(SPLIT);
        if (split > 0) split(sl, arrow, owner, loc, split);
    }

    /** Explosion that never touches blocks and never hurts the shooter. */
    private static void blast(ServerLevel sl, AbstractArrow arrow, Entity owner, Vec3 loc, int level) {
        float radius = (float) Math.min(6.0, 1.5 + 0.25 * level);
        float dmg = 2.0f + 1.2f * level;
        DamageSource ds = sl.damageSources().explosion(arrow, owner);
        AABB box = new AABB(loc, loc).inflate(radius);
        for (LivingEntity t : sl.getEntitiesOfClass(LivingEntity.class, box, x -> x != owner && x.isAlive())) {
            double dist = Math.sqrt(t.distanceToSqr(loc));
            if (dist > radius) continue;
            float f = (float) (1.0 - dist / radius * 0.7);
            t.hurt(ds, dmg * f);
            Vec3 push = t.position().subtract(loc).normalize().scale(0.3 * f);
            t.push(push.x, 0.15, push.z);
        }
        sl.sendParticles(ParticleTypes.EXPLOSION, loc.x, loc.y, loc.z, 1, 0, 0, 0, 0);
        sl.playSound(null, loc.x, loc.y, loc.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0f, 1.3f);
    }

    /** Weak extra arrows burst out of the impact point. */
    private static void split(ServerLevel sl, AbstractArrow arrow, Entity owner, Vec3 loc, int level) {
        RandomSource r = sl.random;
        if (r.nextFloat() > Math.min(0.9, 0.2 + 0.1 * level)) return;
        int n = Math.min(8, 1 + (level - 1) / 2);
        for (int i = 0; i < n; i++) {
            Arrow c = new Arrow(sl, loc.x, loc.y + 0.4, loc.z);
            c.setOwner(owner);
            c.setBaseDamage(Math.min(4.0, 0.4 + 0.08 * level));
            c.pickup = AbstractArrow.Pickup.DISALLOWED;
            c.getPersistentData().putBoolean(DONE, true);
            c.shoot(r.nextGaussian() * 0.5, 0.8 + r.nextDouble() * 0.4, r.nextGaussian() * 0.5, 0.8f, 10.0f);
            sl.addFreshEntity(c);
        }
    }

    // ------------------------------------------------------------------ homing

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel sl) || HOMING.isEmpty()) return;
        Iterator<AbstractArrow> it = HOMING.iterator();
        while (it.hasNext()) {
            AbstractArrow a = it.next();
            if (a.level() != sl) continue;
            if (a.isRemoved() || a.getDeltaMovement().lengthSqr() < 0.04 || a.tickCount > 400) { it.remove(); continue; }
            steer(sl, a);
        }
    }

    private static void steer(ServerLevel sl, AbstractArrow a) {
        int l = a.getPersistentData().getInt(HOME);
        Entity owner = a.getOwner();
        double range = Math.min(40, 6 + 2 * l);
        Vec3 v = a.getDeltaMovement();
        double speed = v.length();
        Vec3 dir = v.scale(1.0 / speed);

        LivingEntity best = null;
        double bestScore = 0.3; // minimum alignment with the flight direction
        for (LivingEntity t : sl.getEntitiesOfClass(LivingEntity.class, a.getBoundingBox().inflate(range),
                x -> x != owner && x.isAlive() && x instanceof Enemy)) {
            Vec3 to = t.getBoundingBox().getCenter().subtract(a.position());
            double dist = to.length();
            if (dist < 0.5) continue;
            double score = dir.dot(to.scale(1.0 / dist)) - dist / (range * 4.0);
            if (score > bestScore) { bestScore = score; best = t; }
        }
        if (best == null) return;
        Vec3 want = best.getBoundingBox().getCenter().subtract(a.position()).normalize();
        double f = Math.min(0.3, 0.04 * l);
        a.setDeltaMovement(dir.scale(1.0 - f).add(want.scale(f)).normalize().scale(speed));
        a.hasImpulse = true;
    }

    // ------------------------------------------------------------------ Quick Charge V+ fix

    /**
     * Vanilla charge time is 25 - 5*level ticks: at level V it is 0 and at VI+ it is negative, which makes the
     * crossbow impossible to load. From level V the crossbow therefore loads instantly on right-click
     * (press again to fire).
     */
    @SubscribeEvent
    public static void onUseStart(LivingEntityUseItemEvent.Start e) {
        ItemStack s = e.getItem();
        if (!(s.getItem() instanceof CrossbowItem) || CrossbowItem.isCharged(s)) return;
        if (EnchantUtil.level(Enchantments.QUICK_CHARGE, s) < 5) return;
        LivingEntity en = e.getEntity();
        boolean creative = en instanceof Player p && p.getAbilities().instabuild;
        ItemStack ammo = en.getProjectile(s);
        if (ammo.isEmpty() && !creative) return;

        e.setCanceled(true);
        if (en.level().isClientSide) return;

        ItemStack one;
        if (ammo.isEmpty()) {
            one = new ItemStack(Items.ARROW);
        } else {
            one = ammo.copy();
            one.setCount(1);
            if (!creative) ammo.shrink(1);
        }
        ListTag list = new ListTag();
        list.add(one.save(new CompoundTag()));
        s.getOrCreateTag().put("ChargedProjectiles", list);
        CrossbowItem.setCharged(s, true);
        en.level().playSound(null, en.getX(), en.getY(), en.getZ(), SoundEvents.CROSSBOW_LOADING_END,
                SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
